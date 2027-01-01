# CMD-2026-11-04-259 对齐批次 2g：MenuDataBuilder 推广到 LargeTurbine/Diesel/CombustionEngine

- 日期：2026-11-04
- 状态：✅ 完成；gate + 3 个冒烟 PASS
- 关联：CMD-250…255、接续卡 19 §5A

## 1. 动作

| 菜单 | 数据槽 | 迁移后布局 |
|---|---|---|
| `LargeTurbineMenu` | 6 | energy lo/hi、输入量、输入 fluid id、输出量、输出 fluid id |
| `DieselMenu` | 8 | energy lo/hi、罐量、罐 fluid id、on、heat lo/hi、running |
| `CombustionEngineMenu` | 9 | energy lo/hi、罐量、罐 fluid id、setting、on、running、heat lo/hi |

三个菜单各自的内部 `ContainerData` 类（`TurbineData` / `DieselData` / `EngineData`）删除，
改为 `MenuDataBuilder` 的 `Handle`；**数据槽顺序与数量保持不变**，getter 仍走
`longAt(data, handle.index())` / `data.get(handle.index())`。

## 2. 冒烟探针

| 冒烟 | 新增断言 |
|---|---|
| `smoke_a5_large_turbine.sh` | `custom menu LargeTurbineMenu data=6`；energy>0、spent 输出 >0、输入/输出 fluid id 均已定型（512,000 mB 蒸汽可能在探针前耗尽，故不断言蒸汽余量） |
| `smoke_a5_diesel.sh` | `custom menu DieselMenu data=8`；energy>0、tank>0、on=1 |
| `smoke_a5_combustion.sh` | `custom menu CombustionEngineMenu data=9`；energy>0、tank>0、setting=10、on=1 |

## 3. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_a5_large_turbine` | PASS（探针 energy=43845, spent=5120） |
| `smoke_a5_diesel` | PASS（探针 energy=50000, tank=15912, on=1） |
| `smoke_a5_combustion` | PASS（探针 energy=181560, tank=22220, setting=10） |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs` | `menu.dataBuilder` 15/46 → **18/46** |

## 4. 下一步

- 菜单轴继续：ArcFurnace、AssemblyMachine、Battery、CatalyticReformer、Coker、Compressor、
  ElectricPress、FluidTank、FurnaceSteel、GasTurbine、HeaterElectric、HeaterFirebox、
  HeaterHeatex、HeaterOilburner、HeaterOven、Liquefactor、MachinePress、MiningLaser、
  PumpElectric、Refinery、Solidifier、VacuumDistill、WoodBurner（23 个）；
  以及 4 个配置面板。
