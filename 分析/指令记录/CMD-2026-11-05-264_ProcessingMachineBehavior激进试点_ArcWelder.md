# CMD-2026-11-05-264 ProcessingMachineBehavior 激进试点：ArcWelder

- 日期：2026-11-05
- 状态：✅ 完成；无核心改动；6 项处理回归 + gate + audit PASS；`behavior.processing` 1/68 → **2/68**
- 关联：接续卡 20 §3、`分析/247`（评估）、`分析/246`（Shredder 试点）

## 1. 动作

`ArcWelderBehavior` 从 `implements MachineBehavior, MachineRenderStateSource` 改为
`extends ProcessingMachineBehavior implements MachineRenderStateSource`，按 `分析/247` §3
迁移，**不改配方、数值公式、状态码语义、菜单布局**：

- 基类接管 tick 主循环（红石 → canProcess → canOutput → 能量检查/扣除 → 进度 → 结算）；
- `canProcess` 每 tick 重算配方上下文：`processTime` → `setDuration`、`consumption`、
  `displayItem`，并记录缺料原因（NO_INPUT / IDLE / NO_FLUID）；
- `energyPerTick` 返回自定义 `consumption`；`upgrades` 使用默认 `Levels.NONE`，避免基类
  再乘倍率；
- `workPerTick = 1 + OVERDRIVE`；
- `resetProgressOnNoEnergy = true`（断电重置，复用 246 的钩子）；
- `redstonePaused = false`（老机器不响应红石）；
- `canOutput` 用 `activeRecipe` 检查输出槽（`OUTPUT_BLOCKED` → 基类 `NO_OUTPUT_SPACE`）；
- `finishProcess` = `consumeItems` + `produce`；
- 覆写 `serverTick`：pre-super 处理 dirty flush / 电池放电 / 罐类型 / 每 20 tick 配方计数，
  `super.serverTick`，post-super 在 `WORKING` 时播放焊接粒子；
- 删除旧主循环里的 `extractEnergyLong`，避免双重扣电；
- `int status()` 改名 `welderStatus()`（基类已有 `MachineStatus status()`）；
- `save/load`：调用 `super.save/load`（`processing` 标签），同时保留旧 root 键
  `inventory`/`t`/`progress`/`processTime`/`consumption`/`status`/`loadedRecipes`；旧存档
  无 `processing` 时读 root `progress`/`processTime`。

菜单仅 1 处：`ArcWelderMenu` 的 `behavior.status()` → `behavior.welderStatus()`。

**核心改动：0 行。** 未新增钩子，未复制基类主循环（远低于中止条件）。

## 2. 状态映射

| 基类 `MachineStatus` | 条件 | `welderStatus()` |
|---|---|---|
| `IDLE` | 无输入 | 0 IDLE |
| `NO_INPUT` | 有输入、无物品匹配 | 2 NO_RECIPE |
| `NO_FLUID` | 物品匹配、缺流体 | 3 NO_FLUID |
| `NO_OUTPUT_SPACE` | 输出槽阻塞 | 4 OUTPUT_BLOCKED |
| `NO_ENERGY` | 能量不足 | 5 NO_ENERGY |
| `WORKING` | 运行中 | 1 RUNNING |

NBT root `status` 仍写该整数，`smoke_processing_batch` 的读取方式不变。

## 3. 行为差异（有意/可接受）

| 项 | 旧 | 新 |
|---|---|---|
| 状态持久化 | root `status` int | root `status` 派生 + `processing.status`（枚举名） |
| 空槽状态行 | `IDLE` | `IDLE`（`missingInputStatus` 已区分空槽/无配方） |
| `setChanged` | 内容变化时 | 基类每 tick 额外调用一次（无功能影响） |
| 显示产物/粒子时序 | 主循环内 | post-super，条件同为 `WORKING` |
| 断电 | 进度归零 | 进度归零（`resetProgressOnNoEnergy`） |
| 重载 | root 进度/时长恢复 | 新存档优先 `processing`，旧存档读 root，等价 |

## 4. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_processing_batch.sh` | PASS（ArcWelder 状态 0/2/1、配方匹配、分堆、标签、明格线、序列化、菜单） |
| `smoke_r4_processing.sh` | PASS |
| `smoke_shredder.sh` | PASS（含断电重置探针） |
| `smoke_a4_processing.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` **2/68**，`status.semantic` 0 → 1/278 |

说明：`processTime`/`consumption` 的 SPEED/POWER/OVERDRIVE 公式逐字保留（仅移动计算位置），
数值等价由代码同一性保证；未新增逐级升级探针。

核心未改，故未重跑 resource/nuclear/addon 的完整链；各冒烟脚本已实际执行 `runServer`
构建（含 machine 模块编译）。

## 5. 结论

`ProcessingMachineBehavior` 可承载“自定义升级公式 + 自定义状态码 + 悬浮产物 + 粒子 + 流体配方
+ 旧 NBT”的高复杂度机器，且无需新增核心钩子。按 `分析/247` §9 进入中档推广
（ElectricPress/ArcFurnace 等标准 SPEED/POWER 公式机器），高档先评估。

## 6. 仍待游戏内验证

- ArcWelder GUI：整数状态提示、进度条、能量/流体槽；
- 悬浮产物显示与焊接粒子；
- 断电/缺流体/输出满的视觉反馈；
- 旧存档重进与退出重进后的进度/罐/物品保留。
