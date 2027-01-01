# heater_heatex 与老版差异

- 状态：✅ 功能完成（2026-10-23，待用户测试）
- 老版类：`BlockHeaterHeatex` / `TileEntityHeaterHeatex`
- 老版源码：`_old-hbm-src/.../tileentity/machine/TileEntityHeaterHeatex.java`、`inventory/gui/GUIHeaterHeatex.java`、`inventory/container/ContainerHeaterHeatex.java`、`inventory/fluid/Fluids.java`（`FT_Coolable`）
- 相关分析 / 指令：`分析/指令记录/CMD-2026-10-23-033_加热器家族收尾.md`、`分析/91_加热器家族审计.md`
- 本模组实现：`HeaterHeatexBehavior` / `HeaterHeatexMenu` / `HeaterHeatexScreen`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 运行模式 | 热流体冷却为冷流体，产热 | 同 | 同 |
| 批次/单件 | 每 `tickDelay` 执行一次，单次最多 `amountToCool` 个操作 | 同 | 同 |
| 自动装载/输入队列 | 无（仅识别器槽） | 无 | 同 |
| 盖子/门/延迟 | 无 | 无 | 同 |
| 污染/副产物 | 无 | 无 | 同 |
| 升级 | 无 | 无 | 同 |
| 热源 | `IHeatSource`，每 tick `heat *= 0.999` | 同 | 同 |
| 冷却表 | 老 `FT_Coolable`（HEATEXCHANGER 效率 > 0） | 同表 16 项 | 硬编码于 Behavior（资源模块未导出 cooling 步骤） |
| 蒸汽 | 蒸汽族效率 0.5，100:1 / 1:10 | 同 | 同 |

## 2. 数值

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 储罐容量 | 2 × 24,000 mB | 同 | 同 |
| 默认冷却量 | 24,000 操作/周期 | 同 | 同 |
| 默认延迟 | 1 tick | 同 | 同 |
| 冷却产热 | `trait.heatEnergy * ops * efficiency` | 同 | 同 |
| 热量衰减 | ×0.999/t | 同 | 同 |
| 压力 | 0 | 0 | 同 |
| FE | 无 | 无（`PASSIVE`） | 同 |

## 3. 接口 / 端口 / 槽位

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 槽位数量 | 1（识别器） | 1 | 同 |
| 槽位坐标 | (80,72) | 同 | 同 |
| 自动化可访问槽 | 默认 | 六面可插入识别器，不可抽取 | 识别器不应被自动化抽走 |
| 输入罐 | 只进 | `INPUT` | 同 |
| 输出罐 | 只出 | `OUTPUT` | 同 |
| 流体连接面 | 仅 facing / opposite（`canConnect`） | 4 个角 port part，方向 SOUTH/NORTH；`fluid_configurator` 可按面 NONE/INPUT/OUTPUT/BOTH | 端口数据已补；HBM 网按端口两面合并 |
| 端口 | 4 个角格（front/back 方向） | `MachinePorts` 4 角 + `MachinePortDirections` 4 方向；显式 port terminal | 现在有金色 overlay/方向 |
| 压力层 | 0 | 0 | 同 |
| 碰撞/瞄准 | 3×3 结构由装配 parts 提供 | 自动铺 3×3 slice part（y=0），每格全立方；任意格右键转发 master GUI | 见 `分析/92` §9 |

## 4. GUI

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 贴图/尺寸 | `gui_heatex.png` 176×204 | 同 | 同 |
| 槽位坐标 | (80,72)；玩家 122/180 | 同 | 同 |
| 储罐显示 | 输入 (44,36,16,52)、输出 (116,36,16,52) | 同 | 同 |
| 进度/状态显示 | 无热量条 | 同 | 同 |
| 配置控件 | 两个绿色文本输入框（任意正整数） | 两个绿色数值 + 点击循环 | 文本输入改为预设循环（1k/4k/12k/24k；1/2/5/10 tick） |
| 按钮 | 无 | 无实体按钮，文本区域可点击 | 同视觉，交互扩展 |

## 5. 渲染 / 动画 / 音效 / 粒子

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 模型 | OBJ | 静态 OBJ | 动画延后（P5） |
| 可动件 | 无 | 无 | 同 |
| 粒子/烟/火焰 | 无 | 无 | 同 |
| 音效 | 无 | 无 | 同 |

## 6. 配方 / 数据

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 来源 | `Fluids.java` 的 `FT_Coolable` | `HeaterHeatexBehavior.COOLABLE` 硬编码 | 资源模块尚未导出 heatSteps/coolTarget（M3 暂缓项） |
| 数量/覆盖 | 16 项（含蒸汽 4 项） | 16 项 | 同 |
| 副产物/概率 | 无 | 无 | 同 |

## 7. 已知问题 / 未实现

- 输入/输出不限制在 facing 轴（网络架构决定），任意面可接管道。
- 端口已补（4 角/4 方向）；端口 I/O 配置已接入。
- 文本输入改为循环预设；不能输入任意值。
- 识别器改变类型会清空两罐（老 `setType` / `setupTanks` 语义）。
- 输入非可冷却流体时，老版把两罐类型设为 NONE；本模组保留所选类型但不再转换（显示上等价于空罐）。
- 右键优先修复（`分析/92`）：手持不匹配流体容器时不再吞右键；有菜单的机器继续开 GUI，潜行直接跳过流体交互。

## 8. 后续

- 资源模块导出 `heatSteps`/`coolTarget` 后改为数据驱动。
- 端口方向/面限制已做；HBM 网无侧节点仍是已知限制。
- UI 专项阶段可加文本输入（若确需任意值）。
