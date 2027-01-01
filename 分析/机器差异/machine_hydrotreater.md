# machine_hydrotreater（加氢处理机）差异登记

- 日期：2026-10-25
- 状态：✅ 功能实现（含 GUI）；待世界内验收
- 审计：`分析/118_A3加氢处理审计.md`、`hbm_work/audit/hydrotreater.tsv`
- 冒烟：`hbm_work/logs/n0/hydrotreater-server-smoke-run.log`

## 老版（1.7.10）

| 项 | 值 |
|---|---|
| 类 | `TileEntityMachineHydrotreater`；`GUIMachineHydrotreater` / `ContainerMachineHydrotreater` |
| 能量 | 1,000,000 FE；每操作 20,000 FE |
| 罐 | 0 原油 64,000；1 氢气 64,000（压力 1）；2 脱硫油 24,000；3 酸性气 24,000 |
| 槽位 | 11：0 电池、1/2 油桶输入/输出、3/4 氢桶（`SlotDeprecated`）、5/6 脱硫油桶、7/8 酸性气桶、9 识别器、10 催化转化器 |
| 配方 | `HydrotreatingRecipes`：100 mB 油 + 氢（压力 1）→ 脱硫油 + 酸性气 |
| 处理 | 每 2 tick 执行一次，**瞬时**完成，无进度条；需要槽 10 有 `catalytic_converter` |
| 端口 | `TilePortShapes.refinery`：4 角，每个角两个外侧面；不可从下方连接 |
| GUI | 176×238，旧 `gui_hydrotreater.png`；罐 35/53/125/143，能量 17，槽位同容器 |

## 本 port

| 项 | 实现 |
|---|---|
| 行为 | `HydrotreaterBehavior` |
| 配方 | `HydrotreatingRecipe` + 6 条 JSON（`data/hbm1201machine/recipes/hydrotreating_*.json`） |
| 能量 | 1M FE、20k FE/操作；电池槽 0；无升级槽 |
| 罐 | 油 64k（识别器可改）、氢 64k 固定压力 1、脱硫油/酸性气各 24k |
| 槽位 | 11：氢桶槽 3/4 保留为不可用占位（老版 `SlotDeprecated`） |
| 催化剂 | 槽 10 必须有 `catalytic_converter`，否则不处理、不耗电 |
| 处理 | 每 2 tick 一次，瞬时完成；100 mB 油 + 配方氢量（5/10 mB）→ 配方输出 |
| 压力层 | 氢气柜在流体网压力层 1，油/输出在压力层 0；`Tanks.viewAtPressure` 分层暴露 |
| 端口 | 4 角（`MachinePorts` / `MachinePortDirections`），按面 I/O |
| GUI | `HydrotreaterMenu` + `HydrotreaterScreen`（176×238，旧纹理；四罐+能量+催化剂提示） |

## 配方范围（老版 6 条，全部移植）

| 输入（100 mB） | 氢（压力 1） | 输出 1 | 输出 2 |
|---|---|---|---|
| oil | 5 | oil_ds 90 | sourgas 15 |
| crackoil | 5 | crackoil_ds 90 | sourgas 15 |
| gas | 5 | petroleum 80 | sourgas 15 |
| diesel_crack | 10 | diesel 80 | sourgas 30 |
| diesel_crack_reform | 10 | diesel_reform 80 | sourgas 30 |
| coaloil | 10 | coalgas 80 | sourgas 15 |

- 序列化器把默认注册表的 `Fluids.EMPTY` 视为非法 id 并抛错，避免拼错流体后静默注册不可用配方。
- 老版 `DIESEL_REFORM` 对应现代 `hbm1201resource:diesel_reform`。

## 差异 / 暂缓

- 老版 `SlotDeprecated` 的氢桶槽 3/4 仍显示，但不可放入任何物品（与老版一致）。
- 老版 `tanks[0].setType(9, slots)` 的识别器只作用于油罐；本 port 行为相同。
- 老版输出罐会无条件按配方改类型；本 port 只在**输出罐为空**时切换，避免有残留时混液。
- 未做：污染/粒子/音频、压力层管道世界内接管验收、GUI 视觉验收。

## 验证

- machine compile/publish、nuclear compile ✅。
- 服务端 `Done (`；6 条配方解析 0 错误。
- headless（RCON + 方块 NBT）：
  - 64,000 mB oil + 64,000 mB H₂(1 PU) + 1M FE + 催化转化器 → 41 次操作：
    oil 59,900、H₂ 63,795、oil_ds 3,690、sourgas 615、FE 180,000；
  - 同条件去掉催化转化器 → 无输出、FE 保持 1,000,000。
- 审计 `分析/118` FAIL=0。
