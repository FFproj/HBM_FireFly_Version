# 256 状态结构化收尾：CatalyticCracker

- 日期：2026-11-05
- 状态：✅ 完成；核心 0 改动；`status.structured` 30/68 → **31/68**，`status.semantic` 29/278 → **30/278**
- 关联：CMD-2026-11-05-273、接续卡 29 §3.1

---

## 1. 实现

CatalyticCracker 按 `CYCLE_INTERVAL=5` 每周期做最多 `OPERATIONS_PER_CYCLE=2` 次操作，
原先没有可读的 running 状态。新增：

- `private boolean running`：本周期至少完成一次 `crack()` 时为 true；
- 周期开始时先置 false，配方缺失/输出类型不匹配则直接返回（保持 false）；
- 非周期 tick 保留上一次结果，避免每 tick 抖动。

`statusLine()`：

```java
if (running) WORKING;
if (input.isEmpty()) NO_INPUT;
if (steam.isEmpty()) NO_FLUID;
IDLE;
```

处理逻辑、数值、存档均未改；文本 `statusLines()` 不变。

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `smoke_processing_batch.sh` | PASS |
| `smoke_render_state.sh` | PASS |
| `smoke_client_render.sh` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；structured **31/68**，semantic **30/278** |

无专用 cracker 冒烟；本批只新增状态字段/方法，未改 tick 结算路径。游戏内 overlay 仍需目视。

## 3. 结果

19 台文本状态提供者现已全部具备结构化 `statusLine()`。状态轴的“文本状态提供者补全”完成。
剩余 37 台行为文件没有文本状态，是否需要状态取决于机器类型（纯储罐/电池/装饰可保持无状态）。

## 4. 下一步建议

- 制定无状态机器策略（不机械地给 68 个文件加 override）；
- 或切换轴：`render.stateSource 34/68`、`itemInteractions 29/68`；
- 或恢复采矿批次（接续卡 6 §3.2）。

## 5. 仍待游戏内验证

- CatalyticCracker 的 overlay 状态在 5 tick 周期内的显示是否符合预期；
- 与既有五条文本行是否冲突。
