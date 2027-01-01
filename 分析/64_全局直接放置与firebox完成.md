# 64 全局直接放置 + heater_firebox 完成

> 2026-10-23。用户要求：所有机械先按铁炉逻辑直接放置，搭建逻辑保留但沉默；随后继续推进。
> 动画缺失独立跟踪：`分析/待办/2026-10-23_机械动画缺失清单.md`。

## 1. 全局直接放置

- `MachineBlock.ASSEMBLY_ENABLED = false`：
  - 所有大型**玩家拼装**机器不再要求 `machine_part`；
  - 放置后右键直接开 GUI / 报告；
  - `MultiblockHelper`、`MachineFootprints`、`MachineBlock` 的成形/解体代码**保留**，改回 `true` 即可恢复。
- sliced 机器（自动铺切片 part）仍保持原行为；它们本来就是单次放置。
- 碰撞：
  - 超过一格过伸的 large 机器，在 `MachineShapes` 中回退为 `Shapes.block()`（master 全立方）；
  - 一格过伸的机器（如 furnace_steel）保留 2×2 近似箱。
- 旧世界已拼装的机器：`formed=true` 时仍可右键开 GUI/正常解体；不受影响。

## 2. heater_firebox

老源码：`TileEntityHeaterFirebox` / `TileEntityFireboxBase` / `ContainerFirebox` / `GUIFirebox`。

### 行为

`HeaterFireboxBehavior`：

- 2 个燃料槽；`IHeatSource`。
- 100,000 TU 热量缓冲。
- 燃料时间系数：煤/褐煤/焦炭 1.25×，solid/rocket 1.5×，balefire 0.5×。
- 产热：煤/褐煤/焦炭 200 TU/t，solid 300，rocket 500，balefire 1500（base 100 × 老系数）。
- 有燃料时：热量增加、燃烧时间递减；无燃料/热量满时按 `max(heat/1000,1)` 衰减。
- NBT：物品栏/heat/burnTime/maxBurnTime/burnHeat。
- 角色 `heater_firebox` 改为 `PASSIVE`（无 FE）。

### GUI

- `HeaterFireboxMenu` + `HeaterFireboxScreen`：
  - 燃料槽 (44,27)/(62,27)；
  - 玩家栏 86/144；176×168；
  - 热量条 (81,28) 69×5、燃烧条 (81,37)、火焰 (25,26)；
  - tooltip：heat/max、burnHeat TU/t、剩余秒数。

## 3. 验证

- `global-direct-compile/machine-publish/nuclear-compile` ✅
- `firebox-compile/machine-publish/nuclear-compile` ✅
- 客户端 `global-direct-client-smoke` / `firebox-client-smoke` BUILD SUCCESSFUL；资源缺失 0。
- 服务器：`global-direct-server-smoke` `Done (7.701s)`；`firebox-server-smoke` `Done (7.844s)`。
- devmonitor：`byException=0`、`findings=0`、`neverFired=0`。
- 审计：
  - `分析/61_furnace_steel审计.md`（含全局直接放置检查）FAIL=0；
  - `分析/63_firebox审计.md` FAIL=0。

## 4. 你可以测试

### 全局放置
- 任意机器（包括 arc furnace/组合炉等大型机器）直接放一个方块，右键应直接开 GUI/报告，不再要求 `machine_part`。
- 旧的已拼装大型机器仍可正常使用；拆掉仍会解体。

### firebox + 钢炉
1. 放 `heater_firebox`，GUI 两个槽放煤。
2. 热量条上升；看到火焰图标。
3. 在 firebox **正上方**放 `furnace_steel`（或任意热消费者），钢炉应能拉到热。
4. 钢炉三路输入矿石，观察进度/输出。

## 5. 已知限制

- 大型机器直接放置后碰撞是 master 全立方（模型过伸部分可穿过），后续若需要精确碰撞再恢复装配或补形状。
- 2026-10-24 补充：一格过伸的 3×3 `MachineBoxes` 也必须钳制到 2×2（油燃烧器/换热器踩坑）；右键优先级规范见 `分析/92`。
- firebox 无灰烬/烟囱/污染（老版 ashpit/pollution 未做）。
- 无烟/火粒子与火声。
- firebox 无升级槽（老版无）。

## 6. 下一步

- 电弧炉（FE + 自定义配方）。
- 机器升级槽/升级 API 推广。
- 烟/火粒子、灰烬/污染。
