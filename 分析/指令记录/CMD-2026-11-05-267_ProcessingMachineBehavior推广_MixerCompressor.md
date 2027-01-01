# CMD-2026-11-05-267 ProcessingMachineBehavior 推广：Mixer + Compressor

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；8 项回归 + gate + audit PASS；`behavior.processing` 6/68 → **8/68**
- 关联：`分析/250`、接续卡 23 §3

## 1. 选型调整

原计划 Electrolyser + Hydrotreater，复核后均**不适合**基类：

- **Electrolyser**：`cycles = 1 + overdrive*2` 内循环，单 tick 多次扣电/推进度，基类一次
  canProcess 无法表达部分周期边界；
- **Hydrotreater**：无进度条，每 2 tick 整次结算，映射到 duration=1 需用 gameTime 奇偶伪装。

改为 **Mixer + Compressor**（均有/新增产出冒烟）。

## 2. 动作

### MixerBehavior

改为 `extends ProcessingMachineBehavior implements MachineRenderStateSource`：

- 保留配方变体选择、`selectedRecipeId`/`recipeIndex`、两罐绑定、`applyBound`；
- `canProcess` 顶部计算自定义 SPEED/POWER/OVERDRIVE 公式（上限仍 3/3/6），
  `setDuration(recipe.duration/(over+1))`；旧 canProcess 的全部前置条件（能量/液量/输出/固体）
  保留在同一位置，保持 side effect 顺序；
- `finishProcess` = `complete(recipe, bound)`；`resetProgressOnNoEnergy=true`；`redstonePaused=false`；
- `cycleRecipe()` 改用 `resetProgress()`；
- NBT：`super.save/load` + 旧 `in0`/`in1`/`out`/`progress`/`recipe`/`recipe_id` 双读写。

### CompressorBehavior

改为 `extends ProcessingMachineBehavior implements MachineRenderStateSource`：

- `canProcess` 调 `applyUpgrades` 设置 duration/power，并保留旧的严格能量判断
  `energy <= powerRequirement`；匹配配方、检查输入液量与输出容量；
- `finishProcess` 扣输入罐、写输出罐；
- `resetProgressOnNoEnergy=true`；`redstonePaused=false`；
- `serverTick` pre-super：电池放电、identifier、`input.setPressure`、`setupOutput`；
- `setCompression` 改用 `resetProgress()`；`processTime()`/`powerRequirement()`/`isRunning()` 保留；
- NBT：`super.save/load` + 旧 `inputTank`/`outputTank`/`compression`/`progress`/`side_*` 双读写。

### 顺带修复

Compressor 输入罐耗尽后释放类型，旧 `setupOutput` 会用空输入把输出罐清空。现在
`input.getFluid()==null` 时直接返回，保留已产出流体。

## 3. 冒烟

`smoke_render_state.sh` 新增 Compressor 产出探针：

- 注入 `inputTank=petroleum 2000`（compression 0）+ 电池；
- 等待 5 s；
- 断言 `behavior.outputTank` 为 `hbm1201resource:petroleum` 且 Amount>0；
- 断言 `outputTank_type` 为 petroleum、`outputTank_p=1s`。

## 4. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_a4_mixer.sh` | PASS |
| `smoke_render_state.sh` | PASS（含新产出探针） |
| `smoke_processing_batch.sh` | PASS |
| `smoke_r4_processing.sh` | PASS |
| `smoke_shredder.sh` | PASS |
| `smoke_a4_processing.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；Processing **8/68**，semantic 7/278 |

核心未改，未重跑 resource/nuclear/addon 完整链；冒烟已实际构建 machine 模块。

## 5. 下一步

AssemblyMachine（有冒烟，配方/蓝图复杂，先评估）→ ChemicalPlant/ChemicalFactory。
Electrolyser/Hydrotreater 暂缓；热驱动机器需“无 FE 进度源”扩展。

## 6. 仍待游戏内验证

- Mixer 罐体填充/输出颜色、配方切换按钮、进度条；
- Compressor 压力显示、压缩档位按钮、输出罐；
- 断电/输出满提示；
- 旧存档重进后的进度/罐量保留。
