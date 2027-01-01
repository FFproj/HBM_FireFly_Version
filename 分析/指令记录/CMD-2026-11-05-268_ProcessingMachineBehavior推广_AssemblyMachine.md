# CMD-2026-11-05-268 ProcessingMachineBehavior 推广：AssemblyMachine

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；8 项回归 + gate + audit PASS；`behavior.processing` 8/68 → **9/68**
- 关联：`分析/251`、接续卡 24 §3

## 1. 动作

`AssemblyMachineBehavior` 改为 `extends ProcessingMachineBehavior implements MachineRenderStateSource`。

旧进度是 `double`（`+= 1 + SPEED/3 + OVERDRIVE`），为保持逐 tick 等价，采用 **3× 定点**：

- `setDuration(recipe.duration() * 3)`；
- `workPerTick = 3 + min(3,SPEED) + 3*min(3,OVERDRIVE)`；
- 覆写 `progress()` / `duration()` / `guiProgress()` / `guiDuration()` / `statusLines()`
  换算回显示值。

其他：

- `energyPerTick` 返回 `activeUsage`（`recipe.power * powerMultiplier`）；
- `canProcess`：刷新配方、自动选型、`matches`，失败记录 `lastFailure`；
- `canOutput`：`canFitOutputs`；`finishProcess`：`consume` + `produce`；
- 断电保留进度（默认 `resetProgressOnNoEnergy=false`）；`redstonePaused=false`；
- `serverTick` pre-super：dirty flush、`refreshRecipes`、电池放电（1M FE/t）；
- 旧 `int status()` 改名 `assemblyStatus()`，菜单 1 行适配；
- NBT：`super.save/load`（内部 3×）+ 旧 root `progress`（double 显示值）/`status`/
  `autoRecipe`/`recipe` 双写双读；旧存档 `progress*3` 恢复。

顺带修正 `smoke_assembly_machine.sh` 输入罐探针的空罐匹配正则。

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_assembly_machine.sh` | PASS 13/13 |
| `smoke_processing_batch.sh` | PASS |
| `smoke_r4_processing.sh` | PASS |
| `smoke_shredder.sh` | PASS |
| `smoke_a4_processing.sh` | PASS |
| `smoke_a4_mixer.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；Processing **9/68**，semantic 8/278 |

核心未改，未重跑 resource/nuclear/addon 完整链；冒烟已实际构建 machine 模块。

## 3. 行为差异

- 进度按 3× 定点存储，显示换算回旧比例，tick 数等价。
- 断电保留进度、缺料/输出满归零，与旧一致。
- 菜单状态码值不变；新增看向 overlay 状态。
- `setChanged` 每 tick 额外一次，无功能影响。

## 4. 下一步

ChemicalPlant / ChemicalFactory（先评估）；Electrolyser/Hydrotreater 暂缓；
热驱动机器需“无 FE 进度源”扩展。

## 5. 仍待游戏内验证

- 环形/双臂动画、配方目录面板、进度条；
- 断电/缺料/输出满提示；
- 旧存档（double 进度）重进后的进度保持。
