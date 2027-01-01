# 66 电弧炉完成（solid mode 首版）

> 2026-10-23。按 D25 使用自定义 `RecipeType`/`Serializer` + 标准 datapack JSON 配方。
> 老源码：`TileEntityMachineArcFurnaceLarge`、`ContainerMachineArcFurnaceLarge`、`GUIMachineArcFurnaceLarge`、`ArcFurnaceRecipes`。

## 1. 完成内容

### 配方系统（D25）

- 新增 `ArcFurnaceRecipe` + `RecipeType`/`RecipeSerializer` `hbm1201machine:arc_furnace`。
- JSON 字段：`ingredient`、`result`（item/count）、`energy`（默认 1000）、`processingTime`（默认 400）。
- 29 个 JSON 配方（HBM 矿/深板岩矿 → 锭、沙子 → 硅粒）。
- 机器 Behavior 通过 `RecipeManager` 查询，不在 Java 硬编码。

### 机器行为

`ArcFurnaceBehavior`：

- 旧 30 槽布局：
  - 0–2 电极槽（首版仅显示，不消耗）；
  - 3 电池、4 speed 升级；
  - 5–24 输入、25–29 输出。
- FE：2,500,000 缓冲、100,000 FE/t 输入；每次 `1000 * 5^speed` FE/t。
- 处理时间：`400 / (2*speed+1)` tick。
- 电池槽可放电进机器缓冲；输出槽合并/满槽停止。
- 首版 **solid mode only**：不实现液态输出、电极消耗/熔化、lid/电极动画。

### GUI

- `ArcFurnaceMenu`/`ArcFurnaceScreen`：老 `gui_arc_furnace.png`（176×256）。
- 电极/电池/升级/20 输入/5 输出/玩家栏坐标按老布局。
- 能量条/进度条/运行图标；tooltip。

## 2. 验证

- `arc-furnace-compile.log`、`arc-furnace-machine-publish.log`、`arc-furnace-nuclear-compile.log` ✅
- 客户端 `arc-furnace-client-smoke.log` BUILD SUCCESSFUL；资源缺失 0。
- 服务器 `arc-furnace-server-smoke.log` `Done (7.659s)`；配方解析 0 错误。
- devmonitor：`byException=0`、`findings=0`、`neverFired=0`。
- 审计 `hbm_work/gen/audit_arc_furnace.sh` → `hbm_work/audit/arc_furnace.tsv` → `分析/65_arc_furnace审计.md`，FAIL=0。

## 3. 你可以测试

1. 创造模式直接放 `machine_arc_furnace`（全局直接放置）。
2. 接 FE 电缆，或往电池槽放 `battery`/`battery_quantum` 等。
3. 输入槽 5–24 放 `ore_uranium`（或深板岩矿、沙子）。
4. 观察能量条/进度条；约 400 tick 后输出到 25–29：
   - 矿石 → 对应锭；
   - 沙子 → `nugget_silicon`。
5. 升级槽放 `upgrade_speed_1/2/3`，处理时间应变为 133/80/57 tick（能量消耗相应增加）。
6. 重载/重进检查物品栏/进度保存。

## 4. 已知限制

- 首版只做 solid mode；液态/浇铸、电极消耗、lid 动画未做。
- ~~电极槽只显示，不要求/不消耗电极。~~ **已于 2026-10-23 补齐**：8 个电极物品、3 槽要求、每次消耗 1 点、耗尽变 burnt；见 `分析/68_电弧炉电极完成.md`。
- GUI 仍无老版 fresh/used/depleted 三态图标；电极消耗按“每完成一个输入”计算。
- 无 JEI/REI、无烟/电弧粒子/声音。
- 配方只覆盖测试用矿石/沙子；后续按 D25 继续加 JSON。

## 5. 下一步

- 电弧炉电极/液态模式。
- 组合炉/化工厂（JSON RecipeType）。
- 升级槽 API 推广；动画 P5。
