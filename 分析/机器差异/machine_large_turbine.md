# machine_large_turbine 与老版差异

- 日期：2026-10-27
- 状态：功能实现，待游戏内验收
- 老版：`TileEntityMachineLargeTurbine` / `RenderBigTurbine`
- 本模组：`LargeTurbineBehavior` / `LargeTurbineMenu` / `LargeTurbineScreen`
- 相关：`分析/167`、`CMD-2026-10-27-123`

## 功能/数值

| 项 | 老版 | 本模组 |
|---|---|---|
| steam 罐 | 512,000 | 512,000 |
| spent 罐 | 10,240,000 | 10,240,000 |
| FE | 100,000,000 | 100,000,000 |
| 转换 | 100 mB → 1 mB + 200 FE | 同 |
| 飞轮 | `power *= 0.95`/tick | 同 |
| 20% 规则 | `ceil(steam/100/5)` | 同 |
| 槽 | 7 | 7（0/1/5/6 容器/占位） |
| 端口 | 3 | 3 |
| GUI | 176×168 | 176×168 |

## 未实现

- 热蒸汽/超热蒸汽等级（identifier 槽未接线）；
- 输出容器槽 5/6 的装/卸；
- 转子加速度/音效。

## 验证

`smoke_a5_large_turbine.sh` PASS；客户端 descriptor/预拆分 PASS。
