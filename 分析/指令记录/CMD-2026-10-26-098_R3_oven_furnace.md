# CMD-2026-10-26-098 R3 heater_oven + furnace_iron

- 状态：◐ 代码/资产完成；待游戏内验收
- 时间：2026-10-26
- 前置：CMD-2026-10-26-097
- 文档：`分析/140_R3_oven_furnace.md`

## 指令原文

> 搞定，继续

## 实际动作

- `heater_oven` descriptor：Door CUSTOM 平移（Z, 0.75）；InnerBurning/Inner 条件组；
- 新增 `OvenDoorController` 并注册；
- `HeaterOvenBehavior` 实现状态源 + 热量满不 working 修复；
- `furnace_iron` descriptor：On/Off 条件组，On fullbright/no-cull；
- `FurnaceIronBehavior` 实现状态源（smelting || burnTime>0）；
- 两模型加 machine/namespace，生成 static + group 预拆分。

## 结果 / 证据

- machine compile/processResources：BUILD SUCCESSFUL；
- audit：`descriptors=9 FAIL=0`；
- 客户端启动 75s：两台 pre-split 正常，8 个 machine descriptor，无异常。

## 遗留

- 游戏内验收门平移/火焰层/On-Off；
- turbine 家族仍是骨架，等内容实现。
