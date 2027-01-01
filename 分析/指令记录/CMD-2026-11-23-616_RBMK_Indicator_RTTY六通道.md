# CMD-2026-11-23-616 RBMK Indicator 六通道 RTTY

- 时间：2026-11-23
- 用户指令：「继续」
- 理解：继续 P1，把 `rbmk_indicator` 从固定阈值红石改成旧版 6 路 RTTY 指示灯。
- 关联：`分析/573`、`580`；`CMD-615`

## 实际动作

1. 新增 `RbmkIndicatorUnit`：active/polling/color/label/channel/min/max/value/light，
   复刻旧版正向/反向区间亮灭。
2. `RbmkIndicatorBlockEntity`：
   - 6 个 unit；
   - 每 tick 读取 RTTY；
   - 任一路亮 → 红石 15；
   - `applyConfig()`、NBT、块同步；
   - 实现 `MenuProvider`。
3. `RbmkIndicatorBlock`：右键打开配置 GUI，不再循环固定 mode。
4. 新增 `RbmkIndicatorMenu`、`RbmkIndicatorScreen`、`RbmkIndicatorConfigPacket`。
5. 注册菜单、屏幕、网络包；补 `container.hbm1201machine.rbmk_indicator` 中英文。
6. 自检 130 改为 RTTY 配置模式：
   - 第 1 路通道 `rbmk_indicator_selftest`，范围 500..1000；
   - 广播 600 → 指示灯亮 → 红石 15。

## GUI 备注

旧面板 256×258，纹理只有 256×256，所以背景按旧代码分两段绘制：

```text
0..143   from v=0
143..258 from v=35
```

## 验证

- machine `compileJava --offline`：BUILD SUCCESSFUL；
- `smoke_hazard.sh`：`[explosion] PASS checks=188`，`PASS (0 failures)`；
- `dev_gate.sh`：[dev-gate] PASS；
- 生成的审计 TSV/报告已还原。

## 遗留

- 3D 六灯面板渲染；
- display/keypad/numitron/graph/lever/terminal 未移植；
- 旧版 indicator 无红石，本移植保留“任一路亮 → 15”的兼容输出。

## 状态

✅ 完成（分析/580）。
