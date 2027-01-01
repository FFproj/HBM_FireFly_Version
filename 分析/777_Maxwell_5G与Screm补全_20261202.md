# 777 Maxwell 5G/Screm 补全与 death 效果（manly 模型）

> 日期：2026-12-02
> 关联：`762`（开火掉帧）、`776`（Maxwell 螺旋光束）
> 指令记录：`CMD-2026-12-02-827`

## 1. 老版复核

### 5G

`TileEntityTurretMaxwell.updateFiringTick()`：

```java
if(_5g && target instanceof EntityPlayer) {
    EntityPlayer living = (EntityPlayer) target;
    living.addPotionEffect(new PotionEffect(HbmPotion.death.id, 30 * 60 * 20, 0, true));
} else {
    EntityDamageUtil.attackEntityFromIgnoreIFrame(this.target, ModDamageSource.microwave, ...);
}
```

- **5G 分支不造成任何伤害**，只施加 30 分钟的 `HbmPotion.death`（ambient=true）；
- 5G 时 `getConsumption()` 返回 10（每发 `demand = 100` FE），与普通模式的
  `10000 - blue*300` 不同，现有 `baseConsumption()` 已一致；
- `HbmPotion.death` 注册为「非负面」（`isBad=false`，颜色 `0x111111`），
  `performEffect` / `isReady` 都没有该药水分支——它本身不做任何 tick 工作。

### death 的真正作用：客户端换模型

老版客户端在 `PermaSyncHandler` 中把所有带 `HbmPotion.death` 的玩家实体 id 同步给
客户端，`ModEventHandlerRenderer`：

- `RenderPlayerEvent.Pre`：把这名玩家的 7 个 `EnumPlayerPart` 全部 `isHidden = true`；
- `RenderPlayerEvent.Specials.Pre`：改为渲染 `ModelMan`——`player_fem.obj` +
  `textures/entity/player_fem.png`，骨骼旋转从原版 `ModelBiped` 各部位
  `copyRotationFrom`，旋转点沿用原版（头/身 0,0,0；手臂 ±5,2,0；腿 ±1.9,12,0）；
- 手持物品也改为挂在 manly 模型的右臂上。

即：**5G 是一个纯视觉梗**（把玩家换成老版的 "manly" 女性模型），旧实现里的
「1000 点致命伤害」比老版更强，属于近似错误。

### Screm

```java
if(!this.target.isEntityAlive() && this.target instanceof EntityLivingBase) {
    // giblets 粒子
    if(this.screm)
        worldObj.playSoundEffect(target.posX, target.posY, target.posZ,
            "hbm:block.screm", 20.0F, 1.0F);
    else
        worldObj.playSoundEffect(target.posX, target.posY, target.posZ,
            "mob.zombie.woodbreak", 2.0F, 0.95F + rand*0.2F);
}
```

- `block.screm` 在旧 `sounds.json` 中有 **32 个变体**（`screm/scream1, 01 … 25`）；
- 采矿机 `TileEntityMachineMiningLaser.doesScream()` 也用同一音效，但音量是 2000
  （等效全服可闻）。

## 2. 移植

### death 效果

- 新增 `DeathMobEffect`（无 tick 行为，`BENEFICIAL`，颜色 `0x111111`），注册为
  `hbm1201nuclear:death`；
- `ModEffects.giveDeath(entity, ticks)`：ambient=true、隐藏粒子（沿用本模组药水
  统一的「只显示图标、不刷粒子」约定），时长 `30*60*20`；
- 图标：从旧 `textures/gui/potions.png` 裁出 `(72,216,18,18)` 的骷髅交叉骨图标，
  存为 `hbm1201nuclear/textures/mob_effect/death.png`；
- 语言：`effect.hbm1201nuclear.death` = Death / 死亡。

### manly 模型

- 提取 `models/armor/player_fem.obj` 与 `textures/entity/player_fem.png`；
- 新增 `ManlyPlayerLayer`（`RenderLayer<AbstractClientPlayer, PlayerModel<...>>`），
  在 `EntityRenderersEvent.AddLayers` 中给 default/slim 两种皮肤渲染器各加一层；
- 每个 group 使用与老版 `ModelRendererObj` 相同的变换：
  `T(+pivot)·Rz·Ry·Rx·T(-pivot)·S(1/16)`，pivot 与原版 `PlayerModel` 各部位一致，
  旋转直接读取 `ModelPart.xRot/yRot/zRot`（等价 `copyRotationFrom`）；
- `HiddenPartEvents`：death 生效时隐藏 head/hat/body/jacket/双臂/袖/双腿/裤
  （1.20 比 1.7.10 多出的 sleeve/pants/jacket 层也必须隐藏），Post 恢复；
- 模型 UV 与 `PanelObj`/旧 `HFRWavefrontObject` 的 V 翻转一致，正面为 `z=-4`
  （与原版头部朝向相同）。

### Screm 音效

- 提取 32 个 `screm/scream*.ogg` 到 `assets/hbm1201machine/sounds/screm/`；
- `sounds.json` 增加 `block.screm`（32 变体），`ModSounds.SCREM` 注册；
- Maxwell 击杀目标时：Screm → `block.screm` 音量 20；否则仍为
  `ZOMBIE_ATTACK_WOODEN_DOOR` 音量 2（老版 `mob.zombie.woodbreak`）；
- 采矿机 Screm 从 `WITHER_AMBIENT` 近似改为真实 `block.screm`，音量 2000。

### 5G

`TurretMaxwellBlockEntity.consumeShot()` 的 5G 分支改为
`ModEffects.giveDeath(player, 30 * 60 * 20)` 并返回 0 伤害——与老版一致：
不掉血，每发仍消耗 `demand = 100` FE，目标不会因此清除。

## 3. 验证

| 项 | 结果 |
|---|---|
| `compileJava` | PASS |
| `dev_gate.sh` | PASS |
| `smoke_turret_maxwell.sh` | 3/3 PASS |
| `sounds.json` / lang | JSON 解析通过；客户端无 `Missing sound for event: ...block.screm` 警告 |
| 客户端探针：death 模型 | 第三人称正面截图可见面部与服装；第三人称背面为长发与蝴蝶结；确认隐藏原版皮肤、无穿模 |
| 客户端探针：5G 端到端 | 放置 Maxwell + `upgrade_5g` + `targetPlayers:true`，玩家站在 8 格外：日志 `death effect active = true, health = 20.0`——效果已施加且**未掉血** |
| 临时探针/测试存档 | 已删除（`run/screenshots/death-probe-*.png`、`death-5g.png` 保留供查看） |

## 4. 未做 / 说明

- 旧 jar 里的 `turret/maxwellLoop.ogg` 在 1.7.10 源码中没有任何引用，属于遗留素材，
  不移植；
- 红药丸（`ItemPill` 中施加 1 小时 death 的物品）尚未移植；`death` 效果已可直接复用；
- 旧版死亡效果的粒子（ambient 药水默认会冒 swirl）在本模组统一关闭，仅保留状态栏图标。
