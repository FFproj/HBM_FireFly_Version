# CMD-2026-11-09-340 conveyor_press + 129/129

- 日期：2026-11-09
- 状态：✅ 完成；全量回归 ALL PASS（radar 批次瞬态，单跑通过）
- 关联：`分析/307`、`分析/312`、`分析/313`

## 指令
> 传送带 C1 之后实现 conveyor_press，目标 129/129。

## 产出
1. `ConveyorPressBehavior`：印章槽、50k FE/100 每次、`PressRecipe`、印章磨损、10 tick 冷却、
   顶部移动物品压印、铁砧音效。
2. `SlicedMachinePartBlock` 对 press 实现 `IConveyorBelt`（顶部 part 作为带面）。
3. `MachineDef` 改 CONSUMER 50k/50k；行为注册。
4. `hbm_work/gen/smoke_conveyor_press.sh` + `分析/313`。

## 验证
- `compileJava processResources`：BUILD SUCCESSFUL。
- `smoke_conveyor_press.sh`：**2/2 PASS**。
- `dev_gate.sh`：**PASS**。
- `smoke_client_render.sh`：**PASS**。
- 覆盖：**129/129，0 skeleton**。
- 全量回归 `verify_foundry_batch.sh`：**ALL PASS**（`smoke_radar` 批次内因 Mojang 元数据下载失败，
  单跑 5/5 通过）。

## 备注
- 物品在顶部表面处理（旧版在壳内）；压头动画/传送带族/cram 未做。
