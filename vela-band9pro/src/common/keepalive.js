/**
 * 试验：静音循环播放，争取让快应用退到后台后继续收 interconnect。
 * 手环 9 / 9 Pro 固件可能没有音频模块，禁止在文件顶层 import / require。
 * 只有 getPlayState 确认为 play 才算保活成功。
 */
var audio = null
var holding = false
var trying = false
var status = '保活检测中'
var listeners = []
var confirmTimer = null
var watchTimer = null
var sendAck = null
var startedAt = 0

function emit() {
  for (var i = 0; i < listeners.length; i++) {
    try {
      listeners[i](status, holding)
    } catch (e) {}
  }
  if (typeof sendAck === 'function') {
    try {
      // 检测过程中不回报 fail，否则手机会清掉保活标记，下一条读数又把知糖拉到前台。
      if (holding) sendAck('play', status)
      else if (!trying) sendAck('fail', status)
    } catch (e) {}
  }
}

function setStatus(next, nextHolding) {
  status = next
  holding = !!nextHolding
  console.info('zhitang-band: keepalive ' + status)
  emit()
}

export function onStatus(cb) {
  if (typeof cb !== 'function') return
  listeners = [cb]
  try {
    cb(status, holding)
  } catch (e) {}
}

export function statusText() {
  return status
}

export function isHolding() {
  return holding
}

export function isTrying() {
  if (!trying) return false
  if (startedAt && Date.now() - startedAt > 8000) {
    trying = false
    if (!holding) setStatus('播放超时', false)
    return false
  }
  return true
}

function clearTimers() {
  if (confirmTimer) {
    try {
      clearTimeout(confirmTimer)
    } catch (e) {}
    confirmTimer = null
  }
  if (watchTimer) {
    try {
      clearInterval(watchTimer)
    } catch (e) {}
    watchTimer = null
  }
}

function confirmPlay(attempt) {
  if (!audio || typeof audio.getPlayState !== 'function') {
    trying = false
    setStatus('无法读取播放状态', false)
    return
  }
  try {
    audio.getPlayState({
      success: function (data) {
        var state = data && data.state
        if (state === 'play') {
          trying = false
          setStatus('静音播放中', true)
          return
        }
        if (attempt < 4) {
          confirmTimer = setTimeout(function () {
            confirmPlay(attempt + 1)
          }, 700)
          return
        }
        trying = false
        setStatus('播放未开始', false)
      },
      fail: function (data, code) {
        if (attempt < 4) {
          confirmTimer = setTimeout(function () {
            confirmPlay(attempt + 1)
          }, 700)
          return
        }
        trying = false
        setStatus('播放状态失败 ' + code, false)
      }
    })
  } catch (e) {
    trying = false
    setStatus('播放状态异常', false)
  }
}

function watchPlay() {
  if (watchTimer) return
  try {
    watchTimer = setInterval(function () {
      if (!audio || typeof audio.getPlayState !== 'function') return
      try {
        audio.getPlayState({
          success: function (data) {
            var playing = data && data.state === 'play'
            if (playing && !holding) setStatus('静音播放中', true)
            else if (!playing && holding) {
              holding = false
              setStatus('播放已停', false)
              try {
                audio.play()
              } catch (e) {}
            } else if (playing && typeof sendAck === 'function') {
              try {
                sendAck('play', status)
              } catch (e) {}
            }
          }
        })
      } catch (e) {}
    }, 30000)
  } catch (e) {}
}

export function start(ack) {
  sendAck = typeof ack === 'function' ? ack : null
  if (trying || holding) {
    emit()
    return
  }
  trying = true
  startedAt = Date.now()
  setStatus('保活检测中', false)
  try {
    // 运行时再加载。9 Pro 若没有该模块，这里失败即可，避免应用启动时重启。
    audio = require('@system.audio')
  } catch (e) {
    audio = null
    trying = false
    setStatus('无音频模块', false)
    return
  }
  if (!audio || typeof audio.play !== 'function') {
    audio = null
    trying = false
    setStatus('无音频模块', false)
    return
  }
  try {
    audio.muted = true
    audio.volume = 0
    audio.loop = true
    audio.autoplay = false
    audio.src = '/common/silence.wav'
    audio.onplay = function () {
      trying = false
      setStatus('静音播放中', true)
    }
    audio.onerror = function () {
      trying = false
      setStatus('播放失败', false)
    }
    audio.onstop = function () {
      if (holding) setStatus('播放已停', false)
    }
    audio.play()
    confirmTimer = setTimeout(function () {
      confirmPlay(0)
    }, 800)
    watchPlay()
  } catch (e) {
    trying = false
    setStatus('调用失败', false)
  }
}

export function stop() {
  clearTimers()
  trying = false
  holding = false
  if (audio && typeof audio.stop === 'function') {
    try {
      audio.stop()
    } catch (e) {}
  }
  audio = null
  status = '保活已停'
}
