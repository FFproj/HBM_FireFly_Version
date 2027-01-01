# 54 M4 矿物掉落 / 世界生成 / Tag 完成

> 2026-10-23。按 `CMD-2026-10-23-002` 推进 M4。
> 数据源：老 `BlockOre` / `BlockDepthOre` / `BlockNetherCoal` / `BlockSmolder`、`HbmWorldGen`、`WorldConfig`、`DungeonToolbox`、`DepthDeposit`、`SchistStratum`。

## 1. 矿物掉落（51 个战利品表）

- 51 个 `ore_*` 方块全部生成 `loot_tables/blocks/<id>.json`。
- 22 个矿石使用自定义掉落，其余 29 个 self-drop。
- 7 个此前缺失的掉落物品已注册：

| 物品 | 用途 |
|---|---|
| `fluorite` | `ore_fluorite` 2–4 |
| `niter` | `ore_niter` 2–4 |
| `sulfur` | `ore_sulfur` / `ore_nether_sulfur` 2–4 |
| `lignite` | `ore_lignite` 1 |
| `cinnebar` | `ore_cinnebar` / `ore_depth_cinnebar` 1 / 2–4 |
| `oil_tar` | `ore_oil` 1（老 metadata CRUDE） |
| `coal_infernal` | `ore_nether_coal` 1 |

- 特殊映射：
  - `ore_rare` / `ore_gneiss_rare` → `chunk_ore_rare`
  - `ore_asbestos` / `ore_gneiss_asbestos` → `ingot_asbestos`
  - `ore_coltan` → `fragment_coltan`
  - `ore_cobalt` 4–9 / `ore_nether_cobalt` 5–12 → `fragment_cobalt`
  - `ore_nether_fire` → 10% `ingot_phosphorus`，否则 `powder_fire`
  - `ore_depth_zirconium` → `nugget_zirconium` 2–3
  - `ore_depth_borax` → `powder_borax`
  - `ore_depth_nether_neodymium` → `fragment_neodymium` 2–3
  - `ore_alexandrite` → `gem_alexandrite`，fortune 上限 2
- 丝绸之触：`BlockOre` 系（含 Outgas / NetherCoal / 普通矿）保留矿石方块；`ore_oil`、`BlockSmolder`、`BlockDepthOre` 无丝绸。
- 时运：使用 `minecraft:ore_drops` 公式；`ore_nether_smoldering` 无时运。

生成器：`hbm_work/gen/gen_ore_loot.mjs` → `hbm_work/ports/ore_loot_report.tsv`。

## 2. 世界生成

### 新增宿主石

- `stone_gneiss`（石墨页岩，1.5 硬度 / 10 抗性）
- `stone_depth`（深层岩石，不可破坏）
- `stone_depth_nether`（下界深层岩石，不可破坏）

### 数据驱动 feature

- **39 个 configured feature / 55 个 placed feature / 55 个 biome modifier**。
- 主世界：铀/钍/钛/硫/铝/铜/萤石/硝石/钨/铅/铍/稀土/褐煤/石棉/朱砂/钴 + 亚历山德里特（1/100 稀有）。
- **深层板岩适配（2026-10-23 追加）**：14 个主世界矿（铀/钍/钛/硫/铝/铜/萤石/硝石/钨/铅/铍/稀土/钴/朱砂）额外生成在 **y -64..0 的 deepslate**：
  - configured feature 增加 `minecraft:deepslate_ore_replaceables` target，深板岩目标 state 为 `deepslate_ore_*` 变种；
  - 每个矿独立的 `*_deepslate` placed feature，count 取原值一半（至少 1），height `-64..0`；
  - **14 个 `deepslate_ore_*` 方块/物品**：贴图由老矿贴图把石头背景色（0x68/0x74/0x7F/0x8F）替换为原版深板岩像素生成，矿点保留；
  - 方块属性：`MapColor.DEEPSLATE`、`SoundType.DEEPSLATE`、硬度/抗性同原矿；
  - 掉落表对应变种：丝绸/self-drop 为 `deepslate_ore_*`，普通掉落同原矿；
  - tags 同步加入 `forge:/c: ores`、材料分组、`minecraft:mineable/pickaxe`；
  - 名称：`Deepslate <old name>` / `深层板岩<中文名>`，并回填原矿中文名。
