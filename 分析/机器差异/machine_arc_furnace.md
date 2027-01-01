# machine_arc_furnace 与老版差异

- 状态：◐ solid mode 首版；液态模式未做
- 老版类：`BlockMachineArcFurnaceLarge` / `TileEntityMachineArcFurnaceLarge`
- 老版源码：`_old-hbm-src/.../blocks/machine/MachineArcFurnaceLarge.java`、`.../tileentity/machine/TileEntityMachineArcFurnaceLarge.java`、`.../inventory/recipes/ArcFurnaceRecipes.java`
- 相关分析 / 指令：`分析/66`、`68`、`71`、`77`；CMD-2026-10-23-012/013/014/019
- 本模组实现：`ArcFurnaceBehavior`、`ArcFurnaceMenu`、`ArcFurnaceScreen`、`ArcFurnaceRecipe`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| solid / liquid 模式 | 两种模式；`liquidMode` 切换 | 仅 solid | 液态/浇铸/流体输出未做 |
| 批次语义 | 一次 `process()` 把 5-24 所有有效输入槽**整堆**转成产物 | 每次只处理一个槽的 1 个物品 | 简化；导致相同配方每物品耗能差异 |
| 输入队列 | 25-29 是**输入队列**，`loadIngredients()` 自动并入 5-24 | 25-29 是**输出槽** | 槽位语义不同；老版没有专门输出槽，产物写回输入槽 5-24 |
| 输入上限 | `getMaxInputSize()`：速度升级 0/1/2/3 → 1/4/8/16 | 每槽 64 | 未移植 |
| 盖子（lid） | 开关盖动画；开盖/关盖期间不加工；`progress` 重置 | 无盖 | 动画/状态未做 |
| 操作间隔 | 完成一次后 `delay = 120/(upgrade*0.5+1)` tick | 无间隔，连续加工 | 未移植 |
| 污染 | 每次完成 `SOOT +10` | 无 | 污染系统未移植 |
| 升级 | `UpgradeManager`，槽 4；SPEED 影响耗能/时长/间隔 | 仅 SPEED 等级 0-3 | 其他升级未接 |
| 电极 | 0-2，`process()` 每个电极扣 1 耐久；耗尽变 burnt | 相同，每完成一次扣 1 | 批量语义不同（见上） |
| 电池 | 槽 3，`chargeTEFromItems` | 槽 3，10k FE/t 放电 | 同位置 |

## 2. 数值

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 耗能 | `1000 * 5^speed` FE/t | 同 | 已修复：此前 CONSUMER 的 `maxExtract=0` 导致内部扣能无效 |
| 时长 | `400 / (2*speed+1)` tick | 同 | |
| 一次操作总耗能 | `耗能 * 时长`，按整批 | `耗能 * 时长`，按 1 个物品 | 大批量时本模组耗能更高 |
| 容量 | `maxPower = 2,500,000` | 2,500,000 | 同 |
| 输入速率 | 老版网络端口不限 | 100,000 FE/t | 我方 MachineDef 设定 |
| 液态容量 | `maxLiquid = 128 块` 材料 | 无 | 液态未做 |

## 3. 接口 / 端口 / 槽位

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 槽位 | 0-2 电极、3 电池、4 升级、5-24 输入、25-29 队列 | 0-2 电极、3 电池、4 升级、5-24 输入、25-29 输出 | 队列 vs 输出 |
| 自动化可访问 | 0-2、5-29（全部六面） | 0-2、5-24 插入；25-29 抽取（全部六面） | 老版可插 25-29、可从空输入槽抽取等怪癖未复刻 |
| 壳体代理 | extra 端口格才有 `inventory().power()`，普通 dummy 无 TE | 物品仅在核心 + 6 端口格；能量仅在 6 端口格 | 已按 `分析/77` 对齐 |
| 端口 | 6 格：`(1,0,2)`, `(-1,0,2)` SOUTH；`(2,0,1)`, `(2,0,-1)` EAST；`(-2,0,1)`, `(-2,0,-1)` WEST | 同 | 已补全 |

## 4. GUI

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 贴图 | `gui_arc_furnace.png` | 同（移植） | |
| 电极图标 | fresh / used / depleted 三态 | 无三态图标 | 待补 |
| 进度/盖子 | 进度 + 盖子状态 | 进度 | 无盖子状态 |
| 模式按钮 | liquid mode 切换 | 无 | 液态未做 |

## 5. 渲染 / 动画 / 音效 / 粒子

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 模型 | OBJ，含盖子部件 | OBJ 静态整块 | P5 拆件 |
| 盖子动画 | 有 | 无 | P5 |
| 浇铸流/粒子 | 有 | 无 | 液态未做 |
| 音效 | 升级插入音等 | 无 | 后续 |
| 电弧/火焰粒子 | 有 | 无 | 后续 |

## 6. 配方 / 数据

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 来源 | `ArcFurnaceRecipes` 代码表 | datapack JSON（`data/hbm1201machine/recipes/arc_furnace_*.json`） | D25 |
| 数量 | `registerDefaults` + 基岩矿变体，数量多 | 29 条（矿石/深板岩矿） | 覆盖子集 |
| 流体输出 | 每条配方可带 `fluidOutput` | 未建模 | 液态未做 |
| 副产物/概率 | 老版固态产物可多倍 | JSON 支持 count | 未逐条核对 |

## 7. 已知问题 / 未实现

- **已修复**：`CONSUMER` 机器 `maxExtract=0`，原先 `MachineHost.extractEnergyLong` 走 Forge 抽取被拒，导致电弧炉/电加热器/水泵“工作不耗 FE”。现改为 `EnergyStorage64.consumeEnergyInternal`（内部耗能绕过外部抽取上限）。
- 未实现：液态模式、浇铸、lid、操作间隔、污染、输入上限、输入队列、三态电极图标、动画/粒子/音效。
- 配方覆盖未与老版逐条对齐。

## 8. 后续

1. 补液态模式与浇铸（依赖流体/铸造系统）。
2. 补 lid/操作间隔/污染（可先做逻辑，动画 P5）。
3. 决定是否改成老版“输入队列 + 产物写回输入槽”的槽位语义；当前输出槽方案更直观，但属于有意偏离。
4. 对照 `ArcFurnaceRecipes` 补全配方表。
