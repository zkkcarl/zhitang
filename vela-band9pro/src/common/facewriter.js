/**
 * 手机 interconnect 推送 → storage（快应用 UI）+ cgm.txt（Lua 主页表盘）。
 * 在 app.onCreate 里 start()：绑定 onmessage 后立刻 requestSync()，
 * 即使用户手动打开也能拉到最新读数。
 *
 * 官方 background 白名单不含 system.interconnect：RPK 被杀后收不到消息，
 * 无静默启动 / 静默写盘 API。手机自动推送不打开手环上的知糖。若旧包仍带
 * ephemeral，本文件写盘后短暂 delay 再 app.terminate()。
 *
 * 参考：ChrisB85/band10-cgm band-app/src/common/receiver.js；CGMBand sync 模式
 *
 * interconnect 可能半包/粘包：用缓冲拼完整 JSON 后再更新；不完整消息绝不落盘/刷 UI。
 */
import app from '@system.app'
import file from '@system.file'
import storage from '@system.storage'

import { STORAGE_KEY, isCompleteGlucoseMessage, mergeIncoming } from './protocol'
import { FACE_DATA_URI, toFaceData } from './facedata'

var conn = null
var listeners = []
/** 半包拼包缓冲 */
var msgBuf = ''
var BUF_MAX = 8192
/** 最近一次完整 glucose（供 glucose_hist 合并） */
var lastGlucose = null
/** 仅当手机带 ephemeral（launch 刷表盘）时写盘后退出；手动打开不杀 */
var pendingEphemeralExit = false
var exitTimer = null
var writesInFlight = 0
var lastFrameAt = 0
/** 等历史分片落盘后再退出，避免曲线只剩最新一截 */
var EXIT_QUIET_MS = 2200

export function onStored(cb) {
  if (typeof cb !== 'function') return
  listeners = [cb]
}

function runtimeGlobal() {
  try {
    if (typeof globalThis !== 'undefined' && globalThis) return globalThis
  } catch (e) {}
  try {
    if (typeof global !== 'undefined' && global) return global
  } catch (e) {}
  return null
}

/** app 包和页面包各自打进一份 facewriter。把收发入口挂到全局，页面才能用上 app 里那条连接。 */
export function publishFaceApi() {
  var g = runtimeGlobal()
  if (!g) return
  g.__zhitangFace = {
    onStored: onStored,
    requestSync: requestSync,
    start: start,
    resume: resume,
    stop: stop
  }
}

export function faceApi() {
  var g = runtimeGlobal()
  if (g && g.__zhitangFace && typeof g.__zhitangFace.requestSync === 'function') {
    return g.__zhitangFace
  }
  return null
}

function notify(raw) {
  for (var i = 0; i < listeners.length; i++) {
    try {
      listeners[i](raw)
    } catch (e) {
      console.warn('zhitang-band: listener', e)
    }
  }
}

function scheduleExitAfterFaceWrite() {
  if (!pendingEphemeralExit) return
  if (exitTimer) {
    try {
      clearTimeout(exitTimer)
    } catch (e) {}
    exitTimer = null
  }
  try {
    exitTimer = setTimeout(function () {
      exitTimer = null
      var quietFor = Date.now() - lastFrameAt
      if (writesInFlight > 0 || quietFor < EXIT_QUIET_MS) {
        scheduleExitAfterFaceWrite()
        return
      }
      try {
        if (app && typeof app.terminate === 'function') {
          console.info('zhitang-band: terminate after face write')
          app.terminate()
        }
      } catch (e) {
        console.warn('zhitang-band: terminate threw', e)
      }
    }, EXIT_QUIET_MS)
  } catch (e) {
    console.warn('zhitang-band: schedule exit failed', e)
  }
}

function writeFaceFile(text, done) {
  writesInFlight++
  var finished = false
  function finish() {
    if (finished) return
    finished = true
    writesInFlight = Math.max(0, writesInFlight - 1)
    if (done) done()
    if (pendingEphemeralExit) scheduleExitAfterFaceWrite()
  }
  if (!text) {
    // clear：写空文件，表盘 parse 失败后显示「无数据」
    file.writeText({
      uri: FACE_DATA_URI,
      text: '',
      success: function () {
        finish()
      },
      fail: function (data, code) {
        console.warn('zhitang-band: face clear fail ' + code)
        finish()
      }
    })
    return
  }
  file.writeText({
    uri: FACE_DATA_URI,
    text: text,
    success: function () {
      console.info('zhitang-band: wrote cgm.txt')
      finish()
    },
    fail: function (data, code) {
      console.warn('zhitang-band: face write fail ' + code)
      finish()
    }
  })
}

