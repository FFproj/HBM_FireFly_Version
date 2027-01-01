# machine_press 与老版差异

- 状态：✅ 本批实现（功能）；待用户测试
- 老版类：`BlockMachinePress` / `TileEntityMachinePress`
- 老版源码：`_old-hbm-src/.../tileentity/machine/TileEntityMachinePress.java`、`inventory/recipes/PressRecipes.java`
- 相关分析 / 指令：`分析/56`、`78`、`79`、`家族批次/冲压家族.md`；CMD-2026-10-23-021/022
- 本模组实现：`MachinePressBehavior`、`MachinePressMenu`、`MachinePressScreen`

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 能量 | 固体燃料，200 tick/操作 | 同 | |
| 预热器 | 相邻任意 `press_preheater` 加速 ×4 | 同 | |
| 加速 | `speed` 0-400，每 tick +1/+4，空闲 -1 | 同 | |
| 操作 | 200 press 单位，speed 400 时 25/tick | 同 | |
| 燃料 | 不足 200 tick 时自动补燃料，支持容器物品 | 同 | |
| 模具 | 每次操作磨损 1，耗尽消失 | 同 | |
| 输出 | 槽 3，满/不同物品时停止 | 同 | |
| 槽 4-12 | 老版 GUI 有 9 个槽，逻辑未使用 | 已注册空槽（`isItemValid=false`） | 保持 GUI 背景/hitbox 一致 |

## 2. 数值

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| `maxPress` | 200 | 200 | |
| `maxSpeed` | 400 | 400 | |
| `progressAtMax` | 25 | 25 | |
| 燃料/操作 | 200 | 200 | |

## 3. 接口 / 端口 / 槽位

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 槽位 | 0 燃料、1 模具、2 输入、3 输出、4-12 未用 | 0-3 同，4-12 不注册 | |
| 自动化 | `[0,1,2,3]` 六面；插 0/1/2，抽 3 | 同 | |
| 壳体代理 | 只有核心有 inventory 代理；3 格高的普通 dummy 无 TE | 物品能力只在核心（`MachineProxyInventory` 不含） | |
| 能量端口 | 无（固体燃料） | 无（PASSIVE） | |

## 4. GUI

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 贴图 | `gui_press.png` 176x**202** | 同 | 按 jar 的实际 GUI 尺寸（源码注释的 214 与贴图不符） |
| 槽位坐标 | 0 (26,53)、1 (80,17)、2 (80,53)、3 (140,35) | 同 | |
| 槽 4-12 | (8+i*18, 84) 9 个未使用槽 | 同（已加回，isItemValid=false） | 之前漏掉，导致空槽背景无 hitbox |
| 玩家背包 | 主背包 (8,120)、快捷栏 (8,178) | 同 | 按 jar 容器坐标；之前错用 132/190 |
| 燃烧图标 | (27,36)，u=0,v=202，14x14 | 同 | |
| 压头进度 | (79,35)，u=14,v=202，18 宽，按 press/200 | 同 | |
| 速度表 | 径向 gauge (34,25) | 仅 tooltip 文本 | 径向 gauge 绘制未移植 |
| 文本 | 名称/背包标题 | BaseScreen 标准 | |

## 5. 渲染 / 动画 / 音效 / 粒子

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 模型 | 3 格高 OBJ | 同（静态） | |
| 压头动画 | 有 | 无 | P5 |
| 操作音效 | `hbm:block.pressOperate` | 无 | 后续 |
| 粒子 | 无 | 无 | |

## 6. 配方 / 数据

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 来源 | `PressRecipes` 代码表 | `hbm1201machine:press` JSON | D25 |
| 已生成 | — | 24 条（4 FLAT + 13 PLATE + 6 WIRE + 1 CIRCUIT） | |
| 未生成 | coke→graphite、biomass、meteorite sword、log→resin、briquette×3、casing×4、printing×8 | 无对应物品/模具 | 见 `press_recipes_report.tsv` |
| 模具 | 33 个（含 stamp_book/printing） | 32 个（无 stamp_book/printing） | 印刷模具依赖书/页系统，延后 |

## 7. 已知问题 / 未实现

- 槽 4-12 未实现（老版也无逻辑）。
- 速度表径向绘制、压头动画、音效未做。
- 印刷/弹壳/煤砖/树脂/陨铁剑配方缺物品。
- 模具无合成配方（创造标签可取）。

## 8. 后续

- 补模具合成配方（老版 CraftingManager）。
- 补缺失产物后再补对应冲压配方。
- P5 压头动画 + 音效。
