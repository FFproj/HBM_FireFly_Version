# machine_refinery 与老版差异

- 状态：✅ 功能完成（2026-10-24，待用户测试）
- 老版类：`MachineRefinery` / `TileEntityMachineRefinery`
- 老版源码：`_old-hbm-src/.../tileentity/machine/oil/TileEntityMachineRefinery.java`、`inventory/container/ContainerMachineRefinery.java`、`inventory/gui/GUIMachineRefinery.java`、`inventory/recipes/RefineryRecipes.java`
- 相关分析 / 指令：`分析/指令记录/CMD-2026-10-24-046_精炼厂实现.md`、`分析/103_精炼厂审计.md`、`分析/家族批次/石油加工家族.md`
- 本模组实现：`RefineryBehavior` / `RefineryMenu` / `RefineryScreen`、`RefineryRecipe`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 运行模式 | 每 tick 100 mB HOTOIL/热裂解油 → 4 输出 | 同 | 同 |
| 固体副产物 | 每 10 次操作产出硫/油焦 | 同（油焦统一 `oil_tar`） | 老版 metadata 变体未拆 |
| 爆炸/起火 | `IOverpressurable` + 起火逻辑 | 未移植 | 后续安全批次 |
| 污染 | SOOT | 无 | 污染系统未移植 |
| 音频 | 循环锅炉声 | 无 | 延后 |
| 输入容器 | 槽 1/2 罐装 | 同 | 压力 0，容器可用 |
| 输出容器 | 4 组槽 3/4…9/10 | 同（10 tick 节流） | 同 |
| 电池槽 | 槽 0 | 同 | 同 |

## 2. 数值

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| FE 容量 | 1,000 | 1,000 | 同 |
| 每次操作 | 5 FE / 100 mB | 5 FE / 100 mB（JSON） | 同 |
| 输入罐 | HOTOIL 64,000 | 同（可识别器改类型） | 同 |
| 输出罐 | 4 × 24,000 | 同 | 同 |
| 固体 | 每 10 次操作 1 个 | 同 | 同 |
| 压力 | 0 | 0 | 同 |

## 3. 接口 / 端口 / 槽位

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 槽位数量 | 13 | 13 | 同 |
| 槽位坐标 | 0(158,108)、1/2(12,90/108)、3-10(64/82/100/118,90/108)、11(38,90)、12(38,108) | 同 | 同 |
| 自动化可访问槽 | `{11}` 抽取 | 六面可插入 0/1/3/5/7/9/12，可抽取 2/4/6/8/10/11 | 更严格/更安全 |
| 端口 | refinery 4 角/8 方向 | `MachinePorts` 4 角 + 方向；按面 I/O 配置 | 同数据 + 新配置 |
| 压力 | 0 | 0 | 同 |

## 4. GUI

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 贴图/尺寸 | `gui_refinery.png` 182×240 | 同 | 同 |
| 槽位 | 同上；玩家 158/216 | 同 | 同 |
| 储罐 | 输入 12,17,16×70；输出 64/82/100/118,35,16×52 | 同 | 同 |
| 能量条 | 158,18,16×88 | 同 | 同 |
| 彩色管道 | 按产出流体染色 | 未做 | 后续 UI |
| 按钮 | 无 | 无 | 同 |

## 5. 渲染 / 动画 / 音效 / 粒子

- 静态 OBJ/切片；无动画/音效/粒子/火焰；老版爆炸起火未做。

## 6. 配方 / 数据

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 来源 | `RefineryRecipes` 4 条 | `hbm1201machine:refinery` JSON 4 条 | D25 |
| HOTOIL | 50 heavy/25 naphtha/15 light/10 petroleum + sulfur | 同 | 同 |
| HOTCRACKOIL | 40 naphtha_crack/30 lightoil_crack/15 aromatics/15 unsaturateds + oil_tar | 同 | 同 |
| HOTOIL_DS | 30 heavy/35 naphtha_ds/20 lightoil_ds/15 unsaturateds + oil_tar | 同 | 同 |
| HOTCRACKOIL_DS | 35 naphtha_ds/35 lightoil_ds/15 aromatics/15 unsaturateds + oil_tar | 同 | 同 |

## 7. 已知问题 / 未实现

- 老版爆炸/起火/倾斜检查/污染/音频/彩色管道未做。
- `oil_tar` 的 crack/paraffin metadata 变体统一为一个物品。
- 输入 HOTOIL 需要热油链或 `hotoil_bucket`；热锅炉未做。
- 世界内验收待用户。

## 8. 后续

- 爆炸/起火/污染批次。
- 热油/热锅炉链，使精炼厂可自持。
- GUI 彩色管道。
