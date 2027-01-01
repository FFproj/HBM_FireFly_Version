# CMD-2026-11-10-360 雷达 GUI 与 `sat_relay`（B2a）

- 日期：2026-11-10
- 状态：✅ 完成；compile/gate/client/卫星冒烟 16/16 PASS；游戏内 UI 待确认
- 关联：`分析/334`

## 指令
> 继续

（承接 B1 后的“雷达-卫星联动”B2）

## 产出
1. **雷达物品栏**：`RadarBehavior` 10 槽（0–8 `sat_relay`，9 电池），
   每 tick `MachineItemInteractions.dischargeItem` 充电，NBT 持久化。
2. **`RadarMenu`**：1.0.27 `ContainerMachineRadarNT` 坐标（216×234），按钮 0–6。
3. **`RadarScreen` 双视图**：雷达视图使用旧 `gui_radar_nt.png`（216×234，不渲染槽位，
   侧边按钮条/激活态、能量条、目标 blip、tooltip）；槽位视图使用旧 `gui_radar_link.png`
   （176×184，10 槽 + 玩家背包 + 能量条 v=185），由 “switch view” 按钮切换；
   数字键 1–8 在雷达视图发送 `RadarLinkPacket`。
4. **同步**：雷达每 20 tick 发核心 `RadarDataPacket`，GUI 与雷达屏共用
   `RadarClientData`。
5. **联动**：`RadarLinkPacket` 服务端按 `sat_relay` 频率触发
   Laser `onClick` / Horizons `onCoordAction(x,60,z)` /
   Resonator `onCoordAction(x,地表高度,z)`，播放 `techBleep`。
6. **核心调试增强**：`/hbm gui button` 支持任意 `BaseMenu`。
7. `smoke_satellite_types.sh` 新增菜单探针与按钮测试（16/16）。

## 验证
- core `publish --offline`：BUILD SUCCESSFUL。
- machine `compileJava processResources --offline`：BUILD SUCCESSFUL。
- `dev_gate.sh`：**PASS**；`dev_gate.sh --client`：**PASS**。
- `smoke_satellite_types.sh`：**16/16 PASS**。

## 备注
- 地形图（`showMap`/`clear`）、Switch View、`radar_linker`/炮塔、jam/扫描锥延后（B2b）；
- 游戏内验收见 `分析/待办/2026-11-10_雷达GUI_游戏内验收清单.md`。
