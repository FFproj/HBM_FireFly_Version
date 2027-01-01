# 分析/418 — HBM: Hamster Reloaded 的蘑菇云方案（2026-11-15）

> 指令：「HBM: Hamster Reloaded 这个 mod 的方案呢」。
> **命名口径（用户 2026-11-15 确认）**：`Hbms Nuclear Tech - Hamster Reloaded - 1.12.2-1.6.4`
> 就是本项目的“社区版”（community edition）；本文即该社区版的蘑菇云方案。
> 需要先说明：上一份 `分析/417` 反编译的那份 jar 就是 Hamster Reloaded
> （`Hbms Nuclear Tech - Hamster Reloaded - 1.12.2-1.6.4.jar`），所以那套
> `EntityNukeCloudSmall` + `RenderSmallNukeMK4` 就是 Hamster Reloaded 的方案。
> 本文补充该 mod 特有的部分：每个弹用哪个云、配置开关、遗留/死代码、以及和 port 的对应关系。

---

## 1. 云的系统构成

Hamster Reloaded 1.12.2-1.6.4 的云只有一套主系统：

| 类 | 角色 |
|---|---|
| `EntityNukeCloudSmall` | 服务端云团生成器 + 同步字段（AGE/MAXAGE/SCALE/TYPE） |
| `EntityNukeCloudNoShroom` | 继承 `EntityNukeCloudSmall` 的空壳（默认半径 100），配合配置使用 |
| `RenderSmallNukeMK4` | 客户端渲染：蘑菇模型 + 11 段贴图 + billboard 云团 + 闪光 |
| `EntityNukeCloudBig` + `RenderBigNuke` | 旧一代“巨型云”（`NukeCloudHuge.obj` + `Ring/RingBig`），**本 build 没有任何炸弹调用**，属于遗留代码 |
| `EntityCloudFleija / Solinium / Tom` | 其它爆炸（Fleija/蔚蓝/陨石）的专用云 |
| `ParticleMukeCloud*`（`ParticleMukeCloudBF` 等） | MUKE 粒子云，小核弹/兼容路径使用 |

## 2. 每个弹用哪个云

| 炸弹 | 调用 | 位置 |
|---|---|---|
| Little Boy | `EntityNukeCloudSmall.statFac(world, x, y, z, boyRadius)` | **x, y, z（没有 +0.5）** |
| Fat Man | `statFac(..., manRadius)` 或 `NoShroom` | 配置决定 |
| Ivy Mike | `new EntityNukeCloudSmall(world, r)` 或 `NoShroom` | 配置决定 |
| Tsar | `new EntityNukeCloudSmall(world, r)` | 直接构造，不走 `statFac` |
| N² Mine | `new EntityNukeCloudSmall(world, r)` | 直接构造 |
| **Balefire** | `EntityNukeCloudSmall.statFacBale(world, x+0.5, **y+5**, z+0.5, 250)` | 野火专属：TYPE=1 + 绿色贴图组 + 云整体抬高 5 格 |

配置开关：

```java
GeneralConfig.enableNukeClouds        // 1.08_enableMushroomClouds，默认 true
// false 时 spawn EntityNukeCloudNoShroom，位置 y - 11
```

在这个 build 里 `NoShroom` 的子类本身没有额外逻辑，渲染器也没有区分它
（`doRender` 对两者都画 mushroom model），所以它实际效果≈“小一号的同一朵云”；
这个开关的设计意图是给低配/无蘑菇云模式用。

## 3. `EntityNukeCloudSmall` 的参数（HR 定制数值）

```java
cloudletLife = 50;                                  // 云团寿命 50 tick
maxAge = max(600, 0.25 * (radius + 16)^2);          // R=250 → 17 689 tick
sizeFactor = radius² / 15129;                       // 123 格为 1.0，用于缩放贴图阶段

// 每 tick：
cloudCount = age * 3;                               // age < 200 时生成
ring 半径   = age * 2;                              // 随机角度
cloudlet.y  = world.getHeight(x, z);                // 贴地！跟随地形
// 移除 age > cloudlet.age + 50 的云团
```

