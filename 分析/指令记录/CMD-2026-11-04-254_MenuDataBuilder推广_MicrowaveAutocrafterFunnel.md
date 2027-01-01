# CMD-2026-11-04-254 对齐批次 2e：MenuDataBuilder 推广（Microwave / Autocrafter / Funnel）

- 日期：2026-11-04
- 状态：✅ 完成；dev_gate + 两个冒烟（含菜单探针）PASS
- 关联：CMD-250…253、接续卡 17 §7

## 1. 动作

| 菜单 | 迁移内容 |
|---|---|
| `MicrowaveMenu` | 4 槽：power（long）、time、speed |
| `AutocrafterMenu` | 4 槽：power（long）、recipe count、recipe index |
| `FunnelMenu` | 1 槽：mode |
| 冒烟 | `smoke_processing_batch` 增加微波炉/自动合成台探针；`smoke_funnel` 增加模式探针 |

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `dev_gate.sh` | PASS |
| `smoke_processing_batch.sh` | PASS；`MicrowaveMenu power=33000`、`AutocrafterMenu power=9600 recipes=1` |
| `smoke_funnel.sh` | PASS；`FunnelMenu mode=1` |
| `audit_api_alignment.mjs --check` | PASS；`menu.dataBuilder` 9/46 → **12/46** |

## 3. 下一步

剩余有冒烟覆盖的菜单：`ChemicalFactoryMenu`、`ChemicalPlantMenu`、`CondenserMenu`
（`smoke_a4_*`）、`ElectricPressMenu`、`CompressorMenu`、`BatteryMenu` 等；或转做
`MachineAutoOutput` / `MachineItemInteractions`。
