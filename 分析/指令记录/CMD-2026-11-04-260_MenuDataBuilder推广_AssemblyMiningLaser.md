# CMD-2026-11-04-260 对齐批次 2h：MenuDataBuilder 推广到 AssemblyMachine/MiningLaser

- 日期：2026-11-04
- 状态：✅ 完成；gate + 2 个冒烟 PASS
- 关联：CMD-259、接续卡 19 §5A

## 1. 动作

| 菜单 | 数据槽 | 迁移后布局 |
|---|---|---|
| `AssemblyMachineMenu` | 14 | energy lo/hi、progress、duration、usage lo/hi、running、recipeIndex、recipeCount、输入 fluid id/量、输出 fluid id/量、status |
| `MiningLaserMenu` | 7 | power lo/hi、progress、on、amount lo/hi、range |

删除内部 `AssemblyData` / `LaserData`，改为 `MenuDataBuilder.Handle`；槽位顺序与数量不变。
Assembly 的 `duration` 仍返回 `max(1, …)`，`status` 在 behavior 缺失时仍返回
`STATUS_NO_RECIPE`；MiningLaser 的 progress 仍按 `0..1000` 缩放。

## 2. 冒烟探针

| 冒烟 | 新增断言 |
|---|---|
| `smoke_assembly_machine.sh` | `custom menu AssemblyMachineMenu data=14`；energy>0、duration>=1、recipeCount>0（当前 14 条） |
| `smoke_mining_laser.sh` | `custom menu MiningLaserMenu data=7`；power>0、on=1、range>0 |

## 3. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_assembly_machine` | PASS（探针 energy=24988000, duration=1, recipes=14） |
| `smoke_mining_laser` | PASS（探针 power=98340000, range=1, on=1） |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs` | `menu.dataBuilder` 18/46 → **20/46** |

## 4. 下一步

剩余菜单 21 个：ArcFurnace、Battery、CatalyticReformer、Coker、Compressor、ElectricPress、
FluidTank、FurnaceSteel、GasTurbine、HeaterElectric、HeaterFirebox、HeaterHeatex、
HeaterOilburner、HeaterOven、Liquefactor、MachinePress、PumpElectric、Refinery、Solidifier、
VacuumDistill、WoodBurner；另有 4 个配置面板。
