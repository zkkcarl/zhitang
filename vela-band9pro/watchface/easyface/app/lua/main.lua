-- 知糖 CGM Lua 表盘 · 小米手环 9 Pro（336×480）
-- 血糖来自 RPK 写入的 cgm.txt（WatchDrip：先打开手环应用写文件，表盘再读）。
-- 布局用 LVGL Label，不依赖 imgtext 字形包，便于 EasyFace / 独立 packer 安装。
local lvgl = require("lvgl")
local dataman = require("dataman")
local cgm = require("cgm_data")

local W, H = 336, 480
local COLOR = {
  dim = 0x94A3B8,
  text = 0xF8FAFC,
  brand = 0x5EEAD4,
  inRange = 0x2DD4BF,
  high = 0xFB923C,
  low = 0xF87171,
  divider = 0x1E293B,
  lowLine = 0x7F1D1D,
  highLine = 0x78350F,
  bg = 0x0B1C22,
}

local READ_EVERY_S = 10
local MAX_DOTS = 96
local DOT = 6
local GRAPH = { x = 16, y = 168, w = 304, h = 110 }
local FONT = "MiSans-Regular"

local screen = lvgl.Object(nil, {
  w = lvgl.HOR_RES(), h = lvgl.VER_RES(),
  bg_color = COLOR.bg, bg_opa = lvgl.OPA(100), border_width = 0, pad_all = 0
})
screen:clear_flag(lvgl.FLAG.SCROLLABLE)
screen:add_flag(lvgl.FLAG.EVENT_BUBBLE)

local root = lvgl.Object(screen, {
  x = 0, y = 0, w = W, h = H, bg_opa = 0, border_width = 0, pad_all = 0
})
root:clear_flag(lvgl.FLAG.SCROLLABLE)
root:add_flag(lvgl.FLAG.EVENT_BUBBLE)

local fonts = {}
local function label(x, y, w, size, color, align)
  if not fonts[size] then fonts[size] = lvgl.Font(FONT, size) end
  local obj = lvgl.Label(root, {
    x = x, y = y, w = w, h = size + 12, pad_all = 0,
    text_align = align or lvgl.ALIGN.TOP_MID,
    text_font = fonts[size], text_color = color, text = ""
  })
  obj:add_flag(lvgl.FLAG.EVENT_BUBBLE)
  return obj
end

local function box(x, y, w, h, color, radius)
  local obj = lvgl.Object(root, {
    x = x, y = y, w = w, h = h,
    bg_color = color, bg_opa = lvgl.OPA(100),
    border_width = 0, pad_all = 0, radius = radius or 0
  })
  obj:clear_flag(lvgl.FLAG.SCROLLABLE)
  obj:add_flag(lvgl.FLAG.EVENT_BUBBLE)
  return obj
end

local brand = label(0, 12, W, 22, COLOR.brand)
brand:set({ text = "知糖" })
local clock = label(0, 40, W, 56, COLOR.text)
local dateLabel = label(0, 100, W, 22, COLOR.dim)

box(20, 140, W - 40, 2, COLOR.divider)

