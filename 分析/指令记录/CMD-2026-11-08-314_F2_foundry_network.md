# CMD-2026-11-08-314 F2：channel/tank/outlet/slagtap 接入 core 网络与流动

- 日期：2026-11-08
- 提交：未提交（工作区）
- 状态：✅ 已实现；foundry 29/29、core 32/32、全量回归 PASS
- 关联：`分析/288`、`分析/289`、`分析/290`、接续卡 57 §2.6

## 1. 指令

> 继续 F2：channel/tank/outlet/slagtap 改用 core 网络（类型锁/均衡/tank 不推 channel/slag）。
> 保持 16 形态与现有交互不变。

## 2. 实际动作

1. `FoundryBaseBehavior implements FoundryBase`：访问器 + core 默认 `standardCheck/standardAdd/pour/flow`；
   NBT 改用 `saveBase/loadBase`（键不变）。
2. 新增 `FoundryNeighbors`：把四邻接/下方封装为 `FoundryFlow.Sink`；foundry 行为暴露 `FoundryBase`，
   其余方块走 `ICrucibleAcceptor`。
3. `FoundryChannelBehavior`：`FoundryNetworkManager` 节点注册（onLoad/onUnload/onBroken）、每 tick
   同步 `node.material`、`network.accepts()` 类型锁、`FoundryFlow.channelPush/channelEqualize`、
   均衡后回写邻居 `lastFlow`；删除旧 BFS。
4. `FoundryTankBehavior`：`FoundryFlow.tankTick`（先填下方 → 推非 tank/channel → 均衡 tank）。
5. `FoundryOutletBehavior`/`FoundrySlagtapBehavior`：过滤器判定改为 jar 语义
   `(material != filter) ^ invertFilter`（旧实现方向反了）。
6. `smoke_foundry.sh` 新增 3 项：tank→outlet→basin、过滤拦截、过滤放行。

## 3. 结果

- `smoke_foundry.sh` **29/29 PASS**。
- `smoke_foundry_core.sh` 32/32、`smoke_foundry_recipes.sh` 14/14。
- `dev_gate.sh` PASS；力场/雷达 API/雷达/传送器 0 failure；client-render PASS（62 descriptors）。
- 覆盖不变 122/129。

## 4. 未做 / 注意

- 铸造方块（basin/mold）仍是旧的 `FoundryCastingBehavior`（F3 接 core `FoundryCastingBase`）。
- outlet 过滤输入仍是 scrap（旧版任意可熔炼物品），判定已对齐。
- 未提交 git；游戏内无新增可见内容（网络/流动内部重构）。
