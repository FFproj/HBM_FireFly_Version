# 249 ProcessingMachineBehavior 推广：Liquefactor + Solidifier

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；`behavior.processing` 4/68 → **6/68**
- 关联：CMD-2026-11-05-266、接续卡 22 §3、`分析/248`

---

## 1. 选型

两台机器与 ArcFurnace 同构：FE → 进度 +1/tick → 结算产物，SPEED/POWER 只影响时长与能耗。
配方分别来自物品输入 / 罐内流体，均已有 `smoke_a4_processing` 产出探针。

| 机器 | 结论 | 关键点 |
|---|---|---|
| **Liquefactor** | ✅ 迁移 | 物品输入 → 输出罐；罐满/流体类型不符阻断 |
| **Solidifier** | ✅ 迁移 | 输入罐 → 物品输出；输出槽满阻断；identifier 重定类型 |

## 2. 映射

### Liquefactor

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | `PROCESS_TIME_BASE = 60`；构造器 `setDuration(60)` 保持首个 tick 前的菜单/渲染值 |
| `energyPerTick` | `usage`（`(250 + 250*speed)/(power+1)`，原公式） |
| `canProcess` | 计算 `duration = 60 - 15*speed` 与 `usage`；`LiquefactionRecipe.find` 命中输入 |
| `canOutput` | 输出罐流体类型兼容且 `amount + output <= capacity` |
| `finishProcess` | 写入罐（`setFluid` + `addInternal`）、消耗 1 个输入 |
| `resetProgressOnNoEnergy` | **true**（旧 `canProcess` 含能量检查，失败即 `progress=0`） |
| `redstonePaused` | `false`（旧 TE 不响应红石） |
| `serverTick` | pre-super：dirty flush + 电池放电；post-super：dirty flush |

### Solidifier

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | `PROCESS_TIME_BASE = 60`（构造器初始化） |
| `energyPerTick` | `usage`（同上公式） |
| `canProcess` | 计算 `duration = 60 - 15*speed` 与 `usage`；按罐内流体找 `SolidificationRecipe`，且 `tank.amount >= inputAmount` |
| `canOutput` | 输出槽可堆叠产物 |
| `finishProcess` | 扣罐内 `inputAmount`、产出物品 |
| `resetProgressOnNoEnergy` | **true**（旧实现断电归零） |
| `redstonePaused` | `false` |
| `serverTick` | pre-super：dirty flush、电池放电、`applyIdentifier()`（类型变化时 `refreshFluidNodes()`）；post-super：dirty flush |

`duration()`/`usage()`/`isRunning()` 访问器保留；`isRunning()` 改为 `status()==WORKING`。
菜单零改动。

NBT：`super.save/load`（`processing`）+ 旧 root `inventory`/`tank`/`progress` 双写双读；
旧存档无 `processing` 时读 root `progress`。

## 3. 行为差异

| 项 | 旧 | 新 |
|---|---|---|
| 进度重置 | 断电/无配方/输出阻断 → 0 | 相同（`resetProgressOnNoEnergy=true` + 基类输出/输入失败归零） |
| 状态优先级 | 先查能量，再查罐/输出 | 先查输入/输出，再查能量；进度结果相同，仅状态枚举不同 |
| 看向 overlay | 无 | 新增 IDLE/NO_INPUT/NO_OUTPUT_SPACE/NO_ENERGY/WORKING |
| `setChanged` | 变化时 | 基类每 tick 额外一次（无功能影响） |
| 菜单初始 duration | 恒为 60 | 构造器设为 60，首 tick 前一致 |

## 4. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_a4_processing.sh` | PASS（Liquefactor→coaloil、Solidifier→ice、renderstate、菜单） |
| `smoke_r4_processing.sh` | PASS |
| `smoke_processing_batch.sh` | PASS |
| `smoke_shredder.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` **6/68**，`status.semantic` 3 → 5/278 |

## 5. 结论与下一步

六台机器（Shredder、ArcWelder、ArcFurnace、Microwave、Liquefactor、Solidifier）均为
**0 核心改动**。下一批建议：

1. **Electrolyser + Hydrotreater**（FE + 罐，已有 `smoke_electrolyser` / `smoke_hydrotreater`）；
2. **Compressor**（FE + 双罐 + 压力，先补产出冒烟再迁移）；
3. 热驱动（Coker/FurnaceSteel/FurnaceIron）继续暂缓，需“无 FE 进度源”扩展；
4. Mixer 有自定义升级上限 6，需先评估 `MachineUpgrades` 上限语义。

## 6. 仍待游戏内验证

- Liquefactor/Solidifier 的罐体填充显示、进度条、运行状态；
- 断电/罐满/输出满时的状态提示；
- 旧存档重进后的进度与罐量保留。
