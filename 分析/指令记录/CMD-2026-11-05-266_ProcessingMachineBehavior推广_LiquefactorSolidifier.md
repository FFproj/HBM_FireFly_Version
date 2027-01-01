# CMD-2026-11-05-266 ProcessingMachineBehavior 推广：Liquefactor + Solidifier

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；7 项回归 + gate + audit PASS；`behavior.processing` 4/68 → **6/68**
- 关联：`分析/249`、接续卡 22 §3

## 1. 动作

### LiquefactorBehavior

改为 `extends ProcessingMachineBehavior implements MachineRenderStateSource`：

- `baseDuration=60`（构造器 `setDuration(60)`）；`energyPerTick=usage`；
- `canProcess`：按 SPEED/POWER 计算 `duration = 60 - 15*speed`、`usage = (250+250*speed)/(power+1)`；
  查找 `LiquefactionRecipe`；
- `canOutput`：输出罐流体类型兼容且容量足够；
- `finishProcess`：写罐、消耗 1 个输入；
- `resetProgressOnNoEnergy=true`（旧实现断电归零）；`redstonePaused=false`；
- `serverTick` pre-super：dirty flush + 电池放电；post-super：dirty flush；
- 渲染状态改用 `status()==WORKING`；NBT `super.save/load` + root `inventory`/`tank`/`progress` 双读写。

### SolidifierBehavior

改为 `extends ProcessingMachineBehavior implements MachineRenderStateSource`：

- `baseDuration=60`；`energyPerTick=usage`；
- `canProcess`：SPEED/POWER 公式同上；按罐内流体找 `SolidificationRecipe` 且液量足够；
- `canOutput`：输出槽可堆叠产物；
- `finishProcess`：扣罐内液量、产出物品；
- `resetProgressOnNoEnergy=true`；`redstonePaused=false`；
- `serverTick` pre-super：dirty flush、电池放电、`applyIdentifier()` + `refreshFluidNodes()`；
- `duration()`/`usage()`/`isRunning()` 保留，菜单零改动；NBT 同上。

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_a4_processing.sh` | PASS（coaloil / ice / renderstate / 菜单） |
| `smoke_r4_processing.sh` | PASS |
| `smoke_processing_batch.sh` | PASS |
| `smoke_shredder.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` **6/68**，`status.semantic` 5/278 |

核心未改，未重跑 resource/nuclear/addon 完整链；冒烟已实际构建 machine 模块。

## 3. 行为差异

- 进度重置语义与旧一致（断电/无配方/输出阻断均归零）。
- 状态检查顺序变为“输入/输出优先、能量最后”，进度结果相同，仅 overlay 状态枚举不同。
- 新增看向 overlay 状态；`setChanged` 每 tick 额外一次，无功能影响。
- 菜单初始 duration 由构造器设为 60，与旧一致。

## 4. 下一步

Electrolyser + Hydrotreater（均有现成冒烟）；Compressor 需先补产出冒烟；
热驱动机器（Coker/FurnaceSteel/FurnaceIron）需“无 FE 进度源”扩展；Mixer 有升级上限 6
需先评估。

## 5. 仍待游戏内验证

- 罐体填充显示、进度条、运行状态；
- 断电/罐满/输出满提示；
- 旧存档重进后的进度与罐量保留。
