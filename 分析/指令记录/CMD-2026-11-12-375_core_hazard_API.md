# CMD-2026-11-12-375 core `api.hazard` + 第一批危害表

- 日期：2026-11-12
- 状态：✅ 完成；core publish / machine compile / dev_gate / smoke_hazard 全 PASS
- 关联：`分析/346`（设计）、`分析/344`（核能 API 审计 §5-2）

## 指令

> 可以 —— 提交合并后开工核能批次第一步 `api.hazard`。

## 改动

### core（`hbm1.20.1_core`）

新增 `org.ffp.hbm1201core.api.hazard`：

- `HazardType`（8 种旧类型）、`HazardEntry`、`HazardModifier`、`HazardData`
- `HazardProvider`（物品自提供条目）
- `HazardRegistry`（Item/Block/TagKey 注册、黑名单、`of/level`、`applyTo*`、按 Item 缓存）
- `HazmatRegistry`（抗性注册、`10^-res` 衰减、槽位权重、NBT cladding）
- `HazardSink`（效果出口，nuclear 安装）

### nuclear（machine 模块内）

- `common/hazard/ModHazards.java`：第一批标签表（爆炸物/煤尘/遇水金属/锕系/燃料化合物 +
  铀钍矿石黑名单），值取旧 `HazardRegistry` 常量与形状倍率。
- `common/hazard/NuclearHazardSink.java`：RADIATION→场脉冲、HOT→点燃、BLINDING→失明、
  HYDROACTIVE/EXPLOSIVE→引爆并清空堆叠；ASBESTOS/COAL/DIGAMMA 暂 no-op（待实体状态）。
- `common/event/CommonSetupEvents.java`：`NuclearHazardSink.install()` + `ModHazards.register()`。
- `common/event/ServerTickEvents.java`：每秒对玩家背包（含护甲/副手）与掉落物跑危害。
- `common/event/HazardCommandEvents.java`：`/hbm hazard hand`、`/hbm hazard debug selftest`。

### 脚本

- `hbm_work/gen/smoke_hazard.sh`：起服务器 → RCON 跑 selftest → 断言 7 项 + 无 hbm 异常。

## 验证

- `./gradlew publish --offline`（core）PASS
- `./gradlew compileJava --offline`（machine）PASS
- `bash hbm_work/gen/dev_gate.sh` PASS（tag-drift 1077）
- `bash hbm_work/gen/smoke_hazard.sh` → `[hazard] PASS checks=7`，"smoke_hazard: PASS (0 failures)"

## 备注

- 铀/钍矿石继续不辐射（旧版黑名单）。
- 每次注册都会清空解析缓存；数据表在 common setup 一次注册完，运行时只读。
- 下一步：P0-2 辐射扩展（实体剂量 + source/shield/damage/sync），再把 sink 的
  RADIATION 分支改成实体剂量并叠加 `HazmatRegistry.attenuation` 减免。
