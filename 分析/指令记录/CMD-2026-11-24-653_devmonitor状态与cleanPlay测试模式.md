# CMD-2026-11-24-653 devmonitor 状态与 cleanPlay 测试模式

- 时间：2026-11-24
- 用户原文：「可以，写一份报告」（同意实现干净游玩模式并清理堆转储）
- 关联：`分析/615`、`606`、`601`

## 我的理解 / 范围

1. 报告 devmonitor 内存监控的现状与开销；
2. 实现 `-PcleanPlay`：无 devmonitor、无插桩、无 JFR/GC 日志的干净游玩模式；
3. 清理 26 GB 堆转储。

## 实际动作

1. `build.gradle`：
   - 新增 `cleanPlay` 属性；cleanPlay 下排除 `devmonitor/**`、清理旧类、跳过 Instrumenter、
     mods.toml 不展开 devmonitor 块；
   - client/server 运行配置在 cleanPlay 下不再添加 JFR/GC/诊断 JVM 参数；
   - 属性作为 `compileJava` 输入，切换强制重编译；
   - 修正 Gradle 闭包作用域（`runs` 内改用 `project.hasProperty`）。
2. 删除 `run/devmonitor-leak-*.hprof` **27 个（26 GB）**。
3. 验证：
   - 普通构建 devmonitor 类/mods.toml 正常；
   - cleanPlay 构建 devmonitor 类 absent、mods.toml 0 引用；
   - 临时 perf 探针在 cleanPlay 客户端跑 900 格场景：**65.0 FPS**、服务端 **6.95 ms**
     （对比 noProbe 的 64.9 FPS / 4.70 ms；FPS 受约 65 上限影响）；
   - clean 客户端正常进世界，无 devmonitor 横幅；
   - 普通 `dev_gate.sh` PASS、`smoke_hazard.sh` PASS（checks 218）。
4. 删除临时 perf 探针与临时存档副本。

## 结果 / 证据

- 以后游戏/性能测试可统一用：
  `./gradlew runClient -PcleanPlay --offline`；
- 旧存档会出现无害的 `devmonitor (1.0.0 -> MISSING)` 版本提示（存档记录的模组列表差异）；
- 日志：`hbm_work/tmp/rbmk-cleanplay.log`。

## 遗留 / 下一步

- 需要更细的帧时间对比时可关掉 VSync 或用帧时间/MSPT 指标；
- 查泄漏单独用默认模式 + `heapDumpOnLeak`。
