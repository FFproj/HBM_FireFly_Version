# CMD-2026-12-03-844 P1d 湮灭机（Annihilator）

- 日期：2026-12-03
- 触发：用户「继续」（P1c 完成后继续 P1 机器线）
- 分析文档：`分析/794_P1d_湮灭机Annihilator_20261203.md`

## 指令

实现 P1 缺失机器中的湮灭机。

## 执行

- 复核 `TileEntityMachineAnnihilator` / `AnnihilatorSavedData` /
  `AnnihilatorRecipes`：11 格、2.5M 流体罐、全存档池、监视器、兑换请求、
  默认里程碑为空；
- 新增 `AnnihilatorSavedData`（每维度、`pool -> key -> long`、键含
  item/tag/fluid）；
- 新增 `AnnihilatorBehavior`：垃圾物品/流体入池、监视器刷新、
  请求槽消耗计数、识别器设置罐类型；
- 新增 `AnnihilatorMenu` / `AnnihilatorScreen`（176×208、池名 EditBox、
  监视器 tooltip）；`AnnihilatorPoolPacket` 并注册；
- 老 OBJ +0.5、两套材质（本体/皮带）、上游贴图、blockstate/物品模型/中英文；
- 注册机器（PASSIVE）、行为、菜单、屏幕；
- 新增 `smoke_annihilator.sh`（5 条断言）。

## 验证

- `./gradlew compileJava --offline`：BUILD SUCCESSFUL；
- `bash hbm_work/gen/dev_gate.sh`：PASS；
- `bash hbm_work/gen/smoke_annihilator.sh`：5/5 PASS；
- 实测：5 泥土 + 1,000 mB 水入池、监视器 5、不同池独立、请求槽消耗计数、
  菜单 5 个数据槽。

## 备注

- 528 蓝图兑换奖励、放射性辐射、流体释放副作用未移植；
- BigInteger 改为饱和 long；9×9×3 结构折叠为单方块；
- Roller/Belt 动画未渲染；
- P1 下一批建议：PUREX。
