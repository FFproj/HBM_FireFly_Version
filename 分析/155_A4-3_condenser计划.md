# 155 A4-3 计划：冷凝器 + 电动冷凝器

- 日期：2026-10-27
- 状态：**已实现**（2026-10-27，见 `分析/156`），待游戏内验收
- 关联：`分析/111` A4、`分析/152`（A4-1）、`分析/154`（A4-2）、`分析/156`（实现）

## 0. 范围

| 机器 | 定位 | 老行为 |
|---|---|---|
| `machine_condenser` | 1×1 被动冷凝器 | 废气（spent steam）→ 水，1:1，无 FE |
| `machine_condenser_powered` | 大型多方块电动冷凝器 | 同转换，消耗 FE，带风扇旋转/云粒子 |

两台老版都**没有 GUI/Menu**；用 GUI-less 的看向状态面板（`StatusLineProvider`）显示罐位。

## 1. 老版参数

### 被动 `TileEntityCondenser`

- 输入罐：`SPENTSTEAM` 100 mB；输出罐：`WATER` 100 mB；
- 每 tick：`convert = min(input, outputCapacity - output)`；`input -= convert; output += convert`；
- `convert > 0` 时 `waterTimer = 20`；
- 无 FE、无升级、无 GUI；
- 端口：`TilePortShapes.around` → 本格六向；
- 方块模型：当前 port 是 `minecraft:block/cube_all` + `machine_condenser` 贴图（无 OBJ）。

### 电动 `TileEntityCondenserPowered`

- 继承被动转换；
- 输入/输出罐各 **1,000,000 mB**；
- FE 缓冲 **10,000,000**；
- 消耗 **10 FE/mB**，判定带 5% 容差（`power >= convert*10*0.95`）；
- 转换后扣 `convert * 10` FE；
- `waterTimer > 0` 时客户端 `spin += 30°/tick`，每 4 tick 在前后各 1.5 格喷 cloud 粒子；
- 无 GUI；
- 端口：`TilePortShapes.condenser` 六个，全在 y+1；SOUTH 局部坐标为
  `(-3,1,0)`、`(3,1,0)`、`(1,1,1)`、`(-1,1,1)`、`(1,1,-1)`、`(-1,1,-1)`，
  对应方向 WEST/EAST/SOUTH/SOUTH/NORTH/NORTH（其余朝向由通用旋转处理）；
- footprint `(-3,4, -1,2)`，已有 slice manifest；
- 模型组：`Condenser`（静态）、`Fan1`、`Fan2`（绕 X；pivot y=1.5；两风扇反向）。

## 2. 实现计划

### 2.1 被动冷凝器

1. `CondenserBehavior implements MachineBehavior, StatusLineProvider`：
   - 双罐：输入 `Mode.INPUT`、输出 `Mode.OUTPUT`，tier 0；
   - `serverTick`：转换 + `waterTimer` + dirty；
   - `fluidHandler`/`fluidHandler(side)`：输入可填、输出可抽；
   - `fluidType()` 返回输出（或输入）水网络；`fluidTypes()` 两个罐；
   - `statusLines`：Spent Steam、Water、状态；
   - 无 `createMenu`。
2. 端口：`MachinePorts` 保持 `(0,0,0)`；`MachinePortDirections` 补
   `0,0,0=UP+DOWN+NORTH+SOUTH+EAST+WEST`。
3. 渲染：`cube_all` 静态，无需 descriptor/BER；`MachineDef` 保持 PASSIVE。
4. 无需配方 JSON：转换固定。

### 2.2 电动冷凝器

1. `CondenserPoweredBehavior extends/委托 CondenserBehavior`：
   - 双罐 1M；FE 10M；`powerConsumption=10`；
   - `extraCondition`：`power >= convert*10*0.95`；转换后扣 FE；
   - `renderWorking` = `waterTimer > 0`；
   - `clientTick` 粒子（cloud，前后 1.5 格，每 4 tick）；
   - `statusLines`：Spent Steam/Water、FE、转换速率。
2. 端口：把 `MachinePorts` 的占位 `(0,0,0)` 换成上面 6 个局部格；
   `MachinePortDirections` 加对应 6 行；
   在 `SliceManifests` 确认这些格都在 CELLS（当前 footprint/切片已存在）。
3. 渲染：
   - block model 当前 `mode: whole`；part 模型按 mixer/liquefactor 的
     “whole master + invisible part”处理（加入 `SlicedMachinePartBlock.WHOLE_RENDERED`，
     part 模型改 textures-only），避免部件重复/幽灵；
   - descriptor：static `Condenser`；`Fan1`/`Fan2` continuous X，
     pivot 取 `(0.5,1.5,0.5)`（按模型几何复核），speed ±5（≈30°/tick，方向相反）；
   - 无玻璃/液面组（老模型只有 Condenser/Fan1/Fan2）；
   - item 模型改用 static `Condenser`（或完整 OBJ，视觉抽检后定）。
4. 无 GUI/Menu；看向状态面板 + 粒子。

### 2.3 注册/审计

- `CommonSetupEvents` 注册两个 Behavior；
- `MachineRegistry`：被动保持 **PASSIVE**；电动改为
  **`CONSUMER, 10_000_000L, 100_000L`**，让 `MachineHost` 提供 10M FE 缓冲/外部 FE
  接口。行为用 `getEnergyStoredLong()/extractEnergyLong()`，不再自建 `power` 字段；
- 转换判定沿用老 5% 容差，扣费上限按实际存量（老版最后 clamp 到 0）。
- `audit_machine_coverage` 加入两台；覆盖预期 **38/135（28.1%）**；
- `audit_render`/`audit_multiblock` FAIL=0；
- 服务端冒烟：被动灌 spent steam → 水；电动 FE+steam → 水 + 风扇工作状态。

## 3. 测试计划（草案）

### 被动

1. 用管道/桶向输入罐灌 `spentsteam`，输出罐应出现 water；
2. 100 mB 小罐限制；满水停止；
3. 看向机器显示状态面板；六向端口可接管道；
4. 无 FE/无 GUI。

### 电动

1. 放置大型多方块（footprint 已存在）；成形/拆除；
2. 输入 spent steam、通电（电池/外部 FE），输出 water；
3. 功率不足时不转换（5% 容差边界）；
4. 风扇旋转、前后云粒子、状态面板；
5. 六个端口（四向+两端）位置/方向正确；四朝向；
6. 1M 罐/10M FE 缓冲；断开 FE 后停止。

## 4. 风险

- 电动冷凝器是多格且 `mode: whole`，part 渲染/端口可能继承 mixer 的坑；
- 老 `power` 是 TE 内部字段，`MachineHost` 能量缓冲的接线方式要确认；
- 六端口旋转（SOUTH 局部坐标→其它朝向）需 audit/四朝向验收；
- 无 GUI，状态面板是唯一交互反馈；粒子只在客户端。

## 5. 下一步

1. 本轮只记录计划，不动代码；
2. 下一轮从 **2.1 被动冷凝器** 开始（简单、可独立验收），再做 2.2 电动；
3. 之后 A4-4 `chemical_plant/factory`。

## 6. 记录

- 本计划对应 CMD-2026-10-27-107；
- 实现完成后补 `分析/156_A4-3_condenser实现.md` 与验收记录。
