# machine_catalytic_cracker（催化裂化塔）差异登记

- 日期：2026-10-25
- 状态：✅ 功能实现（无 GUI），待世界内输液测试
- 审计：`分析/113_A1裂化塔审计.md`、`hbm_work/audit/cracking.tsv`

## 老版（1.7.10）

| 项 | 值 |
|---|---|
| 类 | `TileEntityMachineCatalyticCracker` / `MachineCatalyticCracker` |
| 结构 | `getDimensions {0,0,3,3,2,3}` + 4 个附加盒；8 个端口 |
| 能量 | 无 |
| 罐 | input 4,000（默认 bitumen，可识别器改）；steam 8,000；out1 4,000；out2 4,000；spent steam 800 |
| 处理 | 每 5 tick，最多 2 次；每次 100 mB 输入 + 200 mB 蒸汽 → 配方输出 + 2 mB 废蒸汽 |
| 配方 | `CrackingRecipes` 12 条 |
| 交互 | 流体识别器改输入类型；看向时 `ILookOverlay` 显示 5 罐 |
| GUI | 无 |
| NBT | `tank0..tank4` |

## 本 port

| 项 | 实现 |
|---|---|
| 行为 | `CatalyticCrackerBehavior` |
| 配方 | `CrackingRecipe` + `data/hbm1201machine/recipes/cracking_*.json`（12 条） |
| 罐 | 5 罐，容量同老版；输出罐为 generic，按配方切换（非空冲突时停机） |
| 处理 | 每 5 tick 最多 2 次，数量同老版 |
| 端口 | 8 个端口（`MachinePorts`/`MachinePortDirections`），按面 `FluidPortConfig` 默认 BOTH；输入走 input/steam，输出走 out1/out2/spent |
| 识别器 | 只接受裂化表内流体；切换清空输入/输出量 |
| 显示 | 看向时 action bar 显示 5 罐（`CatalyticCrackerHudEvents`） |
| 角色 | `PASSIVE`（已从错误的 `CONSUMER` 修正） |
| 能量 | 无 |
| GUI | 无（同老版） |

## 差异/未做

- 老版 8 个端口各有固定方向；本 port 默认每个端口都 BOTH，可用流体侧面配置器按面改。老版端口方向的“输入/输出”语义由 `getReceivingTanks`/`getSendingTanks` 自动决定，我们同样按罐模式分流。
- 老版 `getAllDimensions` 的多盒结构在切片 manifest 中已生成；本 port 按切片放置。
- 端口在 2026-10-25 两轮对齐（CMD-058/059，最终版）：
  - `rotatePorts(SOUTH)` 有 X 镜像；整机 master 是完整 OBJ，主箱体 x -2..3、z -3..3；
  - 8 个端口贴四个外表面、每面 2 个：
    南 `(-1,0,3)/(2,0,3)`、北 `(-1,0,-3)/(2,0,-3)`、
    西 `(-2,0,±2)`、东 `(3,0,±2)`；
  - `SliceManifests` 恢复为用户已放置机器的实际 368 格（`hbm_work/ports/cracker_cells.tsv`）：
    恢复 z=3 层 64 格、去掉误加的 x=-3/x=4 四格；
  - headless：367 part、z=3=64、x=-3/4=0；拆 master 后 part 归零；0 错误；
  - 审计 `CELL-*`/`Z3-LAYER`/`PORT-DIRS` PASS。
- 该机器是 footprint-driven（RENDER 为空）：master 渲染整机 OBJ，part 不单独渲染；
  端口格与主箱体表面对齐，不再有突出的隐形方块。
- 拆除机器不再掉落结构 part（`MultiblockHelper.deformPositions` 去掉了 popResource）。
- 未做：爆炸（老版是否有？本机无）、音频、粒子、动画（老版基本静态）、JEI 配方页。
- 输出罐类型切换策略：本 port 在罐非空且类型不匹配时停机等待，老版 `setTankType` 会直接改类型（可能清空）；这是有意的安全差异。

## 验证

- machine `compileJava` BUILD SUCCESSFUL（`a1-cracker-compile*.log`）。
- 服务端 `Done (13.666s)`，配方解析 0 错误（`a1-cracker-server-smoke.log`）。
- 审计 `分析/113` FAIL=0。
