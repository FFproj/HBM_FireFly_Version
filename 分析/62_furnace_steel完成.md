# 62 furnace_steel 完成

> 2026-10-23。承接 `furnace_iron`，实现第二台正式机器。
> 老源码：`TileEntityFurnaceSteel`、`ContainerFurnaceSteel`、`GUIFurnaceSteel`。

## 1. 完成内容

### 机器行为

`FurnaceSteelBehavior`：

- 6 槽：输入 0–2、输出 3–5（无升级槽，同老版）。
- 热源：从**正下方**的 `IHeatSource` 拉热：
  - `diff = source.heat - this.heat`；
  - 转移 `ceil(diff * 0.05)`，上限 100,000 TU；
  - 无更热源时按 `max(heat/1000, 1)/t` 衰减。
- 处理：
  - 阈值 `heat >= 100,000/3`；
  - 每 tick `burn = (heat - 100,000/3)/10`，三路并行各自扣热；
  - `processTime = 40,000 TU`；
  - 原版 `RecipeType.SMELTING`。
- bonus：
  - 矿石类输入每完成一次 +25%，原木/木材 +50%；
  - 每满 100% 额外产出一份（循环）。
- NBT：物品栏、heat、三路 progress/bonus。
- 暴露 `ITEM_HANDLER`；角色 `furnace_steel` 改为 `PASSIVE`（无 FE）。

### GUI

- `FurnaceSteelMenu`：老坐标（输入 35,17/35/53；输出 125,17/35/53；玩家栏 84/142）。
- `FurnaceSteelScreen`：老 `gui_furnace_steel.png`；
  - 三路进度条 (54,18+18i) 69×5；
  - 三路 bonus 条 (54,27+18i)；
  - 火焰图标 (16,16+18i)；
  - 右侧热量条 (152,67-h) 7×h。
- tooltip：进度 TU、bonus%、heat TU。

### 重要修正

1. `MachineBlock#use` 原来先开 GUI 再做大型多方块成形，导致带 GUI 的大型机器（furnace_steel）无法右键成形。已把**成形判定提前到菜单之前**：
   - 大型未成形 → 检查/成形并返回；
   - 已成形且有菜单 → 开 GUI。
2. `MultiblockHelper.cells` 原来会跳过 master 正上方的格子（`dx==0&&dz==0` 对所有 y 都 continue），导致所有大型机器少一块结构块（furnace_steel 实际 16 块而不是 17 块）。已改为只跳过 master 自己那一格（`y==0`），现在：
   - 3×3×2 footprint = 18 格；
   - master 1 格 + `machine_part` 17 格。

## 2. 验证

- `furnace-steel-compile.log`、`furnace-steel-core-publish.log`、`furnace-steel-machine-publish3.log`、`furnace-steel-nuclear-compile3.log` ✅
- 客户端 `furnace-steel-client-smoke.log` BUILD SUCCESSFUL；资源缺失 0。
- 服务器 `furnace-steel-server-smoke.log` `Done (7.667s)`；配方解析 0 错误。
- devmonitor：`byException=0`、`findings=0`、`neverFired=0`。
- 审计 `hbm_work/gen/audit_furnace_steel.sh` → `hbm_work/audit/furnace_steel.tsv` → `分析/61_furnace_steel审计.md`，FAIL=0。

## 3. 具体搭建方式（2026-10-23 改为直接放置）

按用户要求，`furnace_steel` 现在**像 furnace_iron 一样直接放置**，不再需要 `machine_part` 拼装。

### 3.1 放置

1. 创造模式拿 `furnace_steel`。
2. 选好朝向，直接放下。
3. 右键主方块 → 打开 GUI。
4. 在**主方块正下方（y-1）**放热源，例如 `heater_electric`：
   - 接 FE；
   - GUI 里把 setting 调到 10（产热 1000 TU/t）。
5. GUI 三个输入槽放矿石，三个输出槽收产物。

### 3.2 结构改动的实现

- `MachineFootprints.footprint("furnace_steel")` 返回 `null` → `largeMultiblock=false`，不触发拼装/成形。
- `MachineBoxes` 的 `furnace_steel` 碰撞箱改为 `-1..1 × 0..2 × -1..1`（一格过伸），
  与 furnace_iron 同类的单方块碰撞策略；完整 3×3 模型仍然渲染。
- 之前已拼装过的旧结构仍可用：master 的 `formed` 为 true 时右键直接开 GUI；结构块不会被自动删除。
- `MachineBlock#use` 的“大型未成形先成形”逻辑保留，供其它大型机器使用；furnace_steel 不再走该分支。

### 3.3 测试观察

- 右键直接开 GUI；
- 右侧热量条上升；
- 三路进度条独立增长；
- 完成后输出锭/产物；
- bonus 条按矿石/原木累积，满 100% 多出一份；
- 拆掉/重进后 heat/progress/bonus/物品栏保存。

## 4. 已知限制

- 无升级槽（老版也没有）。
- bonus 的 `anyTar` 判定未实现（只按 ore/原木/木材路径）。
- 无烟/火粒子与火声。
- 直接放置后碰撞为“一格过伸”的近似箱（2×2×2），完整 3×3 模型会略超出碰撞；如需精确碰撞再单独做。
- 热源必须正下方；老版也是该规则。

## 5. 下一步

- 电弧炉（FE + 自定义配方类型）。
- 升级槽/升级 API 推广；烟/火粒子。
- 化学反应类/发电类。
