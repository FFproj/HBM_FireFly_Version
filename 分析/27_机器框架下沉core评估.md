# 27 机器框架/多方块渲染下沉 core 的评估

> 2026-10-22。用户提议：把机器注册基类和多方块渲染类放进 core，机器 mod 直接调用相关方法。本文评估可行性与推荐做法。

## 1. 结论

**方向可行，但不能把现在 `hbm1201machine` 里的类原样搬进 core。**  
现在的 `MachineBlock` / `MachineBlockEntity` / `MultiblockSliceLoader` 与**第一方内容数据**强耦合，直接搬会把 `MachineRegistry`、`MachinePorts`、`SliceManifests`、`MachineFootprints`、`hbm1201machine` 命名空间一起拖进 core，core 就不再是“引擎/契约”，而变成“第一方内容库”。

推荐做**分层抽取**：

1. 先把**稳定机器契约**抽到 core `api/machine`；
2. 再把**通用基类/注册辅助**抽到 core `common/machine`（或独立 `hbm1201machineapi` 模块）；
3. 最后把**通用多方块渲染**抽到 core `client/machine`，用参数注入命名空间/manifest；
4. 第一方内容数据（`MachineRegistry`、`MachinePorts`、`SliceManifests`、`MachineFootprints`、`MachineBounding`、`MachineBoxes`）留在 `hbm1201machine`，**不进 core**。

## 2. 现状耦合（为什么不能直接搬）

### `MachineBlock`

当前构造器 `MachineBlock(MachineDef def)` 里直接读取：

- `MachineFootprints.footprint(def.name())`
- `SliceManifests.CELLS.containsKey(def.name())`
- `SliceMultiblock.cellShape(def.name(), ...)`
- `MachineBounding.isWhole(name)` / `MachineBounding.whole(name)`
- `MachineBoxes.box(name)`
- `ModBlocks.MACHINE_PART` / `ModBlockEntities.MACHINE`
- `MachinePorts` / `MachineBehaviors` / `FluidTankBehavior` 等第一方行为

也就是说，`MachineBlock` 不是“通用基类”，而是**第一方 135 台机器的内容驱动实现**。

### `MachineBlockEntity`

- 构造器硬编码 `ModBlockEntities.MACHINE`；
- 直接读 `MachineDef`、`MachinePorts`、`SliceManifests`、`MachineFootprints`；
- 行为来自 `MachineBehaviors` 静态表。

### 多方块渲染

- `MultiblockSliceLoader.read` 硬编码 `hbm1201machine` 命名空间、`SliceManifests.RENDER`、`models/machines/slices/<machine>`、`shared.mtl`；
- `MultiblockSliceBakedModel` 引用 `SlicedMachinePartBlockEntity.OFFSET`（第一方 BE 的 ModelData 例外，D15）。

这些都不能成为第三方 addon 的稳定契约。

## 3. 目标分层

### 3.1 core `api/machine`（稳定契约，无 client）

```java
public interface MachineDefinition {
    String id();                 // addon 自己的注册 id，不带命名空间或带完整 RL
    MachineRole role();
    long energyCapacity();
    long energyRate();
    @Nullable List<BlockPos> ports();
    @Nullable SliceManifest sliceManifest(); // 通用 cell/geometry 描述
    // 可选：流体类型、GUI 工厂等
}

public enum MachineRole { PASSIVE, SOURCE, CONSUMER, STORAGE }

public interface MachineBehavior {
    void serverTick(AbstractMachineBlockEntity be);
    default void clientTick(AbstractMachineBlockEntity be) {}
    default IFluidHandler fluidHandler() { return null; }
    default IItemHandler itemHandler() { return null; }
    default boolean hasMenu() { return false; }
    // save/load/createMenu...
}

public interface MachineDefinitionRegistry {
    void register(MachineDefinition def, Supplier<? extends MachineBehavior> behavior);
}
```

> 具体方法可按现有 `MachineDef`/`MachineBehavior` 收敛；关键是不再依赖静态 `MachineRegistry`。

