# 2026-10-22 devmonitor 插桩 + 泛型 Registry 返回的 VerifyError

- 状态：✅ 根因已定位并规避（2026-10-24 第 3 次复现：`HeatBoilerBehavior.<init>` 世界载入即崩；改直接类型化调用后 runClient 不再崩溃）
- 复现史：2026-10-23 `FluidIdentifierItem.selected` 加命名空间回退 → 改 core `FluidIds.byNameOrWaterWithNamespace` 恢复；2026-10-24 锅炉构造函数 `Fluid water = fluid(...); if (water == null) water = Fluids.WATER;` → 拆掉临时变量恢复
- 来源：N2a `FluidIdentifierItem.selected` / `FluidTankMenu.fluid` 在 runClient 插桩版触发 `VerifyError: Bad return type`
- 相关：memory `hbm-energyblockentity-constructor`、`mc-mod-dev-environment`

## 背景/现状
- machine/nuclear 模块带 devmonitor 构建期插桩；core/resource 不插桩。
- 插桩器用 ASM `COMPUTE_FRAMES` 重算栈帧；Gradle 进程没有 Minecraft/Forge 类，`getCommonSuperClass` 失败时回退 `java/lang/Object`。
- 只要两个**不同引用类型**在某局部变量汇合，栈帧就会退化为 Object。经典触发：`Fluid f = ...; if (f == null) f = Fluids.WATER;` —— `Fluids.WATER` 是 `FlowingFluid`，汇合点需要 `CommonSuperClass(Fluid, FlowingFluid)` → 回退 Object → 随后 `setFluid(Fluid)` 被校验器拒绝：
  `VerifyError: Bad type on operand stack ... Type 'java/lang/Object' is not assignable to 'net/minecraft/world/level/material/Fluid'`。
- 规避：把 registry 查询移到 core 的 `FluidIds` 助手；machine 只调用返回已类型化 Fluid 的普通方法；**不要**在同一方法里给已有局部变量换一个不同静态类型的值。

## 诊断方法
- 崩溃堆栈会给出精确位置（类 + 方法 + bci）；`javap -c -p` 看该方法栈帧里是否有 `Object[#..]` 局部，而业务代码期望 `Fluid`。
- 插桩版构建成功不代表能跑；必须 `runClient`/`runServer`（不带 `-Pdevmonitor.skipInstrument`）。

## 影响/风险
- 以后在 machine/nuclear 插桩模块里直接写泛型 Registry 返回 + 三元/复杂栈，或给 Fluid 局部变量做 null 兜底重赋值，可能再次运行期崩溃（构建期不报）。
- 菜单/数据类和后续 UI 代码都可能踩。`VoxelShape`/`ModelData` 等同类汇合（两分支类型相同）不会触发；只有子类型混入才触发。

## 下一步
- 新代码规范（强制）：
  1. 插桩模块避免在方法返回路径上直接使用泛型 Registry 返回；需要时放 core 助手类。
  2. 不要写 `Fluid x = ...; if (x == null) x = Fluids.WATER;`（或等价三元）；直接 `tank.setFluid(fluid("water"))`，或调用 core 单返回助手。
  3. 需要兜底时让 helper 返回已类型化 `Fluid`，调用方不再二次赋值。
- 若同类问题反复，考虑修 devmonitor `Instrumenter` 的 `getCommonSuperClass`：给 ClassWriter 提供含 Minecraft 类的 ClassLoader（当前只有回退 Object）。
- 每次改完必须 `runClient`/`runServer` 冒烟；构建成功不代表插桩版能跑。
