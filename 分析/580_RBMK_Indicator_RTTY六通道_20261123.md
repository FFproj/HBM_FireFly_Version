# 分析/580 — RBMK Indicator 六通道 RTTY 化（2026-11-23）

> 关联：`分析/573`（P1 第 5 项）、`579`（Gauge RTTY）、`556`（旧指示灯自检）。
> 目标：把 `rbmk_indicator` 从“六档固定热量/通量红石”改成旧版 6 路可配置 RTTY 指示灯。
> 状态：✅ 完成；自检 130 已改为 RTTY 配置模式，`checks=188`。

## 1. 旧版行为

`TileEntityRBMKIndicator` 有 6 个 `IndicatorUnit`：

```text
active / polling
color / label / rtty
min / max
value / light
```

每 tick 读取通道：

```text
if(!active || rtty.isEmpty()) return;
chan = RTTYSystem.listen(worldObj, rtty);
if(chan != null && chan.timeStamp < worldObj.getTotalWorldTime() - 1) chan = null;
if(chan != null && chan.signal != null) { value = parse; decideLight(value); }
else if(polling) { value = 0; decideLight(0); }
```

亮灭规则：

```text
min <= max: light = value >= min && value <= max
min >  max: light = value < max || value > min   // 区间翻转
```

## 2. 实现

### 2.1 数据模型

新增 `RbmkIndicatorUnit`：

- 6 个 unit；
- 每 tick `update(Level)` 读取 RTTY；
- `decideLight()` 复刻旧版正向/反向区间；
- NBT 使用 `rbmkIndicator<i>Active` 等字段。

### 2.2 方块实体

`RbmkIndicatorBlockEntity`：

- `indicators()` 6 路；
- `update()` 逐路读取，然后 `power = 任一路 light ? 15 : 0`；
- `applyConfig()` 接收 GUI 保存；
- `saveAdditional/load` 持久化配置、值、亮灭；
- 实现 `MenuProvider`，右键打开配置界面。

**红石**：旧版指示灯面板本身没有红石输出。本移植保留“任一路亮 → 红石 15”的兼容输出，
避免已有红石用法失效；这是有意偏差。

### 2.3 配置包

新增 `RbmkIndicatorConfigPacket`（C→S），结构同 Gauge：

```text
pos, activeMask, pollingMask,
color[6], label[6], channel[6], min[6], max[6]
```

服务端校验 20 格距离后 `applyConfig()`。

### 2.4 GUI

`RbmkIndicatorScreen` 按旧版 `gui_rbmk_indicator.png` 重做：

- 面板 256×258；纹理 256×256，所以背景分两段绘制：
  - `0..143` 从 `v=0`；
  - `143..258` 从 `v=35`；
- 每路 5 个输入框：
  - color `(31, 41 + i*36)`
  - label `(179, 41 + i*36)`
  - channel `(31, 59 + i*36)`
  - min `(125, 59 + i*36)`
  - max `(199, 59 + i*36)`
- active `(111, 36 + i*36)`、polling `(128, 35 + i*36)`；
- 保存 `(209, 8)`；
- 悬停 active 显示 label/value/ON-OFF/channel/range。

## 3. 自检调整

原自检 130 是：

```text
blank 热 600 → 仪表快照 > 500 → indicator 固定 mode 0 输出 15
```

现在改为：

1. `indicator.applyConfig()` 启用第 1 路，通道 `rbmk_indicator_selftest`，范围 500..1000；
2. RTTY 广播 600，`publish()`；
3. 跑 5 tick；
4. 断言 `power() == 15`，同时保留仪表快照检查。

`checks` 仍为 **188**（130 内容替换，不新增编号）。

## 4. 验证

```text
machine compileJava --offline：BUILD SUCCESSFUL
smoke_hazard.sh：[explosion] PASS checks=188
smoke_hazard：PASS (0 failures)
dev_gate.sh：[dev-gate] PASS
```

`dev_gate` 生成的审计 TSV/报告已还原，未提交。

## 5. 仍缺

- 3D 六灯面板渲染：当前方块外观仍是普通柱模型；
- `display` / `keypad` / `numitron` / `graph` / `lever` / `terminal` 未移植；
- 旧版 indicator 没有红石输出；当前保留“任一路亮 → 15”的兼容行为。

## 6. 一句话总结

**`rbmk_indicator` 现在有 6 路 RTTY 通道、颜色、标签、上下限和 active/polling；区间可正向也可反向，任一路亮仍会给红石 15。**
