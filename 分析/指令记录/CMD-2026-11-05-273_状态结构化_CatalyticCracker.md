# CMD-2026-11-05-273 状态结构化收尾：CatalyticCracker

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；3 项回归 + gate + audit PASS；
  `status.structured` 30/68 → **31/68**，`status.semantic` 29/278 → **30/278**
- 关联：`分析/256`、接续卡 29 §3.1

## 1. 动作

`CatalyticCrackerBehavior`：

- 新增 `private boolean running`，在每 5 tick 周期内至少完成一次 `crack()` 时置 true；
  周期开始时先置 false，非周期 tick 保留上次结果（避免抖动）；
- 新增 `statusLine()`：
  `running → WORKING`，否则 `input 空 → NO_INPUT`、`steam 空 → NO_FLUID`、`IDLE`；
- 处理逻辑/数值/存档/文本行均不变。

至此 19 台文本状态提供者全部具备结构化 `statusLine()`。

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_processing_batch.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；structured **31/68**，semantic **30/278** |

无专用 cracker 冒烟；本批只增加状态字段/方法，未改结算路径。

## 3. 下一步

状态轴的文本提供者补全完成。可选：无状态机器策略、render.stateSource / itemInteractions、
或恢复采矿批次。

## 4. 仍待游戏内验证

CatalyticCracker overlay 状态在周期内的显示；与五条文本行是否冲突。
