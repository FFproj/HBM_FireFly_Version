# 278 电台批次 A1：radiobox + broadcaster_pc

- 日期：2026-11-07
- 基线：HEAD `79c8d4c`（代码基线 `4f1cd9c`），覆盖 113/129
- 状态：✅ 实现 + 冒烟 PASS，**待游戏内验收（贴图/模型/杠杆/音效）**
- 关联：`分析/277`（A1/A2 计划）、`分析/274`（审计）、`CMD-2026-11-07-304`
  （决策）、`CMD-2026-11-07-305`（本批记录）、接续卡 50

---

## 0. 结论

| 项 | 结果 |
|---|---|
| 覆盖 | **113 → 115/129**（`radiobox`、`broadcaster_pc` 由骨架转为已实现） |
| 资产 | 2 张贴图 + 5 个 ogg + `sounds.json` + `ModSounds`（工程首套自定义声音） |
| 伤害 | `enervation` / `broadcast` 两个 1.20 数据驱动伤害类型 + 3 个 `bypasses_*` 标签 |
| 模型 | Techne `ModelRadio` / `ModelBroadcaster` → OBJ（新生成器 `gen_techne_obj.mjs`） |
| 冒烟 | `smoke_pest_control.sh` 6/6、`smoke_broadcaster.sh` 7/7、client-render PASS |
| Gate | `dev_gate` PASS；render FAIL=0（WARN=20，与基线一致）；resource paths FAIL=0 |

---

## 1. 老版行为（证据）

### 1.1 radiobox（`TileEntityRadiobox` + `Radiobox` + `RenderDecoBlock`）

- `maxPower = 500,000`；`setupPowerPorts(TilePortShapes.around)` → 单格 6 面 ENERGY。
- 开启条件：metadata > 5（2..5 关 / +4 = 6..9 开）。
- 每 tick：`power >= 25,000 || infinite` 时，非无限模式先扣 25,000，然后对 15 格
  AABB 内所有 `IMob`（跳过 `EntityFBI`/`EntityFBIDrone`）造成 20 `enervation`
  （`setDamageIsAbsolute().setDamageBypassesArmor()`）。
- 右键：手持 `battery_spark` 且未无限 → 消耗 1 个、`upgradePlug`、`infinite = true`；
  否则切换开关，`reactorStart` 音高 1.0（开）/ 0.85（关）。
- 拆除：`infinite` 时掉落 1 个 `battery_spark`。
- 无 GUI（`provideGUI` 返回 null；`ContainerRadiobox` 实际不可达）。

### 1.2 broadcaster_pc（`TileEntityBroadcaster` + `PinkCloudBroadcaster`）

- 无能量、无端口、无开关。
- 每 tick：25 格（立方 AABB + 球距）内 `EntityLivingBase`，若反胃剩余 < 100 tick
  → 补到 300 tick；15 格内按 `(15-d)/15*10` 造成 `broadcast` 伤害（**含玩家**）。
- 客户端循环音 `broadcast1/2/3`（按坐标随机选一），范围 25 格。
- 模型 `ModelBroadcaster`，静态。

### 1.3 放置/渲染朝向

`RenderDecoBlock`：`translate(x+0.5, y+1.5, z+0.5); rotate180(Z)`；radiobox 额外
`translate(0,0,1)`。老 `onBlockPlacedBy` 直接把玩家 yaw 写成 metadata，因此
**模型旋转 = 玩家朝向**（与通用机器“面向玩家”相反）。本批新增
`PlayerFacingMachineBlock`，`FACING = getHorizontalDirection()`；blockstate 使用标准
`y`（south=0 / west=90 / north=180 / east=270），与 `renderYRotation()` 一致。

---

## 2. 实现

### 2.1 注册与状态

| 项 | 实现 |
|---|---|
| `MachineDef` | `radiobox`：`CONSUMER`，500,000 FE，收发 500k/t（老版无接收上限） |
| 方块类 | `radiobox` → `PestControlBlock`（`ACTIVE` 布尔属性，替代 metadata 2..9） |
|  | `broadcaster_pc` → `PlayerFacingMachineBlock` |
| 行为 | `PestControlBehavior`、`BroadcasterBehavior`（`CommonSetupEvents` 注册） |
| 端口 | `radiobox 0,0,0 ENERGY` 写入 `old_port_types_manual.tsv` 并重新生成 |
| 碰撞 | `MachineShapes.LEGACY_BOXES`：radiobox `{4,1,11..12,15,16}/16`、broadcaster `{1,0,4..15,10,12}/16`（SOUTH 帧，随 FACING 旋转） |

### 2.2 伤害类型（1.20 数据驱动）

- `data/hbm1201machine/damage_type/enervation.json`、`broadcast.json`
  （`message_id` 同名，`scaling: never`）。
- `data/minecraft/tags/damage_type/bypasses_armor|bypasses_effects|bypasses_enchantments.json`
  追加两个类型（`replace: false`），对应老版“绝对伤害 + 穿甲”。
- `ModDamage.hurt(entity, key, amount)` 用 `ServerLevel` 的
  `registryAccess().registryOrThrow(DAMAGE_TYPE).getHolderOrThrow(key)` 构造 `DamageSource`。
- 死亡消息：`death.attack.enervation` / `death.attack.broadcast`（en/zh）。

### 2.3 行为细节

