# heater_oilburner 与老版差异

- 状态：✅ 功能完成（2026-10-23，待用户测试）
- 老版类：`BlockHeaterOilburner` / `TileEntityHeaterOilburner`
- 老版源码：`_old-hbm-src/.../tileentity/machine/TileEntityHeaterOilburner.java`、`inventory/gui/GUIOilburner.java`、`inventory/container/ContainerOilburner.java`
- 相关分析 / 指令：`分析/指令记录/CMD-2026-10-23-033_加热器家族收尾.md`、`分析/91_加热器家族审计.md`
- 本模组实现：`HeaterOilburnerBehavior` / `HeaterOilburnerMenu` / `HeaterOilburnerScreen`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 运行模式 | ON/OFF 开关，燃烧液体燃料产热 | 同 | 同 |
| 批次/单件 | 每 tick 按 setting 烧 mB | 同 | 同 |
| 自动装载/输入队列 | `FluidTank#loadTank(0,1,slots)` 从容器灌入 | 槽 0 容器 → 槽 1 空容器，每 10 tick 尝试 | 同语义；节流避免每 tick capability 分配 |
| 盖子/门/延迟 | 无 | 无 | 同 |
| 污染/副产物 | 燃烧时 SOOT（每 5 tick） | 无 | 污染系统未移植 |
| 升级 | 无 | 无 | 同 |
| 液体类型 | 任何 `FT_Flammable` 流体 | 资源模块 `FluidInfo.flammableEnergy>0` 的流体 | 同数据源 |
| 热源 | `IHeatSource` | 同 | 同 |

## 2. 数值

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 热量容量 | 100,000 TU | 100,000 TU | 同 |
| 燃烧速率 | setting 1–10 mB/t | 同 | 同 |
| 产热 | `flammableEnergy/1000 * mB` TU | 同 | 同 |
| 满热行为 | 满热不燃烧、不掉热 | 同 | 同 |
| 非燃烧衰减 | `max(heat/1000, 1)` | 同 | 同 |
| FE | 无 | 无（`PASSIVE`） | 同 |

## 3. 接口 / 端口 / 槽位

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 槽位数量 | 3 | 3 | 同 |
| 槽位坐标 | 输入 (26,17)、输出 (26,53)、识别器 (44,71) | 同 | 同 |
| 自动化可访问槽 | 默认全部 | 六面可插入 0/2，可抽取 1（输出） | 输出改 take-only |
| 插入/抽取权限 | 槽 1 `SlotTakeOnly`；识别器槽只接受识别器 | 同 | 同 |
| 流体罐 | 16,000 mB，HEATINGOIL 默认，INPUT | 同 | 同 |
| 压力 | 0 | 0（外部 Forge 门控） | 同 |
| 端口 | flare 4 面，方向按 facing | `MachinePorts` 4 格；`fluid_configurator` 可按面 NONE/INPUT/OUTPUT/BOTH；OUTPUT/NONE 不暴露（输入型） | 方向仍仅 overlay（F4）；HBM 网按单端口方向生效 |
| 碰撞/瞄准 | 3×3 结构由装配 parts 提供 | 自动铺 **3×3×2** slice part（y=0/y=1），每格全立方；任意格右键转发 master GUI | 见 `分析/92` §9；层数匹配 OBJ 高度 2 |

## 4. GUI

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 贴图/尺寸 | `gui_oilburner.png` 176×203 | 同 | 同 |
| 槽位坐标 | 同上；玩家 121/179 | 同 | 同 |
| 进度/状态显示 | 储罐 16×52、热量条 16×52、ON 图标 | 同 | 同 |
| 按钮/配置 | ON/OFF 点击区域 (80,54,16,14) | ON/OFF 区域 (70,54,35,14) | 用老贴图按钮整块命中区 |
| 燃烧速率 | 无 GUI 控件（ROR 设置） | 点击右上 `Rate N mB/t` 循环 1–10 | 扩展，替代 ROR；ROR 未移植 |

## 5. 渲染 / 动画 / 音效 / 粒子

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 模型 | OBJ | 静态 OBJ | 动画延后（P5） |
| 可动件 | 无 | 无 | 同 |
| 粒子/烟/火焰 | 无火焰粒子，烟通过 smoke 罐 | 无烟/粒子 | 污染/烟系统未移植 |
| 音效 | 无 | 无 | 同 |

## 6. 配方 / 数据

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 来源 | `FT_Flammable` 流体 trait | 资源模块 `FluidData` 的 `flammableEnergy` | 同数据 |
| 数量/覆盖 | 所有易燃流体 | 当前 153 种已注册流体中 `flammableEnergy>0` 者 | 同 |
| 副产物/概率 | 无 | 无 | 同 |

## 7. 已知问题 / 未实现

- 污染/烟罐未做。
- ROR 控制未做（`setstate` / `setburnrate` 值）；本模组用 GUI 速率按钮替代。
- 右键优先修复（`分析/92`）：手持不匹配流体容器时不再吞右键；有菜单的机器继续开 GUI，潜行直接跳过流体交互。
- 识别器改变类型会清空罐内液体（老 `FluidTank#setType` 语义）。
- 容器灌装只接受与当前罐类型匹配的流体（老 `FluidContainerRegistry` 语义）。

## 8. 后续

- 污染/烟系统批次补 `getSendingTanks` 与 SOOT。
- ROR 批次补 `setstate`/`setburnrate` 与只读值。
