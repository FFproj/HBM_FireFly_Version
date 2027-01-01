# CMD-2026-11-09-317 F5：链铸机接入 core FoundryBase + 旧浇注 4 格/溢出

- 日期：2026-11-09
- 提交：未提交（工作区）
- 状态：✅ 已实现；foundry 34/34、core 34/34、全量回归 PASS
- 关联：`分析/288`、`分析/289`–`293`、接续卡 57 §2.6 F5

## 1. 指令

> 继续 F5：链铸机接 core `FoundryBase`（7 槽、water/steam、9/200、overfill），保留冒烟并扩展。

## 2. 实际动作

1. `StrandCasterBehavior implements FoundryBase`（type/amount/capacity 访问器）。
2. `pourLimit()` = `mold.cost*9`（旧浇注上限，区别于 10 次缓冲）。
3. 浇注位置改为旧 4 格 2×2 象限（master y+2，`rot=facing.getClockWise()`）。
4. 保留 7 槽/64k 水汽/`5*cost` 水/9 或 200t/溢出 scrap/铲子/模具。
5. `smoke_foundry.sh` 新增：过填钳制到 720 + 上方 item 实体。

## 3. 结果

- `smoke_foundry.sh` **34/34 PASS**。
- core 34/34、recipes 14/14；`dev_gate` PASS。
- 力场/雷达 API/雷达/传送器 0 failure；client-render PASS（62 descriptors）。

## 4. 未做

- 螺丝刀取模具；链铸机 GUI 坐标逐点复核。
- 坩埚→链铸机真实浇注落点未测（NBT 直接灌料）。
- 未提交 git。
