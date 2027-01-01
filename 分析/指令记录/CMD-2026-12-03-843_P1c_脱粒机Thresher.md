# CMD-2026-12-03-843 P1c 自动脱粒机（Thresher）

- 日期：2026-12-03
- 触发：用户「继续」（P1b 完成后继续 P1 机器线）
- 分析文档：`分析/793_P1c_脱粒机Thresher_20261203.md`

## 指令

实现 P1 缺失机器中的自动脱粒机。

## 执行

- 复核 `TileEntityMachineThresher`：单方块、100 mB 燃油罐、五种旧燃油、
  每 20 tick 扣 1 mB、82.5° 摆动、前方 7 格宽扫掠线、作物补种、
  生物 100 伤害；
- 新增 `ThresherBehavior`：角度/状态机、扫掠线、成熟作物/下界疣/高秆/
  甘蔗/仙人掌/瓜类收割、补种、末端 AABB 伤害、燃油白名单；
- 复刻老 OBJ（顶点 +0.5、六组补 `usemtl`）、新建 MTL、上游贴图、
  blockstate/物品模型/中英文；
- 注册 `machine_thresher`（PASSIVE）与行为；
- 新增 `smoke_thresher.sh`（5 条断言）。

## 验证

- `./gradlew compileJava --offline`：BUILD SUCCESSFUL；
- `bash hbm_work/gen/dev_gate.sh`：PASS；
- `bash hbm_work/gen/smoke_thresher.sh`：5/5 PASS；
- 实测：扫掠范围内小麦全部收割并补种 age 0、有油消耗、无油不处理、
  注入水（非白名单）不运行。

## 备注

- 机械臂动画、螺丝刀暂停、怪物 nitra 掉落、旧 hemp 高秆作物未实现；
- 老版通过二级铁砧配方获得，端口暂无铁砧系统，故无合成配方；
- P1 下一批建议：湮灭机（Annihilator）。
