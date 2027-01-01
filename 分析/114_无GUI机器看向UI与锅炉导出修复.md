# 114 无 GUI 机器看向 UI + 锅炉无法管道导出修复

- 日期：2026-10-25
- 状态：✅ 修复/实现完成；构建、服务端冒烟、客户端冒烟通过；待视觉验收
- 关联：`分析/104`（锅炉）、`分析/113`（裂化塔）、`分析/96`（分馏塔）、CMD-2026-10-25-057

## 1. 锅炉无法用管道导出（根因）

### 现象

- 锅炉输出罐有蒸汽量（旧存档约 188,700 mB），但 `steam_type` 是 `minecraft:empty`；
- 管道接上后不吸走蒸汽（`drainInternal` 因类型为空返回 EMPTY）。

### 根因

`FluidIds.byName` 直接调用 `BuiltInRegistries.FLUID.get(id)`。**`BuiltInRegistries.FLUID` 是 DefaultedRegistry：未知 key 返回默认值 `Fluids.EMPTY`，而不是 null。**

于是：

```java
fluid("steam")
  -> byNameOrWaterWithNamespace("steam", "hbm1201resource")
  -> byName("steam")            // minecraft:steam 不存在 -> 返回 EMPTY（不是 null）
  -> 因为非 null，不再尝试 "hbm1201resource:steam"
  -> 返回 EMPTY
```

- 锅炉构造函数/迁移 `output.setFluid(fluid("steam"))` 把输出罐类型设成 EMPTY；
- `setupTanks()` 比较 `output.getFluid() != outFluid` 时两者都是 EMPTY，于是不修正；
- `convert()` 往 EMPTY 类型的罐里加量（`addInternal` 允许 EMPTY 作为 target），得到“有量无类型”的罐；
- 管道导出时 `drainInternal` 检查 `fluid == null`/类型匹配 → 返回 EMPTY。
- 同一 bug 也让裂化塔的默认输入 `fluid("bitumen")` 变成 EMPTY（新放置的裂化塔默认不工作）。

### 修复

`FluidIds.byName` 先 `containsKey`：

```java
if (!BuiltInRegistries.FLUID.containsKey(id)) return null;
return BuiltInRegistries.FLUID.get(id);
```

这样裸名会正确回退到 `hbm1201resource:<name>`，未知名字返回 null（而不是偷偷变成 EMPTY）。

### 验证（headless server）

在一次性世界用 `/setblock` 放锅炉/裂化塔，`/data get block`：

- 锅炉：`steam_type: "hbm1201resource:steam"`（修复前为 `minecraft:empty`）
- 裂化塔：`tank0_type: bitumen`、`tank1_type: steam`、`tank2_type: oil`、`tank3_type: aromatics`、`tank4_type: spentsteam`
  → 默认 bitumen 裂化配方已被正确识别。

旧存档：重新载入时 `load()` 会把 EMPTY 输出类型迁移为 steam，**已存蒸汽量保留**，随后管道可正常导出。

## 2. 无 GUI 机器的老版风格看向 UI

### 设计

老版 `ILookOverlay`：看向方块时在屏幕左上角显示标题 + 多行状态。我们在 1.20.1 实现同样形态：

- **服务端**：`MachineStatusOverlayEvents` 每 5 tick 对玩家 `pick`，找到机器 BE；
  若 behaviour 实现 `StatusLineProvider`，读取 `statusLines(be)`，打包 `MachineStatusPacket` 发给该玩家。
- **客户端**：`MachineStatusClientHandler` 保存快照并渲染面板；`MachineStatusOverlayRenderer` 在准星 overlay 之后绘制。
  - 左上角，半透明深色面板 + 黄色顶边/标题；
  - 行内支持 `§` 颜色（绿=输入、红=输出、灰=辅助信息）；
  - 750ms 没收到新包就隐藏（停止看向机器后自动消失）。
- **数据仍由服务端权威**：不需要把罐/热量同步进 BE，也不发每帧包（4 包/秒）。

### 已接入的机器

| 机器 | 行内容 |
|---|---|
| `machine_boiler` / `machine_industrial_boiler` | 热量、输入罐、输出罐、无热源/输入为空提示 |
| `machine_catalytic_cracker` | 输入、蒸汽、输出 1/2、废蒸汽 |
| `machine_fraction_tower` | 输入、左/右输出 |
| `machine_stirling` / `_steel` | 下方热源检测、FE |

### 替换

- 删除了原 `HeatBoilerHudEvents`、`CatalyticCrackerHudEvents`、`FractionTowerHudEvents`（action bar 单行提示），统一改为看向面板。
- `MachineBlock.report` 的右键锅炉状态行保留（无 GUI 机器的快捷查询）。

### 限制

- 目前是文字面板，没有液体条形/图标；后续可加 tank bar。
- 标题/行文本目前英文（机器名本地化）；后续可做语言文件。
- 面板固定左上角；老版也是固定位置。
- 客户端不显示端口配置；端口仍用分析仪/配置器。

## 3. 验证

- core publish ✅（`fluidids-fix-core-publish.log`）。
- machine compile ✅（`look-overlay-compile2.log`）。
- 服务端冒烟：一次性世界 `/setblock` + `/data get`，锅炉/裂化塔类型正确，0 错误
  （`look-overlay-server-smoke2.log`）。
- 客户端冒烟：世界载入，0 ERROR/VerifyError（`look-overlay-client-smoke.log`）。
- 审计：`分析/104`、`分析/113`、`分析/96` 均 FAIL=0；锅炉审计新增 `FLUID-LOOKUP` 检查。

## 4. 下一步

- 世界内验收：看向锅炉/裂化塔/分馏塔/斯特林确认面板；锅炉输出接管道/储罐确认蒸汽导出。
- 剩余无 GUI 机器按需接入 `StatusLineProvider`（如后续新增机器）。
- 旧存档锅炉输出会自愈；若仍有异常，先看 `steam_type` 是否为 `hbm1201resource:steam`。
