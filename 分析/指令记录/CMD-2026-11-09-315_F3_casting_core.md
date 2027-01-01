# CMD-2026-11-09-315 F3：铸造方块接入 core FoundryCastingBase

- 日期：2026-11-09
- 提交：未提交（工作区）
- 状态：✅ 已实现；core 34/34、foundry 30/30、全量回归 PASS
- 关联：`分析/288`、`分析/289`、`分析/290`、`分析/291`、接续卡 57 §2.6

## 1. 指令

> 继续 F3：basin/mold 铸造方块继承 core `FoundryCastingBase`（槽/cooloff/铲/螺丝刀/break/
> 自动化），保留 6 条方块配方，扩展 smoke。

## 2. 实际动作

1. core `FoundryCastingBase`：`automationView()` 返回 `SidedItemHandler`，新增 `markChanged()`。
2. `FoundryCastingBehavior` 重写为 `extends FoundryCastingBase`：
   - 模具钩子由 resource `MoldItem` 实现（`large/cost/accepts/output`）；
   - 浇注/流动委托 core（`standardCheck/standardAdd`），UP-only pour；
   - `serverTick` 调 `castingTick()`，有变化才 `setChanged`；保留满液面 smoke 粒子；
   - 交互：取成品 → 装模具（尺寸校验/反馈）→ 铲子取熔融；潜行空手取模具；
   - 破坏：`onBroken` 掉 scrap，槽内物品由 `MachineBlock.playerDestroy` 统一掉落；
   - 渲染/状态行沿用旧逻辑（材料/容量/进度条/模具/冷却）。
3. core 自检新增 `cast.automationOutputOnly`、`cast.breakScrap`。
4. `smoke_foundry.sh` 新增“铲子清空铸造缓冲”。

## 3. 结果

- `smoke_foundry_core.sh` **34/34 PASS**。
- `smoke_foundry.sh` **30/30 PASS**。
- `smoke_foundry_recipes.sh` 14/14；`dev_gate` PASS。
- 力场/雷达 API/雷达/传送器 0 failure；client-render PASS（62 descriptors）。
- core publish + 清 fg.deobf + machine/nuclear/addon 编译 PASS。

## 4. 未做

- 螺丝刀取模具（当前潜行+空手）；世界内漏斗自动化测试（core 自检覆盖）。
- 坩埚（F4）与链铸机（F5）。
- 未提交 git。
