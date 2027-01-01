# 279 电台批次 A2：radiorec + RTTY

- 日期：2026-11-07
- 基线：HEAD `c29f68b`（A1），覆盖 115/129
- 状态：✅ 实现 + 冒烟 PASS，**待游戏内验收（GUI/音色/贴图）**
- 关联：`分析/277`（A1/A2 计划）、`CMD-2026-11-07-305`（A1）、
  `CMD-2026-11-07-306`（本批）、接续卡 51

---

## 0. 结论

| 项 | 结果 |
|---|---|
| 覆盖 | **115 → 116/129**（`radiorec` 由骨架转为已实现） |
| RTTY | 老 `RTTYSystem` 移植到 `common.radio.RttySystem`：每 tick START 发布队列、逻辑 tick 戳、内置 `2012-08-06`（Song of Storms） |
| 解码 | `NoteBuilder`（instrument:note:octave）→ 原版音符盒音色，每 tick 最多 8 音符 |
| GUI | `RadioRecMenu` + `RadioRecScreen`（220×42，`gui_radio.png`）+ `RadioControlPacket` |
| 模型 | 复用 `broadcaster_pc.obj` + 独立 `radiorec.mtl`/`radio_receiver_model` 贴图 |
| 冒烟 | `smoke_radiorec.sh` **7/7**；client-render PASS；gate PASS |
| 回归 | 见 CMD-306 §4 |

---

## 1. 老版行为（证据）

### 1.1 `TileEntityRadioRec`

- 字段 `channel`（字符串）、`isOn`（布尔）；NBT 同名。
- 每 tick（服务端）：若 `isOn && !channel.isEmpty()`：
  - `RTTYSystem.listen(world, channel)`；
  - 仅当 `chan.timeStamp == world.getTotalWorldTime() - 1`（即本 tick 刚开始发布的消息）；
  - `NoteBuilder.translate(chan.signal + "")` → 对每个音符计算
    `noteId = note.ordinal() + octave.ordinal()*12`，音高 `2^((noteId-12)/12)`，
    音色映射 PIANO→`note.harp`、BASSDRUM→`note.bd`、SNARE→`note.snare`、
    CLICKS→`note.hat`、BASSGUITAR→`note.bassattack`，音量 3，方块中心播放。
- 每 15 tick `networkPackNT` 同步 channel/isOn 到客户端。

### 1.2 `RTTYSystem`

- `newMessages`（待发布）与 `broadcast`（可读）两张表，按 `(world, channel)` 区分；
- `broadcast`：若新旧信号都是数字，按 long 相加后覆盖（同频道累加）；
- `updateBroadcastQueue`（服务端 tick PRE）：把待发布队列写入可读表并打上
  `totalWorldTime`，然后为每个世界注入测试频道 `2012-08-06`
  （`getTestSender`，300 BPM 的 Song of Storms），最后清空队列。

### 1.3 GUI / 方块

- `GUIRadioRec` 220×42：绿色 10 字符频率框（无边框）、保存按钮 (137,17)、
  开关按钮 (173,17)、开启时叠加 `(0,42)` 的 18×18 图标；标题居中 y=6；
  无玩家背包。
- `RadioRec` 放置：玩家 yaw 直接写 metadata（3/4/2/5）；
  `RenderDecoBlock` 用 `ModelBroadcaster` + `ModelRadioReceiver.png`，旋转规则同
  `broadcaster_pc`；碰撞箱与 broadcaster 相同。
- 控制：`NBTControlPacket`（channel / isOn），服务端 `hasPermission` 距离 <16。

---

## 2. 实现

### 2.1 RTTY / NoteBuilder（machine 模块）

- `common.radio.RttySystem`：
  - `PUBLISHED`/`PENDING` 按 `ResourceKey<Level>` 分表；
  - `publish(MinecraftServer)` 在 `ServerTickEvent.Phase.START`（`RadioTickEvents`）
    执行：`tick++` → 待发布队列写入可读表（`stamp = tick`）→ 注入测试频道 →
    清空；与老版 PRE 语义等价（同一 tick 的接收端能读到、发送端下一 tick 生效）；
  - 数字累加语义保留；`listen`/`currentTick` 供行为读取。
- `common.radio.NoteBuilder`：保留 `start/add/end` 与 enums；`translate` 返回
  `List<Hit>`，任何格式错误返回空表（老行为）。
- 测试频道 `2012-08-06` 的 `getTestSender` 逐行移植（约 100 个时间点）。

### 2.2 `RadioRecBehavior`

- 状态：`channel`、`isOn`、`notesPlayed`（累计，用于状态行/冒烟）、`notesThisTick`；
- `serverTick`：仅当开启、频道非空、且消息 `stamp == RttySystem.currentTick()` 时播放；
  最多 8 音符/tick；音色/音高/音量与老版一致（`SoundEvents.NOTE_BLOCK_*`，
  `SoundSource.RECORDS`，volume 3）；
