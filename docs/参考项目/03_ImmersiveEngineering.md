# Immersive Engineering：OBJ 模型 loader 与多方块

- 仓库：`BluSunrize/ImmersiveEngineering`，分支 `1.20.1`
- 许可：**Blu's License of Common Sense**（非 OSI 开源），见下
- 抓取文件：`hbm_work/tmp/refs/src/ie/`

## 许可（先看这个，决定能抄多少）

`LICENSE`（3,025 B）原文要点：

- **可以**：读代码、借鉴、把**片段**用在自己项目并署名；fork 修改；提 PR；写附属 mod；
- **不可以**：声称代码属于自己；**未经许可再分发本项目**（源码或编译产物）；不署名地复制**大段**代码（类、复杂方法）；商业化（售卖、付费墙）；
- **必须**：用了非 API 的代码，衍生项目**必须开源可见**；复制处署名；
- **资产**：始终署名原作者，**复制资产前必须取得许可**。

对我方（GPL-3.0）：**只读思路，不复制代码与资产**。这与 AE2/GT 的 LGPL 完全不同，别混用。

## 解决的同类问题

1. 如何把 1.7 时代的 OBJ 模型带进 1.20.1 的 baked model 体系，并允许**按方块状态变化**；
2. 多方块（结构 + 主/从方块 + 预览）怎么组织。

## 关键机制

### OBJ loader：`ie_obj`

`IEOBJLoader implements IGeometryLoader<IEOBJModel>`（第 38 行），读取 JSON 的四个键：

| 键 | 作用 |
|---|---|
| `model` | OBJ 路径（相对路径按模型位置解析） |
| `callbacks` | 注册的 `IEOBJCallback`，在**烘焙期**按方块状态改模型（例如选择可见部件、换材质） |
| `dynamic` | 标记该模型需要每帧重建（走 BER 路径） |
| `layers` | 多 `RenderType` 层（例如 cutout + translucent） |

OBJ 解析用 `modelsplitter`：`OBJModel.readFromStream(...).quadify().recomputeZeroNormals()`（第 52-55 行）。
`quadify()` 把多边形拆成 quad，`recomputeZeroNormals()` 修掉导出工具留下的零法线。

### 连接模型缓存

`RenderCacheKey`（`client/models/connection/RenderCacheKey.java`）是 `record(BlockState, ModelState, RenderType, List<Object> additionalProperties)`，
注释特别提醒：**不要用数组/可变参数**，否则 record 的 `equals` 退化成 `Object[]::equals`，缓存永远不命中。

### 多方块

`IETemplateMultiblock extends TemplateMultiblock`（第 47 行）：

- 结构来自 NBT 模板（`StructureTemplate`），构造时给 `masterFromOrigin`/`triggerFromOrigin`/`size`；
- 放置时 `replaceStructureBlock` 把每个结构格替换成带 `MULTIBLOCKSLAVE` 属性的同一方块，
  master 与 slave 都是同一个 `BlockEntity` 类型（`IMultiblockBE`），靠属性区分；
- 与我们的 `RbmkStructurePartBlock`（39 个 INVISIBLE 结构格、无 BE）是两种思路：
  IE 让结构格**有实体**、能承载逻辑；我们让结构格**无实体**、只做占位。

## 可借鉴

1. **loader 的 JSON 选项设计**：`callbacks`/`dynamic`/`layers` 三个开关，正好覆盖"按状态变体 / 每帧重建 / 多层透明"。
   我们的 `static_machine` 已有 `mode`/`render_type`/`automatic_culling`，可以补"每帧重建"的显式标记。
2. **缓存键的坑**：record 里放数组会让 equals 失效——我们写 `(FACING, 状态位)` 缓存键时要避开。
3. **`recomputeZeroNormals`**：我们自己解析 OBJ 时也要处理零法线（否则光照全黑/全亮）。
4. **多方块主/从结构**：IE 的 slave 承载逻辑，适合"每格都要 tick/存储"的机器；我们的 RBMK 结构格无 BE，
   适合"整台共用一个 BE"的展示型多方块。选型时按"每格是否需要独立状态"决定。

## 不可借鉴

- 代码与资产（许可）；
- `modelsplitter` 依赖（额外库，我们已有自己的 OBJ 解析）。

## 对我方的落点

| 我方对象 | 建议 |
|---|---|
| `StaticMachineLoader` | 增加 `dynamic`（每帧重建）与 `layers`（多 RenderType）两个显式选项；保持 `authored file wins` |
| `MultiblockSliceBakedModel` 缓存键 | 检查是否用了数组当键（record/Map key） |
| 多方块选型 | 展示型（RBMK 控制台/起重机）继续"无 BE 结构格"；需要每格逻辑的再考虑 IE 式 slave BE |

## 证据

- `IEOBJLoader.java:38-79`
- `IEOBJModel.java:1-40`
- `RenderCacheKey.java:14-31`
- `IETemplateMultiblock.java:47-90`