function persistStorage(raw) {
  try {
    storage.set({
      key: STORAGE_KEY,
      value: JSON.stringify(raw)
    })
  } catch (e) {
    console.warn('zhitang-band: storage set', e)
  }
}

function extractText(message) {
  if (message == null) return ''
  if (typeof message === 'string') return message
  if (typeof message === 'object') {
    var t = message.data || message.message || message.body || ''
    if (typeof t === 'string') return t
    if (t && typeof t === 'object') {
      try {
        return JSON.stringify(t)
      } catch (e) {
        return ''
      }
    }
  }
  return String(message)
}

/**
 * 从缓冲里切出一段完整 JSON 对象（按花括号深度，忽略字符串内括号）。
 * @returns {{ raw: object, rest: string }|null} null = 仍不完整
 */
function takeOneJsonObject(buf) {
  var start = buf.indexOf('{')
  if (start < 0) return { raw: null, rest: '', skip: true }
  if (start > 0) buf = buf.slice(start)

  var depth = 0
  var inStr = false
  var esc = false
  for (var i = 0; i < buf.length; i++) {
    var c = buf.charAt(i)
    if (inStr) {
      if (esc) {
        esc = false
      } else if (c === '\\') {
        esc = true
      } else if (c === '"') {
        inStr = false
      }
      continue
    }
    if (c === '"') {
      inStr = true
      continue
    }
    if (c === '{') depth++
    else if (c === '}') {
      depth--
      if (depth === 0) {
        var slice = buf.slice(0, i + 1)
        var rest = buf.slice(i + 1)
        try {
          return { raw: JSON.parse(slice), rest: rest }
        } catch (e) {
          // 切出的不是合法 JSON：丢掉这段开头的 '{'，继续拼
          return { raw: null, rest: buf.slice(1), skip: true }
        }
      }
    }
  }
  return null
}

/**
 * 吞入一段 interconnect 文本，返回已拼完整且通过校验的对象列表。
 * 不完整则留在 msgBuf，不触发 UI。
 */
function ingestChunks(text) {
  if (!text) return []
  msgBuf += text
  if (msgBuf.length > BUF_MAX) {
    console.warn('zhitang-band: msg buffer overflow, reset')
    var keepFrom = msgBuf.lastIndexOf('{')
    msgBuf = keepFrom >= 0 ? msgBuf.slice(keepFrom) : ''
  }

  var out = []
  while (msgBuf.length) {
    var taken = takeOneJsonObject(msgBuf)
    if (!taken) break
    msgBuf = taken.rest || ''
    if (taken.skip && !taken.raw) continue
    if (!taken.raw) continue
    if (!isCompleteGlucoseMessage(taken.raw)) {
      console.warn('zhitang-band: incomplete glucose frame, skip')
      continue
    }
    out.push(taken.raw)
  }
  return out
}

function commitRaw(raw) {
  lastFrameAt = Date.now()
  if (raw.type === 'clear') {
    lastGlucose = null
    persistStorage({ type: 'clear', v: 1 })
    writeFaceFile('', function () {
      notify(raw)
    })
    return
  }

  var merged = mergeIncoming(lastGlucose, raw)
  if (!merged) {
    console.warn('zhitang-band: merge skip type=' + (raw && raw.type))
    return
  }
  if (merged.type === 'clear') {
    lastGlucose = null
    persistStorage(merged)
    writeFaceFile('', function () {
      notify(merged)
    })
    return
  }

  var faceText = toFaceData(merged)
  // 无效 glucose（toFaceData 失败）不落盘、不刷 UI，保留上次完整读数
  if (!faceText) {
    console.warn('zhitang-band: face data reject, keep last')
    return
  }
  lastFrameAt = Date.now()
  if (raw && raw.ephemeral) pendingEphemeralExit = true
  lastGlucose = merged
  persistStorage(merged)
  var ptsN = merged.pts && merged.pts.length ? merged.pts.length : 0
  console.info('zhitang-band: commit type=' + raw.type + ' pts=' + ptsN)
  writeFaceFile(faceText, function () {
    notify(merged)
  })
}

