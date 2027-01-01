# CMD-2026-10-26-095 R3 pump_electric CUSTOM 耦合动画

- 状态：◐ 代码/资产完成；待游戏内验收
- 时间：2026-10-26
- 前置：CMD-2026-10-26-094
- 文档：`分析/138_R3_pump_custom.md`

## 指令原文

> 可以，继续

## 实际动作

- 新增 `pump_electric` descriptor：HYBRID；static Base；animated Rotor/Arms/Piston（CUSTOM）。
- 新增 3 个 controller：
  - `PumpRotorController`（Z, rot-90）；
  - `PumpArmsController`（Y 平移 + Z 角度，旧公式）；
  - `PumpPistonController`（Y 平移）；
  - 共享 `pump_shared` 角度缓存。
- `PumpElectricBehavior` 实现 `MachineRenderStateSource`（running）。
- `ClientSetupEvents` 注册 3 个 controller。
- 模型 JSON 加 machine/namespace；生成 static + 3 group 预拆分 OBJ。
- 三组加 `cull:false` pass（BER NO_CULL）。

## 结果 / 证据

- machine compile/processResources：BUILD SUCCESSFUL；
- audit：`descriptors=7 FAIL=0`；
- 客户端启动 75s：
  - `Using pre-split grouped model ... pump_electric ... groups=[Arms, Rotor, Piston]`
  - `Loaded 6 machine render descriptors`
  - 无模型/bake/RenderType/controller 缺失异常。

## 遗留

- 游戏内验收 Rotor/Arms/Piston 耦合和四朝向；
- 共享角度速度/旧 rotor 状态精调；
- 静态 Base 双面问题（若出现）。
