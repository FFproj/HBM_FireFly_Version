# CMD-2026-11-14-410 辐射药水迁移为真正的 MobEffect

- 日期：2026-11-14
- 状态：✅ 完成
- 关联：`分析/380`（本批）、`分析/375`（药水语义）、`分析/379`（绿色粒子移除）

## 指令

> 老版本的辐射药水效果是啥地位
>
> 行，有没有必要下一批次做进来
>
> 可以

## 我的理解

- 旧版 `radiation` / `radaway` / `radx` 都是真正的 `Potion`；port 用 ForgeData 计时器等价模拟，
  但没有状态图标、`/effect`、牛奶等原版交互；
- 同意把它作为下一批：迁移为三个真 `MobEffect`，图标从旧 `potions.png` 裁，粒子默认关闭
  （延续“去掉绿色粒子”的要求）。

## 实际动作

- 新增 `RadiationMobEffect`（每 tick radBuf→防化→豁免）、`RadAwayMobEffect`
  （每 tick −(level+1)）、`RadXMobEffect`（被动）；
- `ModEffects` 注册 + `giveRadiation/giveRadAway/giveRadX`（vis 粒子=false、图标=true）；
- 图标：`textures/mob_effect/{radiation,radx,radaway}.png`（旧图集 (18/90/126,198) 裁切）；
- 调用点迁移：菌丝、trinitite、ZIRNOX 碎片、RadAway/RadX 物品、碘丸、
  `HazmatRegistry` bonus provider；删除 `ServerTickEvents` 三个计时器与 `RadiationPotion`；
- 自检 22 → 26：效果存在/每秒 radBuf/豁免、radx、radaway、牛/村民转化（直接驱动）；
- 冒烟：新增 `/effect give hbm1201nuclear:radiation` 断言；移除依赖区块加载时序的
  RCON 转化用例（已并入自检）。

## 结果 / 证据

```
compileJava            BUILD SUCCESSFUL
dev_gate.sh            [dev-gate] PASS
dev_gate.sh --client   [dev-gate] PASS
smoke_hazard.sh        PASS（radiation checks=26；/effect 4.6 RAD/s）
```

## 遗留

- 沉降物方块的“牛奶不可解”特例（port 无该方块）；
- mutation 等其余旧药水未迁移；
- 手动 `/effect give` 会按原版默认显示粒子（源侧不显示）。
