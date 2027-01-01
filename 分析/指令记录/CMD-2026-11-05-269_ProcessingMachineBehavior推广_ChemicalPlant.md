# CMD-2026-11-05-269 ProcessingMachineBehavior 推广：ChemicalPlant

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；9 项回归 + gate + audit PASS；`behavior.processing` 9/68 → **10/68**
- 关联：`分析/252`、接续卡 25 §3

## 1. 动作

`ChemicalPlantBehavior` 改为 `extends ProcessingMachineBehavior implements MachineRenderStateSource`。

与 AssemblyMachine 同构：旧 double 进度 `+= 1 + SPEED/3 + OVERDRIVE`，采用 **3× 定点**：

- `setDuration(recipe.duration() * 3)`；
- `workPerTick = 3 + min(3,SPEED) + 3*min(3,OVERDRIVE)`；
- 覆写 `progress()` / `duration()` / `guiProgress()` / `guiDuration()` / `statusLines()`
  换算回显示值。

其他：

- `energyPerTick` 返回 `activeUsage`（`recipe.power * powerMultiplier`）；
- `canProcess`：自动选型失效重置 → `ensureRecipe` → `matchInputs`，缓存 `Match`；
- `canOutput`：`canFitOutputs`；`finishProcess`：`consumeInputs` + `produceOutputs`；
- 断电归零（`resetProgressOnNoEnergy=true`）；`redstonePaused=false`；
- `serverTick` pre-super：dirty flush、`refreshRecipes`、电池放电；
- `refreshRecipes`/`select`/`selectRecipe`/`selectAuto` 的 `progress=0` 改为 `resetProgress()`；
- NBT：`super.save/load` + 旧 root `progress`（double）/`autoRecipe`/`recipe`/6 罐双写双读。

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_a4_chemplant.sh` | PASS（4 组配方 + 菜单） |
| `smoke_assembly_machine.sh` | PASS |
| `smoke_processing_batch.sh` | PASS |
| `smoke_r4_processing.sh` | PASS |
| `smoke_shredder.sh` | PASS |
| `smoke_a4_processing.sh` | PASS |
| `smoke_a4_mixer.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；Processing **10/68**，semantic 9/278 |

核心未改，未重跑 resource/nuclear/addon 完整链；冒烟已实际构建 machine 模块。

## 3. 选型说明

ChemicalFactory **暂缓**：`modules[]` 多模块并行，各自独立 progress/recipe，基类单进度无法承载。
Electrolyser/Hydrotreater/热驱动机器继续暂缓。

## 4. 下一步

评估剩余单进度 FE 处理机（CatalyticReformer/Refinery/Cracker 等）；化学厂多模块需要专门设计。
Processing 轴接近自然边界后，可转向 status 结构化/语义轴或 upgrade scanner 轴。

## 5. 仍待游戏内验证

- ChemicalPlant 六个罐的填充/输出颜色、配方目录、进度条；
- 断电/缺料/输出满提示；
- 旧存档（double 进度）重进后的进度与罐量保留。
