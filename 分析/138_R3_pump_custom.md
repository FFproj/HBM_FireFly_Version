# 138 R3：pump_electric CUSTOM 耦合动画

- 日期：2026-10-26
- 指令：**“可以，继续”**
- 范围：`pump_electric`（CUSTOM controller 的首个真实机器）

## 1. 结构

```text
static: Base
animated:
  Rotor  CUSTOM hbm1201machine:pump_rotor   pivot [0.5,2.25,0.5] axis X  （见 139 轴向修正）
  Arms   CUSTOM hbm1201machine:pump_arms    pivot [0.5,4.75,0.5] axis Z
  Piston CUSTOM hbm1201machine:pump_piston  axis Y
passes: 三组 cull=false（老 RenderPump 关闭剔除）
```

## 2. Controller

- `PumpAnimation` 提供共享角度：
  ```text
  MachineRenderAnimationCache.continuousAngle(pos, "pump_shared", time, 1, working, 0)
  ```
  三个 controller 共用同一个 key，保证同步；停机冻结。
- `PumpRotorController`：绕 pivot Z 旋转 `rot - 90°`。
- `PumpArmsController`：
  ```text
  sin  = sin(rot) * 0.5 - 0.5
  cos  = cos(rot) * 0.5
  ang  = acos(cos / 2)
  cath = sqrt(1 + cos² / 2)
  translate Y = 1 - cath + sin
  rotate Z = 90° - angDeg
  ```
- `PumpPistonController`：只做 Y 平移 `1 - cath + sin`。
- 注册：`ClientSetupEvents.onClientSetup` 注册三个 controller id。

## 3. 状态/资产

- `PumpElectricBehavior` 实现 `MachineRenderStateSource`：working = running；
- 模型 JSON 加 `machine`/`namespace`；
- 预拆分：static Base + rotor/arms/piston；
- item 模型保持完整 OBJ（小机器不需要裁剪）。

## 4. 验证

- machine compile/processResources：BUILD SUCCESSFUL；
- audit：`descriptors=7 FAIL=0`；
- 客户端启动 75s：
  - `Using pre-split grouped model ... pump_electric.obj ... groups=[Arms, Rotor, Piston]`
  - `Loaded 6 machine render descriptors`
  - 无模型/bake/RenderType/controller 缺失异常。

## 5. 游戏内验收

- 给 pump 供电（电池槽或电缆），水箱未满时应 `running`：
  - Rotor 绕自身中心转；
  - Arms 同时上下 + 摆角；
  - Piston 跟着上下；
  - 四朝向都要看。
- 水箱满/断电后应冻结。

## 5b. 后续修复

见 `分析/139`：

- `MachineRenderAnimationCache` 在 tick 边界 negative delta 不再重置角度/相位，
  修复活塞远点弹回/循环中断；
- pump Rotor axis `Z -> X`（移植模型法线统计）。

## 6. 已知简化

- 共享角度速度固定为 1（约 6°/tick），未从旧 `rotor` 字段同步；
- 老 RenderPump 的精确 `rot` 来源是 TE 的 rotor/lastRotor；本 port 用客户端时钟；
- 静态 Base 的 `cull:false` 在 chunk 中降级为 cutout（见 136）；若个别面缺失，需要双面 OBJ。
