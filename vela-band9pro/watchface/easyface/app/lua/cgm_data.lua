-- Reads cgm.txt written by the 知糖 Vela RPK (see ../FACE_DATA.md).
-- WatchDrip Band 9 reads /data/quickapp/files/<package>/info.json.
-- Daymatter on Band 9 Pro tries that mapping first, then /data/files/<package>/.
local M = {}

M.DATA_PATH = "/data/quickapp/files/com.zkcarl.zhitang/cgm.txt"
M.DATA_PATHS = {
  "/data/quickapp/files/com.zkcarl.zhitang/cgm.txt",
  "/data/quickapp/file/com.zkcarl.zhitang/cgm.txt",
  "/data/files/com.zkcarl.zhitang/cgm.txt",
}
M.GRAPH_MARGIN_MGDL = 15

M.TRENDS = {
  DoubleUp = "↑↑", SingleUp = "↑", FortyFiveUp = "↗", Flat = "→",
  FortyFiveDown = "↘", SingleDown = "↓", DoubleDown = "↓↓"
}

local NUMBERS = {
  v = true, time = true, mgdl = true, low = true, high = true,
  mgdlUnits = true, bat = true, span = true, staleAfter = true
}

function M.parse(text)
  if not text or text == "" then return nil end
  local d = {}
  for key, value in text:gmatch("([%w]+)=([^\n]*)") do
    if NUMBERS[key] then
      d[key] = tonumber(value)
    else
      d[key] = value
    end
  end
  if d.v ~= 1 or not d.time then return nil end
  d.readings = {}
  for t, v in (d.points or ""):gmatch("(%d+):(%d+)") do
    d.readings[#d.readings + 1] = { t = tonumber(t), mgdl = tonumber(v) }
  end
  d.points = nil
  return d
end

local function readOne(path)
  local file = io.open(path, "r")
  if not file then return nil end
  local text = file:read("*a")
  file:close()
  if not text or text == "" then return nil end
  return text
end

function M.read(path)
  if path then return readOne(path) end
  for i = 1, #M.DATA_PATHS do
    local text = readOne(M.DATA_PATHS[i])
    if text then return text end
  end
  return nil
end

function M.range(d, mgdl)
  if not mgdl then return "inRange" end
  if d.low and mgdl <= d.low then return "low" end
  if d.high and mgdl >= d.high then return "high" end
  return "inRange"
end

function M.ageMinutes(d, now)
  return math.max(0, (now - d.time) // 60)
end

function M.isStale(d, now)
  return (d.staleAfter or 0) > 0 and now - d.time > d.staleAfter
end

function M.arrow(d)
  return M.TRENDS[d.trend or ""] or "·"
end

-- Points in box {x,y,w,h}; right edge = now, left = now - span.
function M.graph(d, now, box, maxPoints)
  local span = d.span or 0
  if span <= 0 then return {}, nil end
  local from = now - span
  local visible = {}
  local bottom, top = d.low or math.huge, d.high or -math.huge
  for _, r in ipairs(d.readings) do
    if r.t >= from and r.t <= now then
      visible[#visible + 1] = r
      bottom = math.min(bottom, r.mgdl)
      top = math.max(top, r.mgdl)
    end
  end
  if top < bottom then return {}, nil end
  bottom = math.max(0, bottom - M.GRAPH_MARGIN_MGDL)
  top = top + M.GRAPH_MARGIN_MGDL
  local step = math.max(1, math.ceil(#visible / maxPoints))
  local function y(mgdl)
    local v = math.min(math.max(mgdl, bottom), top)
    return box.y + box.h - math.floor((v - bottom) * box.h / (top - bottom) + 0.5)
  end
  local points = {}
  for i = #visible, 1, -step do
    local r = visible[i]
    points[#points + 1] = {
      x = box.x + math.floor((r.t - from) * box.w / span + 0.5),
      y = y(r.mgdl),
      range = M.range(d, r.mgdl)
    }
  end
  return points, y
end

return M
