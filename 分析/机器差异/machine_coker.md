# machine_coker（焦化塔）差异登记

- 日期：2026-10-25
- 状态：✅ 功能实现（含 GUI），待世界内验收
- 审计：`分析/116_A1焦化塔审计.md`、`hbm_work/audit/coker.tsv`

## 老版（1.7.10）

| 项 | 值 |
|---|---|
| 类 | `TileEntityMachineCoker` |
| 能量 | **无 FE**；下方 `IHeatSource` 拉热，25% 扩散 |
| 热量 | 100,000 TU；进度 20,000 TU |
| 罐 | 输入 16,000（默认 heavyoil，识别器可改）；副产 8,000 |
| 槽位 | 2：流体识别器、固体输出 |
| 配方 | `CokerRecipes`：流体 → 石油焦 + 副产流体 |
| GUI | 176×204，`gui_coker.png` |
| NBT | `t0/t1`、`prog`、`heat` |

## 本 port

| 项 | 实现 |
|---|---|
| 行为 | `CokerBehavior` |
| 配方 | `CokerRecipe` + 18 条 JSON（`data/hbm1201machine/recipes/coker_*.json`） |
| 热量 | 100k TU、25% 扩散、20k 进度；无 FE；角色 PASSIVE |
| 罐 | 输入 16k、副产 8k；按配方切换副产类型 |
| 槽位 | 0 识别器、1 take-only 固体输出 |
| GUI | `CokerMenu` + `CokerScreen`（176×204，旧纹理） |
| 端口 | 4 角（沿用 `MachinePorts`/`MachinePortDirections`） |
| 固体输出 | 通过 core `ItemSlotUtil` 写入 take-only 槽（修复了 `insertItem` 的 isItemValid 拦截） |

## 配方范围

- 已包含：heavyoil/smear/heatingoil/reclaimed/naphtha/naphtha_crack/diesel/diesel_crack/
  lightoil/lightoil_crack/biofuel/aromatics（自动表）+ bitumen/lubricant/redmud/sourgas/slop/watz。
- 未包含：
  - `calcium_solution`（缺 `powder_calcium` 物品）、`vitriol`（缺 `powder_iron` 物品）；
  - `heavyoil_vacuum/coalcreosote/reformate/...` 等自动配方：我们的 `FluidData` 尚未移植这些流体的
    `FT_Flammable` 计算值（0），无法按老公式算输入量，待补齐 traits 后追加；
  - `woodoil`（旧值依赖固体燃料热量，暂缓）。
- 输出固体：`coke_petroleum`（新增 M5 物品）；`coke_coal`/`coke_lignite` 已一并移植备用。

## 2026-10-25 追加调整（用户反馈）

- **底部 5×5 形状**：y=0 只保留**中间 3×3 + 四个角柱**（13 格），删除 12 个非角环格；
  `CELLS/SOLID/RENDER` 505 → 493。headless 放置验证 y=0 形状：
  ```
  #...#
  .###.
  .#.#.   （中心为 master，不算 part）
  .###.
  #...#
  ```
- **端口暴露**：4 个端口在中央 3×3 的四角（`±1,0,±1`），每格两个外侧面；
  去掉环格后 8 个面全部可接管，分析仪/管道可用。
- **桶右键不再开 UI**：`MachineBlock` / `SlicedMachinePartBlock` 里，手持流体容器
  （桶/容器）右键只做灌装/倒出；失败时动作栏提示 `No fluid transfer...` 并消耗点击。
  **潜行右键**仍然打开 GUI（旧规则“容器失败仅对无 GUI 机器提示”已被替换）。
- 旧存档里已放置的焦化塔底部环格不会自动删除；建议**拆掉重放**。

## 顺带修复（跨机器）

- `ItemSlotUtil`（core）：程序化写入 take-only 槽，绕过 `ItemStackHandler.isItemValid`。
- 已接入：焦化塔固体输出、精炼厂固体副产、精炼厂/真空蒸馏/重整/油燃烧器的空桶/满桶输出槽。
  （此前这些槽位的自动装出会被 isItemValid 拒绝。）

## 验证

- machine compile/publish、nuclear compile ✅。
- 服务端配方解析 0；headless：16000 mB heavyoil + 100k heat →
  1× `coke_petroleum` + 1600 mB `oil_coker`，0 错误。
- 审计 `分析/116` FAIL=0。
