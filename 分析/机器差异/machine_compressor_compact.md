# machine_compressor_compact 与老版差异

- 状态：◐ 本批实现；待用户测试
- 老版类：`TileEntityMachineCompressorCompact`（基类 `TileEntityMachineCompressorBase`）
- 老版源码：`_old-hbm-src/.../tileentity/machine/TileEntityMachineCompressorBase.java`
- 相关：`分析/84`、`85`、`86`、`家族批次/压缩机家族.md`
- 本模组：`CompressorBehavior`、`CompressorMenu`、`CompressorScreen`

## 1. 功能/数值

与 `machine_compressor` 完全相同（同一 Behavior、同一 5 条配方、同一 GUI）；差异只有方块模型/端口。

| 项 | 老版 | 本模组 |
|---|---|---|
| 能量 | 100,000 FE | 100,000 |
| 输入/输出罐 | 16,000 mB ×2 | 同 |
| 基础耗能/时长 | 2,500 FE/t / 100 t | 同 |
| 压力档位 | 0–4 | 同 |

## 2. 端口

老版 6 格：`(3,1,0)`、`(-3,1,0)`、`(1,1,1)`、`(-1,1,1)`、`(1,1,-1)`、`(-1,1,-1)`。
P3 已补全 6 格端口并重生成朝向。

## 3. GUI

同 `machine_compressor`：176x204，槽位/双罐/能量/进度/档位坐标一致。

## 4. 已知问题

- 端口表已补全（见 §2）。
- 高压罐 Forge 外部视图已做压力 0 门控；压缩机双罐保留桶交互 internal 例外。
- 风扇/活塞动画/音效未做（P5）。

## 5. 后续

- 动画/JEI/分析仪压力显示后续。
