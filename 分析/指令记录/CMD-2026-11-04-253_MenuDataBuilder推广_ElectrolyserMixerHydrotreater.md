# CMD-2026-11-04-253 对齐批次 2d：MenuDataBuilder 推广（Electrolyser / Mixer / Hydrotreater）

- 日期：2026-11-04
- 状态：✅ 完成；dev_gate + 三个冒烟（含菜单探针）PASS
- 关联：CMD-250/251/252、接续卡 17 §7

## 1. 动作

| 菜单 | 迁移内容 |
|---|---|
| `ElectrolyserMenu` | 16 槽：energy、input、input fluid、output1/2（量+流体）、progress、duration、usage、running |
| `MixerMenu` | 18 槽：energy、两组输入（量+流体）、输出（量+流体）、progress、duration、usage、running、recipe index/count |
| `HydrotreaterMenu` | 15 槽：energy、oil/hydrogen/out1/out2（量）、四个流体 id、running |
| 冒烟 | 三个脚本各加 `/hbm gui probe` 断言 |

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `dev_gate.sh` | PASS |
| `smoke_electrolyser.sh` | PASS；探针 `data=16`，usage=10000、duration=20、output1=1600（探测时输入罐已耗尽，故断言产物而非运行标志） |
| `smoke_a4_mixer.sh` | PASS；探针 `in1=3500, recipes=4, index=0` |
| `smoke_hydrotreater.sh` | PASS；探针 `data=15`，oil>0、running=1 |
| `audit_api_alignment.mjs --check` | PASS；`menu.dataBuilder` 6/46 → **9/46** |

## 3. 注意

电解槽的水在 5 秒窗口内被完全消耗，探针时 input=0、running=0；断言改为检查产物（output1>0）、
usage 与 duration，避免时序脆弱。其余两个菜单的探针仍检查输入量与运行状态。

## 4. 下一步

继续迁移其余有冒烟覆盖的菜单（`MicrowaveMenu`、`AutocrafterMenu`、`FunnelMenu`、
`ChemicalFactoryMenu`、`ChemicalPlantMenu`、`CondenserMenu` 等），或转做
`MachineAutoOutput` / `MachineItemInteractions`。
