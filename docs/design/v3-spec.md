# 知糖 Design V3 — 玻璃质感（plan of record）

> 唯一事实源。改规格只改本文件；实现按分期推进。自 **1.2.75** 起 V3 为唯一 Look；V2 Atelier 已退役。

## 目标

iOS 级别的高级质感：真模糊滚动 chrome + 英雄区强对比 + 弹簧节奏。无 Look 回退开关——不满意改 V3 token / 组件，不并行维护第二套 UI。

## 挂载点

- `enum class AppStyle { V1, V2, V3 }`（`DesignV2.kt`）仅保留迁移 / 编译兼容；运行时一律 V3
- `LocalAppStyle` + `ZhitangTheme` 默认 **`AppStyle.V3`**；prefs `app_style` 启动时强制写入 V3
- `isAppStyleV3()` 恒为 `true`；新代码勿再分支 V2
- V3 用自有 token / Haze；`DesignV2` 解析器始终落到 V3 色板 / 形 / 字

## 硬约束

- 不改：BLE 协议、告警评估语义、Room schema、Manifest、签名、网络层
- `prefersReducedMotion()` 为真时：退化为淡入或无动画（模糊可保留）
- 性能：单屏无限动画 ≤ 1；同屏 Haze 模糊层优先 ≤ 2（Tab + TopBar）；掉帧则减半径
- 中文不许负字距；tracking 只用于英文 caption
- 依赖：允许 **Haze**（`dev.chrisbanes.haze`）做同窗滚动 backdrop；图标仍优先 `Symbols`

## 材质

1. **页面底** `#07090D`（暗）/ `#F6F8FB`（亮）。暗色为默认外观；浅色与跟随系统仍可在设置里选。
   - 暗色层级：表面 `#12161E` / `#1A2030` / 浮层 `#242C3C`；强调色 `#8FBAFF`；正文 `#F3F6FB` / `#B4BCCB`
   - 浅色层级：近白底 `#F6F8FB`，白卡片 `#FFFFFF`，浅槽 `#EEF2F6`；主色低饱和蓝 `#4E73A8`；正文 `#1B2430` / `#5B6778`。卡内嵌套块用浅槽，不再叠第二层白卡片。组件库见 `docs/design/light-ui-kit/index.html`
2. **滚动 chrome（Tab / TopBar）** — Haze `hazeSource` + `hazeBlur`（半径暗 24 / 亮 28 dp 量级）+ 薄 tint + 顶边高光；内容绘制在栏下方以便糊出滚动内容。首页 Tab 用 `ultraThin`（tint ≈0.35/0.55）；二级 `AppScaffold` 经 `LocalV3GlassElevated` 升到 `regular`（≈0.73/0.80）并加浅衬底 wash
3. **卡片 / 六格** — 浅色：白卡片 `#FFFFFF` + hairline + 软阴影，不占 Haze 层预算；暗色仍为假霜（薄 fill + 高光 + hairline）
4. **Sheet / Dialog** — `Window.setBackgroundBlurRadius`（API 31+）+ 半透明填充

## 可量化语言

| 项 | 值 |
|----|----|
| 圆角 | 控件 12 / 卡片 20 / Sheet 32 / 胶囊 full |
| 间距 | 基准 4；gutter 20；分组 32；卡内 16 |
| 字号 | 英雄可至 52；其余 34 / 28 / 22 / 17 / 15 / 13 / 11 |
| 色 | 1 强调色 + 3 状态色；状态色只上数值与图表。暗色强调 `#8FBAFF`，状态 `#8AA4F5` / `#FF8588` / `#4AE0B8` |
| 弹簧 | `dampingRatio 0.78–0.86`，`stiffness 260–420` |
| 按压 | scale 0.96 + Confirm 触感 |
| Sheet | 底部 0.94→1.0 + 轻 dim |
| 数字 | 400ms 交叉淡化，不做滚动计数 |
| Chrome blur | 首页：暗 ~24dp / 亮 ~28dp，ultraThin tint ≈0.35/0.55；二级：~28/32dp，regular tint ≈0.73/0.80 + wash ≈0.22/0.28 |

## 分期

1. **P0–P3**（完成至 1.2.65）：骨架、设置 inset、动效主路径、仪表盘假玻璃、Sheet 窗级 blur。
2. **P4 高级感加码**（完成至 1.2.66）：Haze 滚动 chrome；内容延展至 Tab/TopBar 下方；英雄字重与边缘高光加强；图表霜化收束为顶底轻雾；进页/按压节奏加码。
3. **P5 断层扫尾**（1.2.71）：统计 Tab 假霜；日志六格纸面玻璃；横屏 Rail Haze；次级设置分组统一；`AppAlertDialog` 窗级 blur。
4. **P6**（1.2.72 / 1.2.83）：血糖单位合一条规则——mmol/L 两位小数、mg/dL 一位小数；Sheet 呈现弹簧 + V3 拖柄；Wear 暗色 token 对齐 V3。
5. **P7**（1.2.75–77）：移除 V2 Look；向导 / sheet·dialog·handle 玻璃收口；云同步·告警·日志菜单霜化；折叠死 `isAppStyleV3` 分支。
6. **P8**（1.2.78）：次级设置详情卡（出站 API、基础率、Talker、交换、计算参数等）与残留实色托盘对齐；统计分数格保持分组底色（密网格不铺满假霜）。
7. **P9**（1.2.79–80）：MasterSwitch / QuietWindow 洗色；图表浮岛与日志类型色；首页 strip 留白；负 padding 闪退热修（改 offset）。
8. **P10**（1.2.81）：QuietWindow 展开区内衬、设置搜索框、胰岛素预设行、图表 Voice/日期 pill、预测 AnalysisCard、MQ 缺失态与浮玻璃/分组单元格对齐。
9. **P11**（1.2.82–85）：首页间距/底 inset/单位小数合一；横屏对齐与剂量横幅；`AppSpace` 切 SpaceV3；设置 badge/预测 inspector 玻璃收口；删死 `ExpressiveToggleCard`。

## 每轮工作法

- 结束交付：改动清单 / 验收步骤 / 性能自检
- 只借鉴 iOS 的层级、留白、动效节奏
- 动效挂在叶子组件，避免 1Hz 读数重启父级动画

## 反噬坑

- 假霜铺太厚 = 灰膜；真糊 + 薄 tint 才像玻璃
- Scaffold 默认 content padding 会挡住「滚到栏下」——V3 chrome 必须叠层，列表用 bottom inset
- 首页 1Hz 读数：动效勿挂在随读数重组的父级
- SF Pro 有版权；用 Inter 字重对比 + tabular + Noto SC
