# machine_steam_engine 与老版差异

- 日期：2026-10-27
- 状态：功能实现，待游戏内验收
- 老版：`MachineSteamEngine` / `TileEntitySteamEngine` / `RenderSteamEngine`
- 本模组：`SteamEngineBehavior`，无 Menu/Screen
- 相关：`分析/166`、`CMD-2026-10-27-122`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 |
|---|---|---|---|
| 转换 | 100 mB steam + 200 TU → 1 mB spent | 同 | — |
| 效率 | TURBINE 1.0 × 0.85 | 0.85 | — |
| 输出 | 170 FE / 100 mB | 同 | — |
| 红石/开关 | 无 | 无 | — |
| GUI | 无，看向面板 | 无，StatusLineProvider | — |

## 2. 数值

| 项 | 老版 | 本模组 |
|---|---|---|
| steam 罐 | 2,000 | 2,000 |
| spent 罐 | 20 | 20 |
| FE 缓冲 | 无上限（每 tick 清零） | 50,000 |
| 最大抽取 | 由网络 | 10,000/t |

## 3. 端口 / 流体

- 老版 3 端口：x=1,y=1,z=0/±1，EAST；
- 本模组同 3 格，已补 `MachinePorts`/`MachinePortDirections`；
- 双罐 handler：填 steam、抽 spent。

## 4. 渲染

| 项 | 老版 | 本模组 |
|---|---|---|
| Base | 静态 | 静态 |
| Flywheel | Z，rot 角 | Z continuous，speed 6.6667（≈40°/tick） |
| Shaft | X，rot*2 | X continuous，speed 13.3333 |
| Transmission | Z，角度由 rot 计算 | Z continuous，speed 3.0 近似 |
| Piston | 平移 | X oscillate 0.25 |

## 5. 未实现

- 转子加速度 0..40°/tick 的曲线；
- `STEAM_ENGINE_HIT` 音效；
- 老版无限渲染包围盒（本 port 使用默认/整机模型范围）。

## 6. 验证

- `smoke_a5_steam_engine.sh`：2000 mB → spent 20 + FE 3400 PASS；
- 客户端 descriptor/预拆分 PASS。
