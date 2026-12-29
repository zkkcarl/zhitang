/**
 * 知糖手机 ↔ 小米手环 9 Pro 快应用 · 读数推送约定（v1）
 *
 * 通道：小米官方 interconnect（手机端 xms-wearable SDK，经「小米运动健康」中继；
 *       9 Pro RPK 无 system.bluetooth.ble，无法 BLE 直传绕过运动健康；
 *       RPK package 与手机 applicationId 一致：com.zkcarl.zhitang；
 *       且 APK / RPK 必须用同一套签名证书，否则 fingerprint verify 失败）
 *
 * 消息类型（JSON 字符串，UTF-8）：
 *
 * 1) 最新血糖（手环 UI 主路径）
 * {
 *   "type": "glucose",
 *   "v": 1,
 *   "mgdl": 120,          // 必填，整数 mg/dL
 *   "unit": "mmol",       // "mmol" | "mgdl"，决定主数字显示
 *   "trend": "Flat",      // 可选，见 TRENDS
 *   "arrow": "→",         // 可选，直接展示的箭头；缺省由 trend 映射
 *   "ts": 1734400000000,  // 可选，读数时间 epoch ms
 *   "sensor": "Ottai",    // 可选，短标签
 *   "pts": [95,98,...,120], // 可选，近期点（mg/dL 整数，时间从早到晚，最多约 72）
 *   "ptimes": [t0,...,tn],  // 可选，与 pts 平行的 Unix 秒；缺省则表盘均匀铺 4h
 *   "lo": 70,             // 可选，目标下限 mg/dL（着色参考）
 *   "hi": 180             // 可选，目标上限 mg/dL
 * }
 *
 * 2) 历史补片（重连 / 分片；与 glucose 合并写 cgm.txt；旧 RPK 忽略未知 type）
 * {
 *   "type": "glucose_hist",
 *   "v": 1,
 *   "pts": [95,98,...],
 *   "ptimes": [t0,t1,...]  // 建议带上；无 ptimes 时按现有窗口尾部拼接
 * }
 *
 * 3) 清空 / 演示复位
 * { "type": "clear", "v": 1 }
 *
 * 4) 手环 → 手机：手动打开 / 回前台时请求补推（旧 APK 可忽略）
 * { "type": "sync", "v": 1 }
 *
 * 后台限制（已验证文档 + 社区；无静默写盘）：
 *   - Vela background 白名单仅 system.audio / request / geolocation，不含 interconnect
 *   - 9 Pro RPK 关闭后收不到 sendMessage；无静默 launch / 直写文件系统 API
 *   - 手机经运动健康不能绕过 RPK 写 cgm.txt；Lua 表盘无 interconnect
 *   - 社区（WatchDrip / band10-cgm / Gadgetbridge #7204）每条读数都要 launch RPK
 *   - 知糖自动推送不打开手环上的知糖，也不发手环通知。知糖在运行时写 cgm.txt；
 *     关掉后表盘停在上一次写好的读数。手动打开知糖会发 sync 补推。
 *   - 旧包若仍带 ephemeral=true，RPK 写盘后 terminate；手动打开 sync 无 ephemeral，不杀 UI
 *
 * 手环端落盘：
 *   - storage key = "zhitang.glucose.v1"（JSON，快应用 UI）
 *   - internal://files/cgm.txt（Lua 主页表盘；见 facedata.js / watchface/FACE_DATA.md）
 *
 * 侧载：AstroBox 安装 dist/*.debug.*.rpk，再装 watchface/dist/zhitang-cgm.face；
 * 零售固件通常只接受 debug RPK。手机端「设置 → 手表 → 推送到小米手环」。
 *
 * 主页表盘：走 band10-cgm 同款「RPK 写文件 / Lua 读文件」，不是 wfDef dataSrc。
 * 二进制 wfDef 表盘仍无法绑第三方血糖；假天气可显示数值但无曲线（本仓库不做）。
 */

