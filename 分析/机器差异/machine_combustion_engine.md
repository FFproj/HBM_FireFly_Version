# machine_combustion_engine 与老版差异

- 日期：2026-10-27
- 状态：功能实现，待游戏内验收
- 老版：`TileEntityMachineCombustionEngine` / `RenderCombustionEngine`
- 本模组：`CombustionEngineBehavior` / `CombustionEngineMenu` / `CombustionEngineScreen`
- 相关：`分析/167`、`CMD-2026-10-27-123`

## 功能/数值

| 项 | 老版 | 本模组 |
|---|---|---|
| 燃料罐 | 24,000 diesel | 24,000 通用 + 识别器 |
| FE | 2,500,000 | 2,500,000 |
| 油门 | 0–30，每档 2 mB/t | 同 |
| 效率 | `combustionEnergy/10000 * pistonEff` | 同 |
| 活塞 | steel/dura/desh/starmetal | 同 |
| 槽 | 0 容器 / 1 take-only / 2 活塞 / 3 电池 / 4 识别器 | 同 |
| 端口 | 4 格 | 同 |
| GUI | 176×203 | 176×203 |

## 未实现

- Hatch 门按 GUI 打开状态旋转（descriptor 用 lid distance 0 占位）；
- Canister 燃料颜色 tint；
- 污染/烟/循环音效。

## 验证

`smoke_a5_combustion.sh` PASS；客户端 descriptor/预拆分 PASS。