export function storePayload(message) {
  // 已是对象：单帧直通（测试/缓存回放）
  if (message && typeof message === 'object' && !message.data && !message.message && !message.body) {
    if (message.type) {
      if (!isCompleteGlucoseMessage(message)) {
        console.warn('zhitang-band: incomplete object payload, skip')
        return
      }
      commitRaw(message)
      return
    }
  }

  var text = extractText(message)
  if (!text) return

  // 快路径：整包一次 parse 成功
  try {
    var one = JSON.parse(text)
    if (isCompleteGlucoseMessage(one)) {
      msgBuf = ''
      commitRaw(one)
      return
    }
    console.warn('zhitang-band: incomplete glucose frame, skip')
    return
  } catch (e) {
    // 半包 / 粘包 → 缓冲拼装
  }

  var frames = ingestChunks(text)
  for (var i = 0; i < frames.length; i++) {
    commitRaw(frames[i])
  }
}

function hydrateLastFromStorage() {
  try {
    storage.get({
      key: STORAGE_KEY,
      success: function (data) {
        if (!data) return
        try {
          var raw = typeof data === 'string' ? JSON.parse(data) : data
          if (raw && raw.type === 'glucose' && isCompleteGlucoseMessage(raw)) {
            lastGlucose = raw
            console.info('zhitang-band: hydrated last glucose for hist merge')
          }
        } catch (e) {}
      }
    })
  } catch (e) {}
}

function sendUplink(payload, okText) {
  if (!conn || !conn.send) return
  try {
    conn.send({
      data: JSON.stringify(payload),
      success: function () {
        if (okText) console.info('zhitang-band: ' + okText)
      },
      fail: function (data, code) {
        console.warn('zhitang-band: uplink fail ' + code)
      }
    })
  } catch (e) {
    console.warn('zhitang-band: uplink threw', e)
  }
}

/** 向手机要一次最新读数（手动打开 / 冷启动时用；旧 APK 忽略未知上行）。 */
export function requestSync() {
  sendUplink({ type: 'sync', v: 1 }, 'sync requested')
}

var syncRetryTimer = null

function clearSyncRetry() {
  if (syncRetryTimer) {
    try {
      clearTimeout(syncRetryTimer)
    } catch (e) {}
    syncRetryTimer = null
  }
}

/** 亮屏后通道可能稍晚才就绪，再要一次，避免第一次 sync 落空。 */
function scheduleSyncRetry() {
  clearSyncRetry()
  if (typeof setTimeout !== 'function') return
  syncRetryTimer = setTimeout(function () {
    syncRetryTimer = null
    requestSync()
  }, 800)
}

function bindConn() {
  // 部分固件 default import 的 instance 收不到消息；与 band10-cgm 一样用 require
  // 官方说明：连接由系统维持，应用不要自己创建或销毁这个单例。
  var instance = require('@system.interconnect').instance()
  conn = instance
  instance.onmessage = function (res) {
    storePayload(res && res.data !== undefined ? res.data : res)
  }
  instance.onopen = function () {
    console.info('zhitang-band: interconnect open')
    requestSync()
  }
  instance.onclose = function () {
    console.info('zhitang-band: interconnect closed')
  }
  console.info('zhitang-band: facewriter interconnect bound')
}

export function start() {
  if (conn) return
  msgBuf = ''
  hydrateLastFromStorage()
  try {
    bindConn()
    // 应用已在前台：立刻要一次（手动打开 / launch 冷启动都适用）
    requestSync()
  } catch (e) {
    console.warn('zhitang-band: interconnect unavailable', e)
    conn = null
  }
}

/**
 * 抬腕亮屏、知糖回到前台：保持系统单例连接，重新挂上收消息回调，再向手机要最新读数。
 * 不要 close()：关掉单例后，手机推送进不来。
 */
export function resume() {
  if (!conn) {
    start()
    scheduleSyncRetry()
    return
  }
  try {
    bindConn()
  } catch (e) {
    console.warn('zhitang-band: interconnect resume bind', e)
  }
  requestSync()
  scheduleSyncRetry()
}

export function stop() {
  clearSyncRetry()
  if (exitTimer) {
    try {
      clearTimeout(exitTimer)
    } catch (e) {}
    exitTimer = null
  }
  if (conn && conn.close) {
    try {
      conn.close()
    } catch (e) {}
  }
  conn = null
  listeners.length = 0
  msgBuf = ''
  lastGlucose = null
  pendingEphemeralExit = false
  writesInFlight = 0
  lastFrameAt = 0
}