峰值存活约 `3 × Σ(age=150..200)` ≈ **2.7 万个**云团。
`TYPE = 1` 只影响渲染配色（绿色），不影响生成逻辑。

## 4. `RenderSmallNukeMK4` 的渲染顺序

1. **`mushWrapper`**：
   - `mush.obj` 的 `Ball`（伞盖）+ `Stem`（柱），`scale = SCALE × 5`；
   - `height = max(20 − 1000/(age − 13), 0)`，柱体/伞盖按 height 平移；
   - 上升用纹理矩阵平移：`raiseSpeed = 0.014 × 0.02^progress + 0.005`；
   - 先画普通贴图，再用 `_e` 发光贴图在满亮度（`OpenGlHelper` lightmap 240）叠一遍；
2. **`cloudletWrapper`**：所有云团一个 buffer，四顶点面向相机
   （`ActiveRenderInfo` 的 right/up），贴图 `particle_base.png`，
   `alpha = 1 − age/50`、`scale = 2.5·alpha + 2.5`；
   - 普通：`r=g=b=0.25+rand(0..0.25)`；
   - 野火：`r=b=0.25·alpha`，`g=alpha−brightness*0.5`；
3. **`flashWrapper`**：`age < 100` 时 250 个加色三角锥，强度 `t·e^-t·2.717`；
4. `ring_roller.obj` / `ring_thin.obj` 静态加载但**未调用**（死代码）。

贴图序列（11 段，按 `sizeFactor` 缩放阈值）：

```
age/sizeFactor < 100 → fireball_0/balefire_0
             < 140 → _1
             < 200 → _2
             < 300 → _3
             < 460 → _4
             < 720 → _5
             <1140 → _6
             <1820 → _7
             <2920 → _8
             <4700 → _9
             否则   → _10
```

## 5. 和我们 port 的三套云对比

| | 我们的 TOREX | 我们的 MUKE | Hamster Reloaded MK4 |
|---|---|---|---|
| 来源 | 1.7.10 后期 Torex | 1.7.10 小核弹粒子云 | MK4 谱系（HR 1.6.4） |
| 外形 | 动态 cloudlet 模拟 | 粒子 | 固定洋葱模型 + billboard 环 |
| 贴图 | 实时配色 | 粒子图集 | 11 段火球/野火序列 + 发光层 |
| 野火 | type 1 动态绿 | 无 | 专属 balefire 贴图组 + 绿色 billboard + y+5 |
| 闪光 | shock 云团 | 无 | 250 个锥形三角 |
| 开关 | `nuke.cloudStyle` | 同左 | `enableMushroomClouds` |
| 成本 | 最高 | 最低 | 中（2 次模型 + ≤2.7 万 billboard） |

## 6. 如果要搬进我们的 1.20.1

HR 这套的资产在本地 jar 内齐全（`mush.obj`、`ring_roller/thin.obj`、
`fireball_0..10` + lightmap、`balefire_0..10` + lightmap、`particle_base.png`）。

移植建议（新批次）：

1. 新增 `CloudStyle.MK4`（或 `HR`），`nuke.cloudStyle` 可选；
2. 服务端 `EntityNukeCloudMk4`：照抄 cloudlet 生成（`age*3`、`age*2` 环、`getHeight`、
   50 tick、TYPE 0/1）；
3. 客户端 `EntityRenderer`：
   - OBJ 用现有加载器（或新增 effect 模型加载器），`Ball`/`Stem` 分组；
   - 11 段贴图按 `sizeFactor` 切换，`_e` 发光层；
   - billboard 用 `Camera` 的 right/up 手工构造；
   - 闪光用 `Tesselator` 的 `addVertex` 画锥形三角；
4. 野火：TYPE=1 + `balefire_*` + `y+5`；
5. 配置 `nuke.mushroomCloud`（对应 `enableMushroomClouds`）。

工作量估计：一个实体 + 一个渲染器 + 资产导入，约 1 批。
