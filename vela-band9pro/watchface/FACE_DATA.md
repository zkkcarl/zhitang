# 快应用 → Lua 表盘数据文件（cgm.txt）

对齐 [band10-cgm FACE_DATA.md](https://codeberg.org/ChrisB85/band10-cgm/src/branch/main/FACE_DATA.md) /
WatchDrip 快应用写 `info.json` 的目录习惯。

## 路径

| 侧 | 路径 |
|---|---|
| 快应用写入 | `internal://files/cgm.txt`（`@system.file.writeText`） |
| 表盘读取 | 依次尝试 `/data/quickapp/files/com.zkcarl.zhitang/cgm.txt`、`/data/quickapp/file/com.zkcarl.zhitang/cgm.txt`、`/data/files/com.zkcarl.zhitang/cgm.txt` |

`com.zkcarl.zhitang` 必须与 RPK `manifest.package`、手机 `applicationId` 一致。

## 格式

一行一个 `key=value`，UTF-8，未知键忽略。

| Key | 含义 |
|---|---|
| `v` | 格式版本，`1` |
| `time` | 最新读数 Unix 秒 |
| `mgdl` | 最新读数 mg/dL（着色与曲线） |
| `val` | 展示字符串（已按单位换算；mmol 一位小数如 `7.2`，mg/dL 整数） |
| `delta` | 相对上一点的变化，如 `+0.22`；未知可空 |
| `trend` | `DoubleUp` / `SingleUp` / `FortyFiveUp` / `Flat` / `FortyFiveDown` / `SingleDown` / `DoubleDown` |
| `low`, `high` | 目标范围 mg/dL |
| `mgdlUnits` | `1`=手机显示 mg/dL，`0`=mmol/L |
| `bat` | 手机电量，未知 `-1` |
| `span` | 曲线窗口秒数（默认 14400 = 4h） |
| `staleAfter` | 超过该秒数标过期（默认 600） |
| `points` | `time:mgdl` 逗号连接，从早到晚（优先用推送 `ptimes`；否则均匀铺 `span`） |

手机补推：`pts` + 可选 `ptimes`；分片 `glucose_hist` 由 RPK 按秒合并后再写本文件。

写入实现：`vela-band9pro/src/common/facedata.js`。  
读取实现：`watchface/lua/cgm_data.lua`。
