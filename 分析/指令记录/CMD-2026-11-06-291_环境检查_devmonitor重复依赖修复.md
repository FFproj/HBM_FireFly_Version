# CMD-2026-11-06-291 环境检查：机器 mod 前置/依赖异常（devmonitor 重复）

- 日期：2026-11-06
- 状态：✅ 已修复；核模块 dev 服务端可正常启动
- 关联：CMD-2026-11-06-290、`分析/267`、接续卡 42

## 1. 指令

> 检查一下环境，机器mod显示前置和依赖没正确配置

## 2. 诊断

- 机器 **dev** 客户端/服务端本身正常：Forge 发现 `hbm1201machine` + `devmonitor`，
  core/resource 0.1.0 均满足 `[0.1.0,0.2)`；`runServer` 到达 `Done`。
- **核模块**（`hbm1201nuclear`）启动失败：
  `UniqueModListBuilder: Found duplicate mods: Mod ID 'devmonitor' from
  hbm1201machine-0.1.0_mapped_official_1.20.1.jar, main`
- 根因：`maven/org/ffp/hbm1201machine/0.1.0/hbm1201machine-0.1.0.jar` 是 **2026-10-26**
  的旧发布，构建时**没有** `-Pdevmonitor.skipInstrument`，因此 jar 内同时：
  1. 带 `devmonitor/DevMonitor.class`；
  2. `mods.toml` 含 `[[mods]] modId="devmonitor"`。
  核模块源码自带 `devmonitor.DevMonitor`，两者 modid 重复 → Forge 在 mod 发现阶段直接
  `Duplicate mods found`，界面/日志表现为机器 mod 的前置与依赖异常。

## 3. 修复

```bash
cd hbm1.20.1_machine/hbm1201machine
./gradlew clean publish -Pdevmonitor.skipInstrument --offline
rm -rf ~/.gradle/caches/forge_gradle/deobf_dependencies/org/ffp/hbm1201machine
```

- 重新发布的 jar（17.9 MB）：
  - `unzip -l ... | grep devmonitor` → 0 个类；
  - `mods.toml` 只声明 `hbm1201machine`，依赖 forge/minecraft/core/resource；
- 清除旧的 fg.deobf 缓存后，核模块重新解析机器依赖。

## 4. 验证

- 核模块 `runServer`：`Done (33.225s)!`，无 duplicate / dependency 错误。
- 机器模块 `runServer`（dev，无 flag）：`Found valid mod file main with
  {hbm1201machine,devmonitor}`，core/resource 0.1.0 加载，`Done (36.126s)!`。
- 全量 16 项冒烟（在 clean publish 之前跑，覆盖代码层）：16/16 PASS。
- core/resource jar 均不含 devmonitor（0 个类）。

## 5. 结论 / 使用规则

- **任何会被其它模块 `fg.deobf` 消费的 jar**（当前是 `hbm1201machine`，未来 nuclear）必须用
  `-Pdevmonitor.skipInstrument` 构建；否则会把它自带的 devmonitor 带进消费者，造成
  duplicate modid。
- 外部 Forge 1.20.1 实例测试时必须同时放：
  `hbm1201core-0.1.0.jar`、`hbm1201resource-0.1.0.jar`、`hbm1201machine-0.1.0.jar`；
  核内容再加 `hbm1201nuclear-0.1.0.jar`。版本都必须是 0.1.0（依赖范围 `[0.1.0,0.2)`）。
- 不要使用旧的、含 devmonitor 的机器 jar。
