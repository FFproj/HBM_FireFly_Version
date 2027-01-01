# CMD-2026-11-23-615 RBMK Gauge 四通道 RTTY

- 时间：2026-11-23
- 用户指令：「继续」
- 理解：继续 P1，先把 `rbmk_gauge` 从简单读数改成旧版 4 路可配置 RTTY 表。
- 关联：`分析/573`、`579`；`CMD-609`–`614`

## 实际动作

1. 新增 `RbmkGaugeUnit`：active/polling/color/label/channel/min/max/value + RTTY 轮询 + NBT。
2. `RbmkGaugeBlockEntity`：
   - 持有 4 个 unit；
   - 每 tick 读取 RTTY；
   - `applyConfig()`、save/load、块同步（`getUpdateTag` 继承 `saveAdditional`）。
3. 新增 `RbmkGaugeConfigPacket`（C→S），注册到 `CommonSetupEvents`。
4. `RbmkGaugeMenu` 暴露 `gauge()` / `position()`。
5. `RbmkGaugeScreen` 重写为旧版 256×204 四路配置面板：
   - 5 个文本框/路；
   - active/polling 按钮；
   - 保存按钮；
   - 悬停图标显示当前值/通道/量程。
6. 自检 143：配置第 1 路 → RTTY 发 123 → `gauge.update(null)` → 值/颜色/标签正确。

## 验证

- machine `compileJava --offline`：BUILD SUCCESSFUL；
- `smoke_hazard.sh`：`[explosion] PASS checks=188`，`PASS (0 failures)`；
- `dev_gate.sh`：[dev-gate] PASS；
- 生成的审计 TSV/报告及 dev gate 顺手改的 `Hbm1201machine.java` 空格已还原。

## 遗留

- 3D 指针面板渲染；
- `rbmk_indicator` 仍为固定阈值红石；
- 其余 RTTY 面板方块未移植。

## 状态

✅ 完成（分析/579）。
