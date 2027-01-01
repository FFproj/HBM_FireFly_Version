# CMD-2026-10-23-008 furnace_steel

- 状态：✅ 完成；待用户 runClient 测试
- 时间：2026-10-23

## 指令原文
> 可以了，继续推进了，然后记得写日志

## 理解 / 范围
- 继续推进机器批次；本轮做 `furnace_steel`（老版热源炉）。
- 保留日志/审计/报告。

## 实际动作
- `FurnaceSteelBehavior`：3 输入/3 输出、heat 100k、process 40k、5% 拉热、衰减、bonus。
- `FurnaceSteelMenu/Screen`：老 `gui_furnace_steel.png` 坐标。
- 注册菜单/屏幕/行为；`furnace_steel` 角色改 PASSIVE。
- 修正 `MachineBlock#use`：大型多方块先成形，再开 GUI。
- 修正 `MultiblockHelper.cells`：只跳过 master 自己（y=0），不再漏掉 master 正上方结构块；furnace_steel 需要 17 个 `machine_part`（3×3×2，含上层中心）。
- 审计 `audit_furnace_steel.sh` → `audit/furnace_steel.tsv` → `分析/61`。

## 结果 / 证据
- 构建：`furnace-steel-compile`、`furnace-steel-core-publish`、`furnace-steel-machine-publish2`、`furnace-steel-nuclear-compile2` ✅。
- 客户端 BUILD SUCCESSFUL，资源缺失 0；服务器 `Done (7.672s)`，配方解析 0 错误。
- devmonitor：byException=0、findings=0、neverFired=0。
- 审计 FAIL=0；完成报告 `分析/62`。

## 用户测试点
- 4×4 `machine_part` 补结构 → 右键成形 → 再右键 GUI。
- 正下方放 `heater_electric`（FE，setting 10）作为热源。
- 三路输入/输出、热量条、progress/bonus。
- 拆/重进保存。

## 遗留 / 下一步
- 电弧炉（FE + 自定义配方）。
- anyTar bonus、粒子/火声、升级槽推广。
