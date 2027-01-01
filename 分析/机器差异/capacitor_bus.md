# capacitor_bus 与老版差异

- 状态：⚠️ 已移除（CMD-293）；本文保留为历史记录
- 老版类：`com.hbm.blocks.machine.MachineCapacitorBus`（X5687；X5846 同）
- 相关分析 / 指令：`分析/267`、`分析/家族批次/电容家族.md`；CMD-2026-11-06-290
- 本模组实现：`CapacitorBusBehavior`、`SixWayMachineBlock`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 方块性质 | `Block`，无 TE，`IEnergyConnectorBlock` | `MachineBlock` + 空 behavior | 仅作标记 |
| 放置朝向 | 活塞式 6 向（`determineOrientation`） | 同（`getNearestLookingDirection`） | |
| 连接规则 | `canConnect` 只认自身朝向 | 无存储/不注册终端 | 不参与电网 |
| 作用 | 电容器沿直线串联，链末输出 | 同（`CapacitorBehavior` 走链） | |
| 合成 | 无（`creativeTab(null)`） | 无 | 保持 |

## 2. 渲染

- 与电容共用 OBJ 几何；6 向预旋转变体，blockstate 6 变体。
- 无动画/音效。
- 视觉偏差：老版总线是普通立方体，用 `capacitor_bus_side` / `capacitor_bus_out` 两张图标；
  当前工程沿用既有的电容 OBJ + 总线贴图集（本批之前就存在），外观不是老版方块。属于资产
  占位，后续若要精确还原需单独做总线 OBJ/模型。

## 3. 已知问题 / 未实现

- 老版作为 `IEnergyConnectorBlock` 允许线缆视觉连接；本模组是不参与电网的标记方块，
  线缆不会连接。
- 链末为裸线缆时不注入电网（统一限制，见 `分析/267` §4）。