- `PestControlBehavior`：能量不足时不造成伤害；无限模式忽略能量；`active` 从
  blockstate 读取并缓存给 `renderWorking()`（杠杆）；`infinite` 存行为 NBT。
  `onRemove` 在拆除时返还 `battery_spark`。
- `BroadcasterBehavior`：每 tick 结算反胃/伤害；音效每 40 tick 播放一次，
  变体按 `pos.hashCode() % 3` 固定、相位按 `pos.asLong() % 40` 错开。

### 2.4 视觉

- 新脚本 `hbm_work/gen/gen_techne_obj.mjs`：把 Techne `addBox`（`rotationPoint` +
  `textureOffset` + 32/32、64/32 贴图）转成 block 空间 OBJ；处理老渲染的
  `180° Z` 翻转、radiobox 的 `+1 Z` 平移、标准盒式 UV（top|bottom + east|north|west|south）
  与 `mirror = true` 的逐面 U 翻转。
- `radiobox.obj` 组：`Box` / `Plate`（静态）+ `Lever`（BER）；描述符 HYBRID，
  `Lever` 用 `PestControlLeverController`（关 20° / 开 160°，绕 pivot `[0.25,0.5,0.875]`）。
- `broadcaster_pc.obj` 组：`Shape1..4`，`static_machine` whole，无描述符/BER。
- 预切分：`gen_group_models.mjs radiobox` → `models/machines/{static,animated}/…`。
- 贴图因 **block atlas 限制**放在 `textures/block/`（`radiobox_model.png`、
  `broadcaster_model.png`），而不是计划里的 `textures/models/`（MTL 与描述符都指向
  `block/`；旧 `textures/models/` 副本保留作参考）。

### 2.5 声音

- `assets/hbm1201machine/sounds.json`：`block.broadcast1/2/3`（stream）、
  `block.reactor_start`、`item.upgrade_plug`（category player）。
- `ModSounds`（`DeferredRegister<SoundEvent>`）在主类注册。

---

## 3. 验证

| 项 | 结果 |
|---|---|
| 构建 | `compileJava processResources` BUILD SUCCESSFUL |
| `dev_gate.sh` | PASS（render FAIL=0 WARN=20；port types 51 台 / 79 检查；fluid risk 0） |
| `smoke_pest_control.sh` | 6/6：僵尸掉血、行为注册、能量 500k→0、关闭不伤害、无限模式无电伤害、拆除返还 spark |
| `smoke_broadcaster.sh` | 7/7：行为/危险状态行、近距离掉血、20 格不受伤、两个距离都有反胃、持续约 300 tick |
| `smoke_client_render.sh` | PASS：radiobox 预切分 `static=[Box,Plate] groups=[Lever]`，无缺失贴图/描述符 |
| 回归 | 36/36 rc=0 + client-render PASS + 最终 gate PASS（详见 CMD-305 §4） |

日志：`hbm_work/logs/n0/pest-control-*.log|.rcon.txt`、`broadcaster-*.log|.rcon.txt`、
`client-render-*.log`；devmonitor profile 归档到 `hbm_work/logs/devmonitor/`。

---

## 4. 偏差 / 已知差异

| 项 | 说明 |
|---|---|
| broadcaster 循环音 | 老版客户端 `AudioWrapper` 连续循环（volume 25 / range 25）；1.20 的 volume 同时决定听距（16×volume），改为服务端每 40 tick 播放、volume 1.5（≈24 格）。听感可能略有断续 |
| 音高/位置 | 老 radiobox 用 `playSoundEffect(x,y,z)`（方块角）；1.20 统一用方块中心 |
| 伤害频率 | 1.20 `LivingEntity.hurt` 有 20 tick 无敌窗口，连续同伤害实际约 1 次/秒；1.7 `attackEntityFrom` 行为相同（实测 2 秒 2 次） |
| FBI 排除 | 老版跳过 `EntityFBI`/`EntityFBIDrone`；这两个实体未移植，无对应检查 |
| 手持方块右键 | 全模块约定：手持 `BlockItem` 时优先放置（便于贴管道/电缆），老 radiobox 会切换开关；空手/工具右键仍正常切换 |
| 创造模式消耗 | 老版 `stackSize--` 不区分模式；本实现同样在创造模式消耗 spark（忠于原版） |
| 贴图位置 | 放 `textures/block/`（atlas 约束），与 `分析/277` 的 `textures/models/` 不同 |
| Techne UV | 方向/镜像按 ModelRenderer 标准布局 + `mirror=true` 推导；**需 F3+T / 游戏内确认**，若贴图左右颠倒改 `gen_techne_obj.mjs` 的 `mirrored` |
| 物品模型 | 用 OBJ 整体（杠杆静止姿态）；老版物品图标未逐一比对 |

---

## 5. 待游戏内验收

1. radiobox：贴图方向（Box/Plate/Lever）、开关时杠杆 20°↔160°、右键音效/音高。
2. broadcaster：贴图（扬声器格栅朝向）、每 40 tick 音效是否可接受、玩家是否按预期受伤
   （**测试时不要站在 15 格内**）。
3. 两者物品栏图标/手持姿态是否可接受。
4. 碰撞箱（radiobox 前凸面板、broadcaster 低矮箱体）是否符合手感。
5. 伤害类型：死亡消息是否显示 `death.attack.enervation/broadcast`；穿铁甲/抗性药水时
   伤害是否仍按 `bypasses_*` 标签不被减免（冒烟只验证了基础伤害）。
