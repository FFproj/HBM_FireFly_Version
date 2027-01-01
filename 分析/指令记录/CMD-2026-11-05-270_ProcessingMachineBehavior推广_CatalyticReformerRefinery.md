# CMD-2026-11-05-270 ProcessingMachineBehavior 推广：CatalyticReformer + Refinery

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；10 项回归 + gate + audit PASS；`behavior.processing` 10/68 → **12/68**
- 关联：`分析/253`、接续卡 26 §3

## 1. 选型

两台都是“每 tick 一次完整操作、无进度条”的流体转换机，映射为基类 `duration=1`：

- **CatalyticReformer**：20,000 FE/op，naphtha → reformate/petroleum/hydrogen，需催化剂；
- **Refinery**：配方能量/op，hotoil → 4 流体输出，每 10 次产固体硫。

**CatalyticCracker 暂缓**：`CYCLE_INTERVAL` + `OPERATIONS_PER_CYCLE` 多操作周期。
**ChemicalFactory 暂缓**：多模块并行进度。

## 2. 动作

### CatalyticReformerBehavior

改为 `extends ProcessingMachineBehavior`：

- `baseDuration=1`（构造器 `setDuration(1)`）、`energyPerTick=20_000`；
- `canProcess`：找配方、检查/设定 3 个输出罐类型与容量、输入量、催化剂槽；
- `finishProcess`：扣输入、写 3 个输出罐；
- `redstonePaused=false`；`serverTick` pre-super 放电/identifier，post-super 容器装卸；
- `isRunning()` = `status()==WORKING`；NBT `super.save/load` + 旧罐键。

### RefineryBehavior

改为 `extends ProcessingMachineBehavior`：

- `baseDuration=1`、`energyPerTick=activeEnergy`（配方）；
- `canProcess`：找配方、检查/设定 4 个输出罐类型与容量、输入量；
- `finishProcess`：扣输入、写 4 个输出罐、`sulfur++`，满 10 次插固体；
- `redstonePaused=false`；`serverTick` pre-super 放电/identifier，post-super 容器装卸；
- `isRunning()` = `status()==WORKING`；NBT `super.save/load` + 旧罐/`sulfur` 键。

## 3. 新增冒烟

`hbm_work/gen/smoke_a4_reformer_refinery.sh`：此前两台只有源码审计，没有运行时产出验证。

- Reformer：naphtha 5000 + 催化剂 → reformate 2500 / petroleum 750 / hydrogen 500；
- Refinery：hotoil 5000 → heavyoil 2500 / naphtha 1250 / lightoil 750 / petroleum 500；
- 菜单类断言 + 无异常 + 配方解析。

## 4. 验证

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
| `audit_api_alignment.mjs --check` | PASS；Processing **12/68**，semantic 11/278 |

核心未改，未重跑 resource/nuclear/addon 完整链；冒烟已实际构建 machine 模块。

## 5. 下一步

Processing 轴已覆盖全部“单进度/即时单次”FE 处理机。剩余多模块/多周期/整次结算/热驱动
机器暂不迁移；建议转向 status 结构化/语义轴或 upgrade scanner 轴。

## 6. 仍待游戏内验证

- Reformer/Refinery 罐体填充/输出颜色、配方界面、运行状态；
- 断电/输出满提示；
- 旧存档重进后的罐量与硫计数保留。
