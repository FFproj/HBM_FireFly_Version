# CMD-2026-12-03-846 P1f 巨型储罐（Big-Ass Tank）

- 日期：2026-12-03
- 触发：用户「继续」（P1e 完成后继续 P1 机器线）
- 分析文档：`分析/796_P1f_巨型储罐BigAssTank_20261203.md`

## 指令

继续 P1 缺失机器线。

## 执行

- 复核 `TileEntityMachineBigAssTank`：继承桶 TE、16,000,000 mB、
  4 种模式、±6 格端口、反物质自毁；
- 端口复用 `BarrelBehavior`：容量表加入 16M，`MachineRegistry` 注册
  `machine_bigasstank`，行为随容量表自动注册；
- 老 OBJ +0.5 与 `usemtl`、MTL、上游 `bigasstank.png`、
  blockstate/物品模型/中英文；
- 新增 `smoke_bigasstank.sh`（4 条断言）。

## 验证

- `./gradlew compileJava --offline`：BUILD SUCCESSFUL；
- `bash hbm_work/gen/dev_gate.sh`：PASS；
- `bash hbm_work/gen/smoke_bigasstank.sh`：4/4 PASS；
- 实测：1,000,000 mB 水与模式 1 保留、20,000,000 注入被钳制到 16M、
  `BarrelMenu` 探针正常。

## 备注

- 约 10×9×9 dummyable 折叠为单方块；tilt 动画、反物质自毁、
  危险菱形/流体叠加层未移植；
- 输入/输出速度沿用端口桶族 1,000 mB/t；
- SuperComputer/TapeDrive 需要先补 drive 物品与卫星数据输出 API。
