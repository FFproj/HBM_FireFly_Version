# 140 R3：heater_oven + furnace_iron

- 日期：2026-10-26
- 指令：**“搞定，继续”**
- 范围：两台已实现的剩余动画机器（turbine 家族仍是骨架，暂不做）

## 1. heater_oven

- descriptor：HYBRID；static `Main`；
- animated：
  - `Door` CUSTOM `hbm1201machine:oven_door`，axis X，distance -0.75（见 `分析/143`），
    开合速度 0.06/tick；
  - `InnerBurning` CONDITIONAL `visible_if=working`；
  - `Inner` CONDITIONAL `visible_if=!working`；
- `OvenDoorController`：旧 RenderHeatingOven 的门是 **Z 平移**（`door*0.75/135`），
  不是旋转；controller 用 `lid` 做平移。
- `HeaterOvenBehavior`：
  - 实现 `MachineRenderStateSource`：working=burnTime>0（见 `分析/141`）；
  - 门 lid 由 GUI `playersUsing` 驱动（见 `分析/142`）；
  - `tryConsumeFuel` 在热量满时不消耗。

## 2. furnace_iron

- descriptor：HYBRID；static `Main`；
- animated：
  - `On` CONDITIONAL `visible_if=working`；
  - `Off` CONDITIONAL `visible_if=!working`；
- `On` pass：fullbright + cull=false + emissive；
- `FurnaceIronBehavior` 实现 `MachineRenderStateSource`：
  `working = smelting || burnTime > 0`；progress/duration 供后续用。

## 3. 资产

- 两个模型 JSON 加 `machine`/`namespace`；
- 预拆分：
  - heater_oven：static Main + door/innerburning/inner；
  - furnace_iron：static Main + on/off；
- `OvenDoorController` 在 client setup 注册。

## 4. 验证

- machine compile/processResources：BUILD SUCCESSFUL；
- audit：`descriptors=9 FAIL=0`；
- 客户端启动 75s：
  - `Using pre-split grouped model ... heater_oven ... groups=[Inner, InnerBurning, Door]`
  - `Using pre-split grouped model ... furnace_iron ... groups=[Off, On]`
  - `Loaded 8 machine render descriptors`
  - 无模型/bake/RenderType/controller 异常。

## 5. 游戏内验收

- heater_oven：加燃料 → 门沿 Z 平移打开、InnerBurning 全亮；热量满/燃料耗尽 → 门关、Inner；
- furnace_iron：燃料/输入运行 → On 层；空闲 → Off 层；
- 四朝向检查门平移方向/火焰层。

## 6. 已知简化

- 烤箱门在老版绑定 `doorAngle`（很可能 GUI 使用），本 port 绑 working；如果期望“打开 GUI 才开门”，
  需要给菜单加 open/close 计数；
- 烤箱门是平移，axis/方向若有偏移，按 `OvenDoorController` 的 translate 方向调。
