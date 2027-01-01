# 分析/584 — RBMK Terminal RTTY 命令终端（2026-11-23）

> 关联：`分析/573`（P1 第 5 项）、`579`–`583`（RTTY 家族）、`578`（RBMK 工具）。
> 目标：补最后一件 RTTY 方块 `rbmk_terminal`：17 行历史文本 + RTTY 命令。
> 状态：✅ 完成；自检 149 新增，`checks=194`。

## 1. 旧版行为

`TileEntityRBMKTerminal`：

- `history[17]`，最新在 `history[0]`；
- `channel`、`repeatCmd`；
- 每 tick：如果 channel 和 repeatCmd 都非空，持续 `RTTYSystem.broadcast`；
- 每 50 tick 网络同步；
- 命令：
  - `chan <channel>` 设置频道；`chan` 清空；
  - `send <cmd>` 当前频道发一次；
  - `start <cmd>` 持续发送；
  - `stop` 停止持续发送；
  - `clear` 清历史；
  - `horse` → “Horse.”；
  - `selfdestruct` → 爆炸并移除自身；
  - 其它 → “Unrecognized command!”。

## 2. 当前实现

### 2.1 方块实体

`RbmkTerminalBlockEntity`：

- 17 行历史、channel、repeatCommand；
- `push()`：左移历史，最新放 `[0]`；
- `eval(level, raw)`：复刻旧命令；
- 独立 `getTicker`：
  - 每 tick 持续广播 repeat；
  - 每 20 tick `syncNow()`；
- NBT 保存 channel/repeat/17 行历史。

`selfdestruct` 用 1.20 `level.explode(..., 5.0F, TNT)` 近似旧 VNT 爆炸，然后移除方块。

### 2.2 GUI

`RbmkTerminalScreen`：320×220 纯文本面板。

- 17 行历史，绿色等宽风格；
- 底部显示 Channel / Repeat；
- 输入框在底部；
- Enter 提交命令，Esc 关闭；
- 命令提示：`chan/send/start/stop/clear`。

旧版 GUI 只有帮助文字和输入行，历史由 3D 终端面板渲染；当前改成 GUI 内显示历史。

### 2.3 网络

`RbmkTerminalCommandPacket`（C→S）：

```text
pos, command（最长 128）
```

服务端校验 20 格距离后 `terminal.eval()`。

## 3. 注册与资源

- 方块 `rbmk_terminal`，`INSTRUMENT`；
- BlockItem、创造栏、工厂分派；
- 菜单/屏幕/网络包注册；
- blockstate/model/loot table；
- 贴图复用 `rbmk_display.png`；
- 中英文名称与 GUI 标题；
- 配方近似：钢 + `circuit_advanced` + 玻璃。

## 4. 自检

新增 1 项，`checks` 193 → **194**：

| # | 检查 |
|---|---|
| 149 | `chan rbmk_terminal_selftest` + `send go` → publish 后收到 `"go"`，channel 正确，history[0] 非空 |

## 5. 验证

```text
machine compileJava --offline：BUILD SUCCESSFUL
smoke_hazard.sh：[explosion] PASS checks=194
smoke_hazard：PASS (0 failures)
dev_gate.sh：[dev-gate] PASS
```

`dev_gate` 生成的审计 TSV/报告已还原，未提交。

## 6. 仍缺

- OpenComputers / ROR 的 terminal 接口（旧版 `ocMode`、`write/writeln/readInput/...`）；
- 3D 终端面板渲染：✅ 已在 `分析/588` 补上（17 行历史 + 频道行）；
- 旧配方依赖物品；
- 所有 RTTY 方块的 3D 面板外观：✅ 已在 `分析/588` 补齐。

## 7. 一句话总结

**RTTY 面板家族的数据/逻辑层到此齐了：terminal 能设置频道、单发/持续发送、清历史，
并保留旧版的 horse / selfdestruct 彩蛋。**
