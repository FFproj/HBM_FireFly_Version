# CMD-2026-11-08-313 F1：core foundry 网络/基类 + core 自检

- 日期：2026-11-08
- 提交：未提交（工作区；本阶段只新增 core 类与 dev 命令）
- 状态：✅ 已实现；core 自检 32/32、全量回归 PASS；F2 起接入 machine
- 关联：`分析/288`（重构方案）、`分析/289`（本阶段）、接续卡 57 §2.4、
  `hbm_work/audit/foundry/F0_findings.md`

## 1. 指令

> 按接续卡 57 和 288 开始熔铸系统重构；F0 后进 F1 core foundry 网络/基类；每次 core 改动后
> 跑力场/雷达/传送器回归。决策 1A / 2A / 3CORE。

## 2. 实际动作

1. **core api.foundry**：`FoundryNode`、`FoundryNetwork`（links/类型锁/absorb/expire）、
   `FoundryNetworkProvider`、`FoundryBase`（type/amount/capacity、standardCheck/Add、
   UP-only pour、flow、NBT）、`FoundryCastingBase`（2 槽、cooloff 100/200、自动化仅取成品、
   castingTick、break scrap、NBT 槽位保护）。
2. **core common.foundry**：`FoundryNodeImpl`、`FoundryNetworkManager`（WeakHashMap 每 Level、
   横向四邻接、重建连通分量）、`FoundryFlow`（channel 先推后均衡、tank 先填下方且永不推
   channel、均衡差/2、1/5 交换）、`FoundryUtil`、`FoundrySelfTest`（32 条）。
3. **dev 命令**：`/hbm foundrycore selftest`（仅 dev，`FMLEnvironment.production` 跳过）。
4. **新冒烟**：`hbm_work/gen/smoke_foundry_core.sh`（起专用服务器 → RCON → 断言 32 条 + 9 条
   关键子项）。
5. **F0 产出**（前置）：`hbm_work/audit/foundry_baseline.tsv`、`foundry_recipes.tsv`、
   `foundry/F0_findings.md`、40 个 javap 转储；确认 14 条坩埚配方与 jar 完全一致。

## 3. 结果

- core publish、machine/nuclear/addon 编译 PASS。
- `smoke_foundry_core.sh` **32/32 PASS**。
- `dev_gate.sh` PASS（coverage 122/129）。
- 力场 0 failure、雷达 API 0、雷达 0、传送器 0、client-render PASS（62 descriptors）、
  foundry 0 failure（26 项）、foundry recipes 0 failure（14 条）。
- 覆盖不变（本阶段为 core 重构，不新增机器）。

## 4. 未做

- machine 现有 behaviors 未改（F2/F3/F4 替换）。
- 未提交 git（等待 F2 或用户要求）。
- 游戏内无新增可验收内容（本阶段无玩家可见变化）。

## 5. 关键提醒

- 每次 core 改动后必须：`publish` core → 删除 `fg.deobf` 下的 `hbm1201core` → resource publish。
- F2 使用 `FoundryFlow.Sink` 适配现有 `ICrucibleAcceptor`；channel 节点材料随 `type` 同步。
- F0 已修正：1.0.27 没有 `BlastFurnaceRecipesNT`，火砖链为火砖球→熔炉；坩埚/链铸机无旧配方。
