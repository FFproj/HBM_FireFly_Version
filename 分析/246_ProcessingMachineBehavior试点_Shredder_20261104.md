# 246 ProcessingMachineBehavior 试点：Shredder

- 日期：2026-11-04
- 状态：✅ 试点完成；behavior.processing 0/68 → 1/68
- 关联：CMD-263、接续卡 19 §5A、`分析/241` §3.8、`分析/242` §1.2

---

## 1. 选型

选 **Shredder** 作为第一个试点：

- 无升级槽（升级倍率恒为 1），能耗/时长固定（5 FE/t、60 tick），公式最简单；
- `smoke_shredder.sh` 覆盖正常粉碎、刀片磨损/断裂、scrap 回退、无刀片、线缆充能，
  可直接做行为等价验证；
- 与 ArcWelder 相比没有自定义状态码、悬浮产物、粒子与动态配方时长。

## 2. 基类增强

`ProcessingMachineBehavior` 增加一个钩子：

```java
/** 断电时是重置当前进度还是暂停。Kit 默认暂停；部分老机器重置。 */
protected boolean resetProgressOnNoEnergy(MachineHost host) { return false; }
```

`serverTick` 的 `NO_ENERGY` 分支在钩子为 true 时 `progress = 0`。默认 false，不影响 Kit/
addon 现有语义。

## 3. Shredder 映射

| 基类钩子 | 实现 |
|---|---|
| `baseDuration` | `PROCESS_TIME`（60） |
| `energyPerTick` | `CONSUMPTION`（5 FE/t，`MachineUpgrades.Levels.NONE` 倍率 1） |
| `resetProgressOnNoEnergy` | **true**（老行为：断电即重置） |
| `canProcess` | 双刀片可用 + 任一输入有产物且输出槽可放（沿用 `resultFor` / `findOutputSlot`） |
| `finishProcess` | `damageBlades()` + `processInputs(level)` |

其他：

- `serverTick` 覆写：先 `dischargeBattery`，调 `super.serverTick`，再按旧节奏播放
  `MINECART_INSIDE`（运行中每 50 tick 一次）。
- **NBT 兼容**：`save` 只写 inventory、不调 `super.save`；`load` 反序列化后
  `resetProgress()`。这保留了老行为“重载后进度从 0 开始”，不会引入新的 `processing` 标签。
- 业务代码（配方、scrap 回退、刀片耐久、SidedItemHandler、菜单）未改。

## 4. 行为差异（有意保留）

| 项 | 旧 | 新 |
|---|---|---|
| 无输入/输出阻塞 | 进度归零，无状态 | 进度归零，状态 `NO_INPUT` |
| 断电 | 进度归零 | 进度归零（钩子） |
| 状态行 | 无 | 基类提供 `WORKING/IDLE/NO_INPUT/NO_ENERGY` 的看-overlay |
| `setChanged` | 仅变化时 | 基类每 tick 调用（额外一次，无功能影响） |

输出阻塞在 `canProcess` 内检查，因此状态显示 `NO_INPUT` 而非 `NO_OUTPUT_SPACE`；如需精确
区分，可把 `findOutputSlot` 检查移到 `canOutput`。

## 5. 验证

| 项 | 结果 |
|---|---|
| core `publish` + machine `compileJava` | PASS |
| `smoke_shredder.sh` | PASS；10 项原有检查 + 新增断电重置探针（progress 12 → 0） |
| `smoke_processing_batch.sh` | PASS（ArcWelder 等未受影响） |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` 0→1/68；`behavior.contract` 仍 60/68（审计把 `extends ProcessingMachineBehavior` 计为行为实现） |

## 6. 推广建议

- 下一批优先选择与 Shredder 类似的“固定时长 + 常数能耗 + 无升级”行为；
- ArcWelder / 化学厂等带自定义升级公式、状态码、显示产物的行为不应机械迁移，需要先扩展
  基类的公式/状态钩子；
- 断电重置钩子已可复用；若发现更多老机器语义差异，继续以 protected 钩子形式加入基类，
  默认保持 Kit 现有行为。
