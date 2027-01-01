# 分析/304 — 卫星子系统 S3：货运平台 + 采矿卫星 + 回收火箭 + 命令（2026-11-09）

> 对应计划 `分析/300` §4 S3、S0 基准 `分析/301` §2.5–2.7。前置：S1 `60e50f3f`、S2 `67b98521`。

## 1. 新增/修改

| 文件 | 内容 |
|---|---|
| `common/satellite/MinerSatellite.java` | 旧 `SatelliteMiner`：类型 id `hbm1201machine:miner`，NBT `lastOp` |
| `common/satellite/MinerSatelliteType.java` | 类型注册（物品 `sat_miner`） |
| `common/satellite/MinerCargo.java` | `POOL_SAT_MINER` 的 MVP 子集（13 项，按权重/数量） |
| `common/entity/EntityMinerRocket.java` | 1×3 货运火箭：mode 0/1/2、落点检测、timer、y>300 消失、撞块爆炸 |
| `common/init/ModEntities.java` | `hbm1201machine:miner_rocket` 实体注册 |
| `client/render/MinerRocketRenderer.java` | MVP：渲染 `sat_miner` 物品（旧 OBJ 渲染延后） |
| `common/machine/behavior/SatDockBehavior.java` | 16 槽、600000 ms 冷却、火箭生成/回收/错误频率爆炸、四向弹出 |
| `common/menu/SatDockMenu.java` | 15 个 take-only 槽 (62..134×17/35/53) + chip 槽 (26,35)，176×168 |
| `client/screen/SatDockScreen.java` | `gui_dock.png` 背景 |
| `common/event/SatelliteCommandEvents.java` | `/hbm satellite orbit|descend|list`（权限 2）+ `debug launch` |
| 注册 | `ModItems.SAT_MINER`、`ModMenus.SAT_DOCK`、`ModEntities`、`CommonSetupEvents`（行为 + 类型）、`ClientSetupEvents`（屏幕 + 实体渲染）、创造页 |
| 资源 | `item/sat_miner.png`、`item/sat_miner.json`、`commands.satellite.*` 双语文案；`MachineBoxes.sat_dock` 改为主块 1×0.75×1 |
| `hbm_work/gen/smoke_satellite_dock.sh` | 6 项端到端检查 |

## 2. 行为（对照 1.0.27）

### sat_dock（16 槽）
- 槽 15：chip；槽 0–14：只出不进的成品槽。
- 每 tick：
  1. chip 频率 → `SatelliteManager.get`；若是 `MinerSatellite` 且 `lastOp + 600000 ms < now` →
     在 `(x+0.5, 300, z+0.5)` 生成 `EntityMinerRocket`（DW freq），刷新 `lastOp`，`setDirty`。
  2. 扫描主块上方 AABB `(x+0.25, y+0.75, z+0.25)..(x+0.75, y+2, z+0.75)` 的火箭：
     - chip 频率 ≠ 火箭频率 → 火箭 `discard` + 方块中心爆炸（10）。
     - 火箭 mode=1 且 `timer==50` → 回收 10..15 个 `MinerCargo` 物品到槽 0–14。
  3. 四个邻居 `(x±2,y,z)` / `(x,y,z±2)` 各弹出 1 个物品/ tick（`IItemHandler` 能力）。
- 自动化：所有面只能抽取槽 0–14；不能插入。`behavior.inventory` 保存 16 槽。

### EntityMinerRocket
- mode 0 下落 -0.75/t；进入 `sat_dock` 方块格 → mode 1，落到平台面 `blockY+0.75`。
- mode 1 每 tick `timer++`；`timer>100` → mode 2；mode 2 上升 +1/t，`y>300` 消失。
- 非 mode 1 时头顶非空气 → 消失 + 爆炸（旧版 10）。
- NBT：`mode/sat/timer`；同步数据 mode/freq。

### 命令
- `/hbm satellite orbit`：玩家手持卫星物品（且不是 `sat_chip`）→ 按物品反查类型 → 用 chip 频率发射，消耗 1 个。
- `/hbm satellite descend <freq>`：删除该频率卫星。
- `/hbm satellite list`：逐行 `freq - <type id>`；空表报错。
- `/hbm satellite debug launch <type> <freq>`：无玩家测试入口（RCON 用）。
- 全部 `/hbm satellite` 权限 2。

## 3. 与旧版差异（MVP）

1. **sat_dock 占位**：旧版 3×3 主块 + 8 个 `dummy_plate_cargo`；MVP 只放主块（3×3 模型悬挑），
   碰撞使用旧主块 1×0.75×1。周围 8 格不占位（S5 可补 dummy part）。
2. **火箭渲染**：MVP 渲染 `sat_miner` 物品；旧 `models/minerRocket.obj` 未移植。
3. **物品池**：`POOL_SAT_MINER` 从 26 项精简为 13 项常见粉末/晶体；未知 id 回退铁粒。
4. **着陆高度**：旧版 `(int)y`，新版落到平台面 `blockY+0.75`，避免陷进方块。
5. 旧版空槽回收会丢数量（`addToInv` 只放 1 个）；新版保留完整堆叠。

## 4. 验证

| 项 | 结果 |
|---|---|
| `compileJava processResources` | BUILD SUCCESSFUL |
| `smoke_satellite_dock.sh` | **6/6 PASS**：发射 / list / y=300 生成 / 着陆 mode 1 / 回收到 0–14 / 错误频率销毁 |
| `dev_gate.sh` | **PASS**（重生成 `render_policy.tsv` 后） |
| `smoke_client_render.sh` | **PASS**（62 descriptors） |
| 覆盖 | 123 → **124/129**（`sat_dock` IMPLEMENTED；剩 5 骨架） |
| 全量回归 `verify_foundry_batch.sh` | **ALL PASS**（gate/api/resource + foundry core/foundry/recipes/golden + forcefield/radar_api/radar/teleporter/client） |

日志：`hbm_work/logs/n0/satdock-*.log`、`client-render-20261109-161853.log`、
`verify-foundry-s3.txt`。

## 5. 坑

- `IntegerArgumentType` 在 **Brigadier** 包（`com.mojang.brigadier.arguments`），不是 `net.minecraft.commands.arguments`。
- 命令事件文件如带 `if (FMLEnvironment.production) return;` 会被生产环境跳过；卫星命令单独放在
  `SatelliteCommandEvents`（无该 guard）。
- `render_policy.tsv` 是生成文件：新增实现后必须跑 `gen_render_policy.mjs`，否则 gate 的
  `FAIL policy status mismatch` 会拦下。
- 火箭离开 dock 上方 AABB 后 dock 不再管理它；冒烟测试要在 `timer≤100` 内改频率。

## 6. 下一步

MVP S0–S3 完成。后续 S4：其余 8 类卫星（mapper/scanner/radar/laser/resonator/foeq/lunar/gerald）+
`ItemSatInterface`/`Designator`/地图界面/包；S5：dummy 占位、真实火箭 OBJ、完整物品池/配方/接收杆。
