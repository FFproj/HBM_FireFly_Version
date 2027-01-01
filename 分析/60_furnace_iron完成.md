# 60 furnace_iron 首台正式机器完成

> 2026-10-23。按 `CMD-2026-10-23-007` 实现第一台正式 HBM 机器。
> 老源码：`TileEntityFurnaceIron`、`ContainerFurnaceIron`、`GUIFurnaceIron`、`ModuleBurnTime`、`SmeltingRecipes`。

## 1. 完成内容

### 机器行为

`FurnaceIronBehavior`：

- 槽位：输入 0、燃料 1–2、输出 3、升级 4。
- 固体燃料：`ForgeHooks.getBurnTime` + 老燃烧系数：
  - 褐煤/煤 1.25×，焦炭 1.5×，solid/rocket/balefire 2×。
- 处理时间：老公式 `160 - (160/2)*speedLevel/3`（0/1/2/3 级 → 160/133/106/80 tick）。
- 配方：`RecipeType.SMELTING`（原版熔炼），每次输入变化重置进度并缓存结果。
- 输出：同物品合并、满槽停止；燃料只在真正熔炼时消耗。
- 物品栏：5 槽 `ItemStackHandler`，暴露 Forge `ITEM_HANDLER`。
- NBT：燃料/进度/物品栏持久化。
- 角色：`furnace_iron` 从 `CONSUMER` 改为 `PASSIVE`（本机不用 FE）。

### GUI

- `FurnaceIronMenu`：老坐标（输入 53,17；燃料 53/71,53；输出 125,35；升级 17,35；玩家栏 84/142）。
- `FurnaceIronScreen`：老 `gui_furnace_iron.png`；进度条 (53,36) 70×5、燃烧条 (53,45)、火焰图标 (70,16)。
- tooltip：进度百分比、剩余燃烧秒数。
- shift-click：升级→升级槽、燃料→燃料槽、其它→输入槽；输出→玩家栏。

### 配方

- 生成 32 个 `minecraft:smelting` JSON（含 9 个深板岩矿变种）：
  - 铀/钍/钛/铜/钨/铅/铍/钚/钴/锶矿 → 对应锭；
  - 铝矿 → `chunk_ore_cryolite`（老版行为）；
  - gneiss 铁/金 → 原版铁锭/金锭；
  - 深板岩变种同结果。
- 生成器：`hbm_work/gen/gen_furnace_recipes.mjs`；明细 `hbm_work/ports/furnace_iron_recipes.tsv`。
- 未加：`ore_gneiss_lithium`（老结果 `ModItems.lithium` 当前未注册）。

## 2. 验证

- `furnace-iron-compile.log`、`furnace-iron-resource-publish.log`、`furnace-iron-machine-publish.log`、`furnace-iron-nuclear-compile.log` ✅
- 客户端冒烟 `furnace-iron-client-smoke.log` BUILD SUCCESSFUL；资源缺失 0。
- 专用服务器 `furnace-iron-server-smoke.log` `Done (7.511s)`；配方解析错误 0。
- devmonitor：`byException=0`、`findings=0`、`neverFired=0`。
- 审计 `hbm_work/gen/audit_furnace_iron.sh` → `hbm_work/audit/furnace_iron.tsv` → `分析/59_furnace_iron审计.md`，FAIL=0。

## 3. 你可以测试的内容

1. 创造模式拿 `furnace_iron`，放置后右键打开老 GUI。
2. 输入槽放 `ore_uranium`（或深板岩/其它矿），燃料槽放煤/木炭。
3. 观察：
   - 火焰图标出现；
   - 进度条增长，约 8 秒（160 tick）后输出 `ingot_uranium`；
   - 燃烧条按煤的燃烧时间下降。
4. 升级槽放 `upgrade_speed_1/2/3`，处理时间应变为 133/106/80 tick。
5. shift-click 检查输入/燃料/升级/输出路由。
6. 拆掉/重进游戏，检查燃料/进度/物品栏保存。

## 4. 已知限制

- 未实现老版烟/火焰粒子与火声（功能优先；后续可补）。
- 只实现 speed 升级；effect/power 升级暂无消费者。
- 无红石控制、自动输出、漏斗/管道自动输入之外的逻辑。
- 无 JEI/REI 配方页。
- `ore_gneiss_lithium` 暂无熔炼配方（缺 `lithium` 物品）。
- 配方是逐 item JSON，未用 `forge:ores` tag；后续可合并。

## 5. 下一步

- `furnace_steel`：下方 `IHeatSource` 拉热、3 路并行、bonus 机制。
- 电弧炉：FE + 自定义配方类型。
- 升级槽/升级 API 推广到其它机器；power/effect 升级生效。
- 补烟/火粒子与火声。