local lowLine = box(GRAPH.x, 0, GRAPH.w, 2, COLOR.lowLine)
local highLine = box(GRAPH.x, 0, GRAPH.w, 2, COLOR.highLine)
local dots = {}
for i = 1, MAX_DOTS do
  dots[i] = box(0, 0, DOT, DOT, COLOR.inRange, DOT // 2)
  dots[i]:add_flag(lvgl.FLAG.HIDDEN)
end

box(20, 290, W - 40, 2, COLOR.divider)

local value = label(8, 310, 200, 72, COLOR.inRange, lvgl.ALIGN.TOP_RIGHT)
local arrow = label(216, 330, 48, 40, COLOR.dim, lvgl.ALIGN.TOP_LEFT)
local delta = label(260, 338, 68, 28, COLOR.text, lvgl.ALIGN.TOP_LEFT)
local age = label(0, 400, W, 24, COLOR.dim)
local meta = label(0, 430, W, 22, COLOR.dim)
local noData = label(0, 340, W, 28, COLOR.dim)

local function sourceValue(v)
  if v >= 0x80000000 then v = v - 0x100000000 end
  return v // 256
end

local shown = {}
local function set(obj, props)
  local key = ""
  for k, v in pairs(props) do key = key .. k .. "=" .. tostring(v) .. ";" end
  if shown[obj] ~= key then
    obj:set(props)
    shown[obj] = key
  end
end

local function visible(obj, on)
  if on then obj:clear_flag(lvgl.FLAG.HIDDEN) else obj:add_flag(lvgl.FLAG.HIDDEN) end
end

local RANGE_COLOR = { inRange = COLOR.inRange, high = COLOR.high, low = COLOR.low }

local data = nil
local function renderGlucose(now)
  visible(noData, data == nil)
  if not data then
    set(noData, { text = "等待手机推送" })
    set(value, { text = "--" })
    set(arrow, { text = "" })
    set(delta, { text = "" })
    set(age, { text = "" })
    set(meta, { text = "安装知糖 RPK 并开启推送" })
    visible(lowLine, false)
    visible(highLine, false)
    for i = 1, MAX_DOTS do visible(dots[i], false) end
    return
  end

  local stale = cgm.isStale(data, now)
  local range = cgm.range(data, data.mgdl)
  local color = stale and COLOR.dim or RANGE_COLOR[range]
  set(value, { text = tostring(data.val or "--"), text_color = color })
  set(arrow, { text = stale and "·" or cgm.arrow(data) })
  set(delta, { text = data.delta or "" })
  set(age, {
    text = string.format("%d 分钟前", cgm.ageMinutes(data, now)),
    text_color = stale and COLOR.low or COLOR.dim
  })
  local unit = (data.mgdlUnits == 1) and "mg/dL" or "mmol/L"
  set(meta, { text = unit .. (stale and " · 已过期" or "") })

  local points, y = cgm.graph(data, now, GRAPH, MAX_DOTS)
  for i = 1, MAX_DOTS do
    local p = points[i]
    if p then
      set(dots[i], { x = p.x - DOT // 2, y = p.y - DOT // 2, bg_color = RANGE_COLOR[p.range] })
    end
    visible(dots[i], p ~= nil)
  end
  visible(lowLine, y ~= nil and data.low ~= nil)
  visible(highLine, y ~= nil and data.high ~= nil)
  if y and data.low then set(lowLine, { y = y(data.low) }) end
  if y and data.high then set(highLine, { y = y(data.high) }) end
end

local active = true
local lastMinute = nil
local lastRead = nil
local lastText = nil
local WEEKDAYS = { "日", "一", "二", "三", "四", "五", "六" }

local function refresh(force)
  if not active then return end
  local now = os.time()
  local changed = force
  if force or not lastRead or now - lastRead >= READ_EVERY_S then
    lastRead = now
    local ok, text = pcall(cgm.read)
    if ok and text ~= lastText then
      lastText = text
      data = cgm.parse(text)
      changed = true
    end
  end
  local minute = now // 60
  if minute ~= lastMinute then
    lastMinute = minute
    local t = os.date("*t", now)
    set(clock, { text = os.date("%H:%M", now) })
    set(dateLabel, {
      text = string.format("%02d/%02d · 周%s", t.month, t.day, WEEKDAYS[t.wday] or "")
    })
    changed = true
  end
  if changed then renderGlucose(now) end
end

dataman.subscribe("timeSecond", root, function() refresh(false) end)

local hrLabel = label(0, 456, W, 20, COLOR.dim)
dataman.subscribe("healthHeartRate", root, function(_, v)
  local hr = sourceValue(v)
  set(hrLabel, { text = (hr > 0 and hr < 400) and ("心率 " .. hr) or "" })
end)
dataman.subscribe("systemStatusBattery", root, function(_, v)
  -- keep subscription warm; battery optional in meta later
  sourceValue(v)
end)

function ScreenStateChangedCB(previous, current, reason)
  active = current == "ON"
  if active then refresh(true) end
end

function pageOnPause()
  active = false
end

function pageOnResume()
  active = true
  refresh(true)
end

refresh(true)
