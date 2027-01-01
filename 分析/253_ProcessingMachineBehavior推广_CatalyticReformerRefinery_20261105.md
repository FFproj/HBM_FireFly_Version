# 253 ProcessingMachineBehavior 推广：CatalyticReformer + Refinery

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；`behavior.processing` 10/68 → **12/68**
- 关联：CMD-2026-11-05-270、接续卡 26 §3

---

## 1. 选型

| 机器 | 结论 | 原因 |
|---|---|---|
| **CatalyticReformer** | ✅ 迁移 | 无进度条，每 tick 一次完整操作；`duration=1` 可映射 |
| **Refinery** | ✅ 迁移 | 同上；每 tick 一次，能量来自配方；含硫计数/固体副产 |
| CatalyticCracker | ❌ 暂缓 | `CYCLE_INTERVAL` 周期 + `OPERATIONS_PER_CYCLE` 多次操作，基类单次循环无法承载 |
| ChemicalFactory | ❌ 暂缓 | `modules[]` 多模块并行进度 |

两台旧实现都没有 `progress` 字段，`serverTick` 直接调用 `reform/refine` 并设置 `running`。
映射为基类 `duration=1`、`workPerTick=1`，能量检查/扣除交给基类。

## 2. 映射

### CatalyticReformer

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | 1（构造器 `setDuration(1)`） |
| `energyPerTick` | `POWER_PER_OP = 20_000` |
| `canProcess` | `ReformingRecipe.find`；检查/设定 3 个输出罐类型与容量；输入量；催化剂槽 |
| `finishProcess` | 扣输入、写 3 个输出罐 |
| `redstonePaused` | `false` |
| `serverTick` | pre-super：dirty flush、电池放电（1k/t）、identifier；post-super：每 10 tick 容器装卸 |

### Refinery

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | 1（构造器 `setDuration(1)`） |
| `energyPerTick` | `activeEnergy`（配方 `energy`） |
| `canProcess` | `RefineryRecipe.find`；检查/设定 4 个输出罐类型与容量；输入量 |
| `finishProcess` | 扣输入、写 4 个输出罐、`sulfur++`，满 10 次插入固体副产 |
| `redstonePaused` | `false` |
| `serverTick` | pre-super：dirty flush、电池放电（1k/t）、identifier；post-super：每 10 tick 容器装卸 |

`isRunning()` 改为 `status()==WORKING`；菜单只读罐/`sulfur`/`isRunning`，**零改动**。
NBT：`super.save/load`（新增 `processing`）+ 旧罐/`sulfur` 键双读写；旧存档无 `processing`
时仅恢复罐与 `sulfur`，进度从 0 开始（旧实现本来也没有进度）。

## 3. 行为差异

| 项 | 旧 | 新 |
|---|---|---|
| 每 tick 操作 | 直接 `reform/refine` | 基类 `duration=1` 循环，等价 |
| 能量不足 | `running=false`，不操作 | `NO_ENERGY` 状态，不操作 |
| 输出满/缺输入 | 不操作 | 不操作，进度归零（本来就是 0） |
| 状态显示 | 仅 `running` | 新增看向 overlay；菜单 running 值不变 |
| `setChanged` | 运行成功时 | 基类每 tick 额外一次（无功能影响） |

## 4. 验证

新增 `hbm_work/gen/smoke_a4_reformer_refinery.sh`（此前只有源码审计，无运行时产出验证）：

- Reformer：naphtha 5000 + 催化剂 → reformate 2500 / petroleum 750 / hydrogen 500；
- Refinery：hotoil 5000 → heavyoil 2500 / naphtha 1250 / lightoil 750 / petroleum 500；
- 断言菜单类、无异常、配方解析。

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_a4_reformer_refinery.sh`（新增） | PASS |
| `smoke_a4_chemplant.sh` | PASS |
| `smoke_assembly_machine.sh` | PASS |
| `smoke_processing_batch.sh` | PASS |
| `smoke_r4_processing.sh` | PASS |
| `smoke_shredder.sh` | PASS |
| `smoke_a4_processing.sh` | PASS |
| `smoke_a4_mixer.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` **12/68**，`status.semantic` 11/278 |

## 5. 结论与下一步

十二台机器完成迁移，全部 0 核心改动。剩余目标：

1. **CatalyticCracker**：需要“周期 + 每周期多次操作”语义，暂不迁移；
2. **ChemicalFactory**：多模块并行，暂不迁移；
3. Electrolyser（多周期）、Hydrotreater（整次结算）、热驱动机器继续暂缓；
4. Processing 轴已覆盖全部“单进度/即时单次”FE 处理机，建议转向
   **status 结构化/语义轴**（0/68、11/278）或 **upgrade scanner 轴**（14/68）。

## 6. 仍待游戏内验证

- Reformer/Refinery 罐体填充/输出颜色、配方界面、运行状态；
- 断电/输出满提示；
- 旧存档重进后的罐量与硫计数保留。
