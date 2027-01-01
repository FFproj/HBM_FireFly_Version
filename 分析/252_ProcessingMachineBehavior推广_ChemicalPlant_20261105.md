# 252 ProcessingMachineBehavior 推广：ChemicalPlant

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；`behavior.processing` 9/68 → **10/68**
- 关联：CMD-2026-11-05-269、接续卡 25 §3

---

## 1. 选型

| 机器 | 结论 | 原因 |
|---|---|---|
| **ChemicalPlant** | ✅ 迁移 | 单模块：3 物品输入 / 3 流体输入 → 3 物品输出 / 3 流体输出；double 进度同 AssemblyMachine |
| ChemicalFactory | ❌ 暂缓 | `modules[]` 多模块并行，各自独立 progress/recipe，基类单进度无法承载 |

ChemicalPlant 的旧进度为 `double`，`+= 1 + SPEED/3 + OVERDRIVE`；沿用 AssemblyMachine 的
**3× 定点**方案保证逐 tick 等价。

## 2. 映射

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | 3（构造器 `setDuration(3)`） |
| `energyPerTick` | `activeUsage`（`recipe.power * powerMultiplier`，原公式） |
| `workPerTick` | `3 + min(3,SPEED) + 3*min(3,OVERDRIVE)` |
| `canProcess` | 自动选型失效重置 → `ensureRecipe` → `matchInputs`；设置 `duration*3` 与 `activeUsage`，缓存 `Match` |
| `canOutput` | `canFitOutputs`（物品槽 + 3 个输出罐） |
| `finishProcess` | `consumeInputs(recipe, match)` + `produceOutputs(recipe)` |
| `resetProgressOnNoEnergy` | **true**（旧实现断电归零，与 AssemblyMachine 不同） |
| `redstonePaused` | `false` |
| `serverTick` | pre-super：dirty flush、`refreshRecipes`、电池放电；post-super：dirty flush |

显示换算：覆写 `progress()`、`duration()`、`guiProgress()`、`guiDuration()`、`statusLines()`。

`refreshRecipes` / `select` / `selectRecipe` / `selectAuto` 中所有直接写 `progress = 0` 改为
`resetProgress()`。`isRunning()` 改为 `status()==WORKING`；`renderWorking`/`renderFill` 同步。

NBT：`super.save/load`（`processing`，内部 3×）+ 旧 root `progress`（double 显示值）/
`autoRecipe`/`recipe`/6 个罐双写；旧存档无 `processing` 时 `progress*3` 恢复。

## 3. 行为差异

| 项 | 旧 | 新 |
|---|---|---|
| 进度精度 | double（1/3 增量） | 3× 定点，逐 tick 等价 |
| 断电 | 归零 | 归零（`resetProgressOnNoEnergy=true`） |
| 缺料/无配方/输出满 | 归零 | 相同 |
| 状态显示 | 仅 `running` | 新增看向 overlay；菜单 running 值不变 |
| `setChanged` | 变化时 | 基类每 tick 额外一次（无功能影响） |

## 4. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_a4_chemplant.sh` | PASS（coal+water→hydrogen、air→oxygen、xylene+phosgene→plastic、coltan 物品/流体输出、菜单） |
| `smoke_assembly_machine.sh` | PASS |
| `smoke_processing_batch.sh` | PASS |
| `smoke_r4_processing.sh` | PASS |
| `smoke_shredder.sh` | PASS |
| `smoke_a4_processing.sh` | PASS |
| `smoke_a4_mixer.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` **10/68**，`status.semantic` 9/278 |

## 5. 结论与下一步

十台机器完成迁移，全部 0 核心改动。剩余候选：

1. **ChemicalFactory**：多模块并行，需先评估是否值得新增“多进度模块”钩子；短期不迁移；
2. CatalyticReformer / Refinery / Cracker 等逐一评估；
3. Electrolyser（多周期）、Hydrotreater（整次结算）、热驱动机器继续暂缓；
4. Processing 轴接近“简单/中等 FE 处理机”的自然边界，可转向 **status 结构化/语义轴**
   或 **upgrade scanner 轴**。

## 6. 仍待游戏内验证

- ChemicalPlant 六个罐的填充/输出颜色、配方目录、进度条；
- 断电/缺料/输出满提示；
- 旧存档（double 进度）重进后的进度与罐量保留。
