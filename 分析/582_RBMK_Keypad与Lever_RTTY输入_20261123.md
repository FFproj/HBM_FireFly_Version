# 分析/582 — RBMK Keypad 与 Lever RTTY 输入（2026-11-23）

> 关联：`分析/573`（P1 第 5 项）、`579`–`581`（RTTY 显示设备）。
> 目标：补旧版 `rbmk_key_pad`（4 键）和 `rbmk_lever`（2 拉杆），形成 RTTY 输入侧。
> 状态：✅ 完成；自检 146/147 新增，`checks=192`。

## 1. 旧版行为

### 1.1 Keypad

4 个 `KeyUnit`：

```text
active / polling
color / label / rtty / command
isPressed / clickTimer
```

- 非 polling：点击立即广播 `command` 一次，`isPressed=true`，7 tick 后视觉弹起；
- polling：点击切换 `isPressed`，按住期间每 tick 广播；
- `active=false` 或通道/命令为空时不发送。

### 1.2 Lever

2 个 `LeverUnit`：

```text
active / polling
label / rtty / commandOn / commandOff
isTurningOn / flipProgress
```

- 点击翻转目标状态，`flipProgress` 以 0.1/tick 移动（10 tick 完成）；
- 非 polling：到达 ON 时发 `commandOn` 一次，回到 OFF 时发 `commandOff` 一次；
- polling：ON/OFF 状态下每 tick 重发对应命令。

## 2. 当前实现

### 2.1 数据模型

- `RbmkKeypadUnit`：4 个；
- `RbmkLeverUnit`：2 个；
- 都实现 NBT 保存/读取；
- 值/状态通过块实体 update tag 同步到客户端（10 tick 一次）。

### 2.2 独立 tick

旧 keypad/lever 是独立面板，不要求属于反应堆分组。当前方块实现 `getTicker`：

- 每 tick 调用 `RbmkKeypadBlockEntity.tick` / `RbmkLeverBlockEntity.tick`；
- keypad 处理 clickTimer 和 polling 重发；
- lever 处理翻转动画和 ON/OFF 命令；
- 每 10 tick `syncNow()`。

### 2.3 交互

旧版用 3D 面板命中位置选按键。当前没有 3D 面板，采用：

- **右键**：按命中位置按下一个键/翻转一个拉杆；
  - keypad：命中 X/Y 分成 2×2 四个键；
  - lever：命中上半/下半对应两个拉杆；
- **潜行右键**：打开配置 GUI。

这是一条为了在没有 3D mini-panel 时仍可操作的近似；后续做 3D 面板时可恢复纯命中交互。

### 2.4 GUI

- Keypad 256×204 `gui_rbmk_keypad.png`：
  - color / label / channel / command 四个输入框；
  - active / polling / save；
- Lever 256×150 `gui_rbmk_lever.png`：
  - channel / label / commandOn / commandOff；
  - active / polling / save。

### 2.5 配置包

- `RbmkKeypadConfigPacket`：
  `pos, activeMask, pollingMask, color[4], label[4], channel[4], command[4]`
- `RbmkLeverConfigPacket`：
  `pos, activeMask, pollingMask, label[2], channel[2], cmdOn[2], cmdOff[2]`

服务端校验 20 格距离。

## 3. 注册与资源

- 方块 `rbmk_key_pad`、`rbmk_lever`，`INSTRUMENT`；
- BlockItem、创造栏、`RbmkColumnBlockEntity.create` 分派；
- 菜单/屏幕/网络包注册；
- blockstate/model/loot table；
- 贴图复用 `rbmk_display.png`；
- 中英文名称与 GUI 标题。

配方近似：

- keypad：钢 + `circuit_basic` + 玻璃；
- lever：钢 + `circuit_basic` + 玻璃 + 红石。

旧配方依赖尚未移植的 radio torch / display blank，后续再换。

## 4. 自检

新增 2 项，`checks` 190 → **192**：

| # | 检查 |
|---|---|
| 146 | keypad 配置第 1 键 channel/cmd → `press(0)` → publish 后收到 `"go"` |
| 147 | lever 配置 ON/OFF 命令 → `flip(0)` + 10 次 update → 状态 ON、收到 `"on"` |

## 5. 验证

```text
machine compileJava --offline：BUILD SUCCESSFUL
smoke_hazard.sh：[explosion] PASS checks=192
smoke_hazard：PASS (0 failures)
dev_gate.sh：[dev-gate] PASS
```

`dev_gate` 生成的审计 TSV/报告已还原，未提交。

## 6. 仍缺

- keypad/lever 的 3D mini-panel 渲染：✅ 已在 `分析/588` 补齐；纯命中区域仍用右键/潜行右键；
- 旧配方依赖物品；
- `rbmk_display`（7×7 大屏）和 `rbmk_terminal`（命令终端）。

## 7. 一句话总结

**RTTY 现在有输入了：4 个可配置命令键和 2 个 ON/OFF 拉杆，右键操作、潜行开配置，
每 tick 独立运行，不依赖反应堆分组。**
