# machine_fraction_tower 与老版差异

- 状态：✅ 功能完成（2026-10-24，待用户测试）
- 老版类：`MachineFractionTower` / `TileEntityMachineFractionTower`
- 老版源码：`_old-hbm-src/.../tileentity/machine/oil/TileEntityMachineFractionTower.java`、`blocks/machine/MachineFractionTower.java`、`inventory/recipes/FractionRecipes.java`
- 相关分析 / 指令：`分析/指令记录/CMD-2026-10-24-040_分馏塔实现.md`、`分析/96_分馏塔审计.md`、`分析/家族批次/石油加工家族.md`
- 本模组实现：`FractionTowerBehavior`、`FractionRecipe`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 运行模式 | 无 FE；每 10 tick 分馏 100 mB | 同 | 同 |
| 垂直叠加 | `y+3` 另一座塔：类型同步、油上送、产物下送 | 同 | 同 |
| 输入类型切换 | 底层用识别器右键；上层提示只能在底层改 | 同（`onFluidIdentifier`） | 同 |
| GUI | 无 | 无 | 同 |
| 物品栏 | 无 | 无 | 同 |
| 升级 | 无 | 无 | 同 |
| 污染/副产物 | 无 | 无 | 同 |

## 2. 数值

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 输入罐 | HEAVYOIL 4,000 mB | 同（可识别器改类型） | 同 |
| 输出罐 | BITUMEN / SMEAR 各 4,000 mB | 同 | 同 |
| 处理量 | 100 mB / 10 tick | JSON `inputAmount` 默认 100；周期 10 | 同 |
| 输出比例 | 由 FractionRecipes 决定 | JSON outputs | 同 |
| FE | 无 | 无（PASSIVE） | 同 |

## 3. 接口 / 端口 / 槽位

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 槽位 | 无 | 无 | 同 |
| 流体端口 | flare 4 面（0,0,±1 / ±1,0,0） | `MachinePorts` 4 格；切片 part；`fluid_configurator` 可按面 NONE/INPUT/OUTPUT/BOTH（NBT `side_*`） | 新增配置；HBM 网按端口两面合并 |
| 输入/输出 | 输入罐接收、两输出罐发送 | 同 | 同 |
| 压力 | 0 | 0 | 同 |
| 堆叠 | 每 3 格一座 | 3×3×3 切片；`above(3)` | 同 |

## 4. GUI

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| GUI | 无 | 无 | 同 |
| 信息显示 | `ILookOverlay` 面板显示三罐 | 看向 master/part 时 **action bar** 显示 `-> 输入 / <- 输出1 / <- 输出2`（每 10 tick 射线） | 面板 vs action bar；如需面板再做客户端包同步 |

## 5. 渲染 / 动画 / 音效 / 粒子

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 模型 | OBJ 3 格高 | 静态 OBJ + 切片 | 同 |
| 可动件 | 无 | 无 | 同 |
| 粒子/烟/火焰 | 无 | 无 | 同 |
| 音效 | 无 | 无 | 同 |

## 6. 配方 / 数据

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 来源 | `FractionRecipes` 代码表 | `hbm1201machine:fraction` JSON | D25 |
| 数量 | 19 | 19 | 同 |
| 生成器 | — | `gen_fraction_recipes.mjs` → TSV | 新增 |

## 7. 已知问题 / 未实现

- 无 GUI；HUD 用 action bar（每 10 tick 刷新），不是老版面板块。
- 底层识别器改类型会清空输入罐（老版 `setTankType` 语义）。
- 没有配方时不清空输出罐类型（老版会设 NONE），更安全但显示可能保留旧类型。
- 堆叠类型同步会清空上层类型不一致的罐（老版行为）。
- 世界内堆叠/传输尚未自动验收。
- `fraction_spacer`（分馏塔分隔器）：老版是 1 格高、3×3 footprint 的装饰方块，`TileEntitySpacer.canUpdate=false`，无罐/端口；手册说明“各段分馏塔之间可使用分隔器分隔”。它放在两塔之间（占用 `y+3` 的合并检查格）会让下方塔找不到另一座塔，从而**断开油上送/产物下送**，属于“堆叠断开器/视觉分隔件”，不是加工机器。本模组已把它注册为 PASSIVE 骨架方块（模型/切片存在、无 Behavior）；放在 `y+3` 同样会自然断开堆叠。

## 8. 后续

- 分馏塔 overlay/JEI 配方。
- 精炼厂/加氢处理等下游。
