/**
 * 知糖 glucose JSON → Lua 表盘可读的 cgm.txt（key=value）。
 *
 * 契约对齐 band10-cgm FACE_DATA.md / WatchDrip 快应用写 info.json 的目录习惯：
 *   快应用：internal://files/cgm.txt
 *   表盘：  /data/quickapp/files/<package>/cgm.txt
 *           读不到时再试 /data/quickapp/file/ 与 /data/files/
 *
 * package = com.zkcarl.zhitang
 */

export var FORMAT_VERSION = 1
export var FACE_DATA_URI = 'internal://files/cgm.txt'
export var FACE_DATA_NATIVE_PATH =
  '/data/quickapp/files/com.zkcarl.zhitang/cgm.txt'

/** 近 4 小时曲线窗（秒），与手机推送 pts 窗口一致 */
export var DEFAULT_SPAN_S = 4 * 60 * 60
/** 超过该秒数无新读数则表盘标 stale */
export var DEFAULT_STALE_AFTER_S = 10 * 60

function clean(value) {
  return String(value == null ? '' : value).replace(/[\r\n]/g, ' ')
}

function mgdlToMmolText(mgdl) {
  var n = Number(mgdl)
  if (!isFinite(n) || n <= 0) return ''
  var text = (n / 18).toFixed(1)
  return /^\d+\.\d$/.test(text) ? text : ''
}

function valueText(raw) {
  if (!raw) return ''
  if (raw.unit === 'mgdl') {
    var i = Math.round(Number(raw.mgdl))
    return isFinite(i) && i > 0 ? String(i) : ''
  }
  return mgdlToMmolText(raw.mgdl)
}

function deltaText(pts, unit) {
  if (!pts || pts.length < 2) return ''
  var a = Number(pts[pts.length - 2])
  var b = Number(pts[pts.length - 1])
  if (!isFinite(a) || !isFinite(b)) return ''
  var d = b - a
  if (unit === 'mgdl') {
    var di = Math.round(d)
    if (di === 0) return '0'
    return (di > 0 ? '+' : '') + di
  }
  var dm = d / 18
  if (!isFinite(dm)) return ''
  if (Math.abs(dm) < 0.05) return '0.0'
  return (dm > 0 ? '+' : '') + dm.toFixed(1)
}

/**
 * 把 pts 写成表盘 points 字段。
 * 有 ptimes（Unix 秒）时按真实时间；否则均匀铺到 [endSec - span, endSec]。
 * @returns {string} "t:mgdl,t:mgdl,..."
 */
function pointsField(pts, endSec, spanS, ptimes) {
  if (!pts || !pts.length) return ''
  var span = spanS > 0 ? spanS : DEFAULT_SPAN_S
  var n = pts.length
  var hasT = ptimes && ptimes.length === n
  var out = []
  for (var i = 0; i < n; i++) {
    var t
    if (hasT) {
      t = Math.round(Number(ptimes[i]))
    } else {
      t =
        n === 1
          ? endSec
          : Math.round(endSec - span + (span * i) / (n - 1))
    }
    var v = Math.round(Number(pts[i]))
    if (isFinite(t) && t > 0 && isFinite(v) && v > 0) out.push(t + ':' + v)
  }
  return out.join(',')
}

/**
 * @param {object|string} payload 知糖 glucose JSON（或已 parse 的对象）
 * @returns {string|null} cgm.txt 全文；clear / 无效则 null
 */
export function toFaceData(payload) {
  var raw =
    typeof payload === 'string'
      ? (function () {
          try {
            return JSON.parse(payload)
          } catch (e) {
            return null
          }
        })()
      : payload
  if (!raw || raw.type === 'clear') return null
  var mgdl = Math.round(Number(raw.mgdl))
  if (!isFinite(mgdl) || mgdl <= 0) return null
  var val = valueText(raw)
  // 主数字不完整则整帧丢弃，避免表盘/UI 出现「7.-」类残缺
  if (!val) return null
  var tsMs = Number(raw.ts)
  var endSec = isFinite(tsMs) && tsMs > 0 ? Math.round(tsMs / 1000) : Math.round(Date.now() / 1000)
  var unit = raw.unit === 'mgdl' ? 'mgdl' : 'mmol'
  var pts = Array.isArray(raw.pts) ? raw.pts : [mgdl]
  var ptimes = Array.isArray(raw.ptimes) ? raw.ptimes : null
  var lo = Number(raw.lo)
  var hi = Number(raw.hi)
  var fields = {
    v: FORMAT_VERSION,
    time: endSec,
    mgdl: mgdl,
    val: val,
    delta: deltaText(pts, unit),
    trend: raw.trend || '',
    low: isFinite(lo) && lo > 0 ? Math.round(lo) : '',
    high: isFinite(hi) && hi > lo ? Math.round(hi) : '',
    mgdlUnits: unit === 'mgdl' ? 1 : 0,
    bat: -1,
    span: DEFAULT_SPAN_S,
    staleAfter: DEFAULT_STALE_AFTER_S,
    points: pointsField(pts, endSec, DEFAULT_SPAN_S, ptimes)
  }
  return (
    Object.keys(fields)
      .map(function (k) {
        return k + '=' + clean(fields[k])
      })
      .join('\n') + '\n'
  )
}
