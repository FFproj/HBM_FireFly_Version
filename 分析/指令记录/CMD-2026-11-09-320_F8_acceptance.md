# CMD-2026-11-09-320 F8：熔铸重构验收 + golden 流程 + 接续卡 58

- 日期：2026-11-09
- 提交：未提交（工作区；代码基线 `76ce1db1` + F0–F8 改动）
- 状态：✅ 全量回归通过；待游戏内验收
- 关联：`分析/288`–`296`、接续卡 57 → 58

## 1. 指令

> 继续 F8：全量 smoke + gate + 新增 golden + 游戏内验收清单 + 文档收尾。

## 2. 实际动作

1. 新增 `hbm_work/gen/smoke_foundry_golden.sh`：固定状态（坩埚 648 steel + 盆
   `mold_plates_cast`）→ 精确断言盆铸出 3 个 `plate_cast_steel`、缓冲归零、cooloff 200。
2. 全量回归（两组日志 `hbm_work/logs/n0/f8-acceptance-{1,2}.txt`）：
   gate、core 34/34、recipes（含生存链）、foundry 34/34、golden 3/3、
   forcefield/radar_api/radar/teleporter 0 failure、client-render PASS。
3. 文档：`分析/296`、游戏内验收清单、接续卡 58。

## 3. 结果

熔铸重构 F0–F8 全部阶段完成；覆盖保持 122/129；力场/雷达/传送器无退化。

## 4. 后续

- 游戏内按清单验收（`分析/待办/2026-11-09_熔铸重构_游戏内验收清单.md`）。
- 遗留：坩埚 heat 层、gauge 纹理、螺丝刀、outlet 过滤输入、`brick_fire`、multi 模具、
  tank UV/链铸机 GUI 复核、坩埚→链铸机真实浇注。
- 工作区未提交 git：需要用户确认提交/分支。
