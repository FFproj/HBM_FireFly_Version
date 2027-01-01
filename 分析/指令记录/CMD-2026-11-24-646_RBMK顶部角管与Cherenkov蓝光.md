# CMD-2026-11-24-646 RBMK 顶部角管与 Cherenkov 蓝光

- 时间：2026-11-24
- 用户原文：「开始」（执行 607 建议的第 1 批：四角管道 + Cherenkov 蓝光）
- 关联：`分析/608`、`607`、`599`、`605`

## 我的理解 / 范围

1. 按 607 审计的 P1 缺口，先补两个小而可见的放置模型差异；
2. 角管：控制棒 5 种恒画，锅炉/加热器无盖时画；
3. 蓝光：燃料通道 flux>5 时的加色水平面；
4. 不改数值、不动物品图标与自动装料机。

## 实际动作

1. 从 1.0.27 jar 提取 14 张管道贴图（5 种控制棒 + 锅炉 + 加热器，
   各 `_pipe_top/_pipe_side`）到 `textures/block/rbmk/`。
2. `RbmkColumnRenderer#renderPipes`：
   - 只在最顶格、控制台/仪表除外；
   - 控制棒恒画；锅炉/加热器仅 `!hasLid()`；
   - 4 个 6×2×6 像素盒，位于顶格上方 `y=1..1.125`；
   - 上下 `_pipe_top`、四周 `_pipe_side`。
3. `renderCherenkov`：
   - 顶格、无实心盖、`receivedFlux().quantity() > 5`；
   - 水平面 0.25 间距，从 `0.75 − span` 到 `0.75`（span = 柱高−1）；
   - `RenderType.eyes(WHITE)` 加色、不写深度；颜色 `(0.4,0.9,1,0.1)`、`FULL_BRIGHT`；
   - `columnHeight` 向下扫描并按客户端 tick 缓存。
4. 临时探针验证后删除；临时存档副本删除。

## 验证

- 截图 `run/screenshots/rbmk-pipes-front.png`、`rbmk-pipes-front-zoom.png`、
  `rbmk-pipes-glow.png`：
  - 无盖锅炉/加热器四角管道、带盖锅炉只有盖、控制棒头顶部正常；
  - 开盖燃料柱俯视有青色加色光；
- `compileJava processResources --offline`：BUILD SUCCESSFUL；
- `dev_gate.sh`：PASS；
- `smoke_hazard.sh`：PASS（0 failures，checks 216）。

## 结果 / 证据

- 角管与蓝光均已出现在世界里，贴图来自老 jar；
- 性能：只画柱顶/发光柱，900 格场景可忽略。

## 遗留 / 下一步

- 蓝光近距离偏亮，必要时调 alpha/间距（608 §6）；
- 607 剩余：自动装料机 OBJ+9 格多方块、碎片实体、4 格柱体、物品图标差异。
