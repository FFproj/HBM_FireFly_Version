# CMD-2026-11-23-620 RBMK Terminal RTTY 终端

- 时间：2026-11-23
- 用户指令：「继续」
- 理解：继续 P1，补最后一件 RTTY 方块 `rbmk_terminal`：17 行历史 + RTTY 命令。
- 关联：`分析/573`、`584`；`CMD-615`–`619`

## 实际动作

1. 新增 `RbmkTerminalBlockEntity`：
   - 17 行历史、channel、repeatCommand；
   - `eval()` 复刻 `chan/send/start/stop/clear/horse/selfdestruct`；
   - 每 tick 持续发送 repeat；
   - 独立 ticker，每 20 tick 同步；
   - NBT 保存全部状态。
2. 新增 `RbmkTerminalBlock`（INSTRUMENT，右键开 GUI）。
3. 新增 `RbmkTerminalMenu` / `RbmkTerminalScreen`：
   - 17 行绿色历史；
   - Channel/Repeat 状态；
   - 底部输入框，Enter 提交，Esc 关闭。
4. 新增 `RbmkTerminalCommandPacket`（C→S）。
5. 注册方块/物品/菜单/屏幕/网络包/工厂分派，补资源与近似配方。
6. 自检 149：chan + send → RTTY `"go"`，history[0] 非空。

## 说明

- 旧版 GUI 只有帮助文字，历史由 3D 面板显示；当前统一放进 GUI。
- `selfdestruct` 用 1.20 普通爆炸近似旧 VNT。
- OC/ROR 接口未接。

## 验证

- machine `compileJava --offline`：BUILD SUCCESSFUL；
- `smoke_hazard.sh`：`[explosion] PASS checks=194`，`PASS (0 failures)`；
- `dev_gate.sh`：[dev-gate] PASS；
- 生成的审计 TSV/报告已还原。

## 遗留

- OC/ROR terminal 接口；
- 3D 面板渲染；
- 旧配方依赖物品。

## 状态

✅ 完成（分析/584）。
