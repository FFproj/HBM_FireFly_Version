# CMD-2026-12-02-827 Maxwell 5G 与 Screm 补全

- 日期：2026-12-02
- 触发：用户「继续」（承接 776 末尾建议：先收尾 Maxwell，再进导弹线）
- 分析文档：`分析/777_Maxwell_5G与Screm补全_20261202.md`

## 指令

完成 Maxwell 最后两处近似：

1. 5G：老版对玩家施加 30 分钟 `HbmPotion.death`，不造成伤害；
2. Screm：击杀时播放 `block.screm`（32 个尖叫变体）。

## 执行

- 复核老版：5G 分支无伤害，仅 `PotionEffect(HbmPotion.death, 30*60*20, 0, true)`；
  death 本身无 tick 行为，作用是客户端把玩家模型换成 `player_fem.obj` 的 "manly" 模型；
  Screm 击杀音量 20，采矿机音量 2000。
- 新增 `DeathMobEffect` + `hbm1201nuclear:death` 注册 + `giveDeath` 辅助；
  从旧 `potions.png` 裁出 18×18 骷髅图标。
- 新增 `ManlyPlayerLayer`：按老版 `ModelRendererObj` 变换渲染 6 个组，
  `EntityRenderersEvent.AddLayers` 给两种皮肤各加一层；`HiddenPartEvents` 在
  death 生效时隐藏全部原版皮肤层（含 1.20 新增的 sleeve/pants/jacket）。
- 提取 32 个 `screm/scream*.ogg`，新增 `block.screm` 音效与 `ModSounds.SCREM`；
  Maxwell 击杀按 Screm 分支播放，采矿机 Screm 改为真实音效（音量 2000）。
- 5G 改为 `ModEffects.giveDeath(player, 30*60*20)`，移除原 1000 点致命伤害近似。
- 客户端探针：death 模型正/背面截图；5G 端到端（Maxwell + 5G + targetPlayers）
  日志确认 `death effect active = true, health = 20.0`；探针/存档已删除。

## 验证

- `./gradlew compileJava --offline` PASS
- `bash hbm_work/gen/dev_gate.sh` PASS
- `smoke_turret_maxwell.sh` 3/3 PASS
- `sounds.json`/lang JSON 解析通过，客户端无 screm 缺失警告

## 备注

- 老版 `maxwellLoop.ogg` 无源码引用，不移植。
- 红药丸未移植，death 效果已可复用。
