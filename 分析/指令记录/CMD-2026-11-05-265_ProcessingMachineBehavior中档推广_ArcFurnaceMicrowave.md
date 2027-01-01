# CMD-2026-11-05-265 ProcessingMachineBehavior 中档推广：ArcFurnace + Microwave

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；7 项回归 + gate + audit PASS；`behavior.processing` 2/68 → **4/68**
- 关联：`分析/248`、接续卡 21 §3、`分析/247` §9

## 1. 动作

### ArcFurnaceBehavior

改为 `extends ProcessingMachineBehavior implements MachineRenderStateSource`：

- `baseDuration=400`；`energyPerTick=1000*5^speed`；进度每 tick +1；
- `canProcess`：设置 `duration=400/(2*speed+1)`、检查三电极、选择/校验配方
  （保留旧“输出可放才选中”的逻辑）；
- `canOutput`：当前配方产物可放入输出槽；`finishProcess`：消耗输入、产出、磨损电极；
- `redstonePaused=false`；断电保留进度（默认 `resetProgressOnNoEnergy=false`）；
- 渲染用 `status()==WORKING` 替代 `progressing`；`serverTick` 仅 pre-super 放电；
- NBT：`super.save/load` + 旧 root `inventory`/`progress` 双写双读。

### MicrowaveBehavior

改为 `extends ProcessingMachineBehavior implements MachineRenderStateSource`：

- `baseDuration=300`；`energyPerTick=50`；`workPerTick=speed*2`；
- `canProcess`：速度 >0、熔炼配方、食物限制，缓存产物；
- `finishProcess`：产出 + 消耗输入；
- `redstonePaused=false`；断电保留进度（默认）；
- `serverTick` pre-super：电池放电 + 速度 5 爆炸（复刻旧运行条件）；post-super：dirty flush；
- `time()`/`speed()`/`changeSpeed()` 保留，菜单零改动；
- NBT：`super.save/load` + 旧 root `time`/`speed` 双写双读。

### ElectricPress

**不改**。压头伸出/回缩/延迟循环与回缩期间持续耗电无法映射到基类单一 progress；
强行迁移需复制主循环或新增 >2 钩子，触发 `分析/247` §6 中止条件。归入“自定义动画档”，
不再作为 Processing 推广候选（`分析/248` §1）。

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_r4_processing.sh` | PASS |
| `smoke_processing_batch.sh` | PASS |
| `smoke_shredder.sh` | PASS |
| `smoke_a4_processing.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_arc_render.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` **4/68**，`status.semantic` 3/278 |

核心未改，未重跑 resource/nuclear/addon 完整链；冒烟已实际构建 machine 模块。

## 3. 行为差异

- Microwave 在缺输入/缺配方/输出满/断电/速度 0 时进度归零（旧实现保留 `time`）；
  完成时机从“下一 tick 开头”变为“达到阈值当 tick”（≤1 tick）。
- 两台机器新增看向 overlay 状态（IDLE/NO_INPUT/NO_OUTPUT_SPACE/NO_ENERGY/WORKING）。
- `setChanged` 每 tick 额外一次，无功能影响。

## 4. 仍待游戏内验证

- ArcFurnace 电极状态/坩埚盖/进度条；
- Microwave 转盘、速度按钮、速度 5 爆炸；
- 两台机器断电/输出满提示；
- 旧存档重进后的进度保留。
