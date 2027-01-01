# machine_electrolyser（电解机）差异登记

- 日期：2026-10-25
- 状态：✅ 流体模式功能实现（含 GUI）；金属/铸造模式暂缓；待世界内验收
- 审计：`分析/117_A2电解机审计.md`、`hbm_work/audit/electrolyser.tsv`
- 冒烟：`hbm_work/logs/n0/electrolyser-server-smoke-run2.log`

## 老版（1.7.10）

| 项 | 值 |
|---|---|
| 类 | `TileEntityElectrolyser`；`GUIElectrolyserFluid` / `ContainerElectrolyserFluid` |
| 能量 | 20,000,000 FE；每个处理 tick 扣 10,000 FE（`usageFluid`） |
| 罐 | 0 输入 / 1、2 输出，各 16,000；3 号 16,000 硝酸（金属模式专用） |
| 槽位 | 14 + 1：0 电池、1–2 升级、3 识别器、4 识别器 take-only、5/6 输入空桶、7/8/9/10 输出空桶、11–13 副产物；14 为金属模式输入 |
| 配方 | `ElectrolyserFluidRecipes`：输入流体 → 最多 2 个输出流体 + 最多 3 个固体副产物 |
| 处理 | `progress++`、`power -= usage`；`duration = base × max(1 − 0.25 × (speed − min(power,1)), 0.2)`；`cycles = min(1 + overdrive × 2, 7)` |
| `usageFluid` | `10,000 − 10,000 × powerLevel / 4 + 10,000 × speedLevel` |
| 端口 | 16 个：北端 3、西侧 5、东侧 5、南端 3 |
| GUI | 210×204，旧 `gui_electrolyser_fluid.png`；罐 42/96/116，能量 186，进度 62 |
| NBT | 罐 `t0..t3`、`progressFluid`、`processFluidTime`、`power` |

## 本 port

| 项 | 实现 |
|---|---|
| 行为 | `ElectrolyserBehavior`（流体模式） |
| 配方 | `ElectrolysisRecipe` + 8 条 JSON（`data/hbm1201machine/recipes/electrolysis_*.json`） |
| 能量 | 20M FE、10k FE/t；槽 0 电池放电；usage/speed/overdrive 公式与老版一致 |
| 罐 | 输入 + 2 输出，各 16,000；按配方自动切换输出类型；`FluidPortConfig` 按面 I/O |
| 槽位 | 14：0 电池、1–2 升级、3 识别器、4 take-only、5/6 输入空桶、7/8/9/10 输出空桶、11–13 副产物 |
| 固体副产物 | 通过 core `ItemSlotUtil` 写入 take-only 槽 |
| GUI | `ElectrolyserMenu` + `ElectrolyserScreen`（210×204，旧纹理；三罐、能量条、进度条、就绪灯） |
| 端口 | 16 个（`MachinePorts` / `MachinePortDirections`），按面 I/O |
| 注册 | `MachineRegistry` CONSUMER 20M FE；`ModMenus.ELECTROLYSER`；`CommonSetupEvents`；`ClientSetupEvents` |

## 配方范围（老版 8 条，全部移植）

| 输入 | 输入量 | 时长 | 输出 1 | 输出 2 | 固体副产物 |
|---|---|---|---|---|---|
| water | 2,000 | 10 | hydrogen 200 | oxygen 200 | — |
| heavywater | 2,000 | 10 | deuterium 200 | oxygen 200 | — |
| vitriol | 1,000 | 20 | sulfuric_acid 500 | chlorine 500 | powder_iron、ingot_mercury |
| slop | 1,000 | 20 | mercury 250 | — | niter×2、powder_limestone×2、sulfur |
| redmud | 450 | 20 | mercury 150 | lye 50 | powder_titanium×3、powder_iron×3、powder_aluminium×2 |
| alumina | 200 | 40 | carbondioxide 100 | — | powder_aluminium×7、fluorite×2 |
| potassium_chloride | 250 | 20 | chlorine 125 | — | dust×1 |
| calcium_chloride | 250 | 20 | chlorine 125 | calcium_solution 125 | — |

- **水使用 `minecraft:water`**：资源模块的 `ModFluids` 有意跳过 water/lava，`hbm1201resource:water`
  并不存在；Forge 流体注册表是默认注册表，未知 id 会静默返回 `EMPTY`。