### 3.2 core `common/machine`（通用实现，双端）

- `AbstractMachineBlock`：构造器接收 `MachineDefinition` + 已注册的 `BlockEntityType` + 可选 render/manifest；不再 `new MachineDef` / 查静态表。
- `AbstractMachineBlockEntity`：构造器接收 `BlockEntityType`、`MachineDefinition`、behavior factory；不硬编码 `ModBlockEntities.MACHINE`。
- `MachineBehaviorRegistry`（实例或静态注册表，带重复 id 校验）：addon 在 `FMLCommonSetupEvent` 注册自己的行为。
- `SliceMultiblock` 的通用部分（按 manifest 放置/拆除 part）移入 core，**数据由调用方传入**。
- `MachinePorts` 只是数据，不是框架；core 可提供 `MachinePort`/`MachinePortProvider` 契约。

### 3.3 core `client/machine`（仅客户端）

- `MultiblockSliceGeometry` / `MultiblockSliceBakedModel` / `MultiblockSliceLoader` 移到 core client；
- loader 参数化：
  ```json
  { "loader": "hbm1201core:slice",
    "namespace": "myaddon",
    "machine": "my_machine",
    "slices": "models/machines/slices/my_machine",
    "mtl": "myaddon:models/machines/slices/my_machine/shared.mtl" }
  ```
  或由 `MachineDefinition.renderManifest()` 提供；
- 不再 import `hbm1201machine` 的 `SliceManifests` / `SlicedMachinePartBlockEntity`；offset/ModelData 通过 core 的通用 part BE 接口读取；
- addon 在 client setup 里注册自己的 geometry loader 或复用 core loader；
- core `common` 不 import `client`。

### 3.4 留在 `hbm1201machine`

- `MachineRegistry`（第一方 135 台定义列表）；
- `MachinePorts`（生成数据）；
- `SliceManifests`（生成数据）；
- `MachineFootprints`/`MachineBounding`/`MachineBoxes`/`ShapeRotations` 中第一方专用部分；
- 第一方 `ModBlocks/ModItems/ModBlockEntities/ModCreativeTabs`；
- 第一方具体 behaviors、GUI、资源。

## 4. 两种落点选择

### A. 全部进 core（用户提议）

- 优点：addon 只依赖一个 jar；注册/渲染/基类都在 core。
- 缺点：core 体积和职责膨胀；client 渲染类进 core；core 版本一升级，所有 addon 都要跟；通用 loader 容易被第一方需求带偏。
- 适用：addon 生态较小、希望“一个 core 全包”。

### B. 独立 `hbm1201machineapi` 模块

- `hbm1201core`：能量/流体/网络/材料等引擎契约；
- `hbm1201machineapi`：机器定义/基类/行为注册/多方块渲染；
- `hbm1201machine`：第一方机器内容，依赖 core + machineapi；
- addon：Tier 1 依赖 core；Tier 2 依赖 core + machineapi。
- 优点：职责清晰；core 保持轻量；渲染框架可独立演进；addon 不必拖入第一方机器内容。
- 缺点：多一个模块/deobf 链/发布物；构建链更长。
- **推荐**：如果 addon 是长期方向，B 更干净；如果只是少量扩展，A 的受控子包也可接受。

## 5. 迁移步骤（推荐顺序）

### 阶段 1：契约与注册（不改行为）
- 新增 `api/machine/{MachineDefinition,MachineRole,MachineBehavior,MachineBehaviorRegistry,MachinePort}`。
- `MachineBehaviors` 增加 `register(String, Supplier<MachineBehavior>)`，保留现有静态表作为第一方注册。
- 第一方 `MachineDef` 实现 `MachineDefinition`（或改成 record 实现接口）。
- 不改 `MachineBlock`/渲染。

