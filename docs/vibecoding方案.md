# vibecoding 方案 — MC 模组开发的 AI 协作打法

> 日期：2026-10-20
> 适用范围：本仓库（HBM 1.20.1 重制版，Forge 47.3.10 / Java 17 / Mojang official 映射）
> 定位：把散落的四份东西拧成**一条可执行流程**。
>
> | 文档 | 管什么 |
> |---|---|
> | `要求/CLAUDE.md` | 运行时约束：tick 热路径 / 分配率 / 生命周期 / 主线程 / 吞异常 |
> | `要求/代码结构规范.md` | 组织约束：分层 / 集中注册 / 端侧隔离 / 命名 / 红榜 |
> | `docs/经验.md` | 反思产物：自查差距 → 对标原版+高星 → P0/P1/P2 行动清单 |
> | 本方案 | **流程**：一次改动怎么走、什么时候用什么 agent、怎么机械核对、怎么把教训存下来 |

---

## 0. 一句话心法

**不靠 AI 自觉，靠「硬约束 + 机械核对」。** 三条腿：

1. **AI 写**（vibecoding）——大模型负责把需求翻译成代码；
2. **机械核对**（编译 / `javap` / devmonitor）——机器当裁判，不靠肉眼；
3. **人审批**（plan mode / 方向拍板）——大方向、不可逆动作、取舍由人定。

MC 模组的坑有个共性：**违反前五条硬约束通常不立刻崩，而是"跑几分钟正常、上服几小时后卡顿/OOM/静默失效"**。所以靠"写完看起来对"是没用的，必须靠编译链、字节码核对、运行期监视器三层机械把关。

---

## 1. 三层硬约束（底座，动手前必读）

| 层 | 守什么 | 违反的典型表现 | 判据 |
|---|---|---|---|
| **运行时**（CLAUDE.md） | tick O(1)~小范围、热路径零分配、生命周期对称、主线程-only、不吞异常 | 卡顿 / GC 抖动 / 内存泄漏 / 静默失效 | §一~§五，14 条 |
| **结构**（代码结构规范.md） | 分层不混、集中注册、端侧隔离、命名一致、无复制粘贴 | 类找不到 / dedicated server 崩 / 两个概念两个名字 | §16 红榜 + §17 清单 |
| **多模块**（本项目特有） | core→resource→machine→nuclear 靠 `fg.deobf` + 本地 maven 同版本 0.1.0 消费 | 改了上游、下游不更新 → 编译过但行为旧 | §5 核对前置 |

**记忆（memory）是第四层**：`MEMORY.md` 里存的是"非显然、查代码查不到、只坑一次"的事实（JDK 位置、限速仓库、`[0.1.0,0.1.0]` 版本区间坑、构造器内联 new 坑……）。**动手前先扫一遍相关 memory，收工后把新教训写回**。

---

## 2. 核心循环：一次改动从需求到落地

> 六步，每步标「谁做 / 工具 / 退出条件」。不是每次都要全走，改一行 typo 走 2→5 即可；改架构走满六步。

### 第 1 步：定范围（人 + AI）
- 判断改动面：一行 / 一个类 / 跨模块 / 架构级。
- **大改动（新特性、多方案、跨 2+ 文件、架构选择）→ 进 plan mode**，先把方案写进 plan 文件，`ExitPlanMode` 等人批。
- 小改动 → 直接做，做前一句说清要动什么。

### 第 2 步：实现（AI 单 agent，不开 workflow）
- **写代码是串行的**（改一处依赖上一处），所以用单 agent 直改，**别开 workflow**——开了等于花 N 倍 token 换差不多的时间（见 §3）。
- 写时逐条过 §1 的两层规则 + 相关 memory；读到已存在的工具/基类先复用，不重新造。

### 第 3 步：核对前置（AI，机械）
- 改了哪层，就重发布哪层 + 重编下游（详见 §4）。
- 产物：`javap` 证明新方法/新类真的进了下游看到的 jar。

### 第 4 步：运行期自检（AI，机械）
- 涉及机器/方块/事件的行为，`runServer`（**不带** `-Pdevmonitor.skipInstrument`）冒烟。
- 读 `run/devmonitor-profile.json` 反向审计（详见 §5）。
- 交互式的功能验证（摆方块、投料）交给人。

### 第 5 步：反思入库（AI + 人）
- 这次踩了新坑 / 改了架构？写回 memory（一条一个事实）+ 更新 `MEMORY.md` 索引。
- 大里程碑收尾走 §7 的完整反思循环。

### 第 6 步：汇报（AI → 人）
- 只报结论 + 证据（编译 SUCCESSFUL / javap 输出 / Done 时间），**失败就照实说失败**，附上真实报错。

