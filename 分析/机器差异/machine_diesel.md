# machine_diesel 与老版差异

- 日期：2026-10-27
- 状态：功能实现，待游戏内验收
- 老版：`MachineDiesel` / `TileEntityMachineDiesel` / `RenderDieselGen`
- 本模组：`DieselBehavior` / `DieselMenu` / `DieselScreen`
- 相关：`分析/166`、`CMD-2026-10-27-122`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 |
|---|---|---|---|
| 燃料 | diesel 16,000 mB | 通用 16,000 mB + 识别器 | 支持任意可燃流体 |
| 消耗 | 1 mB/t | 同 | — |
| 效率 | MEDIUM 0.5 / HIGH 0.75 / AERO 0.1 | 同 | 从 `FluidInfo` 计算 |
| 开关 | GUI isOn | 同 | — |
| 红石 | 开启时阻断 | `hasNeighborSignal` | — |
| 污染/烟 | `pollute` + 粒子 | 未实现 | 后续 |
| 音效 | 循环引擎声 | 未实现 | 后续 |

## 2. 数值

| 项 | 老版 | 本模组 |
|---|---|---|
| FE 缓冲 | 50,000 | 50,000 |
| 输出 | grade 决定（柴油 375/mB） | 同 |
| 罐 | 16,000 | 16,000 |
| 槽 | 0 容器输入 / 1 take-only / 2 电池 / 3 识别器 | 同 |

## 3. GUI

- 老版 176×203 `generators/gui_diesel.png`；
- 本模组同尺寸，罐 (35,17,16×52)、能量 (141,17,16×52)、开关 (89,61,16×14)；
- 容器槽坐标 17,17 / 17,53；电池 141,71；识别器 35,71；玩家背包 8,121。

## 4. 渲染

| 项 | 老版 | 本模组 |
|---|---|---|
| Generator | 静态 | 静态 |
| Engine | 轻微 swing | 工作时 oscillate X 0.006 |

## 5. 未实现 / 风险

- 污染、烟粒子、循环音效；
- 容器输出槽只有在槽 1 为空时才移出空容器；
- `fluidTypes()` 返回全部 source fluids，流体网络节点偏多；
- 红石行为、grade 表需游戏内复核。

## 6. 验证

- `smoke_a5_diesel.sh`：柴油消耗、FE 生成、working PASS；
- 客户端 descriptor/预拆分 PASS。
