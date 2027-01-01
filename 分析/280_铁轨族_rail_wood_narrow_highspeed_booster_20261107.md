# 280 铁轨族：rail_wood / rail_narrow / rail_highspeed / rail_booster

- 日期：2026-11-07
- 基线：HEAD `7c978b1`（A2），覆盖 116/129
- 状态：✅ 实现 + 冒烟 PASS，**待游戏内验收（贴图/速度/弯道/坡道）**
- 关联：`分析/277`（电台批次）、接续卡 51、`CMD-2026-11-07-307`

---

## 0. 结论

| 项 | 结果 |
|---|---|
| 覆盖 | **116 → 120/129**（4 台铁轨由骨架转为已实现），剩余骨架 9 |
| 方块 | `LegacyRailBlock extends RailBlock` + `LegacyBoosterRailBlock`，使用 Forge `IForgeBaseRailBlock` 钩子 |
| 注册 | 从 `ModBlocks.MACHINES` 拆到 `ModBlocks.RAILS`（普通 `BlockItem`） |
| 资源 | 原版轨道模板 + HBM 贴图（含 wood/narrow 的 `_turned` 弯道图） |
| 标签 | `minecraft:rails`、`mineable/axe|pickaxe` |
| 冒烟 | `smoke_rails.sh` **8/8**；client-render PASS；gate PASS |

---

## 1. 老版行为（证据）

`ModBlocks.java`：

| id | 类 | 参数 |
|---|---|---|
| `rail_wood` | `RailGeneric("axe", 0)` | `maxSpeed = 0.2`，flexible，slopable |
| `rail_narrow` | `RailGeneric("pickaxe", 0)` | `maxSpeed = 0.4`（默认），flexible |
| `rail_highspeed` | `RailGeneric` | `maxSpeed = 1.0`，`flexible = false`（“Cannot be used for turns!”） |
| `rail_booster` | `RailBooster extends RailGeneric` | `maxSpeed = 1.0`、inflexible；`onMinecartPass` 把 `motionX/Y/Z *= 1.15` |

- `RailGeneric` 继承 `BlockRailBase`，`isFlexibleRail` 返回 `!isPowered()`（普通轨道恒为 true），
  `canMakeSlopes` 恒为 true。
- 贴图：`rail_<name>.png`；`flexible` 时额外注册 `rail_<name>_turned.png`，`getIcon`
  在 metadata ≥ 6（弯道）时使用 turned 图；inflexible 的 highspeed/booster 只有平直图。
- 硬度和抗性：5.0 / 10.0；创造标签 “Transport”。
- 配方（`CraftingManager.reg2`）：
  - wood ×16：木棍 + 植物绳；
  - narrow ×64：钢梁；
  - highspeed ×16：钢锭 + 铁板；
  - booster ×6：钢锭 + 铁板 + 混合级锭（mingrade）+ 铜线圈。

---

## 2. 实现

### 2.1 方块

- `common/block/LegacyRailBlock extends RailBlock`：
  - 构造参数 `maxSpeed`、`flexible`；
  - 覆写 `getRailMaxSpeed`（Forge `IForgeBaseRailBlock`）与 `isFlexibleRail`；
  - `appendHoverText` 复刻老工具提示：`Speed: 50%/250%`（§c/§9）与
    `Cannot be used for turns!`。
- `common/block/LegacyBoosterRailBlock extends LegacyRailBlock`：
  - `onMinecartPass` 将 `getDeltaMovement()` 三个分量 × 1.15（Forge 在矿车每 tick
    经过轨道时调用，等价于 1.7 的 `onMinecartPass`）。
- 属性：`noCollission().strength(5.0F, 10.0F).requiresCorrectToolForDrops()`，
  wood 用 `SoundType.WOOD`，其余 `METAL`。

### 2.2 注册拆分

- `ModBlocks.RAILS`（`Map<String, RegistryObject<LegacyRailBlock>>`）单独注册 4 台；
  `registerMachines` 跳过这 4 个 id（`RAIL_IDS`）。
