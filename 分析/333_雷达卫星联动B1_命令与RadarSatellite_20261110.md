# 分析/333 — 雷达-卫星联动 B1：卫星命令接口 + `RadarSatellite`（2026-11-10）

> 对应“雷达-卫星联动”批次第一期。前置 `分析/306`（S5）、`分析/331`。

## 1. 老版事实修正

老 `TileEntityMachineRadarNT.updateSystem()` 由 `ModEventHandler.onServerTick` **每 tick**
调用，扫描**所有维度的已加载实体**，把实现 `IRadarDetectableNT`/`IRadarDetectable` 的实体
（以及玩家）放进静态 `matchingEntities`。它**不依赖任何已放置的地面雷达**。

`SatelliteRadar.onCommandImpl("survey")` 直接遍历 `matchingEntities`，按自身
`targetX/targetZ` 与 `MAX_SCAN_RANGE = 1000`（仅 XZ 距离）过滤。

> 因此“没有地面雷达卫星雷达就是空的”是错误理解；地面雷达的作用是给炮塔/屏幕供目标，
> 以及通过 `sat_relay` 把雷达坐标发给卫星。

1.0.27 jar 的卫星类只有 9 种（Radar/Mapper/Scanner/Laser/Resonator/Relay/Miner/
LunarMiner/Horizons），`SatelliteDetector`、`SatelliteRayScan` 是后续版本内容，
**本批次不移植**。

## 2. 核心 API（`hbm1.20.1_core`）

### 2.1 `Satellite` 命令面

按旧 `SatelliteBase` 补齐：

| 成员 | 作用 |
|---|---|
| `targetX()/targetZ()/setTarget(x,z)` | 目标地图列（旧 `targetX/targetZ`） |
| `onCommand(level, String...)` | 先 `onCommandTarget`，再 `onCommandImpl` |
| `onCommandTarget` | `settarget x z` / `settarget x y z`、`gettarget`、`gettargetx`、`gettargetz` |
| `onCommandImpl` | 类型专属命令钩子 |
| `commandResult()` / `setCommandResult` | 旧 `tx` 结果字符串 |
| `parseInt` / `parseIndex` | 旧 `IRORInteractive.parseInt` 语义；索引 1 基 |

- `onOrbit` 默认把目标设为发射坐标（旧行为）；
- `writeToNbt/readFromNbt` 持久化 `targetX/targetZ/tx`；
- 子类覆写 NBT 时必须 `super`，已更新 `Laser/Fighter/Horizons/Miner`（`Resonator` 无实例数据）。

### 2.2 `RadarService.detectableTargets(level)`

- 公开旧 `matchingEntities` 等价列表（玩家 + `IRadarDetectable`），按 level 缓存 10 tick；
- 缓存不再在 64 个目标处截断（旧的每雷达输出上限仍由 `scan()` 的 `MAX_TARGETS` 保证）；
- 卫星直接查询该列表，**不需要任何地面雷达**。

## 3. `RadarSatellite`（machine 模块）

`hbm1201machine:radar` 由 `SimpleSatellite` 换成 `RadarSatellite`（`SatelliteTypes.RADAR`）。

命令（索引 1 基）：

| 命令 | 结果 |
|---|---|
| `survey` | 重新从 `RadarService.detectableTargets` 抓取，按目标列 ±1000（XZ）过滤 |
| `filter <text>` | 对 `survey` 结果按名称子串过滤（不区分大小写） |
| `count` | 过滤后数量 |
| `gettargetid <i>` | `RadarTarget.entityId()` |
| `getposition <i>` | `x;y;z` |
| `getname <i>` | 名称小写 |

### 差异

- 旧 `getname` 返回实体类简名（如 `entityplayermp`），端口返回 `RadarTarget.name()`
  （导弹雷达名 / 玩家名），更可用；
- 旧越界索引抛 `RORFunctionException`，端口返回空字符串（不中断调用方）。

## 4. 调试入口

```mcfunction
/hbm satellite debug command <freq> <命令...>
```

例：`/hbm satellite debug command 202 settarget 100 200`，输出 `result=''`；
再 `... gettarget` → `result='100;200'`；`... survey`、`... count`。

## 5. 验证

| 项 | 结果 |
|---|---|
| core `publish --offline` | BUILD SUCCESSFUL |
| machine `compileJava processResources --offline` | BUILD SUCCESSFUL |
| `dev_gate.sh` | **PASS** |
| `dev_gate.sh --client` | **PASS** |
| `smoke_satellite_types.sh` | **14/14 PASS**（新增 target 命令、survey/count、越界索引） |

自检 `SatelliteTypesSelfTest` 新增：`nbt.target`、`cmd.settarget`、`cmd.gettarget(x/z)`、
`cmd.settarget_xyz`、`cmd.radar_count`、`cmd.radar_index`。

## 6. 后续（未做）

1. **B2 雷达 GUI/库存**：旧 `TileEntityMachineRadarNT` 的 9 槽（0–7 `radar_linker` 给炮塔、
   8 给雷达屏、`sat_relay` 槽）+ `link` 控制包。需要先移植 176×? 雷达 GUI。
   - `sat_relay` 行为：`SatelliteLaser` → `onClick(x,z)`；`SatelliteHorizons` → `onCoordAction(x,60,z)`；
     `SatelliteResonator` → `onCoordAction(x,地表高度,z)`；播放 `techBleep`。
   - `radar_linker` 行为：向目标 TE 的 `IRadarCommandReceiver` 发送实体/坐标。
2. **B3 地面站/货运**：`machine_satlink`（地表以上按频率连接、显示 `getInfo`、ROR/OC）、
   `sat_dock` 的 `tryRequestItems` 取货。
3. **S5 面板**：地图/矿图/雷达实体面板。
