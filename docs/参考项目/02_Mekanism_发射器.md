# Mekanism：发射器（Transmitter）外壳 + 内容物

- 仓库：`mekanism/Mekanism`，分支 `1.20.x`
- 许可：MIT
- 抓取文件：`hbm_work/tmp/refs/src/mek/`

## 解决的同类问题

发射器（通用线缆、管道、物流管道）同样有连接状态与颜色，但**壳里还有东西**：
流体管里流着流体、物流管里跑着物品、线缆里有能量流动动画。
Mekanism 的切法是：**壳走 baked model，内容物走 BER**。

## 关键机制

| 机制 | 位置 | 行为 |
|---|---|---|
| 外壳 baked model | `TransmitterBakedModel extends BakedModelWrapper<BakedModel>`（第 46 行） | 包装底模，按连接状态追加 quads |
| 外壳缓存（不透明） | `internalPartsCache`（第 57 行） | `LoadingCache<SidedConnection, List<BakedQuad>>` |
| 外壳缓存（玻璃） | `glassPartsCache`（第 59 行） | 同样的键，独立缓存；透明材质单独一套 quads |
| 总缓存 | `cache`（第 62 行） | `TransmitterDataKey` → quads，命中后直接返回 |
| 透明层选择 | `getQuads` 第 108 行 | `renderType == RenderType.translucent()` 时才返回玻璃壳 |
| 渲染层声明 | `getRenderTypes` 第 120-121 行 | 无玻璃 → `CUTOUT`；有玻璃 → `FULL` |
| 内容物 | `RenderTransmitterBase`（BER） | 打开 `transmitter_contents.obj`，按可见部件 + 图标精灵烘焙 |
| 内容物缓存 | `contentModelCache` + `onStitch` | 键 = `(visible groups, icon sprite)`；贴图缝合后清空 |
| 法线技巧 | `getBakedQuads` | 把内容物法线统一设为归一化的 `(1,1,1)`，避免方向性明暗 |

## 可借鉴

1. **"壳 / 内容物"两分**：壳是静态的，烘焙进 chunk；内容是动态的，BER 画。这正是我们 `RBMK` 与储罐类需要的切法。
2. **玻璃层单独缓存 + `getRenderTypes` 按需声明**：我方玻璃/罐体机器可以用同一招，避免把透明面混进不透明批次。
3. **内容物模型也要缓存**：键是"可见部件集合 + 贴图"，贴图缝合（资源重载）时清空。我方 `PanelObj` 目前没有重载清空（见 `分析/682` §4.4）。
4. **法线统一 `(1,1,1)` 归一化**：内容物（流体面）不想要方向性明暗时，这是最省的做法。

## 不可借鉴

- Mekanism 的 `MekanismTileEntityRenderer` 继承体系（绑定它自己的配置/模型缓存），我们已有 `MachineBerRenderer`；
- 它的 `ModelBakerImpl` 手工烘焙路径依赖内部 API，1.20.1 Forge 上可用但脆弱，非必要不用。

## 对我方的落点

| 我方对象 | 建议 |
|---|---|
| 储罐/流体机器（`RenderDynamicTank` 对应的我方实现） | 壳进 `static_machine`，液面/内容物走 BER，并缓存内容物 quads |
| 玻璃罩机器（离心机/结晶器等的玻璃部件） | 玻璃组单独一个 `RenderType`，`getRenderTypes` 里声明 `translucent` |
| `PanelObj` 缓存 | 补 `clearCache()` 并挂 `RegisterClientReloadListenersEvent` |

## 证据

- `TransmitterBakedModel.java:46,57-62,95-121,141-171`
- `RenderTransmitterBase.java:52-72`（内容物模型与缓存）、`onStitch`
- `RenderUniversalCable.java`（能量流动画：内容物层）
