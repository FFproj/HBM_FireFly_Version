# 分析/579 — RBMK Gauge 四通道 RTTY 配置（2026-11-23）

> 关联：`分析/573`（P1 第 5 项）、`561`（控制台）、`578`（RBMK 工具）、`CMD-614`。
> 目标：把 `rbmk_gauge` 从“总热量/总通量简单读数”改成旧版 4 路可配置 RTTY 指针表。
> 状态：✅ 数据/GUI/RTTY 轮询完成；自检 143 新增，`checks=188`。

## 1. 旧版行为

`TileEntityRBMKGauge` 有 4 个 `GaugeUnit`：

```text
active   该路是否启用
polling  没有新信号时是否把值归零
color    指针颜色
label    标签
rtty     RTTY 通道
min/max  量程
value    当前值
```

每 tick：

```java
RTTYChannel chan = RTTYSystem.listen(worldObj, rtty);
if(chan != null && chan.timeStamp < worldObj.getTotalWorldTime() - 1) chan = null;
if(chan != null && chan.signal != null) value = Integer.parseInt(chan.signal);
else if(polling) value = 0;
```

GUI 是 256×204 的配置面板：每路 5 个文本框、active/polling 两个按钮、右上角保存。

## 2. 当前实现

### 2.1 数据模型

新增 `RbmkGaugeUnit`：

- `active` / `polling` / `color` / `label` / `channel` / `min` / `max` / `value`；
- `update(Level)` 读取 `RttySystem`，处理 1 tick 过期和 polling 归零；
- NBT 使用 `rbmkGauge<i>Active`、`...Color`、`...Channel` 等字段。

`RbmkGaugeBlockEntity`：

- 持有 4 个 unit；
- `update()` 每 tick 轮询 RTTY；
- `applyConfig()` 接收 GUI 保存的 4 路配置；
- `saveAdditional/load` 持久化全部字段；
- `getUpdateTag` 继承基类 `saveWithoutMetadata()`，所以配置和值会随 10 tick 块同步到客户端。

### 2.2 配置包

新增 `RbmkGaugeConfigPacket`（C→S）：

```text
pos, activeMask, pollingMask,
int[4] colors,
String[4] labels,
String[4] channels,
long[4] mins,
long[4] maxs
```

- `writeUtf` 限制 label 15、channel 32；
- 服务端校验 20 格距离后调用 `applyConfig()`。

### 2.3 GUI

`RbmkGaugeScreen` 重写为旧版 256×204 布局：

- `gui_rbmk_gauge.png` 背景；
- 每路：
  - color：`(31, 59 + i*36)`，6 位十六进制；
  - label：`(179, 59 + i*36)`；
  - channel：`(31, 77 + i*36)`；
  - min：`(125, 77 + i*36)`；
  - max：`(199, 77 + i*36)`；
- active 按钮 `(111, 54 + i*36)`，polling `(128, 53 + i*36)`；
- 保存按钮 `(209, 17)`；
- 无玩家背包槽，标题居中；
- 悬停 active 图标显示当前值、通道、量程。

文本输入用 1.20 `EditBox`；保存时解析颜色/数值，发送 `RbmkGaugeConfigPacket`。

## 3. 自检

新增 **143**：

- 放置 `rbmk_gauge`；
- `applyConfig()` 启用第 1 路，通道 `rbmk_gauge_selftest`，颜色 `0x00FF00`，标签 `Test`；
- `RttySystem.broadcast` 发 123，`publish()` 后 `gauge.update(null)`；
- 断言 `active`、`value == 123`、颜色和标签正确。

`checks` 187 → **188**。

## 4. 验证

```text
machine compileJava --offline：BUILD SUCCESSFUL
smoke_hazard.sh：[explosion] PASS checks=188
smoke_hazard：PASS (0 failures)
dev_gate.sh：[dev-gate] PASS
```

`dev_gate` 生成的审计 TSV/报告已还原，未提交。

## 5. 仍缺

- `rbmk_gauge` 的 3D 指针面板渲染：当前值可通过 GUI 悬停/命令读取，但方块外观仍是普通柱模型；
- `rbmk_indicator` 仍是六档固定热量/通量红石，尚未改成 6 路 RTTY 指示灯；
- `display` / `keypad` / `numitron` / `graph` / `lever` / `terminal` 未移植。

## 6. 一句话总结

**`rbmk_gauge` 现在是真正的 4 路 RTTY 表：每路可配颜色、标签、通道、量程、active/polling，服务器按 tick 读信号并同步到客户端。**
