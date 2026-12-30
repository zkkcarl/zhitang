# 知糖（zhitang）

面向中文使用者的 Android CGM 客户端。当前主力场景是 Ottai 传感器与指尖血糖仪联动。

> **实验性软件，不是医疗器械。** 请勿单独作为给药或诊疗依据；重要读数请用官方系统核对。

## 身份

| 项 | 值 |
|---|---|
| 显示名 | 知糖 |
| `applicationId` | `com.zkcarl.zhitang` |
| Java / JNI 包 | `com.zkcarl.zhitang` |
| Gradle 工程名 | `Zhitang` |
| APK | `zhitang-<version>.apk` |

独立产品：不与 Juggluco / xDrip+ 的私有广播协议互通。实时分享请用知糖广播或 Nightscout。

## 模块结构（有意为之）

应用代码以 **`:Common` 单体 + `main` / `mobile` / `wear` source set** 为主。`:core` 与 `:drivers` 只承载已抽出的零 Android / 协议纯逻辑（血糖数学、CRC/AES 等），不是“半成品拆分中途”——Compose 屏幕与 BLE 驱动仍在 Common，后续按叶节点再迁。已删除几乎空壳的 `:ui`，避免错误预期。

Sibionics 精确算法 dump 在 `Common/src/exact/java`（`// GENERATED`），由 `scripts/compress-sibionics-exact.ps1` 维护；CI 会校验与脚本输出一致。

## 构建

正式签名（本机有 `Common/everyone.keystore` 或传入 `-Pthekey*`）：

```bat
gradlew.bat :Common:assembleMobileRelease -PzhitangAbi=arm64-v8a
```

新克隆若没有 keystore，release 配置会回退到 **debug 签名**，也可用：

```bat
gradlew.bat :Common:assembleMobileDebug -PzhitangAbi=arm64-v8a
```

生成本地开发用 keystore：

```bat
scripts\gen-dev-keystore.ps1
```

Linux / CI（ubuntu）：

```bash
scripts/gen-dev-keystore.sh
```

签名口令与厂商云密钥通过 `local.properties`（已 gitignore）或 CI secrets / `-P` 注入，不要写进 `build.gradle`。

产物：`Common/build/outputs/apk/mobile/release/zhitang-<version>.apk`

### 发布 GitHub Release（手机包）

本仓库近期正式包走本地签名 + `gh release create`（与 1.2.x 历史一致）。自动化 `Release` workflow 需要 `production-signing` 环境：签名四件套、`DISTRIBUTION_LICENSE_APPROVED=true`，以及 `CLONE_TURN_SERVERS_JSON`（详见 `docs/distribution.md`）。缺 TURN 时 workflow 仍会失败；此时用本地已签名 APK 发布即可：

```bat
gh release create 1.2.99 ^
  Common\build\outputs\apk\mobile\release\zhitang-1.2.99.apk ^
  --title 1.2.99 ^
  --notes "手机正式包"
```

## 本地 API（Web 服务）

设置中的 **知糖本地 API** 在本机提供 Pebble 风格血糖 HTTP 端点，供手表、小组件或自有客户端拉取读数；**不是** xDrip+ 或通用 Nightscout 互通。

| 建议 | 说明 |
|---|---|
| 默认「仅本地」 | 仅 `127.0.0.1` / 本机回环；最安全，适合同设备客户端。 |
| 局域网访问 | 关闭「仅本地」前请设置 **API 密钥**（URL 路径前缀）；未设密钥时应用会强制保持仅本地。 |
| HTTPS | 暴露到局域网或更广网络时优先开启 SSL；可自签或导入 `privkey.pem` / `fullchain.pem`。 |
| 明文 HTTP | 应用全局禁止随意明文（`network_security_config`）；仅 `localhost` / `127.0.0.1` 等显式例外。Nightscout / 外发 URL 请用 **HTTPS**；`http://` 局域网地址将无法连接。 |

## 桌面悬浮窗

见 `desktop-float/README.md`。

## 设计指导思想

合集在 [`docs/design/awesome-design-md/`](docs/design/awesome-design-md/)，改编说明在根目录 [`DESIGN.md`](DESIGN.md)。设置 → 通用 → 外观风格 可在玻璃（V3）、液态玻璃、暖纸（MD）与 Apple 羊皮纸之间切换。

## 说明

`.gitattributes` 已声明 `tools/alert-sounds/**/*.wav` 走 LFS；WAV 已迁入 Git LFS（含 acoustic-study 子目录）。新克隆需安装 git-lfs 并 `git lfs pull`。

```bash
git lfs migrate import --include="tools/alert-sounds/**/*.wav"
```