- `ModItems.registerMachineItems` 跳过铁轨，追加普通 `BlockItem`，仍进入同一个
  `ModItems.MACHINES` 列表（创造标签顺序不变）。
- 共享 `ModBlockEntities.MACHINE` 不再包含铁轨（无 BE）。
- 覆盖审计 `audit_machine_coverage.mjs` 的 `IMPLEMENTED` 种子加入 4 个 id（家族“铁轨”）。

### 2.3 资源

- 新脚本 `hbm_work/gen/gen_rail_assets.mjs`：按原版模板生成
  - `blockstates/<name>.json`（10 个 `shape` 变体，照抄原版 `rail.json` 的旋转）；
  - `models/block/<name>.json`（`rail_flat`）、`_corner`（`rail_curved`）、
    `_raised_ne/_raised_sw`（`template_rail_raised_*`）；
  - `models/item/<name>.json`（`item/generated`）。
- 贴图：沿用 `textures/block/rail_*.png`；从老 jar 补 `rail_wood_turned.png`、
  `rail_narrow_turned.png`（弯道图，仅 flexible 的两种使用）。
- 删除旧的骨架 `models/machines/rail_*.obj/.mtl`（不再使用）。
- 标签：
  - `data/minecraft/tags/blocks/rails.json`（4 个 id；`BaseRailBlock.isRail` 依赖）；
  - `mineable/axe.json`（rail_wood）、`mineable/pickaxe.json`（其余 3 个）。
- 配方（`data/hbm1201machine/recipes/`）：
  - `rail_wood` ×16：木棍 + `minecraft:string`（代替缺失的植物绳）；
  - `rail_highspeed` ×16：`forge:ingots/steel` ×8 + `forge:plates/iron` ×1。

---

## 3. 验证

| 项 | 结果 |
|---|---|
| 构建 | `compileJava processResources` BUILD SUCCESSFUL |
| `smoke_rails.sh` | **8/8**：4 种直轨放置/形状、矿车在木轨上行驶、强动力轨加速（MotionX 2.21 vs 木轨 0.007）、矿车在高速轨上行驶 |
| `smoke_client_render.sh` | PASS（无缺失贴图/烘焙失败） |
| `dev_gate` | PASS（render FAIL=0 WARN=20、coverage 120/129、resource paths FAIL=0） |
| 覆盖/策略 | `分析/98`、`分析/122`、`hbm_work/audit/*` 已重新生成 |
| 回归 | 见 CMD-307 §4 |

日志：`hbm_work/logs/n0/rails-*.log|.rcon.txt`、client-render 日志。

---

## 4. 偏差 / 已知差异

| 项 | 说明 |
|---|---|
| 注册结构 | 铁轨不再走机器注册（无 `MachineBehavior`/BE/端口/切片）；改为独立 `RAILS` + 普通 `BlockItem` |
| 配方缺口 | `rail_narrow`（钢梁缺失）与 `rail_booster`（mingrade 锭缺失）**暂无配方**；`rail_wood` 用线代替植物绳 |
| 弯道贴图 | 1.20 用原版轨道模板；wood/narrow 的弯道使用 `_turned` 贴图，highspeed/booster 用平直图（与老 `getIcon` 一致） |
| 最高速度 | 通过 Forge `getRailMaxSpeed` 返回 0.2/0.4/1.0，等价于老覆写 |
| 加速 | `onMinecartPass` 每 tick ×1.15；实测可超过 1.0 的 `maxSpeed`（老版同样直接乘 motion） |
| 工具 | `requiresCorrectToolForDrops` + mineable 标签；旧版 harvest level 0（木/金工具可用） |
| 碰撞 | `noCollission`（原版轨道语义） |

---

## 5. 待游戏内验收

1. 四种轨道贴图/弯道/坡道外观。
2. 木轨 50% 速度、高速轨 250% 速度与“不能转弯”手感。
3. 动力轨的加速与高速稳定性（矿车飞出/脱轨情况）。
4. 工具提示（Speed / Cannot be used for turns）。
5. 配方可用性（wood/highspeed）；narrow/booster 暂无配方（是否补替代配方待定）。
