# 139 动画循环中断 + pump Rotor 轴向修复

- 日期：2026-10-26
- 用户反馈：
  1. 本次的旋转轴和倒数第二版有相同问题；
  2. 动画有中断/没有完整循环，例如斯特林活塞在远点立刻弹回。

## 1. 循环中断：negative delta 重置

### 根因

`MachineRenderAnimationCache` 用：

```text
time = level.getGameTime() + partialTick
delta = time - lastTime
if (delta < 0) angle = initial(phase)
```

`gameTime` 和 `partialTick` 是分开采样的，tick 边界可能出现“时间回退一小步”，触发
`delta < 0`，把连续角度/振荡相位重置为初始值 → 活塞到远点突然弹回、旋转跳一下。

### 修复

`continuousAngle` / `oscillationPhase` 在 `delta < 0` 时：

- **不再重置角度/相位**；
- 只更新 `lastTime`，返回当前角度。

真正的世界重载仍由 `MachineRenderAnimationCache.clear()` 处理。

影响：

- 斯特林 Piston 的 OSCILLATE 应连续走完整 sin 循环；
- Cog/CogSmall 不会再在 tick 边界跳回；
- pump 的共享角度也不会跳。

## 2. pump Rotor 轴向

- 老 RenderPump 用 Z；
- 移植 pump Rotor 的法线统计：X=2 / Y=4 / Z=4，模型平面更接近 X 轴；
- 与 Fan 的“旧代码轴 ≠ 移植模型轴”同类，先把 descriptor Rotor `axis: Z -> X`。
- 后续用户反馈 Arms 也是“应前后摆而不是左右摆”，同样把 `Arms.axis: Z -> X`。
- 保留 pivot `[0.5,2.25,0.5]` / `[0.5,4.75,0.5]`。

## 3. 验证

- core compile/publish：BUILD SUCCESSFUL；
- machine processResources：成功；
- 客户端启动 75s：所有 grouped 模型 pre-split 正常，无 bake/RenderType/controller 异常；
- audit：`descriptors=7 FAIL=0`。

## 4. 待用户复查

- 斯特林 Piston 是否完整往复、不再远点弹回；
- pump Rotor 是否原地自转（如果仍前后翻，说明应是 Z 或 pivot 问题，请描述运动方向）；
- pump Arms/Piston 耦合是否跟随 Rotor。
