# machine_fluidtank 与老版差异

- 状态：◐ 本批增加压力选择；待用户测试
- 老版类：`TileEntityMachineFluidTank`（实际 GUI 继承 `GUIBarrel`）
- 老版源码：`_old-hbm-src/.../tileentity/machine/storage/TileEntityMachineFluidTank.java`
- 相关：`分析/84`、`89`、`家族批次/电池电容家族.md`（不相关，仅索引）；CMD-2026-10-23-029
- 本模组：`FluidTankBehavior`、`FluidTankMenu`、`FluidTankScreen`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 容量 | 256,000 mB | 同 | |
| 流体类型 | 空罐时用识别器选择 | 同 | |
| 压力 | 固定 0 | **可设 0–5**（空罐按钮循环） | 用户要求高压存储；老版无独立高压储罐 |
| 压力改变 | 无 | 空罐才能改，改后清空 | 老版 `withPressure` 语义 |
| 容量随压力 | 无 | 不随压力变化 | 老版压力独立维度 |

## 2. 接口

- 流体 capability 仍全侧；高压时 Forge 外部 `fill/drain` 拒绝（`HbmFluidTank` 压力 0 门控），HBM 网络用 internal。
- `fluidHandler(Direction)` 返回 `HbmFluidTank`，网络可按压力层识别。

## 3. GUI

| 项 | 老版 | 本模组 |
|---|---|---|
| 面板 | `gui_barrel.png` 176x166 | 同 |
| 压力按钮 | 无 | 右侧红方块 (152,35)，左键循环 0–5 |
| 压力显示 | 无 | 右上 `N PU`，>0 红色；tooltip |

## 4. 已知问题

- 高压罐不能用普通桶灌/抽；需要同压力管道。
- 没有泄压/减压阀；改压力必须先排空。
- 老版该储罐固定压力 0，本扩展有意偏离。

## 5. 后续

- 泄压阀/压力调节器；分析仪/JEI 压力显示。

## 6. 2026-10-25 多余方块清理

- 用户反馈：储罐比正常大一圈；收缩碰撞后该区域仍有阴影/穿模贴图。
- 根因：切片清单把 OBJ 边界接触格也算作方块，老结构范围外多出一圈
  （本机 OBJ 为 7×4×3，老 `getAllDimensions` 只要 5×3×3）。只裁碰撞时这些格子仍渲染。
- 修复：`ManualSliceManifests` 把 `machine_fluidtank` 的 CELLS/SOLID/RENDER 全部裁到
  x -2..2、y 0..2、z -1..1；`MachineBlockEntity.onLoad` 与结构块自检
  （`SlicedMachinePartBlockEntity` 的 `isObsolete`）删除旧存档里留在这些格子的结构块。
  结构格 81 → 42，多余模型/碰撞/选择框一起消失。
- 电解机的同类问题一并修复（见 `machine_electrolyser.md`）。
- **2026-10-25 补修（CMD-073）**：贴图缺失/纯黑的根因有两层：裁格丢外表面，以及老版
  `Frame`/`Tank` 使用不同材质（Frame=tank.png，Tank=流体贴图）。已用 `gen_slices_from_full.mjs`
  从完整 OBJ 按 cell 重新切分，保留 `hbm`/`tank` 两种材质（Tank 暂用 `tank_AIR`），并写正反
  绕序对齐老版关闭背面剔除。待客户端重启复测。
