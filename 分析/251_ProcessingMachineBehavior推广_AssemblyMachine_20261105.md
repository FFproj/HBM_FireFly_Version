# 251 ProcessingMachineBehavior 推广：AssemblyMachine

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；`behavior.processing` 8/68 → **9/68**
- 关联：CMD-2026-11-05-268、接续卡 24 §3

---

## 1. 选型

AssemblyMachine 是标准 FE → 进度 → 结算，但旧进度是 `double`：
`progress += 1 + SPEED/3 + OVERDRIVE`。基类进度是 `int`，直接截断会丢失 1/3 增量。

**方案：3× 定点**
- 内部 `duration = recipe.duration() * 3`；
- `workPerTick = 3 + SPEED + 3*OVERDRIVE`（等于 `3 × speedMultiplier`，整数精确）；
- 菜单/渲染/状态行通过覆写 `progress()`、`duration()`、`guiProgress()`、
  `guiDuration()`、`statusLines()` 换算回显示值。

这样 tick 数与旧 double 实现逐 tick 等价，且不改核心基类。

## 2. 映射

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | 1 |
| `energyPerTick` | `activeUsage`（`recipe.power * powerMultiplier`，POWER/SPEED/OVERDRIVE 原公式） |
| `workPerTick` | `3 + min(3,SPEED) + 3*min(3,OVERDRIVE)` |
| `canProcess` | 刷新配方、自动选型、`matches(candidate)`；设置 `duration*3` 与 `activeUsage`；失败记录 `lastFailure`（NO_RECIPE / MISSING_INPUT） |
| `canOutput` | `canFitOutputs(recipe)`（物品槽 + 输出罐） |
| `finishProcess` | `consume(recipe)` + `produce(recipe)` |
| `resetProgressOnNoEnergy` | 默认 `false`：旧实现断电**保留**进度（缺料仍归零） |
| `redstonePaused` | `false` |
| `serverTick` | pre-super：dirty flush、`refreshRecipes`、电池放电（1M FE/t）；post-super：dirty flush |

状态：旧 `int status` 与基类 `MachineStatus status()` 冲突，改名 `assemblyStatus()`；
映射 WORKING→1、NO_ENERGY→4、NO_OUTPUT_SPACE→3、NO_INPUT→`lastFailure`（0/2）。

菜单 1 行：`behavior.status()` → `behavior.assemblyStatus()`。

NBT：`super.save/load`（`processing`，内部 3×）+ 旧 root `progress`（double 显示值）/
`status`/`autoRecipe`/`recipe` 双写；旧存档无 `processing` 时 `progress*3` 恢复。

## 3. 行为差异

| 项 | 旧 | 新 |
|---|---|---|
| 进度精度 | double（1/3 增量） | 3× 定点，逐 tick 等价 |
| 断电 | 保留进度 | 保留（默认 `resetProgressOnNoEnergy=false`） |
| 缺料/无配方/输出满 | 归零 | 相同（基类 canProcess/canOutput 失败归零） |
| 状态显示 | 自定义 int | `assemblyStatus()` 派生，值不变 |
| 看向 overlay | 无 | 新增（进度按显示比例） |
| `setChanged` | 变化时 | 基类每 tick 额外一次（无功能影响） |

## 4. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_assembly_machine.sh` | PASS 13/13（自动配方、乱序输入、NO_ENERGY、SPEED III、流体输入/输出、线缆、菜单） |
| `smoke_processing_batch.sh` | PASS |
| `smoke_r4_processing.sh` | PASS |
| `smoke_shredder.sh` | PASS |
| `smoke_a4_processing.sh` | PASS |
| `smoke_a4_mixer.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` **9/68**，`status.semantic` 7 → 8/278 |

顺带修正 `smoke_assembly_machine` 的输入罐探针：空罐 NBT 输出为
`Found no elements matching behavior.in`，原正则只匹配 `No such element`，已补上。

## 5. 结论与下一步

九台机器完成迁移，全部 0 核心改动。下一批：

1. **ChemicalPlant / ChemicalFactory**（各有冒烟，先评估配方目录/多产物复杂度）；
2. 剩余 FE 处理机逐一评估；
3. Electrolyser 需要“每 tick 多周期”钩子；Hydrotreater 需要“整次结算”语义；
4. 热驱动机器（Coker/FurnaceSteel/FurnaceIron）需要“无 FE 进度源”扩展。

## 6. 仍待游戏内验证

- AssemblyMachine 环形/双臂动画、配方目录面板、进度条；
- 断电/缺料/输出满状态提示；
- 旧存档（double 进度）重进后的进度保持。
