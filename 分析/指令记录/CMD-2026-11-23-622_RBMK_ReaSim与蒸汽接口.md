# CMD-2026-11-23-622 RBMK ReaSim 与蒸汽接口

- 时间：2026-11-23
- 用户指令：「继续」
- 理解：继续 P1，补 ReaSim 整套：4 个 ReaSim 柱、蒸汽进出口、两个 ReaSim dial。
- 关联：`分析/573`（2.1 / P1 第 8 项）、`586`；`CMD-621`

## 实际动作

1. 核心：
   - `RbmkColumn.reaSim()`；
   - `RbmkReactorImpl` 八方向 ×0.75 / `reaSimRange` 扩散；
   - `propagate` 改为 `stepX/stepZ/range`；
   - `RbmkControlRod.hasPower()`，无电控制棒不移动；
   - 新增 `RbmkReaSimBoiler`，核心水/蒸汽平均与烧水；
   - `RbmkRules` 新增 `reasimBoilers`、`reasimBoilerSpeed` 与 `withReaSimBoilers`。
2. `RbmkConfig` 新增 `reasimBoilers`、`reasimBoilerSpeed`；`reaSimRange` 注释改为实际使用。
3. 方块：
   - `RbmkRodBlock(moderated, reaSim)`；
   - `RbmkControlBlock(moderated, reaSim)`；
   - `RbmkAutoControlBlock(reaSim)`；
   - `RbmkSteamPortBlock(inlet)` + `RbmkSteamPortBlockEntity`（32k 水/超热蒸汽、FluidNet、四邻柱传输）。
4. `RbmkControlRodBlockEntity`：50k HE 缓冲、底面能量能力、5k/tick 移动消耗、NBT。
5. `RbmkColumnBlockEntity`：16k 水/蒸汽缓冲、NBT。
6. 注册 6 个方块/物品、`RBMK_STEAM_PORT` 方块实体、创造栏；补齐 `RBMK_COLUMN` 的旧遗漏方块。
7. 旧版 10 张贴图 + blockstate/model/item model/loot/近似配方/中英文。
8. 自检 151–153：对角 0.75 通量、锅炉平均/烧水/进出口、控制棒供能。

## 说明

- 旧版 8 方向流带随机 9° 起点，当前固定为 8 个轴向/对角方向。
- ReaSim 控制棒只从底面接收能量，与原版一致。
- 蒸汽进出口只在 `reasimBoilers` 开启时工作。

## 验证

- core publish + machine `compileJava --offline`：BUILD SUCCESSFUL；
- `smoke_hazard.sh`：`[explosion] PASS checks=198`，`PASS (0 failures)`；
- `dev_gate.sh`：[dev-gate] PASS；
- 生成的审计 TSV/报告与 `分析/101` 已还原。

## 遗留

- 8 方向随机角度/浮点采样；
- 熔毁管道超压；
- ReaSim 3D 外观；
- 精确旧配方/JEI。

## 状态

✅ 完成（分析/586）。
