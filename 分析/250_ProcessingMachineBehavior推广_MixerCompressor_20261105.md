# 250 ProcessingMachineBehavior 推广：Mixer + Compressor

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；`behavior.processing` 6/68 → **8/68**
- 关联：CMD-2026-11-05-267、接续卡 23 §3

---

## 1. 选型

接续卡 23 原计划 Electrolyser + Hydrotreater，复核后**两者都不适合基类**：

| 机器 | 原因 | 结论 |
|---|---|---|
| Electrolyser | `cycles = 1 + overdrive*2` 的内循环：单 tick 内多次 `canProcess`/扣电/推进度，部分周期边界无法用基类“一次 canProcess + 一次扣电”表达 | ❌ 暂缓（需要“每 tick 多周期”钩子） |
| Hydrotreater | 无进度条，每 2 tick 整次结算一次配方；映射到基类需用 `gameTime % 2` 伪装 duration=1，语义不自然 | ❌ 暂缓 |
| **Mixer** | FE + 单进度 + 配方变体选择；`smoke_a4_mixer` 覆盖产出/固体输入/交换罐/菜单 | ✅ 迁移 |
| **Compressor** | FE + 单进度 + 双罐/压力；原无产出冒烟，本批补探针 | ✅ 迁移 |

## 2. Mixer 映射

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | 1（构造器 `setDuration(1)`） |
| `energyPerTick` | `consumption`，保留自定义公式 `50 + speed*150`、POWER 折扣、`*(over*3+1)`；升级上限仍为 SPEED/POWER 3、OVERDRIVE 6（不走 `MachineUpgrades` 的 cap 3） |
| `canProcess` | 配方变体选择/`selectedRecipeId` 解析/两罐绑定/`applyBound`/`setDuration(recipe.duration/(over+1))`；旧 `canProcess` 的全部前置条件（能量、液量、输出空间、固体输入）都在这里，保持 side effect 顺序 |
| `canOutput` | 输出罐容量（冗余校验，实际已在 canProcess 通过） |
| `finishProcess` | `complete(recipe, bound)`：扣两罐/固体、写输出罐 |
| `resetProgressOnNoEnergy` | **true**（旧实现任何前置失败都归零） |
| `redstonePaused` | `false` |
| `serverTick` | pre-super：dirty flush、电池放电、identifier；post-super：dirty flush |

`cycleRecipe()` 由直接写 `progress` 改为 `resetProgress()`。菜单零改动。
NBT：`super.save/load` + 旧 `inventory`/`in0`/`in1`/`out`/`progress`/`recipe`/`recipe_id` 双写双读。

## 3. Compressor 映射

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | `BASE_TIME=100`（构造器初始化） |
| `energyPerTick` | `powerRequirement`（`applyUpgrades` 每 tick 计算） |
| `canProcess` | `applyUpgrades` 设置 duration/power；**保留旧的严格能量判断** `energy <= powerRequirement`；匹配配方并检查输入液量/输出容量 |
| `canOutput` | 输出罐容量 |
| `finishProcess` | 扣输入罐、写输出罐 |
| `resetProgressOnNoEnergy` | **true**（旧实现前置失败归零） |
| `redstonePaused` | `false` |
| `serverTick` | pre-super：dirty flush、电池放电、identifier、`input.setPressure`、`setupOutput`；post-super：dirty flush |

`setCompression` 改为 `resetProgress()`；`processTime()`/`powerRequirement()`/`isRunning()` 保留，菜单零改动。
NBT：`super.save/load` + 旧 `inputTank`/`outputTank`/`compression`/`progress`/`side_*` 双写双读。

### 3.1 顺带修复：输出罐被空输入清空

旧 `setupOutput` 在无配方时执行 `setType(output, input.getFluid())`。输入罐是 generic tank，
耗尽后 `setAmount(0)` 会释放类型 → 下一 tick `input.getFluid()==null` → `setType(output, null)`
把刚产出的流体清空。本批在 `inputFluid == null` 时直接返回，保留输出罐内容。
新探针 `smoke_render_state` 直接验证“石油 2000 → 输出罐 2000 @ pressure 1”。

## 4. 行为差异

| 项 | 旧 | 新 |
|---|---|---|
| Mixer 配方/罐绑定 | 每 tick 重算，失败归零 | 相同（在 canProcess 内） |
| Compressor 能量边界 | `stored <= cost` 不运行 | 相同（保留在 canProcess） |
| Compressor 输出罐 | 空输入时会被清空（bug） | 保留产物 |
| 看向 overlay | 无 | 新增 IDLE/NO_INPUT/NO_OUTPUT_SPACE/NO_ENERGY/WORKING |
| `setChanged` | 变化时 | 基类每 tick 额外一次（无功能影响） |

## 5. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_a4_mixer.sh` | PASS（产出/working/固体输入/交换罐/菜单） |
| `smoke_render_state.sh` | PASS（新增：Compressor 产出 2000 石油 + 输出压力 1） |
| `smoke_processing_batch.sh` | PASS |
| `smoke_r4_processing.sh` | PASS |
| `smoke_shredder.sh` | PASS |
| `smoke_a4_processing.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` **8/68**，`status.semantic` 5 → 7/278 |

## 6. 结论与下一步

八台机器完成迁移，全部 0 核心改动。下一批建议：

1. **AssemblyMachine**（有 `smoke_assembly_machine`，FE + 双罐 + 单进度；配方/蓝图选择复杂，先评估）；
2. **ChemicalPlant / ChemicalFactory**（有冒烟，配方选择复杂）；
3. Electrolyser 需要“每 tick 多周期”钩子，Hydrotreater 需要“整次结算”语义，二者暂不迁移；
4. 热驱动机器（Coker/FurnaceSteel/FurnaceIron）仍需“无 FE 进度源”扩展。

## 7. 仍待游戏内验证

- Mixer：罐体填充/输出颜色、配方切换按钮、进度条；
- Compressor：压力显示、压缩档位按钮、输出罐；
- 两台机器断电/输出满提示；
- 旧存档重进后的进度/罐量保留。
