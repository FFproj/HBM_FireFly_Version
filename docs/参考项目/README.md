# 参考项目知识库

> 用途：长期积累"别的 mod 怎么解决同类问题"，每个条目都要落到**我方的具体决策**上。
> 与 `分析/682`（社区版 NTM-Continuum 深挖）、`分析/社区版借鉴/`（落地方案）并列：
> 682 是单一项目，这里是跨项目横向知识。
> 素材位置：`hbm_work/tmp/refs/`（文件树 + 抓取的关键源文件，临时目录，不入库）。

## 索引

| 文件 | 项目 | 许可 | 一句话 |
|---|---|---|---|
| `01_AE2_线缆总线.md` | Applied Energistics 2 | LGPL-3.0 | 线缆用 `IDynamicBakedModel` + `ModelData` + 四元组缓存进 chunk mesh，TESR 只画动态部件 |
| `02_Mekanism_发射器.md` | Mekanism | MIT | 外壳 `BakedModelWrapper` + 连接状态缓存；BER 只画"内容物"，内容模型也有二次缓存 |
| `03_ImmersiveEngineering.md` | Immersive Engineering | Blu's License（非开源） | `IGeometryLoader` 把 OBJ 变成可配置 baked model（model/callbacks/dynamic/layers）；多方块模板 |
| `04_GregTechModern.md` | GregTech CEu Modern | LGPL-3.0 | 机器壳是 `BakedModel`（overlay/cover/多状态全在烘焙期拼），动态部件用可注册的 `DynamicRender` id |
| `05_Create_Flywheel.md` | Create + Flywheel | 代码 MIT / 资产 ARR | 实例化的工程化实现；我们只取"静态壳 vs 动态视觉"的边界，不引入依赖 |
| `_模板.md` | — | — | 新增项目时照这个填 |

## 横向结论：成熟 mod 的"三层渲染"

五个项目（含 `分析/682` 的 NTM-Continuum）收敛到同一个结构：

```
① 静态壳  → BakedModel + ModelData → 进 chunk mesh（免费获得区块剔除、世界光照、Sodium 兼容）
② 变体    → 用 ModelData/RenderState 当缓存键，同一状态只烘焙一次
③ 动态内容 → BER/TESR 只画会变的部分（流体、物品、动画、文字）
```

| 项目 | ① 静态壳 | ② 变体缓存键 | ③ 动态 |
|---|---|---|---|
| AE2 | `CableBusBakedModel`（`IDynamicBakedModel`） | `CableBusRenderState`（连接/频道/ facade） | `CableBusTESR` 只画 `requireDynamicRender()` 的部件 |
| Mekanism | `TransmitterBakedModel`（`BakedModelWrapper`） | `SidedConnection`（方向+连接类型+图标状态） | `RenderTransmitterBase` 画内容物 |
| GTCEu | `MachineModel`（`BaseBakedModel`） | `MachineRenderState`（定义+属性表） | `DynamicRender` 注册类型 |
| IE | `IEOBJModel`（OBJ→baked） | `RenderCacheKey`（state+transform+layer+附加） | callback/`dynamic` 标记 |
| NTM-Continuum | `GemPart` / `Disguises` | `Gem.State` | `submitUndeclared` |

**我方现状**（`docs/STATIC_MACHINE_LOADER.md`、`分析/122`、`分析/683`）：① 已有 `static_machine`（129 台机器迁移）
与全部网络方块（电缆/流体管/物品管/传送带）的 multipart/variants 烘焙；③ 已有 `MachineBerRenderer` + 15 个 controller。
**缺口在 ② 的 BER 侧**：走进 BER 的模型（RBMK 控制台、聚变/ICF/DFC 壳体）没有"按状态缓存几何"这一层，仍是每帧提交。
注意：原版 chunk 烘焙本身就带状态缓存，所以网络方块**不需要**补这一层（见 `分析/683`）。

## 许可矩阵（决定"能抄多少"）

| 项目 | 代码 | 资产 | 我方（GPL-3.0）能做什么 |
|---|---|---|---|
| AE2 | LGPL-3.0 | LGPL-3.0（一般） | 可复制，需保留版权/许可、整体仍 GPL、提供源码 |
| Mekanism | MIT | MIT | 可复制，保留版权声明 |
| GregTech CEu | LGPL-3.0 | LGPL-3.0 | 同 AE2 |
| Create | MIT（`LICENSE.md` 明确） | **All Rights Reserved** | 代码可复制；**资产不可** |
| Immersive Engineering | Blu's License of Common Sense | 需授权 | 可"借用片段并署名"，大段复制须署名，衍生项目须开源、不得再分发本项目、不得商业化；**资产必须先取得许可** |

> 结论：AE2 / Mek / GT 可以放心参考甚至复制；Create 只能看代码；IE 只读思路、不复制代码与资产。

## 落到我方决策

1. **电缆/管道**：已于 2026-11-27 审计（`分析/683`）——`CableBlock`/`FluidPipeBlock`/`ItemPipeBlock`/`ConveyorBlock`
   全部 `RenderShape.MODEL` + multipart/variants，**没有任何 BER**，已符合 AE2/Mek 的结论，**不需要改造**。
2. **机器动态部件**：GT 的 `DynamicRender` 用 **ResourceLocation 注册 + JSON 声明**，而不是硬编码 switch；
   我们的 `MachineRenderSpec` 已经有 `renderer` 字段，可对齐成"descriptor 引用 renderer id"。
3. **变体缓存**：AE2 的 `LoadingCache` 用 **quad 数上限（5000）** 当权重，防止缓存吃内存；
   Mek 用 `SidedConnection` 记录当键。我们的静态模型可按 `(FACING, 状态位)` 缓存 baked quads。
4. **透明/玻璃层**：Mek 用 `getRenderTypes` 返回 `CUTOUT` 或 `FULL`，并单独缓存 `glassParts`；
   对应我方罐体/玻璃机器方块。
5. **多方块**：IE 的 `TemplateMultiblock` + master/dummy BE 结构，与我们 `RbmkStructurePartBlock` 思路一致，
   差别在 IE 用 NBT 结构模板 + 统一逻辑容器；不需要改。

## 不借鉴

- Create 的资产（ARR）；
- IE 的代码大段复制（许可限制）；
- GT 的 `GTRegistries`/Registration 框架（我们已经用 descriptor + 生成器）；
- 任何项目的"每格一个 BER + 每帧重建 quads"写法（AE2/Mek/GT 都不这么做）。

## 如何新增条目

复制 `_模板.md`，填：基本信息 / 解决的同类问题 / 关键机制（类+路径+行为）/ 可借鉴 / 不可借鉴 / 对我方落点 / 证据。
命名 `NN_项目_主题.md`，并在上面的索引表加一行。
