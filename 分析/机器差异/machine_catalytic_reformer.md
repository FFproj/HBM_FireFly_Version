# machine_catalytic_reformer（催化重整）差异登记

- 日期：2026-10-25
- 状态：✅ 功能实现（含 GUI），待世界内验收
- 审计：`分析/115_A1催化重整审计.md`、`hbm_work/audit/reformer.tsv`

## 老版（1.7.10）

| 项 | 值 |
|---|---|
| 类 | `TileEntityMachineCatalyticReformer` |
| 能量 | 1,000,000 FE 缓存；20,000 FE / 次 |
| 罐 | 输入 64,000（默认 naphtha，识别器可改）；输出 ×3 各 24,000 |
| 槽位 | 11：电池、输入桶对、输出桶对 ×3、识别器、催化转化器 |
| 配方 | `ReformingRecipes` 9 条，100 mB 输入 |
| 要求 | 槽 10 必须有 `catalytic_converter` |
| GUI | 176×238，`gui_catalytic_reformer.png` |
| NBT | `power`、`input`、`o1..o3`；另有持久 NBT |

## 本 port

| 项 | 实现 |
|---|---|
| 行为 | `CatalyticReformerBehavior` |
| 配方 | `ReformingRecipe` + `data/hbm1201machine/recipes/reforming_*.json`（9 条） |
| 能量 | `MAX_POWER=1,000,000`、`POWER_PER_OP=20,000`；电池槽 + 外部 FE |
| 罐 | 输入 64k、输出 ×3 24k；类型按配方切换（非空冲突时停机） |
| 槽位 | 与老版一致 11 槽；输出槽 take-only |
| 催化剂 | 槽 10 必须是 `hbm1201resource:catalytic_converter`（M5 物品） |
| GUI | `CatalyticReformerMenu` + `CatalyticReformerScreen`（176×238，旧纹理） |
| 端口 | 6 个（`MachinePorts`/`MachinePortDirections`），按面 I/O |
| 角色 | `CONSUMER`（1M/1M） |

## 差异 / 未做

- 老版爆炸/起火、污染、音频/粒子、动画未做。
- 催化转化器按老版只做“存在校验”，不消耗耐久。
- 输出罐在类型冲突且非空时停机等待（安全差异，避免清空液体）。
- 液体容器灌装/倒出走与精炼厂相同的 helper；输出桶槽 take-only。
- 机器朝向旋转、切片 manifest 沿用现有 `machine_catalytic_reformer` 数据。

## 验证

- machine compile/publish、nuclear compile ✅（`reformer-*.log`）。
- 服务端：配方解析 0；`setblock` 后 `data get` 显示 4 罐类型正确。
- 处理实测：1000 mB naphtha + 创造电池 + 催化剂 → 10 次操作后输出
  `reformate 500 / petroleum 150 / hydrogen 100`，能量 42k 剩余，0 错误。
- 审计 `分析/115` FAIL=0。