---

## 3. Agent 编排决策（什么时候用什么 agent）

> 核心：**workflow / 多 agent 是用 token 买墙钟时间**，N 个 agent ≈ N× token、但 1× 时间（并行）。只对"可并行"的环节开，别在串行环节开。

| 场景 | 用哪种 | 为什么 |
|---|---|---|
| **写代码**（改一处依赖上一处） | 单 agent 直改 | 串行，并行没意义，workflow 纯多烧 token |
| **大改动设计** | plan mode + 你审批 | 方向错了代价大，先对齐再动手 |
| **独立考古 / 独立研究**（多个互不相关的文件/问题） | 并行 Explore 子 agent | 可并行，各查各的，结论汇总 |
| **多维 code review**（正确性/性能/稳定 三个维度互不依赖） | workflow | 可并行，用 token 买时间 |
| **写完后点对点 review**（只挑毛病） | 单个 review 子 agent | 成本低，输出问题清单 |

**默认不越权**：workflow 需要你显式 opt-in（"用 workflow"），我不会自己开一堆 agent 烧 token。

---

## 4. 核对前置（多模块项目的命门）

> 为什么：core→resource→machine→nuclear 是**四个独立 Forge 项目**，靠 `fg.deobf("com.fireflytech:fireflytechcore:0.1.0")` + 本地 maven 消费**同版本** jar。gradle 按版本号缓存——**同版本重发布不会自动刷新**，ForgeGradle 的 deobf 缓存也按版本缓存。所以"改了 core、直接跑 machine"会拿到**旧字节码**，编译能过、行为是旧的，最阴。

**改了某模块后，按顺序：**

```
core → resource → machine → nuclear（核是叶子，不发布）
```

1. **发布上游**：core/resource 直接 `publish`；machine 用 `clean publish -Pdevmonitor.skipInstrument`（出干净 jar）；nuclear 不发布。
2. **清 deobf 缓存**（强制重新 deobf）：
   `rm -rf ~/.gradle/caches/forge_gradle/deobf_dependencies/org/ffp/<modid>` 和 `mod_remap_repo/org/ffp/<modid>`
3. **重编下游**：每个下游 `compileJava`（或 `clean publish`）。
4. **javap 核对**（关键！编译过 ≠ 下游看到的是新的）：
   `javap -cp <maven 或 deobf jar> <类>`，确认新方法/新类在。
   > 注意：原版方法（如 `setRemoved`）在 reobf(SRG) jar 里会改名成 `m_7651_`，Forge 新增方法（如 `onLoad`）保留原名。查不到时别慌，先看有没有对应的 SRG 名。

**环境事实**（详见 memory `mc-mod-dev-environment`）：JDK17 在 CurseForge 运行时目录、无系统 JDK；`services.gradle.org` 严重限速；构建设 `JAVA_HOME` 后跑 `./gradlew`。

---

## 5. devmonitor 反向审计（运行期眼睛）

写完跑一段，读 `run/devmonitor-profile.json`，字段→问题映射：

| 字段 | 看什么 |
|---|---|
| `bySelfTime` / `bySelfAlloc` 顶部 | 方法**自己**慢 / **自己**分配多（真凶，不被调用者带偏） |
| `byException` | 被上层吞掉的异常（静默失败） |
| `threadConfusion[*].suspicious` | 错误线程访问 / 竞态 |
| `eventHandlers[*].neverFired` | 注册了却从没触发的 handler |
| `findings` | 内存 / 监听器泄漏 |

**插桩的坑（最重要）**：devmonitor 的构建期插桩器会把构造器 `super(...)/this(...)` 实参里的**内联 `new Xxx(...)`** 误认成 `super()` 调用，把 tryStart 插在 `this` 未初始化之前 → 运行期 `VerifyError: Stack map does not match`。**编译通过、只有 `runServer` 不带 skipInstrument 才炸**，且只有 machine/nuclear（带插桩的模块）会炸、core/resource（纯库）不会。**规避：构造器传参一律用 static 工厂，禁止内联 new。**（已修 4 处，详见 memory `hbm-energyblockentity-constructor`）

生产构建加 `-Pdevmonitor.skipInstrument` 跳过插桩（插桩有运行开销，仅开发期用）。

---

## 6. 踩坑清单（本项目踩过的具体雷，带规避）

> 每条背后都有 memory 或文档，这里只给"一句定位 + 一句话规避"，细节查对应条目。

