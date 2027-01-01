# 分析/581 — RBMK Numitron 与 Graph RTTY 方块（2026-11-23）

> 关联：`分析/573`（P1 第 5 项）、`579`（Gauge）、`580`（Indicator）。
> 目标：补旧版 `rbmk_numitron`（2 路七段数码管）和 `rbmk_graph`（2 路 30 点曲线）。
> 状态：✅ 完成；自检 144/145 新增，`checks=190`。

## 1. 方块与数据模型

### 1.1 `rbmk_numitron`

`RbmkNumitronUnit`：

```text
active / polling
label / channel
value
leadingZeroes
activeDigits（默认 0b01111111）
shortenNumber
```

- 每 tick 读 RTTY；
- 信号过期 1 tick 视为无效；
- 无信号且 polling=true → value=0。

`RbmkNumitronBlockEntity`：

- 2 个 unit；
- `update()` 轮询；
- `applyConfig()` 接收 GUI；
- NBT 保存/读取；
- `MenuProvider` 右键开 GUI。

### 1.2 `rbmk_graph`

`RbmkGraphUnit`：

```text
active / polling
label / channel
values[30]       // 2 次/秒 × 15 秒
min / minBound
max / maxBound
```

- 每 **10 world tick** 采样一次；
- 有信号 → `pushValue`；无信号且 polling → `pushValue(0)`；
- `pushValue` 左移数组，最后一位写新值；
- NBT 用 `putLongArray` 保存 30 个点。

`RbmkGraphBlockEntity`：

- 2 个 unit；
- `applyConfig()` 处理 min/max 可选与 `max < min` 交换；
- `MenuProvider` 右键开 GUI。

## 2. 配置包

- `RbmkNumitronConfigPacket`：
  `pos, activeMask, pollingMask, shortenMask, leadingZeroMask, label[2], channel[2]`
- `RbmkGraphConfigPacket`：
  `pos, activeMask, pollingMask, label[2], channel[2],
   minBoundMask, min[2], maxBoundMask, max[2]`

都校验 20 格距离。

## 3. GUI

### 3.1 Numitron 256×150

`gui_rbmk_numitron.png`：

- label `(31, 77 + i*54)`，宽 77；
- channel `(31, 59 + i*54)`，宽 77；
- active `(124, 54 + i*54)`；
- polling `(159, 53 + i*54)`；
- shorten `(195, 53 + i*54)`；
- leading zeroes `(231, 53 + i*54)`；
- save `(209, 17)`。

悬停 active 显示 label/value/channel。

### 3.2 Graph 256×150

`gui_rbmk_graph.png`：

- label `(31, 77 + i*54)`，宽 64；
- channel `(31, 59 + i*54)`，宽 64；
- min `(179, 59 + i*54)`，宽 64（空=不绑定）；
- max `(179, 77 + i*54)`，宽 64（空=不绑定）；
- active `(111, 54 + i*54)`；
- polling `(128, 53 + i*54)`；
- save `(209, 17)`。

悬停 active 显示最后采样值/通道。

## 4. 注册与资源

- 方块：`rbmk_numitron`、`rbmk_graph`，`RbmkColumnKind.INSTRUMENT`；
- BlockItem、创造栏、`RbmkColumnBlockEntity.create` 分派；
- 菜单/屏幕/网络包注册；
- 方块模型/物品模型/blockstate/loot table；
- 中英文名称与 GUI 标题。

配方说明：

- 旧配方依赖 `radio_torch_receiver`、`rbmk_display_blank`、`crt_display` 等尚未移植的物品；
- 当前用近似配方：
  - numitron：钢 + `circuit_basic` + 玻璃；
  - graph：钢 + `circuit_advanced` + 玻璃 + 红石。
- 后续补齐这些物品时再换回旧配方。

## 5. 自检

新增 2 项，`checks` 188 → **190**：

| # | 检查 |
|---|---|
| 144 | numitron 配置第 1 路 → RTTY 456 → `update(null)` → value=456、shorten/leading 正确 |
| 145 | graph 配置 min=1000/max=500 → 自动交换为 500/1000；`pushValue(123)` → 最后一点=123 |

## 6. 验证

```text
machine compileJava --offline：BUILD SUCCESSFUL
smoke_hazard.sh：[explosion] PASS checks=190
smoke_hazard：PASS (0 failures)
dev_gate.sh：[dev-gate] PASS
```

`dev_gate` 生成的审计 TSV/报告已还原，未提交。

## 7. 仍缺

- numitron/graph 的 3D 面板渲染：✅ 已在 `分析/588` 用程序化七段/曲线面板补齐；
- 旧配方依赖的 `radio_torch_receiver` / `rbmk_display_blank` / `crt_display`；
- 剩余 RTTY 方块：`display`、`keypad`、`lever`、`terminal`。

## 8. 一句话总结

**数码管和曲线仪都成了真正的 RTTY 面板：2 路通道、可配标签/量程/active/polling，曲线仪每 0.5 秒采一个点、保留 30 点。**
