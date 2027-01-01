# capacitor_schrabidate 与老版差异

- 状态：⚠️ 已移除（CMD-293）；本文保留为历史记录
- 老版类：`MachineCapacitor` + `TileEntityCapacitor`（X5687 反编译）
- 相关分析 / 指令：`分析/267`、`分析/家族批次/电容家族.md`；CMD-2026-11-06-290
- 本模组实现：`CapacitorBehavior`、`CapacitorBlock`

共享行为/朝向/资产说明见 `分析/机器差异/capacitor_copper.md`，本文只列差异。

## 1. 数值

| 项 | 老版 X5687 | 本模组 |
|---|---|---|
| 容量 | 50,000,000,000 | 同 |
| 充电 | max/100 = 500,000,000 FE/t | 同 |
| 总线输出 | max/300 = 166,666,666 FE/t | 同 |
| 输入/输出面 | 放置面 / 反向 | 同 |

## 2. 注意

- 容量超过 Forge `IEnergyStorage` 的 int 上限（2.147G）：内部/电网结算走 64 位
  `EnergyStorage64`；跨模组 Forge FE 视图会截断到 2.147G（与 1T 电池家族相同的已知限制）。
- 行为、端口规则、HUD、资产结构与铜电容一致；仅容量/速率/贴图不同。
- 老版无合成配方（`creativeTab(null)`）；本模组同样无配方。
- 未实现：掉电保留、OC/ROR、链末裸线缆注入。
