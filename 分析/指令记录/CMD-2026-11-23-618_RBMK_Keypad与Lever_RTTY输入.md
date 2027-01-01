# CMD-2026-11-23-618 RBMK Keypad 与 Lever RTTY 输入

- 时间：2026-11-23
- 用户指令：「继续」
- 理解：继续 P1 的 RTTY 家族，补 `rbmk_key_pad`（4 键命令）和 `rbmk_lever`
  （2 路 ON/OFF 拉杆）。
- 关联：`分析/573`、`582`；`CMD-615`–`617`

## 实际动作

1. 新增 `RbmkKeypadUnit` / `RbmkLeverUnit`：
   - keypad：active/polling/color/label/channel/command/pressed/clickTimer；
   - lever：active/polling/label/channel/commandOn/commandOff/turningOn/progress。
2. 新增 block entity：
   - `RbmkKeypadBlockEntity`、`RbmkLeverBlockEntity`；
   - 独立 `getTicker`，不依赖反应堆分组；
   - NBT 保存/读取，10 tick 同步。
3. 新增方块 `rbmk_key_pad`、`rbmk_lever`：
   - 右键按命中位置按键/翻转；
   - 潜行右键打开配置 GUI。
4. 新增菜单/屏幕/配置包：
   - `RbmkKeypadMenu` / `RbmkKeypadScreen` / `RbmkKeypadConfigPacket`；
   - `RbmkLeverMenu` / `RbmkLeverScreen` / `RbmkLeverConfigPacket`。
5. 注册方块/物品/菜单/屏幕/网络包，补工厂分派。
6. 资源：blockstate/model/loot table、中英文；配方用现有材料近似。
7. 自检 146/147：
   - keypad press → RTTY `"go"`；
   - lever flip + 10 tick → ON + RTTY `"on"`。

## 交互偏差

旧版通过 3D 面板命中位置按键；当前无 3D 面板，采用右键命中位置按键、潜行右键开 GUI。
后续补 mini-panel 渲染时可恢复纯命中交互。

## 验证

- machine `compileJava --offline`：BUILD SUCCESSFUL；
- `smoke_hazard.sh`：`[explosion] PASS checks=192`，`PASS (0 failures)`；
- `dev_gate.sh`：[dev-gate] PASS；
- 生成的审计 TSV/报告已还原。

## 遗留

- 3D mini-panel；
- 旧配方依赖物品；
- display/terminal 未移植。

## 状态

✅ 完成（分析/582）。