- `ElectrolysisRecipe.Serializer` 现在把 `EMPTY` 视为缺失并抛错，避免拼错 id 后注册出永远不匹配的配方。
- 为 `potassium_chloride` 的老版副产物补移植了 `dust`（M2，旧版玩笑物品“Dust/灰尘”）。

## 差异 / 暂缓

- **金属/铸造模式未移植**：老版同一 TE 的矿石电解、14 号槽、左侧/右侧浇筑（`CrucibleUtil`）、
  硝酸罐（tank 3）与 GUIMetal 切换按钮均不在本批范围。
- 老版 GUI 在 (8,82) 有切换金属/流体界面的按钮；本 port 只有流体界面。
- 配方未匹配时的基准时长取 20 而非老版 100（无配方时不处理，无行为差异）。
- 未做：污染/粒子/音频、金属模式、世界内 GUI 视觉验收、端口实际接管验收。

## 2026-10-25 世界内反馈修复

### 1. 无法灌水

- 根因：构造器用 `fluid("water")` 设置默认流体，但资源模块不注册 `hbm1201resource:water`
  （`ModFluids` 跳过 water/lava）。Forge 默认注册表对未知 id 返回 `Fluids.EMPTY` 而不是 null，
  于是输入罐被锁定为 `EMPTY`，`isFluidValid` 拒绝一切真实水。
- 修复：构造器改用 `Fluids.WATER`；`HbmFluidTank.setFluid/readFrom` 把 `Fluids.EMPTY` 当作
  “未设置”，旧存档里的 `t0_type=minecraft:empty` 会在 `load` 时迁移回水（同锅炉）。
- 验证：水桶进入槽 5 → 输入罐 1,000 mB 水、槽 6 出现空桶；`minecraft:empty` 旧标签不再残留。

### 2. 方块比正常大一圈（含后续渲染残留）

- 根因：切片清单把 OBJ 的边界接触格也当作实体格；每个实体格都是整方块碰撞，
  而老版碰撞只覆盖 `getAllDimensions()` 的结构范围。边界薄片/悬空细节因此变成一圈多余方块。
- 第一版只裁了 SOLID，方块不再碰撞，但 CELLS/RENDER 仍在：悬空切片继续渲染，
  玩家走进该体积时会看到模型内壁（穿模），残留切片也像阴影。
- 最终修复：`ManualSliceManifests` 把 `machine_electrolyser` / `machine_fluidtank` 的
  **CELLS / SOLID / RENDER 全部**裁到老结构范围（电解机 x -1..3、y 0..3、z -5..5；
  储罐 x -2..2、y 0..2、z -1..1）。多余格子的模型、碰撞、选择框一起消失。
- 旧存档迁移：`ManualSliceManifests` 记录被移除的格子；`MachineBlockEntity.onLoad`
  在区块重载时删除仍链接到本 master 的旧结构块（先清 master 链接，避免触发整机拆除）。
  结构块自身也会在 `SlicedMachinePartBlockEntity.onLoad` 检测 `isObsolete(offset)` 并自删，
  不依赖 master 所在区块的加载顺序。
- 结果：电解机结构格 254 → 182，储罐 81 → 42。
- **2026-10-25 补修（CMD-073）**：贴图缺失/纯黑不只是一圈外表面：老 `RenderElectrolyser`
  关闭背面剔除，且透明像素（RGB=0）在 solid 下会画黑。已用 `gen_slices_from_full.mjs` 从
  完整 OBJ 按 cell 切分，写正反绕序，并把 master/part/item 的 `render_type` 改为 `cutout`
  （对齐老 alpha test）。待客户端重启复测。

## 验证

- core/machine publish、nuclear compile ✅（`water-fix-*.log`）。
- 服务端 `Done (`；8 条配方解析 0 错误。
- headless（RCON + 方块 NBT）：
  - 16,000 mB water + 1M FE → 1,600 mB hydrogen + 1,600 mB oxygen（8 次），机器 `formed:1b`；
  - 16,000 mB potassium_chloride → 625 mB chlorine + 5× `dust`（5 次），余 14,750 mB 输入；
  - 水桶槽位 → 1,000 mB 水 + 空桶；`minecraft:empty` 旧存档迁移成功。
- 切片迁移冒烟（两次启服）：旧缩进格上的结构块在重载后删除，保留格结构块存活，整机仍 `formed`。
- 审计 `分析/117` FAIL=0。
