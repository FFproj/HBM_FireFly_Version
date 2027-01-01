# capacitor_copper 与老版差异

- 状态：⚠️ 已移除（CMD-293）；本文保留为历史记录
- 老版类：`com.hbm.blocks.machine.MachineCapacitor` + 内部 `TileEntityCapacitor`（X5687）
- 老版源码：`_old-hbm-src/.../blocks/machine/MachineCapacitor.java` 是 X5846 的装饰版本；
  功能语义来自 `hbmold/HBM-NTM-[1.0.27_X5687].jar` 反编译
- 相关分析 / 指令：`分析/267`、`分析/家族批次/电容家族.md`；CMD-2026-11-06-290
- 本模组实现：`CapacitorBehavior`、`CapacitorBlock`、共享 6 向资产

## 1. 功能

| 项 | 老版 X5687 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 容量 | 1,000,000 | 同 | |
| 充电 | max/100 = 10,000 FE/t | 同 | |
| 输出 | max/300 = 3,333 FE/t，仅总线链 | 同 | 总线链末端需带 FE capability |
| 输入面 | 放置时点击的面 | 同（6 向 `facing`） | |
| 输出面 | 输入面反向 | 同 | |
| 外部抽电 | 输入面接入电网，但只 `trySubscribe`（不注册 provider） | 关闭外部抽取 | 等价于只充不放 |
| 掉电保留 | `IPersistentNBT` | 未做 | 与电池家族一致 |
| HUD | 电量/百分比/输入输出速率 | look-overlay 文本 | 版式不同 |
| OC / ROR | 有 | 未移植 | 依赖未移植 |

## 2. 数值

容量/速率由 `MachineDef` 5 参数构造器提供，`CapacitorBehavior` 不硬编码。

## 3. 接口 / 端口 / 槽位

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 能量口 | 单方块，`canConnect` 只认输入面 | `faceSpec` 只允许输入面 | 线缆视觉/连接一致 |
| 槽位 | 无 | 无 | |
| 流体 | 无 | 无 | |

## 4. 渲染 / 动画 / 音效 / 粒子

- 6 向预旋转 OBJ（`hbm_work/gen/gen_capacitor_6way.mjs`），blockstate 6 变体。
- 无动画/音效。

## 5. 配方 / 数据

老版无合成配方（仅铜电容在创造标签页）；本模组同样无配方。

## 6. 已知问题 / 未实现

- 相邻线缆仍可能给电容充电（EnergyNet 不按面建图）。
- 链末是裸线缆时不注入电网。
- 掉电保留、OC/ROR 未做。

## 7. 后续

- 需要时补 `IPersistentNBT` 等价实现与链末线缆注入。