export var STORAGE_KEY = 'zhitang.glucose.v1'
export var PROTOCOL_VERSION = 1
export var MAX_SPARK_BARS = 36
export var MAX_STORED_PTS = 96

export var TRENDS = {
  DoubleUp: '↑↑',
  SingleUp: '↑',
  FortyFiveUp: '↗',
  Flat: '→',
  FortyFiveDown: '↘',
  SingleDown: '↓',
  DoubleDown: '↓↓',
  None: '·',
  NOT_COMPUTABLE: '·',
  RATE_OUT_OF_RANGE: '·'
}

export function arrowFromTrend(trend) {
  if (!trend) return '·'
  return TRENDS[trend] || '·'
}

/**
 * 完整消息才允许更新 UI / 落盘。
 * 半包、缺 mgdl、pts 类型错误等一律拒绝，避免中间态读数。
 */
export function isCompleteGlucoseMessage(raw) {
  if (!raw || typeof raw !== 'object') return false
  if (raw.type === 'clear') return true
  if (raw.type === 'glucose_hist') {
    if (raw.pts != null && !Array.isArray(raw.pts)) return false
    if (raw.ptimes != null && !Array.isArray(raw.ptimes)) return false
    if (!raw.pts || !raw.pts.length) return false
    return true
  }
  if (raw.type !== 'glucose') return false
  var mgdl = Number(raw.mgdl)
  if (!isFinite(mgdl) || mgdl <= 0) return false
  if (raw.unit != null && raw.unit !== 'mmol' && raw.unit !== 'mgdl') return false
  if (raw.pts != null && !Array.isArray(raw.pts)) return false
  if (raw.ptimes != null && !Array.isArray(raw.ptimes)) return false
  if (raw.ts != null && !isFinite(Number(raw.ts))) return false
  return true
}

/**
 * 稳健主数字：mmol 固定一位小数（如 7.2）；mg/dL 整数。
 * 拒绝 NaN / 残缺串（如 "7."）。
 * @returns {string|null}
 */
export function formatGlucoseValue(mgdl, unit) {
  var n = Number(mgdl)
  if (!isFinite(n) || n <= 0) return null
  if (unit === 'mgdl') {
    var i = Math.round(n)
    if (!isFinite(i) || i <= 0) return null
    return String(i)
  }
  // 协议传 mgdl 整数；手环侧 /18 后 toFixed(1)
  var mmol = n / 18
  if (!isFinite(mmol) || mmol <= 0) return null
  var text = mmol.toFixed(1)
  if (!/^\d+\.\d$/.test(text)) return null
  return text
}

/** mg/dL → 一位小数 mmol/L；无效时 '--'（兼容旧调用） */
export function mgdlToMmol(mgdl) {
  return formatGlucoseValue(mgdl, 'mmol') || '--'
}

export var STALE_AFTER_MS = 10 * 60 * 1000

export function formatAge(ts, nowMs) {
  if (!ts) return ''
  var ageSec = Math.max(0, Math.floor(((nowMs || Date.now()) - Number(ts)) / 1000))
  if (ageSec < 45) return '刚刚'
  if (ageSec < 3600) return Math.floor(ageSec / 60) + '分钟前'
  var hours = Math.floor(ageSec / 3600)
  if (hours < 24) return hours + '小时前'
  return Math.floor(hours / 24) + '天前'
}

export function isStale(ts, nowMs) {
  if (!ts) return false
  return (nowMs || Date.now()) - Number(ts) > STALE_AFTER_MS
}

export function rangeOf(mgdl, loMgdl, hiMgdl) {
  var v = Number(mgdl)
  var lo = Number(loMgdl)
  var hi = Number(hiMgdl)
  if (!isFinite(v) || v <= 0) return 'inRange'
  if (isFinite(lo) && lo > 0 && v <= lo) return 'low'
  if (isFinite(hi) && hi > 0 && v >= hi) return 'high'
  return 'inRange'
}

export function colorForRange(range, stale) {
  if (stale) return '#94a3b8'
  if (range === 'low') return '#f87171'
  if (range === 'high') return '#fb923c'
  return '#5eead4'
}

