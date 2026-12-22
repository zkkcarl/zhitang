# 知糖 · 小米手环 9 Pro（Vela 快应用 / RPK + Lua 主页表盘）

面向 **小米手环 9 Pro**（336×480，Xiaomi **Vela / HyperOS**）的血糖展示：

1. **快应用 `.rpk`**：大号血糖 + 箭头 + 迷你曲线；并把读数写成 `cgm.txt`
2. **Lua 主页表盘 `.face`**：抬腕主页直接看数值与近 4h 点阵（读上述文件）

手机端知糖 APK 经 **xms-wearable interconnect** 推送（见 `protocol.js`）：新读数、心跳、回前台、运动健康重连、手环 `sync` 请求都会 `sendMessage` + 近 4h 历史。

## 有没有「只刷表盘、不弹快应用」的办法？

**没有可靠的静默写盘。** 社区与官方能力边界一致：

| 设想 | 结论（9 Pro） |
|---|---|
| 手机经运动健康直接写手环文件系统 / `cgm.txt` | ❌ 无公开 API；文件在 RPK 沙箱，只有快应用 `@system.file` 能写 |
| 另一条私有通道绕过 RPK | ❌ AstroBox 只侧载；Gadgetbridge cmd 20 仍要 **launch RPK 再发消息**，且与运动健康互斥 |
| Lua 表盘直接收 interconnect | ❌ 表盘无 `system.interconnect`；只能 `io` 读文件 / `dataman` 订系统字段 |
| 假天气 / 自定义 dataSrc 驱动表盘 | ⚠️ 理论可塞数值，**无完整曲线**；GB 对 9 Pro 支持度未知；本仓库主路径不做 |
| RPK 后台常驻收消息 | ❌ 官方 background 白名单无 interconnect（[文档](https://iot.mi.com/vela/quickapp/en/guide/framework/other/background-running.html)） |
| 不弹窗的静默 `launchWearApp` | ❌ 只有拉前台这一种启动方式 |

**别人怎么做：** WatchDrip+、band10-cgm、Gadgetbridge #7204/#7206 —— **每条新读数都 launch 快应用写文件**（或只做快应用 UI、不做表盘，如 CGMBand）。

### 推荐怎么用

| 排序 | 方案 | 体验 | 可靠性 |
|---|---|---|---|
| **1（默认）** | 开「推送到小米手环」：读数发给手环上的知糖，不发通知，也不自动打开知糖 | 知糖在运行时写表盘；关掉后表盘停在上次读数 | 知糖关掉后收不到这条消息 |
| 2 | 只用快应用、不装表盘；把「知糖」置顶应用列表 | 上滑点开看 | 打开即 sync |
| 3 | 知糖当手环主机 | 设置里的小米手环页 | 与运动健康互斥 |
| 4 | 假天气塞数值 | 主页可看数 | 无曲线；本仓库不做 |

## 推送策略（当前）

1. **「推送到小米手环」** 默认开
2. 自动推送不打开手环上的知糖，也不发手环通知
3. 知糖在手环上运行时写入 `cgm.txt`。表盘在亮屏时重读文件
4. 知糖关掉后，表盘停在上一次写好的读数。手动打开「知糖」会 `{type:"sync"}` 补推并写盘

### 验证（真机）

1. 装本目录 `dist/*.debug.*.rpk` + `watchface/dist/zhitang-cgm.face`，手机开「推送到小米手环」。
2. 手环上的知糖在运行时，新读数应写盘，表盘随后更新。
3. 自动推送期间不应弹出「知糖」，也不应发手环通知。
4. 关掉手环上的知糖后，表盘停在上次写好的读数。再打开知糖一次应 sync 写盘。

## 显示精度

- **mmol/L**：手环 UI 与 `cgm.txt` 的 `val` / `delta` 均为 **一位小数**（如 `7.2`；由 mg/dL÷18 后 `toFixed(1)`）
- **mg/dL**：仍为整数

## 现状

| 项 | 说明 |
|---|---|
| 快应用 | 血糖 + 趋势 + 近期迷你柱；运行时写盘 |
| 主页表盘 | [`watchface/`](watchface/)：band10-cgm 同款「RPK 写文件 / Lua 读文件」 |
| 手机推送 | 设置首页 → **小米手环**。自动推送不打开手环上的知糖，也不发手环通知 |
| 签名 | **APK 与 RPK 同一套证书**；`scripts/sync-sign-from-keystore.ps1` |
| 侧载 | **AstroBox**：先装 RPK，再装 `watchface/dist/zhitang-cgm.face` |

调研细节与其它方案对比见 [`watchface/README.md`](watchface/README.md)。

## 构建手环 RPK

```bash
cd vela-band9pro
powershell -File scripts/sync-sign-from-keystore.ps1
npm install
npm run build
```

产物：`vela-band9pro/dist/com.zkcarl.zhitang.debug.0.1.8.rpk`

## 构建主页表盘

```bash
cd vela-band9pro/watchface
python tools/pack_face.py
# → dist/zhitang-cgm.face
```

## 安装（主页可见血糖）

1. AstroBox 连接 9 Pro（AuthKey / 账号；手环「连接新手机」；建议强停小米运动健康）。
2. 安装 **快应用** `dist/*.debug.*.rpk`。
3. 安装 **表盘** `watchface/dist/zhitang-cgm.face`。
4. 手环选中「知糖CGM」表盘；手机打开「推送到小米手环」。
5. 手环上的知糖在运行时，新读数会写盘，表盘随后更新。

仅用快应用、不装表盘时：把「知糖」置顶到应用列表第一位亦可快速查看。

## 与手机的通信约定

见 `src/common/protocol.js`。摘要：

- 通道：`system.interconnect`（经小米运动健康）
- RPK `package` = `com.zkcarl.zhitang`
- 推送 JSON 含 `mgdl` / `unit` / `trend` / `ts` / `pts` / 可选 `ptimes` / `lo` / `hi`；过长时附加 `glucose_hist` 分片由 RPK 合并
- 手环上行：`{type:"sync"}` 请求补推
- 落盘：`storage`（UI）+ `internal://files/cgm.txt`（表盘，见 `facedata.js` / `FACE_DATA.md`）

## 能否绕过「小米运动健康」蓝牙直传？

**不能。** 知糖 → 9 Pro RPK 没有可用的「自建 GATT / 写特征值」路径。

| 路径 | 结论 |
|---|---|
| 知糖 APK 直连 BLE → RPK | ❌ RPK 侧官方 `system.bluetooth.ble` 在 **手环 9 / 9 Pro 不支持**；也无 `fetch`/`request` |
| 官方 `xms-wearable` interconnect | ✅ 唯一官方通道；`connectedNodes` / 授权 / `sendMessage` 都走已配对的 **小米运动健康** 进程 |
| AstroBox | 仅侧载 `.rpk`/`.face`；独占 GATT 时装包用，**不传血糖**，且与运动健康抢连 |
| 知糖自己当主机 | 可选。设置 → 小米手环，打开「知糖当手环主机」，填 MAC 和认证密钥。知糖经经典蓝牙连接手环并读取电量、固件、型号、佩戴和睡眠。自动推送不打开手环上的知糖，也不发手环通知。与运动健康互斥 |
| 假天气 | 无完整曲线；本仓库不做 |

默认日常推送：**运动健康保持连接 + 知糖 xms-wearable**。若改由知糖当主机，打开「知糖当手环主机」，填写手环 MAC 和认证密钥，并强停小米运动健康。侧载时再临时强停运动健康给 AstroBox。

## 参考

- band10-cgm：https://codeberg.org/ChrisB85/band10-cgm
- CGMBand（9 Pro 快应用先例）：https://github.com/fengcunhan/CGMBand
- Gadgetbridge #7204 / #7206（仍需 launch RPK）
- m0tral Lua 表盘示例：https://github.com/m0tral/MiWatchLuaWatchfaces
- AstroBox：https://astrobox.online/ · https://github.com/AstralSightStudios/AstroBox-NG
- Vela interconnect：https://iot.mi.com/vela/quickapp/en/features/network/interconnect.html
- Vela background：https://iot.mi.com/vela/quickapp/en/guide/framework/other/background-running.html
