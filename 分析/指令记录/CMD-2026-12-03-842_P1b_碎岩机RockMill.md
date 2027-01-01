# CMD-2026-12-03-842 P1b 碎岩机（RockMill）

- 日期：2026-12-03
- 触发：用户「开始」（P1a 完成后开始 P1b）
- 分析文档：`分析/792_P1b_碎岩机RockMill_20261203.md`

## 指令

实现 P1 缺失机器中的碎岩机。

## 执行

- 复核 `TileEntityMachineRockMill` / `ModuleMachineRockMill` / `RockMillRecipes`：
  8 格、双 4,000 mB 罐、25 FE/t、100/200 tick、11 条配方、加权单抽产物；
- 新增 `RockMillRecipe` 与 `hbm1201machine:rock_mill` 序列化器；
- 新增 `RockMillBehavior`（电池/蓝图保留槽、输入/输出罐、自动配方选择、
  概率池、输出阻塞等待）；修复“有输入物品时误选纯流体配方”；
- 新增 `RockMillMenu` / `RockMillScreen`（176×220、水平流体条、能量/进度条）；
- 端口惯例折叠 5×3×5 为单方块；老 OBJ 顶点 +0.5 平移并补 `usemtl hbm`，
  新建 MTL；从上游仓库 API 取回 `rockmill.png` 与 `gui_rockmill.png`；
- 生成 11 条配方 JSON，映射到端口材料/矿石/流体；
- 注册机器、行为、菜单、屏幕；新增 `smoke_rockmill.sh`（7 条断言）。

## 验证

- `./gradlew compileJava --offline`：BUILD SUCCESSFUL；
- `bash hbm_work/gen/dev_gate.sh`：PASS；
- `bash hbm_work/gen/smoke_rockmill.sh`：7/7 PASS；
- 实测：圆石+水出砾石/石英粉与胶体、无水不处理、2 沙+胶体出 4 黏土球、
  菜单数据槽正常。

## 备注

- 磨轮动画、蓝图池、手动配方选择、5×3×5 碰撞未移植；
- 赤铁矿/铝土矿/玄武岩/黑曜石砾用端口近似物替代；
- P1 下一批建议：脱粒机（Thresher）。
