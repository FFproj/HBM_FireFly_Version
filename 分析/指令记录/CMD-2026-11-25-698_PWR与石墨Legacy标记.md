# CMD-2026-11-25-698 PWR 与石墨 Legacy 标记

- 时间：2026-11-25
- 用户原文：「先把PWR和石墨做成legacy表明，创造模式物品栏里存在，我准备在后续版本里引入更真实更多的反应堆搭建，先记录一下」
- 关联：`分析/660`、`650`、`649`

## 我的理解 / 范围

1. PWR 与 Chicago Pile 标记 Legacy，保留在创造栏；
2. 石墨堆本批只做注册/占位，不移植旧中子模拟；
3. 记录“后续引入更真实反应堆搭建”的方向；
4. 只做标记与占位，不改 PWR 玩法。

## 实际过程

1. 新增 `LegacyItem` / `LegacyBlockItem`，tooltip 显示 Legacy；
2. PWR 10 个方块物品改用 `LegacyBlockItem`，45 个燃料追加 tooltip，
   方块/物品名称加 `(Legacy)` / `（旧版）`；
3. 注册石墨 9 方块 + 7 棒（惰性占位），贴图/模型/blockstate/战利品表/语言齐全，
   全部加入创造栏；
4. 自检 96r（注册完整性 + PWR LegacyBlockItem），checks 234→235；
5. 门禁/服务器冒烟/客户端渲染全通过。

## 结果 / 证据

| 项 | 结果 |
|---|---|
| `compileJava` | PASS |
| `dev_gate.sh` | PASS |
| `smoke_hazard.sh` | **PASS（checks=235，0 failures）** |
| `smoke_client_render.sh` | **PASS** |

## 遗留 / 下一步

1. 新反应堆搭建系统设计（后续版本）；
2. 旧存档迁移与 legacy 隐藏策略；
3. 若需要，石墨堆再补旧中子模拟。
