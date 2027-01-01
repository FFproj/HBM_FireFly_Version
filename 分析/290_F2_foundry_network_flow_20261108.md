# 分析/290 — F2 channel/tank/outlet/slagtap 接入 core 网络（2026-11-08）

> 接续卡 57 §2.6 F2。前置：`分析/289`（F1 core API）、`hbm_work/audit/foundry/F0_findings.md`。
> 本阶段把四个 foundry 方块从“各自临时 BFS/均衡”切换到 F1 的 core 实现。

## 1. 改动

| 文件 | 改动 |
|---|---|
| `FoundryBaseBehavior` | 改为 `implements FoundryBase`；`type/amount` 通过访问器；`standardCheck/standardAdd`、UP-only pour、flow 全部委托 core 默认实现；NBT 用 `saveBase/loadBase`（键不变：`type`/`amount`） |
| `FoundryNeighbors`（新） | 把四邻接/下方包装为 `FoundryFlow.Sink`：channel/tank 直接暴露 `FoundryBase`，其余方块经 `ICrucibleAcceptor` |
| `FoundryChannelBehavior` | `onLoad` 注册 `FoundryNetworkManager` 节点、`onUnload/onBroken` 注销；每 tick 同步 `node.material`；`canAcceptPartialPour` 用 `network.accepts()` 取代 BFS；流动用 `FoundryFlow.channelPush/channelEqualize`；均衡后回写邻居 `lastFlow` |
| `FoundryTankBehavior` | 用 `FoundryFlow.tankTick`（先填下方 → 推非 tank/channel → 均衡 tank；**不推 channel**），保留 `nextUpdate = random(6)+5` |
| `FoundryOutletBehavior` / `FoundrySlagtapBehavior` | 修正过滤器语义为 1.0.27 jar：`(material != filter) XOR invertFilter` 时拒绝（原实现把 XOR 方向写反） |
| `smoke_foundry.sh` | 新增 3 项：tank → outlet → basin、outlet 过滤拦截不匹配材料、过滤放行匹配材料 |

节点生命周期：机器 BE 的 `onLoad`/`onUnload` 由 core 主机调用；`onBroken` 额外注销，保证爆炸/破坏时网络立刻拆断。网络管理器按 Level 弱缓存，注册/注销时重建横向连通分量。

## 2. 保持不变的旧行为

- channel 容量 144、`nextUpdate=5`、优先 `lastFlow`、其余打乱；均衡 diff/2、1/5 或 amount==1 整体交换；
- tank 容量 2592、`random(6)+5`、先填下方；
- outlet `side == facing.getOpposite()`、向下 4、side=UP 浇注、`isClosed = invertRedstone XOR powered`；
- slagtap 向下 15、slag 上限 10368；
- 16 形态/碰撞/渲染未动。

## 3. 验证

| 项 | 结果 |
|---|---|
| `smoke_foundry.sh` | **29/29 PASS**（新增 3 项） |
| `smoke_foundry_core.sh` | 32/32 PASS |
| `smoke_foundry_recipes.sh` | 14/14 PASS |
| `dev_gate.sh` | PASS（122/129） |
| 力场 / 雷达 API / 雷达 / 传送器 | 各 0 failure |
| `smoke_client_render.sh` | PASS（62 descriptors） |

## 4. 已知偏差 / 待办

- outlet 过滤器由“手持 scrap”设置 —— **与 1.0.27 jar 一致**（`ItemScraps.getMats`）；此前的“任意可熔炼物品”记录有误，已在 `分析/298` 更正。
- channel 节点的网络类型在每 tick 同步；同一 tick 内“先均衡、后浇注”的极端顺序下可能晚 1 tick 生效（旧版也依赖节点对象即时赋值，当前 F2 冒烟未观察到差异）。
- 坩埚/链铸机/铸造方块仍走旧行为（F3/F4/F5）。

## 5. 下一步（F3）

- `FoundryBasinBehavior`/`FoundryMoldBehavior` 继承 core `FoundryCastingBase`（2 槽、cooloff 100/200、自动化仅取成品）；
- 模具四个钩子由 machine 侧用 resource 的 `MoldItem` 实现；
- 保留现有点击/铲子/螺丝刀/破坏掉落规则；
- 扩展 smoke：插入/取出/铲/break/自动化。
