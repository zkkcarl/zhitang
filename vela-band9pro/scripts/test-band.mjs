import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import vm from 'node:vm'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')

function loadExports(rel) {
  const src = fs.readFileSync(path.join(root, rel), 'utf8')
  const names = [...src.matchAll(/export (?:var|function) (\w+)/g)].map((m) => m[1])
  const transformed = src.replace(/export /g, '') + `\n;({ ${names.join(', ')} })`
  return vm.runInNewContext(transformed, { console, Date, Math, Number, String, Array, Object, JSON, isFinite })
}

function assert(cond, msg) {
  if (!cond) throw new Error(msg)
}

const protocol = loadExports('src/common/protocol.js')
const facedata = loadExports('src/common/facedata.js')

assert(protocol.formatGlucoseValue(130, 'mmol') === '7.2', 'mmol one decimal')
assert(protocol.formatGlucoseValue(130, 'mgdl') === '130', 'mgdl integer')
assert(protocol.formatGlucoseValue(7, 'mmol') == null || protocol.formatGlucoseValue(0, 'mmol') == null, 'reject empty')
assert(protocol.formatAge(Date.now() - 10_000, Date.now()) === '刚刚', 'fresh age')
assert(protocol.formatAge(Date.now() - 3 * 60_000, Date.now()) === '3分钟前', 'minute age')
assert(protocol.displayArrow('·') === '', 'hide placeholder arrow')
assert(protocol.displayArrow('→') === '→', 'keep real arrow')
assert(protocol.formatDelta([120, 126], 'mmol') === '+0.3', 'mmol delta')
assert(protocol.colorForRange('low', false) === '#f87171', 'low color')
assert(protocol.isStale(Date.now() - 11 * 60_000, Date.now()) === true, 'stale after 10 min')
assert(protocol.formatClock(new Date(2026, 11, 27, 9, 5)) === '09:05', 'clock pads hour and minute')
assert(protocol.formatFaceDate(new Date(2026, 11, 27, 9, 5)) === '12月27日 周日', 'face date uses weekday')

const model = protocol.normalizeReading({
  type: 'glucose',
  v: 1,
  mgdl: 130,
  unit: 'mmol',
  trend: 'Flat',
  arrow: '→',
  ts: Date.now() - 20_000,
  sensor: 'Ottai',
  pts: [120, 124, 130],
  lo: 70,
  hi: 180
}, Date.now())
assert(model && model.valueText === '7.2', 'normalize value')
assert(model.arrow === '→', 'normalize arrow')
assert(model.deltaText === '+0.3', 'normalize delta')
assert(model.ageText === '刚刚', 'normalize age')
assert(model.hasSpark === true, 'spark from history')
assert(model.sparkBars.every((b) => b.c && b.h >= 8), 'spark bars colored')

const face = facedata.toFaceData({
  type: 'glucose',
  mgdl: 130,
  unit: 'mmol',
  ts: 1_734_400_800_000,
  trend: 'Flat',
  pts: [120, 130],
  lo: 70,
  hi: 180
})
assert(face && face.includes('val=7.2'), 'face val matches display')

console.log('ok: band protocol and face data')
