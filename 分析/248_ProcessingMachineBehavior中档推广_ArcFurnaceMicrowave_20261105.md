# 248 ProcessingMachineBehavior 中档推广：ArcFurnace + Microwave

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；`behavior.processing` 2/68 → **4/68**
- 关联：CMD-2026-11-05-265、接续卡 21 §3、`分析/247` §9

---

## 1. 选型结果

| 机器 | 结论 | 原因 |
|---|---|---|
| **ArcFurnace** | ✅ 迁移 | 标准 FE → 进度 → 结算；唯一自定义是配方选择与电极磨损，均可在钩子内完成 |
| **Microwave** | ✅ 迁移 | 标准 FE → 进度；速度档位映射为 `workPerTick`，爆炸逻辑保留在 pre-super |
| **ElectricPress** | ❌ 暂不迁移 | 压头有“伸出 → 完成 → 回缩 → 延迟”循环，且回缩/延迟期间仍每 tick 耗电；基类单一 progress 无法承载，强行迁移需复制主循环或新增 >2 钩子，触发中止条件 |

`分析/247` §9 把 ElectricPress 列为“中档（少量 override）”，实测应归入**高复杂度/自定义动画档**；
后续推广名单从低档（MachinePress/Coker/FurnaceSteel）与真正标准的 FE 处理机中选。

---

## 2. ArcFurnace 映射

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | `BASE_DURATION = 400` |
| `energyPerTick` | `1000 * 5^speed`（原公式逐字保留） |
| `canProcess` | `setDuration(400/(2*speed+1))`；三电极齐全；选择/校验配方（保持旧逻辑：输出槽可放才选中） |
| `canOutput` | 当前配方产物可放入 25–29 |
| `finishProcess` | 消耗 1 个输入、产出、磨损/熔化三电极、清空配方 |
| `redstonePaused` | `false`（老 TE 不响应红石） |
| `resetProgressOnNoEnergy` | 默认 `false`（老代码断电保留进度） |
| `serverTick` | pre-super：dirty flush + 电池放电；post-super：dirty flush |

渲染状态用 `status() == WORKING` 替代原 `progressing` 字段；`renderAux`/`renderLid`/`renderSpeed`/
`renderDuration` 行为不变（首 tick 前 `duration()==0` 时回退 400）。

NBT：`super.save/load`（`processing`）+ 旧 root `inventory`/`progress` 双写双读；旧存档无
`processing` 时读 root `progress`。

## 3. Microwave 映射

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | `MAX_TIME = 300` |
| `energyPerTick` | `CONSUMPTION = 50` |
| `workPerTick` | `speed * 2` |
| `canProcess` | `speed > 0`；有熔炼配方；输入或产物可食用；缓存 `pendingResult` |
| `canOutput` | 输出槽可放 `pendingResult` |
| `finishProcess` | 产出 + 消耗 1 个输入 |
| `redstonePaused` | `false` |
| `resetProgressOnNoEnergy` | 默认 `false`（老代码断电保留 `time`） |
| `serverTick` | pre-super：dirty flush、电池放电、`speed >= 5` 且满足运行条件时爆炸；post-super：dirty flush |

速度 5 爆炸条件复刻旧 `canProcess`：有配方、食物、输出可放、FE 足够。
`time()`/`speed()`/`changeSpeed()` 访问器保留，菜单零改动。

NBT：`super.save/load` + 旧 root `time`/`speed` 双写双读。

## 4. 行为差异（有意）

| 项 | 旧 | 新 |
|---|---|---|
| Microwave 缺输入/缺配方/输出满/断电/速度 0 | `time` 保留 | 基类进度归零（更符合处理机直觉） |
| Microwave 完成时机 | 下一 tick 开头检测 `time >= 300` | 达到阈值当 tick 结算（≤1 tick 差） |
| 状态显示 | 无 | 看向 overlay 显示 IDLE/NO_INPUT/NO_FLUID/NO_OUTPUT_SPACE/NO_ENERGY/WORKING |
| `setChanged` | 变化时 | 基类每 tick 额外一次（无功能影响） |
| ArcFurnace 配方选择 | 输出可放才选中 | 原逻辑保留（多输入时不会因第一个输出满而卡住） |

## 5. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_r4_processing.sh` | PASS（ArcFurnace 产出、菜单 data 5 槽、duration=400） |
| `smoke_processing_batch.sh` | PASS（Microwave 产出、菜单、ArcWelder 全项回归） |
| `smoke_shredder.sh` | PASS（含断电重置探针） |
| `smoke_a4_processing.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_arc_render.sh` | PASS |
| `smoke_client_render.sh` | PASS（44 descriptors） |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` **4/68**，`status.semantic` 1 → 3/278 |

## 6. 结论与下一步

`ProcessingMachineBehavior` 已覆盖 4 台机器（Shredder、ArcWelder、ArcFurnace、Microwave），
均为 0 核心改动。下一批建议：

1. **低档快赢**：MachinePress / Coker / FurnaceSteel —— 但注意 Coker/FurnaceSteel 用 TU 热量
   而非 FE，需要先评估基类的“无 FE 进度源”扩展（可能新增 1 个钩子）；
2. 或继续寻找标准 FE 处理机（如 `FurnaceIron` 用固体燃料、`Compressor` 用流体+压力，
   均非纯 FE 模型）；
3. `ElectricPress` 暂列“自定义动画档”，需专门设计，不再作为 Processing 推广候选。

## 7. 仍待游戏内验证

- ArcFurnace：电极贴图状态（0–3）、坩埚盖开合、进度条；
- Microwave：转盘旋转、速度档位按钮、速度 5 爆炸；
- 两台机器断电/输出满时的状态提示；
- 旧存档重进后的进度保留。
