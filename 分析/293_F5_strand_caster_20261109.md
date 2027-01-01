# 分析/293 — F5 链铸机接入 core FoundryBase（2026-11-09）

> 接续卡 57 §2.6 F5。

## 1. 改动

- `StrandCasterBehavior implements FoundryBase`：`type/amount/capacity/setType/setAmount`
  访问器；容量仍为 `mold.cost*10`（无模具 50,000）。
- 新增 `pourLimit()`：旧浇注上限是 **9 次铸造**（`mold.cost*9`），与 10 次缓冲容量区分。
- 浇注位置改为旧 `getMetalPourPos` 的 **4 格 2×2 象限**：master 的 y+2 层，
  `(0,0)`、`-facing`、`rot`、`rot-facing`，其中 `rot = facing.getClockWise()`
  （对应旧 ForgeDirection `getRotation(UP)`，SOUTH→WEST）。
- 保留：7 槽（0 模具 / 1..6 成品）、water/steam 64k、每次铸造 `5*cost` 水
  （无模具 50）、`maxProcessable>=9` 或 200 tick 触发、溢出 `amount>capacity` 时在 y+2
  掉落 scrap、铲子取熔融、模具插入、自动化槽位（成品 1..6）。
- 冒烟新增：过填钳制 + 上方 scrap 实体。

## 2. 验证

| 项 | 结果 |
|---|---|
| `smoke_foundry.sh` | **34/34 PASS**（+1 overfill） |
| `smoke_foundry_core.sh` | 34/34 PASS |
| `smoke_foundry_recipes.sh` | 14/14 PASS |
| `dev_gate.sh` | PASS（122/129） |
| 力场 / 雷达 API / 雷达 / 传送器 | 各 0 failure |
| `smoke_client_render.sh` | PASS（62 descriptors） |

## 3. 已知偏差 / 待办

- 螺丝刀取模具仍未实现（与 F3 相同，`MachineBehavior` 无 onScrew）。
- `GUIMachineStrandCaster` 槽位坐标未逐点与 jar 复核（F6/游戏内验收）。
- 浇注 4 格规则按 jar 实现，但当前冒烟通过 NBT 直接灌料，未覆盖“坩埚→链铸机”的落点；
  F7 生存链验收时补一次真实浇注。
- 渲染/粒子沿用现有 descriptor。

## 4. 下一步（F6）

- tank `_upper`/`_outlet` 邻居变体、channel 动态臂补全、outlet 薄片、坩埚 lava/heat；
- descriptor/render policy/audit 重新生成；
- 客户端截图/形状复核（含链铸机 GUI）。
