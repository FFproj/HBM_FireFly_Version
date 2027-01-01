# 615 devmonitor 状态与 cleanPlay 测试模式

> 日期：2026-11-24
> 分支：`foundry-refactor`
> 关联：`606`（剩余优化清单）、`601`、`614`
> 触发：用户询问「监控内存的测试探针处于什么情况」，并同意实现干净游玩模式、清理堆转储。

## 1. 现状：devmonitor 一直在跑

- `DevMonitor` 在非 production 环境无条件注册：
  `TickWatchdog`、`Sampler`、`MemoryLeakDetector`、`ResourceLeakDetector`、`ModProfiler`；
- `MemoryLeakDetector`：
  - L1 每 2 s 查 major GC 谷值上涨；
  - L2 世界卸载探针会主动 `System.gc()`，判定泄漏时默认 `heapDumpOnLeak=true`；
  - L3 每 400 tick 统计实体/区块趋势；
- `ModProfiler`：守护线程每 **100 ms** 调 `Thread.getAllStackTraces()` 抓全线程栈；
- `-Pdevmonitor.noProbe` **只**关闭 ASM 计时/分配探针（`devmonitor.runtime.enabled=false`），
  监视器线程、泄漏检测与堆转储照常运行。

## 2. 发现的问题

1. **26 GB 堆转储**：`run/devmonitor-leak-*.hprof` 共 **27 个**，最近 3 个是当天
   09:06–09:07（每个约 1.4 GB），由客户端测试场景触发；一次转储 = 完整 GC + 堆遍历 +
   写 0.7–1.6 GB 文件，会造成数秒级卡顿并污染计时结果；
2. `devmonitor-profile.json` 最近一轮 `findings` 为空，说明并没有确认的泄漏，
   这些转储多半是 L1/L2 启发式在“反复进出世界 + 900 格堆 + 截图”场景下的误报；
3. `-Pdevmonitor.skipInstrument` 会剥掉 mods.toml 的 devmonitor 块但保留已编译的
   devmonitor 类，启动时报 `mods.toml missing metadata for modid devmonitor`；
4. 默认客户端带 JFR `settings=profile` 与 GC 日志，性能数据不是“真实游玩”口径。

### 开销实测

| 环境 | 结果 |
|---|---|
| 默认（ASM 探针开） | 看天 **7.8 FPS** |
| `noProbe`（探针关，监视器/JFR 仍在） | 看天 65 FPS；900 格堆 64.9 FPS / 服务端 4.70 ms |
| **cleanPlay**（无 devmonitor、无 JFR/GC 日志） | 900 格堆 **65.0 FPS** / 服务端 6.95 ms |

注：客户端有约 65 FPS 的帧率上限（VSync），FPS 已到顶时无法体现干净的余量；
更细的对比应看帧时间/MSPT，而不是 FPS 上限值。

## 3. 实现：`-PcleanPlay`

`build.gradle`：

1. `sourceSets.main.java.exclude 'devmonitor/**'`，并让 `compileJava` 在切换该属性时
   强制重编译；cleanPlay 下 `doFirst` 删除可能遗留的 `build/classes/java/main/devmonitor`；
2. `mods.toml` 的 devmonitor `[[mods]]` 块在 cleanPlay 下同样置空（复用 skipInstrument 逻辑）；
3. 跳过 `devmonitor.build.Instrumenter`（不插桩）；
4. client/server 运行配置在 cleanPlay 下**不再添加** JFR、GC 日志与诊断 JVM 参数。

用法：

```text
./gradlew runClient -PcleanPlay --offline      # 干净游玩/性能验证
./gradlew runClient --offline                  # 日常开发/剖析（保留监视器）
./gradlew runClient -Pdevmonitor.noProbe ...   # 需要监视器但不要 ASM 探针
```

切换模式会触发一次重编译（属性已声明为 compileJava 输入）。

## 4. 清理

- 已删除 `run/devmonitor-leak-*.hprof` **27 个 / 26 GB**；需要分析时重新开 dump 即可；
- `run/devmonitor-profile.json` 保留（每次运行覆盖，体积小）。

## 5. 验证

| 项 | 结果 |
|---|---|
| 普通构建 | devmonitor 类存在、mods.toml 有 devmonitor 块 |
| `-PcleanPlay` 构建 | devmonitor 类 **absent**、mods.toml 无 devmonitor 引用 |
| cleanPlay 客户端 | 正常进入世界，无 devmonitor 横幅/加载失败；900 格基准 65.0 FPS、服务端 6.95 ms |
| 普通 `dev_gate.sh` | PASS |
| 普通 `smoke_hazard.sh` | PASS（checks 218） |

注意：用**旧存档**跑 cleanPlay 时，Forge 会提示
`devmonitor (version 1.0.0 -> MISSING)`——那是存档里记录的模组列表差异，无害；
用新存档或忽略即可。

## 6. 建议的测试口径

| 目的 | 模式 |
|---|---|
| 功能/视觉/游戏性 | `-PcleanPlay`（最接近真实游玩） |
| 需要 devmonitor 报告 | 默认 `runClient` |
| 快速开发、不要 ASM 探针开销 | `-Pdevmonitor.noProbe` |
| 查内存泄漏 | 默认模式 + 保留 `heapDumpOnLeak`，单独进行，不和性能测试混跑 |

## 7. 涉及文件

- `build.gradle`（cleanPlay 属性、源码排除、mods.toml、instrumenter、JVM 参数）
- 基准日志：`hbm_work/tmp/rbmk-cleanplay.log`
- 文档：本文件、`CMD-653`