### 阶段 2：基类去内容化
- `MachineBlock` 构造器改为 `MachineBlock(MachineDefinition def, BlockEntityType<?> type, @Nullable MultiblockSpec spec)`；把 `MachineFootprints/SliceManifests/MachineBounding/MachineBoxes` 的查询移到 `MultiblockSpec`/`MachineDefinition`。
- `MachineBlockEntity` 构造器改为接收 `BlockEntityType` + `MachineDefinition` + behavior factory。
- `SliceMultiblock` 通用化（manifest 参数）。
- 第一方 `MachineRegistry` 构造 `MachineDefinition` 列表并注册行为。

### 阶段 3：渲染下沉
- `MultiblockSliceLoader` 参数化 namespace/machine/manifest/MTL；
- 把 `MultiblockSliceBakedModel/Geometry` 移到 core client 或 machineapi client；
- `SlicedMachinePartBlockEntity.OFFSET` 改为 core 通用接口/ModelData key；
- addon 注册自己的模型/loader。

### 阶段 4：addon 模板与验收
- 模板 addon：core-only FE 机器 + 一个 Tier 2 机器（复用基类/多方块）；
- 专用服务器启动（无 client 类加载）；
- 客户端模型/旋转/碰撞；
- 版本区间/API_VERSION。

## 6. 风险与约束

- **端侧隔离**：渲染类只能在 `client` 包；`common` 不 import client。core 的 `client` 类不会被专用服务器加载，但必须确保没有 common 引用。
- **ModelData 例外（D15）**：当前 `SlicedMachinePartBlockEntity` 引用 Forge client ModelData；下沉时要设计通用 offset 接口，不能把第一方 BE 类型写进 core。
- **命名空间**：loader/模型/贴图不能硬编码 `hbm1201machine`；addon 用自己 modid。
- **注册顺序**：行为注册在 `FMLCommonSetupEvent`；模型 loader 在 `ModelEvent.RegisterGeometryLoaders`；不要用静态初始化顺序互相依赖。
- **API 稳定性**：`MachineDefinition`/`MachineBehavior` 一旦发布，改动要兼容；基类实现可迭代。
- **构建复杂度**：独立模块会增加 deobf/publish 链；若走 B，要更新构建脚本/发布/版本区间。
- **不要**把第一方 `MachineRegistry`/`MachinePorts`/`SliceManifests` 放进 core；它们是内容数据，不是 API。

## 7. 建议

- **现在不做大迁移**：P4 内容优先；先把 `api/machine` 契约和 `MachineBehaviors.register` 补上（阶段 1），成本低、对 addon 立刻有用。
- 等第一个 Tier 2 addon 立项时，再做阶段 2/3；如果 addon 数量预期多，直接采用 **B 独立 `hbm1201machineapi`**，而不是把渲染/基类全塞 core。
- 如果坚持 A（全进 core），也必须遵守 §3 的分层：`api/machine` + `common/machine` + `client/machine`，内容数据留在 machine。

## 8. 执行顺序：seam-first，再 P4（D24）

从维护/稳定角度，**不是“全下沉 vs P4”二选一**，而是：

1. **先做阶段 1 的接缝（小批次、加法式）**：
   - `MachineBehaviors.register(String, Supplier<MachineBehavior>)` + 重复 id 校验；
   - `api/machine/MachineDefinition` 最小契约，第一方 `MachineDef` 实现；
   - `Hbm1201core.API_VERSION` / 允许清单；
   - **不移动** `MachineBlock`/`MachineBlockEntity`/渲染类。
2. **再推 P4 首批机器**，新机器直接走注册接缝，不再往静态表里加行。
3. **P4 首批之后**，用真实机器需求校准契约，再做阶段 2/3（基类/渲染下沉，或独立 `hbm1201machineapi`）。

理由：

- 全下沉的爆炸半径是 135 台机器 + 几何/渲染 + 注册链，P4 前做会显著增加回归风险，且没有 addon 消费者验证 API。
- 完全不做接缝直接 P4，会让新机器继续写死静态表，未来迁移成本更高。
- 阶段 1 是加法式改动、不改行为，能把“未来要搬的东西”先固定成接口，P4 新代码不再扩大债务。
