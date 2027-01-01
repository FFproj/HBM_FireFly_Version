# 分析/311 — soyuz_capsule 容器（2026-11-09）

> 对应 `分析/307` §3.2。前置：`bb076887`。**覆盖 127 → 128/129。**

## 1. 实现

| 项 | 内容 |
|---|---|
| 方块 | 已有 `soyuz_capsule`（`static_machine` OBJ，仓库自带） |
| 库存 | 19 槽（18 货物 6×3 + 1 模块槽） |
| GUI | 176×168（`gui_soyuz_capsule.png` 仓库已有）；货物槽 (44..134, 17/35/53)，模块槽 (8,35)，玩家背包 84/142 |
| 行为 | `SoyuzCapsuleBehavior`：19 槽 ItemStackHandler + GUI + NBT（无 tick） |
| 未做 | `EntitySoyuzCapsule` 再入/降落/降落伞、模块功能、掉落规则（当前跟随骨架 loot） |

## 2. 验证

| 项 | 结果 |
|---|---|
| `compileJava processResources` | BUILD SUCCESSFUL |
| `smoke_soyuz_capsule.sh` | **2/2 PASS**：19 槽 / 货物+模块槽持久化 |
| `dev_gate.sh` | **PASS**（重生成 coverage/render_policy） |
| `smoke_client_render.sh` | **PASS**（62 descriptors） |
| 覆盖 | **128/129** |

日志：`hbm_work/logs/n0/soyuzcapsule-*.log`、`client-render-20261109-193803.log`。

## 3. 剩余

- **`machine_conveyor_press`**：唯一骨架；依赖传送带/移动物品子系统（`EntityMovingItem` +
  `IConveyorBelt` + 9 个传送带方块 + 魔杖 + 动画贴图），XL 批次。
- soyuz 深度：launcher 火箭/倒计时/载荷/卫星模式、`EntitySoyuz`、`SoyuzPronter` 渲染、多块代理；
  capsule 再入实体。
