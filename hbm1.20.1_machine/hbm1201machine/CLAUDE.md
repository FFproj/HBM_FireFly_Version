# CLAUDE.md — MC 模组开发代码规则（vibecoding 防坑）

本仓库是 **Forge 1.20.1 / Java 17 / Mojang official 映射** 的 MDK，已内置 **dev-monitor** 开发期监视器（tick 卡顿溯源 + 方法级自耗时/分配 + 内存泄漏/吞异常/线程混淆检测）。

下面这些是 Minecraft 特有、大模型通用经验**系统性容易踩坑**的硬约束。生成或修改任何模组代码前，先读并逐条遵守。违反前五条里的任何一条，通常不会立刻崩，而是表现为"跑几分钟正常、上服几小时后卡顿/OOM/静默失效"。

> 代码**组织结构**（包分层 / 集中注册 / 端侧隔离 / 命名 / 红榜 / 检查清单）的约束在 `docs/代码结构规范.md`，与本文件的运行时行为约束并列，一起读。

## 一、tick 热路径（卡顿）
1. tick 回调必须是 O(1)~O(小范围)：先 `level.getEntities(null, new AABB(center).inflate(r), predicate)` 空间裁剪，**禁止** `getEntitiesOfClass(...)` 全量扫完再自己 if 过滤。
2. **禁止** O(n²) 实体两两配对；需要配对先按 AABB/分块分桶缩小子集。
3. **禁止**每 tick 重算本可缓存的派生数据；用 `level.getGameTime() % N == 0` 错峰更新。
4. **禁止** tick 主线程做文件/网络/DB I/O——移到 `CompletableFuture`/专用线程，结果通过主线程队列回填。

## 二、分配率（GC 抖动 / 间接卡顿）
5. tick 热路径**禁止** Stream + lambda、装箱、`String.format`、`+` 字符串拼接（每个都是对象分配）。
6. 复用 `BlockPos.MutableBlockPos`；不每 tick `new ArrayList/Optional/UUID.toString()`。

## 三、生命周期 & 内存泄漏
7. 任何"只增不减"的集合/缓存/监听器，必须**写明清理时机**并绑定到 `world unload` / `entity death` / `player respawn` / `dimension change` 事件。
8. **禁止** `static` Map/集合强引用 `Entity`/`BlockEntity`/`Level`（world/实体随区块卸载、死亡、换维度会"过期"，强引用钉住本应被 GC 的对象）。要缓存用弱引用，或存 `UUID`+`dimension` 用 `level.getEntity(uuid)` 取回并判空。
9. **禁止**在 tick/循环里 `MinecraftForge.EVENT_BUS.register(...)`；在构造器或 `FMLCommonSetupEvent` 注册一次，确需动态注册时保存句柄并在对应生命周期注销。

## 四、主线程边界 & 端侧
10. world / block / entity 的修改**必须**在主线程（server thread）；**禁止**异步线程直接改 world（并发修改/崩溃）。
11. 访问方块前先 `level.isLoaded(pos)` / `level.hasChunkAt(...)` 判断，或用 chunk-loading ticket（`getBlockState` 会触发同步区块加载，一次拖死 tick）。
12. 区分 `MinecraftForge.EVENT_BUS`（游戏事件）与 `Mod.EventBusSubscriber` 的 MOD bus；handler 用 `if (level.isClientSide)` 等明确端侧，别让 client+server 双端重复执行，也别注册到错误 bus。

## 五、静默失败（最容易漏，比崩溃更糟）
13. **禁止**空 catch / 吞异常：要么处理、要么上抛、至少打日志。吞掉的异常不会出现在 crash report，只会让功能"静默失效"。
14. 每个 `@SubscribeEvent` handler 都要确认它**真的会触发**（bus / phase / 端侧 / 条件），别"注册了却从不执行"。

## 开发期自检（dev-monitor，已接入）
写完跑一段，读 `run/devmonitor-profile.json`：
- `bySelfTime` / `bySelfAlloc` 顶部 → 方法自己慢 / 自己分配多（卡顿与分配真凶，优先看）
- `byException` → 被上层吞掉的异常（静默失败）
- `threadConfusion` 里 `suspicious:true` → 错误线程访问 / 竞态
- `eventHandlers` 里 `neverFired:true` → 注册了但没触发的处理器
- `findings` → 内存泄漏 / 监听器泄漏告警

生产构建加 `-Pdevmonitor.skipInstrument` 跳过插桩（插桩有运行开销，仅开发期用）。
