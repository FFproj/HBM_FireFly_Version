# CMD-2026-11-23-617 RBMK Numitron 与 Graph RTTY

- 时间：2026-11-23
- 用户指令：「继续」
- 理解：继续 P1 的 RTTY 家族，补 `rbmk_numitron`（2 路数码管）和 `rbmk_graph`
  （2 路 30 点曲线）。
- 关联：`分析/573`、`581`；`CMD-615`、`CMD-616`

## 实际动作

1. 新增 `RbmkNumitronUnit` / `RbmkGraphUnit`：
   - numitron：active/polling/label/channel/value/leading/activeDigits/shorten；
   - graph：active/polling/label/channel/values[30]/min/max + bound。
2. 新增 `RbmkNumitronBlockEntity`、`RbmkGraphBlockEntity`，实现 `RbmkInstrument`/`MenuProvider`。
3. 新增方块 `RbmkNumitronBlock`、`RbmkGraphBlock`（INSTRUMENT，右键开 GUI）。
4. 新增菜单、屏幕、配置包：
   - `RbmkNumitronMenu` / `RbmkNumitronScreen` / `RbmkNumitronConfigPacket`；
   - `RbmkGraphMenu` / `RbmkGraphScreen` / `RbmkGraphConfigPacket`。
5. 注册方块/物品/菜单/屏幕/网络包，补 `RbmkColumnBlockEntity.create` 分派。
6. 资源：blockstate/block model/item model/loot table；配方用现有材料近似。
7. 自检 144/145：
   - numitron RTTY 456；
   - graph min/max 交换 + pushValue(123)。

## 配方说明

旧配方依赖 `radio_torch_receiver`、`rbmk_display_blank`、`crt_display`，这些尚未移植。
当前近似：

- numitron：钢 + circuit_basic + 玻璃；
- graph：钢 + circuit_advanced + 玻璃 + 红石。

后续补齐旧物品后换回旧配方。

## 验证

- machine `compileJava --offline`：BUILD SUCCESSFUL；
- `smoke_hazard.sh`：`[explosion] PASS checks=190`，`PASS (0 failures)`；
- `dev_gate.sh`：[dev-gate] PASS；
- 生成的审计 TSV/报告已还原。

## 遗留

- 3D 面板渲染；
- 旧配方依赖物品；
- display/keypad/lever/terminal 未移植。

## 状态

✅ 完成（分析/581）。
