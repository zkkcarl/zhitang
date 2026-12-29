# 知糖 · 小米手环 9 Pro 主页血糖表盘

## 调研结论（别人怎么把血糖弄上表盘）

| 方案 | 9 Pro 可行？ | 机制 | 主页？曲线？ | 弹快应用？ |
|---|---|---|---|---|
| **band10-cgm**（ChrisB85） | **采用此路线**（同 OS 族） | 快应用写 `cgm.txt` → **Lua 表盘**每 ~10s `io.open` 读 | ✅ 主页 + 曲线 | ✅ 每条读数 launch |
| **WatchDrip+**（8 Pro / 9 / 10） | ❌ 作者明确不支持 9 Pro | 改版 Mi Fitness + SDK 唤醒快应用写 `info.json` | 仅非 Pro | ✅ 会弹 |
| **CGMBand** | 仅快应用 | interconnect → RPK UI；FAQ「表盘做不到」 | 上滑应用 | 打开才收 |
| **Gadgetbridge cmd 20** | ⚠️ 实验 | 私有 protobuf launch→message；替运动健康 | 需自研面 | ✅ 仍 launch |
| **Mi8WfBinTool + wfDef dataSrc** | 静态壳可以 | 只绑系统字段，**无第三方血糖 dataSrc** | ❌ 动态血糖 | — |
| **假天气** | 理论有限 | 血糖塞进温度/图标 | 无完整曲线 | 通常不弹 RPK |
| **AstroBox 侧载** | ✅ 安装通道 | 装包，本身不传血糖 | — | — |
| **运动健康直写文件** | ❌ | 无公开写沙箱文件 API | — | — |
| **Lua 直接收消息** | ❌ | 表盘无 interconnect | — | — |

**结论：没有「只更新表盘数据文件、永不弹快应用」的可靠通道。**  
知糖自动推送不打开手环上的知糖。知糖在运行时写 `cgm.txt`；关掉后表盘停在上一次写好的读数。

**我们采用：知糖自己连接手环推送 + band10-cgm 的「RPK 写文件 / Lua 表盘读文件」。**  
手机把读数发给运行中的知糖 → RPK 写 `internal://files/cgm.txt` → 主页 Lua 读  
`/data/quickapp/files/com.zkcarl.zhitang/cgm.txt`。表盘和快应用可在知糖的小米手环页安装。  
详见上级 [README](../README.md)。

参考源码：

- https://codeberg.org/ChrisB85/band10-cgm （`FACE_DATA.md` / `facedata.js` / `cgm_data.lua`）
- https://github.com/m0tral/MiWatchLuaWatchfaces （9 Pro Lua 示例）
- WatchDrip 博客：9 Pro **不受支持**（[原文](https://bigdigital.home.blog/2024/11/28/xiaomi-89-support/)）

## 产物路径

| 产物 | 路径 |
|---|---|
| 快应用（写 cgm.txt） | `../dist/com.zkcarl.zhitang.debug.0.1.8.rpk` |
| Lua 表盘包 | `dist/zhitang-cgm.face`、格子表盘 `dist/zhitang-super.face`（本目录 `python tools/pack_face.py`） |
| EasyFace 工程 | `easyface/`（用 EasyFace / 米坛工具打开 `ZhitangCgm.fprj`） |
| 数据契约 | `FACE_DATA.md` |

完整示例：

```
C:\Users\Carl\Desktop\zhitang\vela-band9pro\dist\com.zkcarl.zhitang.debug.0.1.8.rpk
C:\Users\Carl\Desktop\zhitang\vela-band9pro\watchface\dist\zhitang-cgm.face
```

## 构建表盘

```bash
cd vela-band9pro/watchface
python tools/test_cgm_data.py
pip install pillow   # 预览图可选
python tools/pack_face.py
# → dist/zhitang-cgm.face
```

若 `.face` 在某固件上安装失败，改用 **EasyFace** 打开 `easyface/ZhitangCgm.fprj`，目标机型选手环 9 Pro，再导出官方兼容包。

## AstroBox 安装（主页可见）

1. 手环已在「小米运动健康」配对；记下 AuthKey（或 AstroBox 账号同步）。
2. 手环：设置 → **连接新手机**；建议强停「小米运动健康」避免 GATT 抢连。
3. **先装快应用**：队列 → 资源类型 **快应用** → `../dist/*.debug.*.rpk`。
4. **再装表盘**：设备页 → **表盘** → `+` → `watchface/dist/zhitang-cgm.face`（类型选表盘）。
5. 退出配对，让手环连回小米运动健康；长按表盘选「知糖CGM …」。
6. 手机知糖：设置首页 → **小米手环** → **推送到小米手环**。
7. 手环上的知糖在运行时，新读数会写盘，表盘随后更新。

## 能力与限制

| 项 | 说明 |
|---|---|
| 主页可见 | ✅ Lua 表盘 |
| 曲线 | ✅ 近 4h 抽稀点（手机 `pts`）；非医疗级连续 CGM 图 |
| 精度 | mmol **一位小数**（`val`/`delta`）；mg/dL 整数 |
| 刷新 | 新读数 launch → 写盘 → 自动退出；亮屏时表盘立刻重读文件；心跳不弹窗 |
| 副作用 | 熄屏预写的目标是抬腕时表盘已是新读数。若当时屏幕已亮，可能短暂看到「知糖」 |
| 签名 | APK 与 RPK 必须同证书（见上级 README） |
| 风险 | 自定义 Lua 表盘属非官方 API；出错可能表盘异常，可用充电座快拔恢复 / 恢复出厂（见社区文档） |
| 不做 | 假天气骗 dataSrc；WatchDrip+（9 Pro 无官方适配）；静默直写（平台无能力） |

## 目录

```
watchface/
  FACE_DATA.md          # cgm.txt 契约
  lua/                  # 知糖CGM 表盘源码（pack_face 输入）
  lua_super/            # 超级表盘：格子里有知糖血糖
  easyface/             # EasyFace 工程副本
  samples/cgm.txt       # 样例数据
  tools/pack_face.py    # → dist/zhitang-cgm.face
  tools/test_cgm_data.py
  dist/                 # 构建产物（gitignore 可选提交）
```
