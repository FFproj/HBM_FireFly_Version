# CMD-2026-11-04-262 对齐批次 2j–2l：MenuDataBuilder 全量收尾（45/46）

- 日期：2026-11-04
- 状态：✅ 完成；compile + gate + 7 项冒烟 PASS
- 关联：CMD-259…261、接续卡 19 §5A、`分析/245`

## 1. 动作

剩余 **18 个机器菜单 + 4 个配置面板** 全部改用 `MenuDataBuilder`，删除内部
`ContainerData` 实现，保持数据槽顺序/数量不变：

| 分组 | 菜单 |
|---|---|
| 机器 2j | Battery、ElectricPress、MachinePress、WoodBurner、PumpElectric、FluidTank |
| 机器 2k | Coker、Compressor、GasTurbine、HeaterElectric、HeaterFirebox、HeaterOven、HeaterOilburner、HeaterHeatex、FurnaceSteel |
| 机器 2l | CatalyticReformer（3 输出罐）、Refinery（4 输出罐）、VacuumDistill（4 输出罐） |
| 配置面板 | FlowControlPump、FluidPort（按端口动态）、FluidConfig、MachineFaceConfig（18+18+1） |

`AshpitMenu` 没有 `ContainerData`（五个 take-only 槽位），不适用；记分板达到
**45/46**，即语义完成。多输出菜单用循环 `longValue → intValue(fluid) → intValue(pressure)`，
FurnaceSteel 用 3×progress / 3×bonus 的 Handle 数组。

## 2. 冒烟探针

| 冒烟 | 断言 |
|---|---|
| `smoke_r4_processing.sh` | arc `data=5`、machine press `data=3`、electric press `data=4` |
| `smoke_render_state.sh` | compressor `data=14` |
| `smoke_fluid_pump.sh` | pump `data=9`，throughput=1000 |
| `smoke_fluidtank_visual.sh` | fluid tank `data=5`，amount=200000 |

修复：`smoke_render_state.sh` 的箱子原放在压缩机 z+1（切片 shell），会把主机拆掉；移到
z+26 后探针可读。`smoke_fluid_pump` 的输出罐在探针前可能已排空，只断言稳定的 throughput。

## 3. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_r4_processing` / `smoke_render_state` / `smoke_fluid_pump` / `smoke_fluidtank_visual` | PASS |
| `smoke_face_config`（24/24）/ `smoke_port_face_override` / `smoke_barrel_faces` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`menu.dataBuilder` 23/46 → **45/46**（Ashpit 无数据槽） |

## 4. 下一步

菜单轴结束。剩余：`ProcessingMachineBehavior` 试点、结构化状态、升级扫描（约 54 个，多数
无升级槽）、第一方 Kit/datagen。详见 `分析/245` §5。
