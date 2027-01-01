# CMD-2026-11-15-448 Hamster Reloaded 蘑菇云方案

- 日期：2026-11-15
- 状态：✅ 分析完成（未改代码）
- 关联：`分析/418`（本批）、`分析/417`（1.12.2 MK4 云）

## 指令

> HBM: Hamster Reloaded这个mod的方案呢

## 我的理解

上一批分析的 1.12.2 jar 就是 Hamster Reloaded；用户想确认/展开这个 mod
自己的蘑菇云方案（每个弹用哪套云、配置、遗留代码）。

## 数据来源

`C:/Users/Administrator/curseforge/minecraft/Instances/hbm112/mods/Hbms Nuclear Tech - Hamster Reloaded - 1.12.2-1.6.4.jar`
（ForgeFlower 反编译）。

## 结论

- 主系统：`EntityNukeCloudSmall`（cloudlet 生成，`age*3`/环半径 `age*2`/跟随地形/
  50 tick 生命/TYPE 0=普通、1=野火）+ `RenderSmallNukeMK4`（`mush.obj` Ball/Stem、
  11 段 fireball/balefire 贴图 + `_e` 发光层、billboard 云团、250 锥形闪光）；
- 弹种调用：Boy `statFac`（x,y,z 无 +0.5）、Man/Mike `statFac` 或 `NoShroom`、
  Tsar/N2 直接 `new`、**Balefire `statFacBale`（TYPE 1 + y+5 + 250）**；
- 配置 `GeneralConfig.enableNukeClouds`（`1.08_enableMushroomClouds`，默认 true），
  关闭时生成 `EntityNukeCloudNoShroom`（y−11），本 build 渲染相同；
- `EntityNukeCloudBig` + `RenderBigNuke`（NukeCloudHuge.obj/Ring/RingBig）是遗留死代码；
  `ring_roller/ring_thin` 也加载未用；
- 另有 Fleija/Solinium/Tom 专用云与 MUKE 粒子云。

## 实际动作

- 写 `分析/418`（系统构成、弹种表、参数、渲染顺序、与 TOREX/MUKE 对比、移植步骤）；
- 未改代码。

## 遗留 / 下一步

- 若要“最像老版”的云：新增 `CloudStyle.MK4`，按分析/418 §6 移植；
- 资产可从本地 HR jar 提取；
- 需要用户确认是否要我在下一批实现。