**构建 / 环境**
- 无系统 JDK → 用 CurseForge 自带 JDK17，构建前设 `JAVA_HOME`。
- `services.gradle.org` 限速、`repo.spark.lucko.me` 不可达 → 首次构建慢，spark 依赖已注释。
- `mods.toml` 版本区间 `[0.1.0,0.1.0]` 会被 Maven 拒 → 用 `[0.1.0,0.2)`。

**跨模块 / 运行时 API**
- Forge 1.20.1 `Level.explode` 用 `Level.ExplosionInteraction`（不是 `Explosion.BlockInteraction`）。
- `FMLEnvironment` 在 `net.minecraftforge.fml.loading` 包（不是 `fml`）。
- 1.18+ `setRemoved()` 在**区块卸载时也会触发** → 用 `onLoad()`/`setRemoved()` 一对钩子即可覆盖放置/破坏/加载/卸载全部场景，不必再挂 `onChunkUnloaded`。

**渲染 / 模型**
- `forge:obj`：老 OBJ 坐标要 +0.5 偏移、材质注入要手动补、**空 `vt` 会崩溃**（见 `hbm-forge-obj-remap`）。
- OBJ 贴图透明像素 → 填成不透明；每台机器 Y 轴锚点不同（电容 +0.5 / 微波炉 -0.785）；邻块接触面要 `noOcclusion`（见 `hbm-obj-rendering-fixes`）。

**碰撞 / 多方块**
- 单 `VoxelShape` 碰撞查询范围 = 实体 AABB ±1 格 → 溢出模型只能"溢 1 格"，再大改玩家拼装多方块（见 `hbm-multiblock-collision`）。

**逻辑 / 生命周期**
- 静态集合禁存 `Entity`/`BlockEntity`/`Level` 强引用 → 存坐标，用时 `level.getBlockEntity(pos)` 取回判空。
- 网络拓扑：**禁止学原版"单节点移除拆整张网"**（chunk 边界 O(n) 重连风暴）→ 增量拓扑 + 惰性重建。

---

## 7. 反思循环（里程碑收尾）

每完成一个里程碑（一批机器、一个子系统），走一遍「**自查 → 对标 → 行动清单 → 入库**」，产物就是 `经验.md` 那种文档：

1. **自查**：从**运行效率 / 稳定性 / 代码统一性**三维，落到具体文件找差距（"这段逻辑是不是复制了？""这个集合的清理时机在哪？""一个概念几个名字？"）。
2. **对标**：原版 HBM 1.7.10 源码（`_old-hbm-src/`，学它做对的、避它亲口承认的坑）+ 高星模组（AE2/Mekanism/Create/IE 的模式）。**没证据的不编造，标"未能确认"。**
3. **行动清单**：P0（现在做，收益大成本可控）/ P1（下个里程碑前拍板）/ P2（习惯层，写进自查清单）。
4. **入库**：新教训写 memory；规范/约束有变化就更新 CLAUDE.md / 代码结构规范.md，**别让规范与实际代码脱节**。

自查清单的骨架（`经验.md` §5 + 代码结构规范 §17）直接复用，不必每次重写。

---

## 8. 一轮实战复盘：线缆能量网重写（本方案怎么跑）

> 用刚做完的 P0#2 当 walk-through，看六步真实形态。

1. **定范围**：能量网重写 = 架构级（拓扑模型 + 结算算法 + 多方案取舍）→ **进 plan mode**，写方案，你批了才动。
2. **实现**：单 agent 直改 core（`EnergyNet` + `ServerTickEvents` + `EnergyBlockEntity` 生命周期钩子）+ machine（`CableBlockEntity` 变导管）+ 删死代码 `NodeNet`。
3. **核对前置**：core `publish` → 清 deobf 缓存 → resource/machine/nuclear 重编，全 SUCCESSFUL；`javap` 确认 `EnergyNet.settle/register/unregister/clear` + `onLoad`/`setRemoved`(SRG `m_7651_`) 进 jar。
4. **运行期自检**：`runServer` 首跑炸 `VerifyError` → 定位到上一轮重构埋的**构造器内联 new** 雷（编译通过、只有插桩运行期炸）→ 修 4 处 static 工厂 → 重跑 `Done (12.891s)`、`Found 0 mod requirements missing` 干净。
5. **反思入库**：把"EnergyBlockEntity 子类构造器内联 new 坑"写进 memory `hbm-energyblockentity-constructor`。
6. **汇报**：报编译/字节码/冒烟结果，并**明确把交互式能量流动验证交给用户**（摆方块、断线缆我 headless 代跑不了）。

**这一轮的教训浓缩成一句**：机械核对（第 3/4 步）才是抓真凶的地方——构造器雷是 `runServer` 的插桩 VerifyError 抓出来的，不是编译抓出来的，更不是肉眼抓出来的。
