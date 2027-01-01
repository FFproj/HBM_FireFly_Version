# machine_transformer 与老版差异

- 状态：✅ 装饰收口（保持 PASSIVE / SKELETON）；待用户测试
- 老版类：`com.hbm.blocks.machine.MachineTransformer`（X5687 与 X5846 相同）
- 相关分析 / 指令：`分析/267`、`分析/227`；CMD-2026-11-06-290
- 本模组实现：注册表 `MachineDef(..., PASSIVE)` + 方块模型

## 1. 功能

| 项 | 老版 | 本模组 | 差异 / 原因 |
|---|---|---|---|
| 功能 | 无 TE，纯装饰方块 | 同 | 保持 PASSIVE |
| 合成材料 | 网络分离器、特斯拉线圈、多种升级、装配机配方等 | 老版配方尚未移植 | 配方批次后续 |
| 变体 | 历史上 4 个（10k-20Hz/1Hz、DNT-20Hz/1Hz），现只剩 10k-20Hz | 只有 1 个 | 与老版一致 |
| 贴图 | 顶/底 `machine_transformer_top_iron`，侧面 `machine_transformer_iron` | 本批补 top 贴图，模型改 `cube_bottom_top` | 还原 |

## 2. 数值 / 接口 / 槽位

无能量、无槽位、无菜单、无端口。覆盖率统计中保持 SKELETON（无 behavior），与结构方块同类。

## 3. 渲染

`cube_bottom_top`：top/bottom = `machine_transformer_top`，side = `machine_transformer`。

## 4. 已知问题 / 未实现

- 作为合成材料的老配方（网络分离器、特斯拉线圈、升级）仍在配方批次待做。
- 装饰用途在结构生成（地牢/发射井）尚未移植。