- 主世界 gneiss：`stone_gneiss` 团块 + 铁/金/铀/铜/石棉/锂/稀土/气页岩。
- 主世界 depth：`stone_depth` 团块（y 0–3）+ 朱砂/锆/硼砂深层矿。
- 下界：铀/钨/硫/磷/煤/钴 + `stone_depth_nether`（y 0–3 与 125–127）+ 钕。
- 末地：`ore_tikite`。
- 生成器：`hbm_work/gen/gen_ore_worldgen.mjs` → `hbm_work/ports/ore_worldgen_report.tsv`。

### 与老版的差异（明确记录）

- gneiss 老版用 `NoiseGeneratorPerlin` 在 y≈30 生成层状岩层；本轮用 `minecraft:ore` 团块近似。
- depth 老版用 `DepthDeposit` 球形填充 + `stone_depth` 外壳；本轮用 depth 石团块 + 矿 feature 近似。
- 未实现：`ore_oil` / `ore_oil_sand` / `ore_bedrock_oil`、coltan 大矿床、australium 固定区域、下界 `ore_nether_smoldering` 表面生成、gas bubble、结构。见待办 `2026-10-23_M4世界生成剩余项.md`。
- deepslate 变种只覆盖**实际在深板岩生成的 14 个矿**；下界/末地/gneiss/depth 矿、以及褐煤/石棉/亚历山大石/schrabidium（不生成在深板岩）没有 deepslate 变种。
- 贴图是“替换石头背景”自动生成，不是手工重绘；灰色矿（铀/钨/铅等）对比度可能不如彩色矿，必要时再手工修。
- 深度矿方块当前可正常挖掘（老版需要 `IDepthRockTool` 才可破坏深层岩石），工具门控随机器/工具批次补。

## 3. Tag

生成 **1023** 个标签文件：

- `forge:` 与 `c:`：
  - `ores` + 按材料的 `ores/<material>`（uranium / thorium / titanium / sulfur / niter / copper / tungsten / aluminium / fluorite / lead / schrabidium / beryllium / lignite / asbestos / coal / plutonium / phosphorus / cobalt / iron / gold / lithium / rare / cinnebar / zirconium / borax / alexandrite / australium / coltan / tikite / osmiridium）
  - `ingots` / `ingots/<material>`
  - `dusts` / `dusts/<material>`
  - `nuggets` / `nuggets/<material>`
  - `plates` / `plates/<material>`
  - `gems` / `gems/<material>`
  - `storage_blocks` / `storage_blocks/<material>`
  - `raw_materials` / `raw_materials/<material>`
- 原版：`minecraft:mineable/pickaxe`（51 矿 + 3 宿主石）。
- 生成器：`hbm_work/gen/gen_resource_tags.mjs` → `hbm_work/ports/ore_tags_report.tsv`。

## 4. 验证

- `m4-resource-compile/publish`、`m4-machine-publish`、`m4-nuclear-compile` ✅
- 客户端冒烟 BUILD SUCCESSFUL；resource 缺失贴图 0。
- 专用服务器（已有世界）：`Done (7.827s)`，无注册/标签/解析错误。
- **全新世界生成测试**：`run/m4test`（已删除）`Done (12.818s)`，无 worldgen/feature/codec 异常。
- devmonitor：`byException=0`、`findings=0`、`neverFired=0`。
- 审计：`hbm_work/gen/audit_m4.sh` → `hbm_work/audit/m4.tsv` → `分析/53_M4矿物审计.md`，FAIL=0。

## 5. 下一步

- **M5 机器零件/升级/钻头/电池/电路**（M1–M4 内容层收口后的机器层）。
- 或先由用户进新世界验收矿脉密度/掉落/标签，再决定是否调世界生成数值。
- 基岩矿仍暂缓（依赖挖掘机/Slopper）。

## 6. 注意

- 世界生成只在**新世界/未生成区块**生效；已有世界的旧区块不会补矿。
- 掉落表优先于方块 `getDrops`，不要同时在 `OreBlock` 里再写掉落，避免双份。
- `ore_oil` 的 `oil_tar` 目前只注册 CRUDE 单 id；老 metadata 的 CRACK/COAL/WOOD/WAX/PARAFFIN 变体未拆，后续油品批次补。
