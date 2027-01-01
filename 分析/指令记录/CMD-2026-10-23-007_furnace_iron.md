# CMD-2026-10-23-007 furnace_iron 首台正式机器

- 状态：✅ 完成；待用户 runClient 测试
- 时间：2026-10-23

## 指令原文
> 可以做好留档

## 理解 / 范围
- 按上一轮建议实现 `furnace_iron` 垂直切片，并保留日志/报告/审计。
- 不写 furnace_steel/电弧炉，不做其它机器。

## 实际动作
- `FurnaceIronBehavior`：5 槽、固体燃料系数、160 tick、speed 升级、原版熔炼、NBT、ITEM_HANDLER。
- `FurnaceIronMenu` + `FurnaceIronScreen`：老 `gui_furnace_iron.png` 坐标。
- `ModMenus.FURNACE_IRON`、`ClientSetupEvents` 屏幕、`CommonSetupEvents` 行为注册。
- `MachineRegistry`：`furnace_iron` 改 `PASSIVE`（无 FE）。
- 32 个 `minecraft:smelting` JSON（HBM 矿 + 深板岩变种），生成器 `gen_furnace_recipes.mjs`。
- 审计 `audit_furnace_iron.sh` → `audit/furnace_iron.tsv` → `分析/59`。

## 结果 / 证据
- 构建：`furnace-iron-compile/resource-publish/machine-publish/nuclear-compile` ✅。
- 客户端 BUILD SUCCESSFUL，缺失资源 0；服务器 `Done (7.511s)`，配方解析 0 错误。
- devmonitor：byException=0、findings=0、neverFired=0。
- 审计 FAIL=0；完成报告 `分析/60`。

## 用户测试点
- 放 `furnace_iron`，输入 `ore_uranium` + 煤 → `ingot_uranium`。
- 进度/火焰/燃烧条；speed 升级 133/106/80 tick。
- shift-click 路由、重载存档。

## 遗留 / 下一步
- furnace_steel（IHeatSource、3 路并行）、电弧炉。
- 粒子/火声、effect/power 升级、JEI、gneiss_lithium 配方。
