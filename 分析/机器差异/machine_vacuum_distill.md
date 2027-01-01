# machine_vacuum_distill 与老版差异

- 状态：✅ 功能完成（2026-10-24，待用户测试）
- 老版类：`MachineVacuumDistill` / `TileEntityMachineVacuumDistill`
- 老版源码：`_old-hbm-src/.../tileentity/machine/oil/TileEntityMachineVacuumDistill.java`、`inventory/container/ContainerMachineVacuumDistill.java`、`inventory/gui/GUIMachineVacuumDistill.java`、`inventory/recipes/VacuumRefineryRecipes.java`
- 相关分析 / 指令：`分析/指令记录/CMD-2026-10-24-037_真空蒸馏实现.md`、`分析/93_真空蒸馏审计.md`、`分析/家族批次/石油加工家族.md`
- 本模组实现：`VacuumDistillBehavior` / `VacuumDistillMenu` / `VacuumDistillScreen`、`VacuumDistillRecipe`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 运行模式 | 每 tick 一次操作（100 mB 输入 → 4 输出） | 同 | 同 |
| 批次/单件 | 100 mB/次 | JSON `inputAmount` 默认 100 | 同 |
| 自动装载/输入队列 | 输入罐可装容器（压力 2 时实际禁用） | 输入罐容器槽 1/2 禁用；管道供料 | 老版 `loadTank` 压力非 0 直接返回 |
| 输出容器 | 4 组槽 3/4、5/6、7/8、9/10 装/卸 | 同，每 10 tick 尝试装罐 | 节流避免每 tick capability 分配 |
| 电池槽 | 槽 0 充电 | 同，10,000 FE/t | 同 |
| 升级 | 无 | 无 | 同 |
| 音频/粒子 | 循环锅炉声 | 无 | 音效延后 |
| 爆炸/超压 | 无 | 无 | 同（精炼厂才有超压爆炸） |

## 2. 数值

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| FE 容量 | 1,000,000 | 1,000,000 | 同 |
| 每次耗能 | 10,000 FE | 10,000 FE（JSON `energy`） | 同 |
| 输入罐 | 64,000 mB，压力 2 | 同 | 同 |
| 输出罐 | 4 × 24,000 mB，压力 0 | 同 | 同 |
| 接收速率 | `getReceiverSpeed = maxPower`（1M） | 1M | 同 |
| 操作耗时 | 1 tick | 1 tick | 同 |

## 3. 接口 / 端口 / 槽位

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 槽位数量 | 12 | 12 | 同 |
| 槽位坐标 | 0(26,90)、1/2(44,90/108)、3-10(80/98/116/134,90/108)、11(26,108) | 同 | 同 |
| 自动化可访问槽 | 默认（未覆盖） | 六面可插入 0/3/5/7/9/11，可抽取 4/6/8/10 | 输出槽 take-only |
| 流体端口 | `TilePortShapes.refinery`：**4 个角格 × 每格 2 个方向**（8 个 PortDef）；`setupFluidPorts` 把接收罐和 4 个发送罐都挂到这 4 个角上——**收发共用，无专用输出端口**；`canConnect` 排除 DOWN | `MachinePorts` 4 个角格自动 part；`MachinePortDirections` 8 方向；**`fluid_configurator` 可按面设 NONE/INPUT/OUTPUT/BOTH**（每角两面合并为 HBM 网模式）；非端口面/ NONE 不连接 | 输入/输出按压力层（2/0）；方向/面限制现已用于管道连接与 capability（`分析/94`） |
| 压力 | 输入 2、输出 0 | 同 | `Tanks.viewAtPressure` 分层 |
| Forge 外部 | 输入压力 2 不可桶装 | 外部只见输出（pressure 0）；输入仅 HBM 网/压力 2 | 同老版 `loadTank` 限制 |
| 切片/碰撞 | 3×3×?（老版 9 高模型） | `SliceManifests` 已有（生成器产物） | 同现有切片系统 |

## 4. GUI

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 贴图/尺寸 | `gui_vacuum_distill.png` 176×238 | 同 | 同 |
| 槽位坐标 | 同上；玩家 156/214 | 同 | 同 |
| 储罐显示 | 5 × (16×52)，能量条 16×52 | 同 | 同 |
| 进度/状态 | 无进度条；`isOn` 仅音频 | 无进度条；菜单同步 running（未显示） | 同 |
| 按钮/配置 | 无 | 无 | 同 |

## 5. 渲染 / 动画 / 音效 / 粒子

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 模型 | OBJ + 切片 | 静态 OBJ + 切片 | 动画延后 |
| 可动件 | 无 | 无 | 同 |
| 粒子/烟/火焰 | 无 | 无 | 同 |
| 音效 | 循环 `block.boiler` | 无 | 延后 |

## 6. 配方 / 数据

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 来源 | `VacuumRefineryRecipes` 代码表 | `hbm1201machine:vacuum_distill` JSON | D25 |
| 数量/覆盖 | 2（OIL / OIL_DS） | 2 | 同 |
| 输出 | OIL：40 heavy/25 reformate/20 light/15 sourgas；OIL_DS：15 reformgas 替代 sourgas | 同 | 同 |
| 副产物/概率 | 无 | 无 | 同 |

## 7. 已知问题 / 未实现

- 输入罐压力 2，普通桶/外部 Forge 管道无法直接灌入；需要压缩机+压力 2 管道或 HBM 内部压力层。
- 输出容器装卸只支持 `IFluidHandlerItem`（桶/罐），不支持老版特殊容器。
- 无音效、无动画。
- 老版输出罐类型会随配方每 tick 重设；本模组只允许在空罐时改类型，避免清空已存流体（更安全，差异已记录）。
- DOWN 面外部 capability 为空；HBM 网节点本身无向，DOWN 侧管道行为与老版可能有细微差异。

## 8. 后续

- 分馏塔 `machine_fraction_tower`（20 条 FractionRecipes + 垂直叠加）。
- 精炼厂 / 加氢处理 / 催化裂化。
- 音频、粒子、JEI 压力显示。
