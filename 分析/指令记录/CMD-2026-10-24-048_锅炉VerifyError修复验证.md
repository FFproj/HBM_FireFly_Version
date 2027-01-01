# CMD-2026-10-24-048 锅炉 VerifyError 修复与复测

- 状态：✅ 崩溃已修复；构建 + 世界载入 + 冒烟通过；待用户世界内验收水/蒸汽与端口
- 时间：2026-10-24

## 指令原文
> 继续，检查报错

（上一轮上下文：用户报「锅炉无法加水，然后端口无法配置」→「检查世界崩溃原因」→ /clear → 本指令）

## 我的理解 / 范围
- 接续上一轮未完成的 VerifyError 修复：源码已在 20:14 改过但未重新构建/复测。
- 本轮目标：编译 → 用带锅炉的存档跑 `runClient` → 确认崩溃消失、无新报错；顺带补上防止复发的审计项与待办根因记录。

## 实际动作
1. 定位报错：`run/crash-reports/crash-2026-10-24_20.13.53-server.txt` / `hbm_work/logs/n0/boiler-verifyfix-client.log`
   - `java.lang.VerifyError: Bad type on operand stack`
   - `HeatBoilerBehavior.<init>(String;II)V @122: invokevirtual`
   - `Type 'java/lang/Object' ... not assignable to 'net/minecraft/world/level/material/Fluid'`
2. 根因（第 3 次同类插桩问题，见 `待办/2026-10-22_devmonitor插桩泛型VerifyError.md`）：
   - 旧构造函数把 `fluid("water")` / `fluid("steam")` 存进 `Fluid` 局部变量再做 `if (x == null) x = Fluids.WATER;`。
   - `Fluids.WATER` 是 `FlowingFluid`，ASM `COMPUTE_FRAMES` 在汇合点求 `CommonSuperClass(Fluid, FlowingFluid)`；Gradle 进程没有 MC 类 → 回退 `java/lang/Object` → 栈帧局部类型变 Object → 校验失败。
3. 修复（源码 20:14 已改，本轮复测）：构造函数改为**直接类型化调用**
   - `input.setFluid(fluid("water"));`
   - `output.setFluid(fluid("steam"));`
   - 不产生需要合并的局部变量。
4. 构建：`./gradlew compileJava`（machine，插桩开启）→ `boiler-verifyfix2-compile.log` BUILD SUCCESSFUL。
5. 世界复测：`./gradlew runClient --args='--quickPlaySingleplayer "New World (1)"'`
   - 日志：`hbm_work/logs/n0/boiler-verifyfix2-client.log`
   - 世界载入、IntegratedServer 启动、玩家进入；锅炉 chunk(0,4) 已加载并保存（`LastUpdate=311186`，与玩家 chunk 7,5 同一次保存）。
   - 全日志 `ERROR`/`FATAL`/`VerifyError`/`Exception ticking` = **0**；未生成新 crash report。
   - devmonitor profile：`byException=[]`、`findings=[]`、无 neverFired/suspicious。
   - 行为类确实被实例化并参与流体网络（`HeatBoilerBehavior.fluidHandlerForPort` 采样 357k 次），说明崩溃路径已被实际执行且通过。
6. 产物同步：
   - `./gradlew publish -Pdevmonitor.skipInstrument` → `boiler-verifyfix2-machine-publish.log` BUILD SUCCESSFUL（发布 jar 不含 devmonitor，含本轮源码修复）。
   - nuclear `./gradlew compileJava` → `boiler-verifyfix2-nuclear-compile.log` BUILD SUCCESSFUL（Gradle 判定 UP-TO-DATE；API 未变，如需强制取新 jar 加 `--refresh-dependencies`）。
7. 审计加固：`hbm_work/gen/audit_heat_boiler.sh` 新增
   - `WATER-DIRECT` / `STEAM-DIRECT`（构造函数直接类型化调用，防回退到局部变量写法）
   - `LOG-verifyfix-client`（BUILD SUCCESSFUL 且无 VerifyError/Exception ticking/Game crashed）
   - 重跑 `分析/104_热锅炉审计.md`：**FAIL=0**。

## 结果 / 证据
- `hbm_work/logs/n0/boiler-verifyfix2-compile.log`：BUILD SUCCESSFUL
- `hbm_work/logs/n0/boiler-verifyfix2-client.log`：世界载入成功，0 ERROR，BUILD SUCCESSFUL
- `hbm_work/audit/heat_boiler.tsv` / `分析/104`：FAIL=0
- 存档扫描：锅炉 master NBT `water_type=minecraft:water`（旧存档的 `minecraft:empty` 已迁移）；`side_* = BOTH`

## 遗留 / 下一步
- 世界内验收（用户）：
  1. 下方放 `heater_firebox` 供热；用水桶/水泵/流体管道给锅炉输入水 → 应产出蒸汽（1:100）。
  2. 流体识别器右键切换为油 → 产出 `hotoil`（1:1）。
  3. 端口配置：手持**流体侧面配置器**（`fluid_configurator`）右键锅炉任意一格，动作栏会显示 `Fluid side <面>: <模式>` 并循环 NONE/INPUT/OUTPUT/BOTH（代码在 `MachineBlock.use` / `SlicedMachinePartBlock.use`）。网络分析仪只负责“显示”金色端口格，不负责修改配置。
- 存档里 `steam_type` 仍写作 `minecraft:empty`（空输出罐的持久化类型）；`load()` 已迁移、`setupTanks()` 首次 tick 也会自愈。若世界内右击 HUD 输出罐仍显示 Empty/空气，再单独查。
- 性能：本轮 ~25 秒内 `fluidHandlerForPort` 357k 次（≈ 每 tick 数千次），来自流体网络/管道逐 tick capability 查询；属 P2 性能项，未在本次改动。
- 若以后在插桩模块再次出现同类 VerifyError，按 `待办/2026-10-22_devmonitor插桩泛型VerifyError.md` 的规则排查（禁止给 Fluid 局部变量做 null 兜底重赋值）。
