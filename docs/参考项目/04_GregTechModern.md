# GregTech CEu Modern：机器模型与数据化动态渲染

- 仓库：`GregTechCEu/GregTech-Modern`，分支 `1.20.1`
- 许可：LGPL-3.0
- 抓取文件：`hbm_work/tmp/refs/src/gt/`

## 解决的同类问题

GT 有上千台机器、几十种覆盖板（cover）、多方块与"动态渲染部件"。
它不能靠每台一个 BER，否则注册与维护成本爆炸。核心答案是：
**机器壳 = 一个全能的 `BakedModel`；动态部件 = 可注册的 renderer id，写进机器定义。**

## 关键机制

### 1. 机器壳：`MachineModel extends BaseBakedModel`

`client/model/machine/MachineModel.java`：

- 构造时持有 `MachineDefinition`、纹理重映射表（`TEXTURE_REMAPS`）、overlay 精灵（管道/流体输出/物品输出）；
- `getModelData(...)`（第 172 行）从方块实体取机器状态（贴图、active、多部件、cover…）；
- `getQuads(...)`（第 238 行）在**烘焙期**把以下内容拼成一个列表：
  - 底模 quads；
  - 输出口 overlay（`StaticFaceBakery.bakeFace(OUTPUT_OVERLAY, side, sprite)`，第 272-290 行）；
  - cover（`ICoverableRenderer`）；
  - `multiPart` 与 `modelsByState` 的变体模型；
- `getRenderTypes(...)`（第 211-234 行）把各来源的 `ChunkRenderTypeSet` 求并集。

要点：**没有 BER**。所有静态壳都进 chunk mesh，随方块状态自动重建。

### 2. 渲染状态：`MachineRenderState extends StateHolder<MachineDefinition, MachineRenderState>`

`client/model/machine/MachineRenderState.java`：

- 渲染状态被建模成"**方块状态**"：owner = `MachineDefinition`，值 = `Property<?> → Comparable<?>` 的不可变表；
- 带 `Codec`（`GTRegistries.MACHINES.codec()` + `defaultRenderState`），所以可以序列化/放进模型 JSON。

这是很值得注意的一招：**机器的视觉变体用 Property 表达**，而不是靠 `instanceof` 分支。

### 3. 动态部件：`DynamicRender` + `DynamicRenderManager`

`client/renderer/machine/DynamicRender.java`：

```java
public abstract class DynamicRender<T extends IMachineFeature, S extends DynamicRender<T, S>>
        implements Comparable<DynamicRender<T, S>>, IMachineRendererModel<T> {
    public static final Codec<DynamicRender<?, ?>> CODEC = DynamicRenderManager.TYPE_CODEC
            .dispatchStable(DynamicRender::getType, DynamicRenderType::codec);
    ...
    @Override public boolean isBlockEntityRenderer() { return true; }
}
```

`DynamicRenderManager`：

- `BiMap<ResourceLocation, DynamicRenderType<?, ?>>`，`register(id, type)`，重复 id 直接抛异常；
- `MODEL_ID_FORMATTER = "/block/machine/%s/dynamic_render/%s"` —— 每个动态渲染器的模型 id 由机器 + 类型拼出；
- `DynamicRender` 是 `Codec` 的，意味着**可以在机器定义/模型 JSON 里声明**，而不是代码 switch。

## 可借鉴

1. **"渲染状态 = 属性表"**：我们的 `MachineRenderSpec` 是代码构建的不可变描述，但没有"状态属性 → 变体"这一层。
   对 active/facing/tier 这类变体，用 Property 表比逐类写 BER 更可维护。
2. **renderer id 注册代替 switch**：GT 用 `ResourceLocation` 注册动态渲染器、JSON 引用；
   我们 `MachineRenderSpec` 已有 `renderer` 字段，可把它定义成"注册 id"，避免在 `MachineBerRenderer` 里写 if/else。
3. **overlay 在烘焙期拼**：输出口/管道口 overlay 是纯静态几何，GT 直接 `bakeFace` 进 quads，不另开 BER；
   我们的机器端口 overlay 若还在 BER，可以照这个改。
4. **`getRenderTypes` 求并集**：一个模型可以同时有不透明和透明部分，用 `ChunkRenderTypeSet.union` 声明。

## 不可借鉴

- `GTRegistries`/`Registration` 框架（上千台机器需要，我们 149 台已有 descriptor + 生成器）；
- Lombok（`@Getter/@Setter`）——我方代码风格不引入；
- GT 的 cover/多方块抽象（与 HBM 的多方块模型不同）。

## 对我方的落点

| 我方对象 | 建议 |
|---|---|
| `MachineRenderSpec.backend` | 增加 `renderer` id 语义：descriptor 引用已注册渲染器，`MachineBerRenderer` 只做分发 |
| 端口 overlay（`PortOverlayRenderer`） | 评估能否在烘焙期拼进静态模型，减少一个 BER |
| 机器变体（active/facing） | 优先用 blockstate/ModelData 表达；只有真正动态的才进 BER |

## 证据

- `MachineModel.java:62,172-234,238-290`
- `MachineRenderState.java:9-27`
- `DynamicRender.java:13-33`、`DynamicRenderManager.java:12-33`
