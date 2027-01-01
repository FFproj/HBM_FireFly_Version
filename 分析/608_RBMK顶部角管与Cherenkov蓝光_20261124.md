# 608 RBMK 顶部角管与 Cherenkov 蓝光

> 日期：2026-11-24
> 分支：`foundry-refactor`
> 关联：`607`（放置模型审计）、`599`、`605`
> 触发：用户「开始」——执行 607 建议的第 1 批（四角管道 + Cherenkov 蓝光）。

## 1. 四角管道

老版依据（1.7.10 源码 + 1.0.27 字节码一致）：

- `RenderRBMKControl` 在柱体顶部追加格（meta 6..11）绘制 4 个 **6×2×6 像素**角管：
  `x/z ∈ [1/16,7/16]` 与 `[9/16,15/16]`，`y ∈ [0,2/16]`；
- 控制棒 5 种（`hasOwnLid`）**始终**显示角管；锅炉/加热器有盖时画盖、无盖时画角管；
- 贴图：`<block>_pipe_top`（上/下）、`<block>_pipe_side`（四周）。

实现：

- 从老 jar 提取 **14 张** 贴图到 `textures/block/rbmk/`：
  `rbmk_control`、`rbmk_control_auto`、`rbmk_control_mod`、`rbmk_control_reasim`、
  `rbmk_control_reasim_auto`、`rbmk_boiler`、`rbmk_heater` 的 `_pipe_top/_pipe_side`；
- `RbmkColumnRenderer#renderPipes`：
  - 只在该柱**最顶格**（`!hasColumnAbove`）绘制，控制台/仪表跳过；
  - 控制棒 5 种恒画；锅炉/加热器仅在 `!hasLid()` 时画；
  - 位置：顶格上方 `y=1.0..1.125`（与盖子同一 0.25 层，互斥）；
  - 上/下用 `_pipe_top`，四周用 `_pipe_side`。

## 2. Cherenkov 蓝光

老版 `RenderRBMKFuelChannel`：

```text
if (fluxQuantity > 5) {
    translate(0, 0.75, 0);
    关闭剔除/光照/纹理，SRC_ALPHA + ONE（加色）；
    color(0.4, 0.9, 1.0, 0.1)；
    for (j = 0; j <= columnHeightOffset; j += 0.25)
        在 y = j 画一个 -0.5..0.5 的水平面；
}
```

实现：

- `renderCherenkov`：只在顶格、无实心盖（开盖/玻璃盖）且
  `receivedFlux().quantity() > 5` 时执行；
- 平面从 `0.75 − span` 到 `0.75`，步长 0.25（`span = max(1, 柱高−1)`），
  柱高由 `columnHeight` 向下扫描连续 RBMK 柱体得到，按客户端 tick 缓存；
- 使用 `RenderType.eyes(WHITE)`：加色混合、不写深度、无剔除；
- 颜色 `(0.4, 0.9, 1.0, 0.1)`，`FULL_BRIGHT`，单面朝上。

## 3. 视觉验证

临时探针（已删除，副本 `hbm_work/tmp/RbmkPipeProbe.java`）在 y=160 空中放置一排：
控制棒、带盖锅炉、无盖锅炉、无盖加热器、3 格高开盖燃料柱（客户端注入 flux=100）。

截图（`run/screenshots/`）：

- `rbmk-pipes-front.png` / `rbmk-pipes-front-zoom.png`：
  控制棒头顶部、无盖锅炉/加热器四角管道清晰可见；带盖锅炉只有盖；
  燃料柱顶部可见蓝色光斑；
- `rbmk-pipes-glow.png`：俯视开盖燃料柱，顶部出现青色加色光。

探针与临时存档副本已删除。

## 4. 验证

| 项 | 结果 |
|---|---|
| `compileJava processResources --offline` | BUILD SUCCESSFUL |
| `dev_gate.sh` | PASS |
| `smoke_hazard.sh` | PASS（0 failures，checks 216） |
| 客户端模型/贴图 | 无缺失/烘焙错误 |

## 5. 性能

- 角管只画最顶格，每个柱 4 个小盒（24 面），数量与柱顶数同阶；
- 蓝光只在 `flux>5` 的柱顶绘制，4 格高约 13 个水平面；900 格场景可忽略；
- 两者都受 `shouldRender` 的 48 格限制。

## 6. 注意 / 可调项

- 蓝光是 13 个平面叠加，近距离直射时会显得偏亮/偏白；
  若需要更含蓄，可降低 alpha（如 0.06）或把平面间距改为 0.5；
- 角管与盖互斥的规则按老版实现；控制棒如果被玩家放了盖，仍只显示角管 + 棒头。

## 7. 涉及文件

- `client/render/RbmkColumnRenderer.java`（`renderPipes`、`renderCherenkov`、`columnHeight`）
- `textures/block/rbmk/*_pipe_top.png`、`*_pipe_side.png`（14 张，来自老 jar）
- 截图：`run/screenshots/rbmk-pipes-*.png`
- 文档：`分析/607`（审计）、本文件、`CMD-646`

## 8. 607 剩余项

- 自动装料机 OBJ + 9 格多方块 + 活塞动画；
- RBMK 碎片实体 + `debris.obj`；
- 单次放置 4 格柱体（需单独决策）；
- 物品图标差异（被动柱体扁平图标、控制棒图标角度管、燃料棒图标缺 Rods）。
