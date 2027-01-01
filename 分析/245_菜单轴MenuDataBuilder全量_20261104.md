# 245 菜单轴收尾：MenuDataBuilder 全量迁移

- 日期：2026-11-04
- 状态：✅ 完成；45/46 菜单使用 `MenuDataBuilder`（唯一例外 `AshpitMenu` 没有数据槽）
- 关联：CMD-250…262、接续卡 19 §5A

---

## 1. 范围

本批把剩余 **18 个机器菜单 + 4 个配置面板** 全部迁移到核心
`MenuDataBuilder`，加上此前的 23 个，第一方菜单轴完成：

| 批次 | 菜单 |
|---|---|
| 2j | Battery、ElectricPress、MachinePress、WoodBurner、PumpElectric、FluidTank |
| 2k | Coker、Compressor、GasTurbine、HeaterElectric、HeaterFirebox、HeaterOven、HeaterOilburner、HeaterHeatex、FurnaceSteel |
| 2l | CatalyticReformer、Refinery、VacuumDistill |
| 面板 | FlowControlPump、FluidPort、FluidConfig、MachineFaceConfig |

`AshpitMenu` 只有五个 take-only 槽位、没有 `ContainerData`，因此不适用；记分板的
45/46 即为语义上的完成。

## 2. 迁移模式

- **数据槽顺序与数量保持不变**：每处删除内部 `*Data implements ContainerData`，按原
  `DATA_*` 常量顺序重建 `MenuDataBuilder.Handle`，getter 改为
  `longAt(data, handle.index())` / `data.get(handle.index())`。
- **多输出罐循环**：CatalyticReformer（3 罐）、Refinery / VacuumDistill（4 罐）按
  `longValue(amount) → intValue(fluid) → intValue(pressure)` 循环注册，保持每罐四槽的
  原布局。
- **FurnaceSteel**：heat long、3×progress long、3×bonus int、smelting int，数组式 Handle。
- **动态面板**：
  - `FluidPortMenu`：按端口数循环注册 `(role, fluidId)` 两槽；
  - `MachineFaceConfigMenu`：18 个有效模式 + 18 个 static-allowed 位 + port 标志；
  - `FluidConfigMenu`：6 面模式 + filter kind/blacklist/fluid/tag；
  - `FlowControlPumpMenu`：throughput/压力/两罐 + working/powered。
- 客户端仍只读镜像（`MenuDataBuilder.of(client)`），服务端 supplier 读取 behaviour/BE；
  `behavior == null` 的兜底值与原实现一致（`duration=max(1,…)` 等仍在 getter 保留）。

## 3. 冒烟探针

| 冒烟 | 新增断言 |
|---|---|
| `smoke_r4_processing.sh` | ArcFurnace `data=5`；MachinePress `data=3`；ElectricPress `data=4` |
| `smoke_render_state.sh` | Compressor `data=14` |
| `smoke_fluid_pump.sh` | FlowControlPump `data=9`，throughput=1000 |
| `smoke_fluidtank_visual.sh` | FluidTank `data=5`，amount=200000、fluid 已定型 |

顺带修复：`smoke_render_state.sh` 原来在压缩机 z+1 放箱子，落在切片 shell 上会把主机
拆掉（`onPartBroken`）；已移到 z+26，探针才能读到主机。

配置面板沿用既有回归：`smoke_face_config`（24/24）、`smoke_port_face_override`、
`smoke_barrel_faces` 全部 PASS。

## 4. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_r4_processing` | PASS（含 arc/press/epress 三个探针） |
| `smoke_render_state` | PASS（compressor 探针） |
| `smoke_fluid_pump` | PASS（throughput=1000） |
| `smoke_fluidtank_visual` | PASS（amount=200000） |
| `smoke_face_config` / `smoke_port_face_override` / `smoke_barrel_faces` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`menu.dataBuilder` 23/46 → **45/46** |

## 5. 后续

菜单轴已完成。剩余对齐项：

- `ProcessingMachineBehavior` 试点（约 13 个有 progress 的行为，高风险）；
- 结构化状态（68 个行为，需先定消费者）；
- 升级扫描剩余约 54 个（多数无升级槽，Mixer/MiningLaser 刻意保留）；
- 第一方 Kit/datagen（不建议整体迁移）。
