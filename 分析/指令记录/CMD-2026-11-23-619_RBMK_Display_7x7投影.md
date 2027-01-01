# CMD-2026-11-23-619 RBMK Display 7×7 投影

- 时间：2026-11-23
- 用户指令：「继续」
- 理解：继续 P1 RTTY/面板家族，补 `rbmk_display` 7×7 堆芯投影大屏。
- 关联：`分析/573`、`583`；`CMD-614`（RBMK 工具）、`615`–`618`

## 实际动作

1. 新增 `RbmkDisplayBlockEntity`：
   - target + rotation + cells[49]；
   - 每 10 tick rescan；
   - 独立 `getTicker`；
   - NBT 保存 target/rotation/49 格压缩数据。
2. 新增 `RbmkDisplayBlock`（INSTRUMENT，右键开 GUI）。
3. 新增 `RbmkDisplayMenu` / `RbmkDisplayScreen`：
   - 7×7 投影；
   - 类型颜色、热量条、富集度条、控制棒提棒量；
   - target/rotation 文本与 tooltip。
4. `ItemRbmkTool`：
   - 右键大屏设置 target；
   - 潜行右键旋转 90°。
5. 注册方块/物品/菜单/屏幕/工厂分派，补基础资源与近似配方。
6. 自检 148：燃料柱 + 大屏，setTarget+rotate 后中心格为 FUEL。

## 同步方式

49 格压成 `int[49*5]`（type/heat/extraction/color/enrichment）放进 `saveAdditional`，
通过 `getUpdateTag` 随块同步；GUI 读取客户端 BE，无需额外 S→C 包。

## 验证

- machine `compileJava --offline`：BUILD SUCCESSFUL；
- `smoke_hazard.sh`：`[explosion] PASS checks=193`，`PASS (0 failures)`；
- `dev_gate.sh`：[dev-gate] PASS；
- 生成的审计 TSV/报告已还原。

## 遗留

- 3D mini panel 渲染；
- 旧配方依赖物品；
- `rbmk_terminal` 未移植。

## 状态

✅ 完成（分析/583）。