- `hasMenu/createMenu`：打开 `RadioRecMenu`；打开时 `sendBlockUpdated` 把
  channel/isOn 推给客户端（替代老版每 15 tick 的 `networkPackNT`）；
- `save/load`：`channel`/`isOn`（行为 NBT）；`applyControl` 供控制包调用；
- 状态行：`频道 <ch> — 开/关（N 音符）`（累计计数，便于冒烟与观察）。

### 2.3 GUI / 网络

- `RadioRecMenu`：无槽位，持有 `MachineHost`；`stillValid` 用标准方块距离；
  `channel()/on()` 读客户端 BE 内的行为实例。
- `RadioRecScreen`：`gui_radio.png` 220×42；`EditBox`（绿色、无边框、10 字符）；
  保存/开关按钮沿用老坐标；开启叠加 `(0,42)`；只画标题（无背包标签）；
  悬停显示 "Save Settings"/"Toggle"。
- `RadioControlPacket(pos, channel, on)`：服务端校验 16 格、BE/行为，写入后
  `setChanged` + `sendBlockUpdated`；注册在现有包序列末尾（append-only）。
- 菜单注册 `ModMenus.RADIOREC`，屏幕在 `ClientSetupEvents` 注册。

### 2.4 方块 / 模型 / 资源

- `radiorec` 方块改用 `PlayerFacingMachineBlock`（与 broadcaster 相同的老 yaw 朝向）；
  碰撞箱加入 `MachineShapes.LEGACY_BOXES`（broadcaster 同款 box）。
- 方块/物品模型复用 `models/machines/broadcaster_pc.obj`，通过
  `mtl_override = radiorec.mtl` 指向 `block/radio_receiver_model`；无 descriptor（静态 whole）。
- 新增 `textures/block/radio_receiver_model.png`、`textures/gui/machine/gui_radio.png`
  （A1 已解包的 `textures/models/radio_receiver_model.png` 复制到 block atlas）。
- 语言：状态行、保存/开关提示（en/zh）。

---

## 3. 验证

| 项 | 结果 |
|---|---|
| 构建 | `compileJava processResources` BUILD SUCCESSFUL |
| `smoke_radiorec.sh` | 7/7：行为注册、测试频道 ON、NBT 持久化、音符计数增长、菜单构建、关闭后计数冻结 |
| `smoke_client_render.sh` | PASS：无缺失贴图/烘焙失败；`MachineGuiTextures`（含 gui_radio）初始化 |
| `dev_gate` | PASS（render FAIL=0 WARN=20、coverage 116/129、resource paths FAIL=0） |
| 覆盖/策略 | `分析/98`、`分析/122`、`hbm_work/audit/*` 已重新生成 |
| 回归 | 38/38 rc=0 + client-render PASS + 最终 gate PASS（详见 CMD-306 §4） |

日志：`hbm_work/logs/n0/radiorec-*.log|.rcon.txt`、client-render 日志、
`hbm_work/logs/n0/a2-reg-*.log`。

---

## 4. 偏差 / 已知差异

| 项 | 说明 |
|---|---|
| 同步方式 | 老版每 15 tick `networkPackNT`；本实现用 `getUpdateTag`/`sendBlockUpdated`（打开/变更时），GUI 读客户端 BE |
| 控制包 | 老 NBTControlPacket 可只带一个字段；本实现一次发送 channel+isOn；开关按钮发**已保存**的频道，避免未保存的输入被误应用 |
| 测试频道 | 每个维度每 tick 注入（与老版按 `worldServers` 注入一致）；逻辑 tick 戳替代 `totalWorldTime`，语义相同 |
| 音效 | 1.20 音符盒音色/音高公式一致；`volume 3` 的可听半径与老 `playSoundEffect` 一致（old 也是 volume 3） |
| 模型 | 复用 broadcaster OBJ；仅贴图不同（老版也是 `ModelBroadcaster` + `ModelRadioReceiver.png`） |
| 菜单 | 无槽位、无玩家背包（老 GUI 也没有）；`stillValid` 使用方块 16 格（老 `hasPermission` 同） |
| 音符上限 | 老版无上限；本实现 8/tick（分析 277 §5 的防刷屏措施） |
| GUI 文本 | `EditBox` 替代 `GuiTextField`；样式（绿色、无边框、10 字符）保持一致 |
| 手持方块右键 | 全模块约定：手持 `BlockItem` 时优先放置，老 radiorec 会直接开 GUI；空手/工具右键正常打开 |

---

## 5. 待游戏内验收

1. GUI 外观（220×42 面板、标题、按钮位置）、文本框输入/保存、开关图标。
2. 输入 `2012-08-06` 并开启后是否能听到 Song of Storms；音量/音高是否正常。
3. 关闭后立即停止；重新开启恢复。
4. 模型贴图（收音机正面）方向；碰撞箱。
5. 多人：另一名玩家打开同一台机器时能看到当前频道/开关状态。
