# CMD-2026-11-04-263 ProcessingMachineBehavior 试点：Shredder

- 日期：2026-11-04
- 状态：✅ 完成；core publish + machine compile + shredder/processing-batch 冒烟 + gate PASS
- 关联：接续卡 19 §5A、`分析/246`

## 1. 动作

`ShredderBehavior` 从 `implements MachineBehavior` 改为
`extends ProcessingMachineBehavior`：

- `baseDuration=60`、`energyPerTick=5`；
- 新基类钩子 `resetProgressOnNoEnergy=true`（老行为：断电重置）；
- `canProcess` = 双刀片可用 + 任一输入有产物且输出槽可放；
- `finishProcess` = 损坏双刀片 + 产出所有输入；
- `serverTick` 覆写保留电池放电与 minecart 音效节奏；
- NBT 仍只存 inventory、不调 `super.save`，保持“重载后进度归零”的旧语义。

核心新增：

```java
protected boolean resetProgressOnNoEnergy(MachineHost host) { return false; }
```

默认 false，Kit/addon 语义不变。

## 2. 冒烟

`smoke_shredder.sh` 新增断电重置探针：给 100 FE（20 tick 工作量，配方需 60 tick），
0.5 s 后探针 progress>0，再等 1.5 s 能量耗尽后 progress=0（实测 12 → 0）。

顺带修正审计：`behavior.contract` 把 `extends ProcessingMachineBehavior` 也计为
行为实现，避免迁移导致的假性回退。

## 3. 验证

| 项 | 结果 |
|---|---|
| core `publish` / machine `compileJava` | PASS |
| `smoke_shredder` | PASS（10 项原有 + 断电重置） |
| `smoke_processing_batch` | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS；`behavior.processing` 0/68 → **1/68**，contract 60/68 |

## 4. 下一步

按 `分析/246` §6，优先迁移“固定时长 + 常数能耗 + 无升级”的行为；ArcWelder 等带自定义
升级公式/状态码/显示产物的行为需要先扩展基类钩子，不宜机械迁移。
