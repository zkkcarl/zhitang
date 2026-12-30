# 知糖 DESIGN.md

本文是当前并行新外观的指导思想。实现入口：

- Apple 羊皮纸：`Common/src/mobile/java/com/zkcarl/zhitang/ui/theme/DesignApple.kt`
- 暖纸：`Common/src/mobile/java/com/zkcarl/zhitang/ui/theme/DesignMd.kt`
- 液态玻璃：`Common/src/mobile/java/com/zkcarl/zhitang/ui/theme/DesignLiquid.kt`
- 切换：设置 → 通用 → 外观风格（`V3` 玻璃 / `LIQUID` 液态玻璃 / `MD` 暖纸 / `APPLE` 羊皮纸）

原文合集在 `docs/design/awesome-design-md/`。

---

version: alpha
name: 知糖 · Apple 羊皮纸
description: 以 VoltAgent/awesome-design-md 中的 Apple DESIGN.md 为指导思想，改编成知糖 Android CGM 客户端的并行外观。羊皮纸底、近黑正文、唯一行动蓝；读数是展品，界面退后。血糖高低仍用临床状态色。
source: docs/design/awesome-design-md/design-md/apple/DESIGN.md

## 从 Apple 继承的原则

- 默认底是羊皮纸 `#f5f5f7`，内容面是纯白 `#ffffff`。深色是近黑画布 `#000000` 与 `#1c1c1e` 面。
- 行动蓝 `#0066cc` 只给可点元素和选中态。深色面上的链接用 `#2997ff`。
- 正文近黑 `#1d1d1f`，次级 `#333333`，弱文字 `#7a7a7a`。
- 标题字重 600，正文 17sp。血糖大数字用 Inter 半粗、略收字距。中文继续 Noto Sans SC。
- 主按钮与选项胶囊全圆角。内容卡片 18dp，设置分组 12dp。首页读数砖可以贴边、直角。
- 卡片不加投影。层次靠底色切换和发丝线。
- 不用玻璃模糊、彩色光晕、装饰渐变。

## 结构，而不只是换色

- 首页：读数居中，单位在上，趋势一句在下，像 Apple 产品砖上的展品。
- 图表贴边铺开，不再套玻璃框。
- 设置：大标题 + 分组列表，图标统一行动蓝。
- 底栏：不透明羊皮纸/白底，顶上一根发丝线，选中只靠行动蓝，没有胶囊洗色。

## 知糖必须保留的约束

- 当前血糖、趋势、时效仍是第一视觉。
- 低血糖 / 目标 / 高血糖继续走既有临床状态色。
- 触控目标不小于 48dp。

## 颜色

| 角色 | 浅色 | 深色 |
|---|---|---|
| 画布 | `#f5f5f7` | `#000000` |
| 卡片 | `#ffffff` | `#1c1c1e` |
| 槽 / 次级面 | `#e8e8ed` | `#2c2c2e` |
| 正文 | `#1d1d1f` | `#ffffff` |
| 次级文字 | `#333333` | `#cccccc` |
| 弱文字 | `#7a7a7a` | `#8e8e93` |
| 行动蓝 | `#0066cc` | `#2997ff` |
| 发丝线 | `#e0e0e0` | `#3a3a3c` |

## 禁止

- 不要引入第二强调色。
- 不要给卡片、按钮、文字加投影。
- 不要恢复玻璃模糊或彩色光晕。
- 不要把行动蓝铺成大面积背景或图表装饰。

---

## 暖纸（MD）仍保留

暖纸外观继续可选，底本仍是 Oura DESIGN.md：暖纸 `#f7f1e8`、石色辅助、行动蓝 `#2a72de`、衬线大数字。详见上一版实现 `DesignMd.kt`。

## 液态玻璃（LIQUID）

V3 浅色卡片是实心白，玻璃感主要靠深色霜面。液态玻璃单独成套：彩色大气底、半透明卡片、高光切边、底栏与顶栏 Haze 模糊。血糖状态色仍走临床色。

| 角色 | 浅色 | 深色 |
|---|---|---|
| 画布 | `#d4e0f0` | `#05070c` |
| 卡片 | `#99ffffff` | `#66202838` |
| 正文 | `#101826` | `#f4f7fc` |
| 行动蓝 | `#2f6bff` | `#9ec4ff` |
| 发丝高光 | `#ccffffff` | `#73ffffff` |
