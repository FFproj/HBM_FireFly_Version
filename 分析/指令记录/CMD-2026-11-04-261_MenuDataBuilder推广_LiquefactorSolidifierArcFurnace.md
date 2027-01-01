# CMD-2026-11-04-261 对齐批次 2i：MenuDataBuilder 推广到 Liquefactor/Solidifier/ArcFurnace

- 日期：2026-11-04
- 状态：✅ 完成；gate + 2 个冒烟 PASS
- 关联：CMD-259/260、接续卡 19 §5A

## 1. 动作

| 菜单 | 数据槽 | 迁移后布局 |
|---|---|---|
| `LiquefactorMenu` | 10 | energy lo/hi、tank lo/hi、tank fluid id、progress lo/hi、duration、usage、running |
| `SolidifierMenu` | 10 | 同上 |
| `ArcFurnaceMenu` | 5 | energy lo/hi、progress、duration、running |

删除内部 `LiquefactorData` / `SolidifierData` / `ArcData`，改为 `MenuDataBuilder.Handle`；
槽位顺序与数量不变（10/10/5）。ArcFurnace 的 `running` 仍按 `progress() > 0`。

## 2. 冒烟探针

| 冒烟 | 新增断言 |
|---|---|
| `smoke_a4_processing.sh` | liquefactor：`data=10`、energy/tank>0、fluid id 已定型；solidifier：`data=10`、energy>0、duration=60、usage=250（1,000 mB 水可能在探针前全部固化，故不断言罐） |
| `smoke_r4_processing.sh` | arc furnace：`data=5`、energy>0 或 duration>0 |

## 3. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_a4_processing` | PASS（liquefactor energy=100000 tank=1000；solidifier energy=100000 duration=60 usage=250） |
| `smoke_r4_processing` | PASS（arc energy=2499000 duration=400） |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs` | `menu.dataBuilder` 20/46 → **23/46** |

## 4. 下一步

剩余菜单 18 个：Battery、CatalyticReformer、Coker、Compressor、ElectricPress、FluidTank、
FurnaceSteel、GasTurbine、HeaterElectric、HeaterFirebox、HeaterHeatex、HeaterOilburner、
HeaterOven、MachinePress、PumpElectric、Refinery、VacuumDistill、WoodBurner；
另有 4 个配置面板。
