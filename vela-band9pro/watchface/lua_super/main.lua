-- 超级表盘 · 小米手环 9 Pro（336×480）
-- 格子：心率、步数、电量、知糖血糖。血糖来自知糖 RPK 写入的 cgm.txt。
-- 点血糖格会尝试打开知糖快应用；当前 Lua 表盘没有已验证的跳转接口。
local lvgl = require("lvgl")
local dataman = require("dataman")
local cgm = require("cgm_data")

local W, H = 336, 480
local COLOR = {
  bg = 0x000000,
  card = 0x12181F,
  cardHot = 0x10242A,
  text = 0xF8FAFC,
  dim = 0x8B9AAB,
  brand = 0x5EEAD4,
  inRange = 0x2DD4BF,
  high = 0xFB923C,
  low = 0xF87171,
  line = 0x243140,
}

local READ_EVERY_S = 10
local FONT = "MiSans-Regular"
local RANGE_COLOR = { inRange = COLOR.inRange, high = COLOR.high, low = COLOR.low }
local WEEKDAYS = { "日", "一", "二", "三", "四", "五", "六" }
local ZHITANG_URI = "hap://app/com.zkcarl.zhitang"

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
local function font(size)
  if not fonts[size] then fonts[size] = lvgl.Font(FONT, size) end
  return fonts[size]
end

local function label(parent, x, y, w, h, size, color, align)
  local obj = lvgl.Label(parent, {
    x = x, y = y, w = w, h = h, pad_all = 0,
    text_align = align or lvgl.ALIGN.TOP_LEFT,
    text_font = font(size), text_color = color, text = ""
  })
  obj:add_flag(lvgl.FLAG.EVENT_BUBBLE)
  return obj
end

local function card(x, y, w, h, color)
  local obj = lvgl.Object(root, {
    x = x, y = y, w = w, h = h,
    bg_color = color or COLOR.card, bg_opa = lvgl.OPA(100),
    border_width = 0, pad_all = 0, radius = 22
  })
  obj:clear_flag(lvgl.FLAG.SCROLLABLE)
  obj:add_flag(lvgl.FLAG.EVENT_BUBBLE)
  return obj
end

local brand = label(root, 18, 16, 120, 24, 18, COLOR.brand)
brand:set({ text = "超级表盘" })
local dateLabel = label(root, 140, 16, 178, 24, 18, COLOR.dim, lvgl.ALIGN.TOP_RIGHT)
local clock = label(root, 0, 42, W, 68, 56, COLOR.text, lvgl.ALIGN.TOP_MID)

local TILE_W, TILE_H = 146, 108
local hrCard = card(16, 122, TILE_W, TILE_H)
local stepCard = card(174, 122, TILE_W, TILE_H)
local batCard = card(16, 240, TILE_W, TILE_H)
local gluCard = card(174, 240, TILE_W, 220, COLOR.cardHot)

label(hrCard, 14, 12, 118, 22, 16, COLOR.dim):set({ text = "心率" })
label(stepCard, 14, 12, 118, 22, 16, COLOR.dim):set({ text = "步数" })
label(batCard, 14, 12, 118, 22, 16, COLOR.dim):set({ text = "电量" })
label(gluCard, 14, 12, 118, 22, 16, COLOR.brand):set({ text = "知糖" })

local hrValue = label(hrCard, 14, 40, 118, 40, 32, COLOR.text)
local stepValue = label(stepCard, 14, 40, 118, 40, 32, COLOR.text)
local batValue = label(batCard, 14, 40, 118, 40, 32, COLOR.text)
local gluValue = label(gluCard, 10, 48, 126, 56, 42, COLOR.inRange, lvgl.ALIGN.TOP_MID)
local gluArrow = label(gluCard, 10, 108, 126, 28, 22, COLOR.text, lvgl.ALIGN.TOP_MID)
local gluAge = label(gluCard, 10, 142, 126, 24, 16, COLOR.dim, lvgl.ALIGN.TOP_MID)
local gluHint = label(gluCard, 10, 176, 126, 24, 16, COLOR.brand, lvgl.ALIGN.TOP_MID)
gluHint:set({ text = "点此打开" })

hrValue:set({ text = "--" })
stepValue:set({ text = "--" })
batValue:set({ text = "--" })
gluValue:set({ text = "--" })

local shown = {}
local function set(obj, props)
  local key = ""
  for k, v in pairs(props) do key = key .. k .. "=" .. tostring(v) .. ";" end
  if shown[obj] ~= key then
    obj:set(props)
    shown[obj] = key
  end
end

local function sourceValue(v)
  if type(v) ~= "number" then return nil end
  if v >= 0x80000000 then v = v - 0x100000000 end
  return v // 256
end

local function metricText(v, lo, hi, suffix)
  local n = sourceValue(v)
  if not n or n < lo or n > hi then return "--" end
  return tostring(n) .. (suffix or "")
end

dataman.subscribe("healthHeartRate", hrValue, function(_, v)
  set(hrValue, { text = metricText(v, 1, 399) })
end)
dataman.subscribe("healthStepCount", stepValue, function(_, v)
  set(stepValue, { text = metricText(v, 0, 99999) })
end)
dataman.subscribe("systemStatusBattery", batValue, function(_, v)
  set(batValue, { text = metricText(v, 0, 100, "%") })
end)

local data = nil
local function renderGlucose(now)
  if not data then
    set(gluValue, { text = "--", text_color = COLOR.dim })
    set(gluArrow, { text = "" })
    set(gluAge, { text = "等待读数" })
    return
  end
  local stale = cgm.isStale(data, now)
  local range = cgm.range(data, data.mgdl)
  local color = stale and COLOR.dim or RANGE_COLOR[range]
  set(gluValue, { text = tostring(data.val or "--"), text_color = color })
  set(gluArrow, { text = stale and "·" or ((data.delta or "") .. " " .. cgm.arrow(data)) })
  set(gluAge, {
    text = stale and "已过期" or string.format("%d 分钟前", cgm.ageMinutes(data, now)),
    text_color = stale and COLOR.low or COLOR.dim
  })
end

-- Lua 表盘公开接口里没有已验证的打开快应用方法。点按时逐个尝试，失败就保持表盘。
local function openZhitang()
  local names = { "navigator", "activity", "router", "app" }
  for i = 1, #names do
    local ok, mod = pcall(require, names[i])
    if ok and type(mod) == "table" then
      if type(mod.open) == "function" and pcall(mod.open, ZHITANG_URI) then return end
      if type(mod.start) == "function" and pcall(mod.start, "com.zkcarl.zhitang") then return end
      if type(mod.launch) == "function" and pcall(mod.launch, "com.zkcarl.zhitang") then return end
      if type(mod.push) == "function" and pcall(mod.push, ZHITANG_URI) then return end
    end
  end
end

gluCard:add_flag(lvgl.FLAG.CLICKABLE)
if gluCard.onClicked then
  gluCard:onClicked(function() openZhitang() end)
elseif lvgl.EVENT and lvgl.EVENT.CLICKED then
  gluCard:onevent(lvgl.EVENT.CLICKED, function() openZhitang() end)
end

local active = true
local lastMinute = nil
local lastRead = nil
local lastText = nil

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
      text = string.format("%d月%d日 周%s", t.month, t.day, WEEKDAYS[t.wday] or "")
    })
    changed = true
  end
  if changed then renderGlucose(now) end
end

dataman.subscribe("timeSecond", root, function() refresh(false) end)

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
