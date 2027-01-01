# machine_boiler / machine_industrial_boiler 与老版差异

- 状态：✅ 功能完成（2026-10-24，待用户测试）
- 老版类：`MachineHeatBoiler` / `MachineHeatBoilerIndustrial`、`TileEntityHeatBoiler` / `TileEntityHeatBoilerIndustrial`
- 老版源码：`_old-hbm-src/.../tileentity/machine/TileEntityHeatBoiler.java`、`TileEntityHeatBoilerIndustrial.java`
- 相关分析 / 指令：`分析/指令记录/CMD-2026-10-24-047_热锅炉家族.md`、`分析/104_热锅炉审计.md`、`分析/家族批次/锅炉蒸汽家族.md`
- 本模组实现：`HeatBoilerBehavior`（共享）

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 热量来源 | 下方 `IHeatSource`，10% diffusion | 同 | 同 |
| 输入类型 | 流体识别器右键，只接受可加热流体 | 同 | 同 |
| 水→蒸汽 | 1 mB 水 → 100 mB 蒸汽，200 TU | 同（输出罐固定大容量） | 见数值 |
| 油→热油 | 1:1，10 TU | 同 | 同 |
| 输出满爆炸 | 有 | 未移植 | 后续安全批次 |
| 音频/粒子/污染 | 有 | 无 | 延后 |
| 看向 HUD | `ILookOverlay` | 暂无 | 后续 |
| FE | 无 | 无（PASSIVE） | 同 |

## 2. 数值

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| boiler 热量 | 3,200,000 | 3,200,000 | 同 |
| industrial 热量 | 12,800,000 | 12,800,000 | 同 |
| boiler 输入 | 16,000 | 16,000 | 同 |
| industrial 输入 | 64,000 | 64,000 | 同 |
| 输出容量 | 输入 × 产出/需求（水 1.6M/6.4M；油 16k/64k） | 固定输入 ×100（1.6M/6.4M） | 油输出容量偏大，功能兼容 |
| diffusion | 0.1 | 0.1 | 同 |

## 3. 接口 / 端口 / 槽位

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 槽位 | 无 | 无 | 同 |
| boiler 端口 | (0,0,-1)/(0,0,1)/(0,3,0) | `MachinePorts` 3 格 | 同 |
| industrial 端口 | 四侧 + 顶 (0,4,0) | `MachinePorts` 5 格 | 同 |
| 输入/输出 | 输入接收、输出发送 | 同 | 同 |
| 端口 I/O 配置 | 无 | `fluid_configurator` 按面 NONE/INPUT/OUTPUT/BOTH | 扩展 |
| 压力 | 0 | 0 | 同 |

## 4. GUI

- 无 GUI；识别器右键输入；看向 HUD 显示 heat + 输入/输出罐（action bar，10 tick）。

## 5. 渲染 / 动画 / 音效 / 粒子

- 静态 OBJ/切片；无音频/粒子/火焰；爆炸未做。

## 6. 配方 / 数据

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 来源 | `FT_Heatable` BOILER 首步 | Behavior 硬编码 6 项 | 资源模块未导出 heating steps |
| 覆盖 | air/water/oil/oil_ds/crackoil/crackoil_ds | 同 | 同 |

## 7. 已知问题 / 未实现

- 输出满爆炸、音频/粒子/污染未做；看向 HUD 已补（action bar）。
- 油类输出罐容量按最大值固定（老版按配方缩小）。
- 加热表硬编码，后续应数据驱动。
- 水/熔岩是 vanilla 流体；旧存档 `water_type=minecraft:empty` 会在 `load` 迁移为水。
- 2026-10-25：构造器此前与电解机相同，用 `fluid("water")` 得到 `EMPTY` 并锁死输入罐；
  已改为 `Fluids.WATER`。现有存档由 `load` 迁移逻辑兜底。

## 8. 后续

- 热油链世界内验收；爆炸/音频/HUD 批次。
