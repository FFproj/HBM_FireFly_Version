# CMD-2026-11-04-255 对齐批次 2f：MenuDataBuilder 推广（ChemicalFactory / ChemicalPlant / ArcWelder）

- 日期：2026-11-04
- 状态：✅ 完成；dev_gate + 三个冒烟（含菜单探针）PASS
- 关联：CMD-250…254、接续卡 17 §7

## 1. 动作

| 菜单 | 迁移内容 |
|---|---|
| `ChemicalFactoryMenu` | 74 槽：energy、4 模块 × 5（progress/duration/running/recipeIndex/recipeCount）、4×3 输入罐（量+流体）、4×3 输出罐（量+流体）、water/lps 各 2 |
| `ChemicalPlantMenu` | 28 槽：energy、3 输入罐 ×3（amount long + fluid）、3 输出罐 ×3、progress/usage（long）、duration/running/recipeIndex/recipeCount |
| `ArcWelderMenu` | 10 槽：power/consumption（long）、progress/processTime、fluid/amount/status/recipeCount |
| 冒烟 | 三个脚本各加 `/hbm gui probe` 断言 |

注：原计划的 `CondenserMenu` 不存在——冷凝器是 GUI-less 机器（仅看向状态），改为 `ArcWelderMenu`
（`smoke_processing_batch` 已覆盖）。

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `dev_gate.sh` | PASS |
| `smoke_a4_chemfactory.sh` | PASS；`energy=3866750, lps=4000` |
| `smoke_a4_chemplant.sh` | PASS；`energy=977600, recipes=29` |
| `smoke_processing_batch.sh` | PASS；`ArcWelderMenu power=1251000, recipes=6`（另有 microwave/autocrafter） |
| `audit_api_alignment.mjs --check` | PASS；`menu.dataBuilder` 12/46 → **15/46** |

## 3. 注意

两个化工探针最初断言输入罐水量，但探测时水已被完全消耗（0）；改为稳定值：化工厂用 lps 罐
（4000），化工厂/车间用 recipeCount（29）。数据槽布局与原手写实现逐位一致（74/28/10）。

## 4. 下一步

继续剩余菜单（`FurnaceSteelMenu`、`ElectricPressMenu`、`CompressorMenu`、`BatteryMenu`、
`GasTurbineMenu`、`DieselMenu`、`CombustionEngineMenu`、`SteamEngineMenu` 等），或转做
`MachineAutoOutput` / `MachineItemInteractions`。
