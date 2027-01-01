# CMD-2026-11-04-252 对齐批次 2c：MenuDataBuilder 推广（Barrel / OilWell / Turbofan）

- 日期：2026-11-04
- 状态：✅ 完成；dev_gate + 三个冒烟（含菜单探针）PASS
- 关联：CMD-250/251、接续卡 17 §7

## 1. 动作

| 菜单 | 迁移内容 |
|---|---|
| `BarrelMenu` | 5 槽：amount、fluid id、mode、mixed（六面模式不一致标志）；`mixedFluidFaces()` 移到菜单实例方法 |
| `OilWellMenu` | 9 槽：energy、oil、gas、indicator、fracksol；`fracksolTankAmount()` 作为供应商（与公开访问器 `fracksolAmount()` 区分命名） |
| `TurbofanMenu` | 8 槽：energy、tank amount、tank fluid、running、last output、afterburner |
| 冒烟 | 三个脚本各加 `/hbm gui probe` 断言：`BarrelMenu data=5`、`OilWellMenu data=9`、`TurbofanMenu data=8` |

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS（修正了 OilWell 同名方法冲突：私有 helper 改名 `fracksolTankAmount`） |
| `dev_gate.sh` | PASS |
| `smoke_a5_barrel.sh` | PASS；探针 `amount=1000, mode=0` |
| `smoke_oil_well.sh` | PASS；探针 `oil=2000, indicator=0` |
| `smoke_a5_turbofan.sh` | PASS；探针 `tank=23830, afterburner=1` |
| `audit_api_alignment.mjs --check` | PASS；`menu.dataBuilder` 3/46 → **6/46** |

## 3. 下一步

继续迁移其余有冒烟覆盖的菜单（`FluidTankMenu`、`PumpElectricMenu`、`CompressorMenu`、
`MicrowaveMenu`、`AutocrafterMenu` 等），或转做 `MachineAutoOutput`/`MachineItemInteractions`。