export function formatDelta(pts, unit) {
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

export function displayArrow(arrow) {
  if (!arrow || arrow === '·' || arrow === 'None') return ''
  return String(arrow)
}

function parsePts(raw) {
  if (!raw || !raw.pts || !raw.pts.length) return []
  var out = []
  for (var i = 0; i < raw.pts.length; i++) {
    var n = Number(raw.pts[i])
    if (isFinite(n) && n > 0) out.push(Math.round(n))
  }
  return out
}

function parsePtimes(raw, ptsLen) {
  if (!raw || !raw.ptimes || !raw.ptimes.length) return null
  var out = []
  for (var i = 0; i < raw.ptimes.length; i++) {
    var n = Number(raw.ptimes[i])
    if (!isFinite(n) || n <= 0) return null
    out.push(Math.round(n))
  }
  if (ptsLen != null && out.length !== ptsLen) return null
  return out
}

/**
 * 按 Unix 秒合并两段 pts/ptimes；同秒后者覆盖。截断到 MAX_STORED_PTS。
 * @returns {{ pts: number[], ptimes: number[] }}
 */
export function mergeTimedPts(basePts, baseTimes, addPts, addTimes) {
  var map = {}
  var order = []
  function put(pts, times) {
    if (!pts || !pts.length) return
    var hasT = times && times.length === pts.length
    var end = hasT
      ? times[times.length - 1]
      : Math.round(Date.now() / 1000)
    var start = hasT ? times[0] : end - 4 * 60 * 60
    for (var i = 0; i < pts.length; i++) {
      var v = Math.round(Number(pts[i]))
      if (!isFinite(v) || v <= 0) continue
      var t = hasT
        ? Math.round(Number(times[i]))
        : pts.length === 1
          ? end
          : Math.round(start + ((end - start) * i) / (pts.length - 1))
      if (!isFinite(t) || t <= 0) continue
      if (map[t] == null) order.push(t)
      map[t] = v
    }
  }
  put(basePts, baseTimes)
  put(addPts, addTimes)
  order.sort(function (a, b) {
    return a - b
  })
  if (order.length > MAX_STORED_PTS) {
    order = order.slice(order.length - MAX_STORED_PTS)
  }
  var pts = []
  var ptimes = []
  for (var j = 0; j < order.length; j++) {
    ptimes.push(order[j])
    pts.push(map[order[j]])
  }
  return { pts: pts, ptimes: ptimes }
}

/**
 * 把 glucose / glucose_hist 合进已存对象（向后兼容：无旧缓存则直接用新帧）。
 * @returns {object|null} 可落盘的 glucose 对象；hist 且无底座时 null
 */
export function mergeIncoming(stored, incoming) {
  if (!incoming) return null
  if (incoming.type === 'clear') return { type: 'clear', v: 1 }
  if (incoming.type === 'glucose_hist') {
    if (!stored || stored.type !== 'glucose') return null
    var addPts = parsePts(incoming)
    if (!addPts.length) return null
    var addTimes = parsePtimes(incoming, addPts.length)
    var basePts = parsePts(stored)
    var baseTimes = parsePtimes(stored, basePts.length)
    var merged = mergeTimedPts(basePts, baseTimes, addPts, addTimes)
    var out = {}
    for (var k in stored) {
      if (Object.prototype.hasOwnProperty.call(stored, k)) out[k] = stored[k]
    }
    out.type = 'glucose'
    out.pts = merged.pts
    out.ptimes = merged.ptimes
    return out
  }
  if (incoming.type !== 'glucose') return null
  // 主帧：手机已带近窗历史，直接替换（不与旧传感器点混）。
  // 分片多包时随后的 glucose_hist 再 merge 进本帧。
  var next = {}
  for (var key in incoming) {
    if (Object.prototype.hasOwnProperty.call(incoming, key)) next[key] = incoming[key]
  }
  var inPts = parsePts(incoming)
  if (inPts.length) {
    next.pts = inPts
    var onlyTimes = parsePtimes(incoming, inPts.length)
    if (onlyTimes) next.ptimes = onlyTimes
    else delete next.ptimes
  }
  return next
}

/**
 * 把近期 mg/dL 点压成迷你柱高度（%），供手环 sparkline 使用。
 * @returns {{ bars: Array<{i:number,h:number}>, hasSpark: boolean }}
 */
export function buildSparkBars(pts, loMgdl, hiMgdl) {
  if (!pts || pts.length < 2) {
    return { bars: [], hasSpark: false }
  }
  var list = pts
  if (list.length > MAX_SPARK_BARS) {
    var step = list.length / MAX_SPARK_BARS
    var sampled = []
    for (var s = 0; s < MAX_SPARK_BARS - 1; s++) {
      sampled.push(list[Math.floor(s * step)])
    }
    sampled.push(list[list.length - 1])
    list = sampled
  }
  var lo = isFinite(Number(loMgdl)) && Number(loMgdl) > 0 ? Number(loMgdl) : 70
  var hi = isFinite(Number(hiMgdl)) && Number(hiMgdl) > lo ? Number(hiMgdl) : 180
  var minV = Math.min.apply(null, list)
  var maxV = Math.max.apply(null, list)
  var pad = Math.max(8, Math.round((maxV - minV) * 0.15) || 8)
  var yMin = Math.min(minV - pad, lo - 10)
  var yMax = Math.max(maxV + pad, hi + 10)
  if (yMax <= yMin) yMax = yMin + 40
  var span = yMax - yMin
  var bars = []
  for (var i = 0; i < list.length; i++) {
    var h = Math.round(((list[i] - yMin) / span) * 100)
    if (h < 8) h = 8
    if (h > 100) h = 100
    var range = rangeOf(list[i], lo, hi)
    bars.push({ i: i, h: h, c: colorForRange(range, false) })
  }
  return { bars: bars, hasSpark: true }
}

export function formatClock(date) {
  var d = date || new Date()
  var h = d.getHours()
  var m = d.getMinutes()
  return (h < 10 ? '0' : '') + h + ':' + (m < 10 ? '0' : '') + m
}

var FACE_WEEKDAYS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

export function formatFaceDate(date) {
  var d = date || new Date()
  var day = d.getDay()
  var week = FACE_WEEKDAYS[day] || ''
  return (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + week
}

/**
 * 规范化手机推送或 storage 里的对象 → UI 模型
 * @returns {{ valueText: string, arrow: string, ageText: string, sensor: string, sparkBars: Array, hasSpark: boolean, raw: object }|null}
 */
export function normalizeReading(raw, nowMs) {
  if (!isCompleteGlucoseMessage(raw)) return null
  if (raw.type === 'clear' || raw.type === 'glucose_hist') return null
  var unit = raw.unit === 'mgdl' ? 'mgdl' : 'mmol'
  var valueText = formatGlucoseValue(raw.mgdl, unit)
  if (!valueText) return null
  var arrow = displayArrow(raw.arrow || arrowFromTrend(raw.trend))
  var mgdl = Number(raw.mgdl)
  var pts = parsePts(raw)
  if (pts.length === 0) pts = [Math.round(mgdl)]
  var spark = buildSparkBars(pts, raw.lo, raw.hi)
  var now = nowMs || Date.now()
  var stale = isStale(raw.ts, now)
  var range = rangeOf(mgdl, raw.lo, raw.hi)
  return {
    valueText: valueText,
    unitLabel: unit === 'mgdl' ? 'mg/dL' : 'mmol/L',
    arrow: arrow,
    deltaText: formatDelta(pts, unit),
    ageText: formatAge(raw.ts, now),
    stale: stale,
    range: range,
    valueColor: colorForRange(range, stale),
    sensor: raw.sensor ? String(raw.sensor) : '',
    sparkBars: spark.bars,
    hasSpark: spark.hasSpark,
    raw: raw
  }
}
