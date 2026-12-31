# 知糖 DESIGN.md

当前运行界面是 V3 玻璃外观。实现入口：

- `Common/src/mobile/java/com/zkcarl/zhitang/ui/theme/DesignV3.kt`
- `Common/src/mobile/java/com/zkcarl/zhitang/ui/theme/DesignV2.kt`

## 约束

- 当前血糖、趋势、时效仍是第一视觉。
- 低血糖 / 目标 / 高血糖继续走既有临床状态色。
- 触控目标不小于 48dp。
- 浅色卡片与底栏保持磨砂玻璃：半透明填充、顶沿高光和细边，不回到实心白。
