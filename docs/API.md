# FireFlyTechCore API 允许清单（D22/D24）

> 2026-11-18 修订。扩展 mod 的稳定依赖面。
> mod id / 发布名：`fireflytechcore` / `FireFlyTechCore`；maven：`com.fireflytech:fireflytechcore`。
> Java 包：`com.fireflytech.core`（主类 `com.fireflytech.core.FireFlyTechCore`）。
> `API_VERSION = 2`（`FireFlyTechCore.API_VERSION`）。
> 规则：扩展 mod 只依赖本清单；清单外视为内部实现，随 core 版本变动不保证兼容。
> 本文以**代码为准**；与旧文档冲突时以本清单为准。
>
> API 2（2026-11-18）：`ExplosionSpec` 增加 `shape/craterDepth/falloutField/falloutRain`
> 字段与 `save/load`；`ExplosionType.FLEIJA` 删除；新增 `BlastShape`/`BlastJob`/
> `ExplosionContext`/`IBlastImmune`/`IBlastConversion`；`IExplosionCallback` 增加
> `beforeExplosion`/`onBlastFinished`（`afterExplosion` 仍是唯一抽象方法）。
> 用 builder 构造 spec 的源码不受影响；直接调用旧构造器的代码需要重编。

## 可以依赖（稳定）

### core `api/**`

- `api.energy`：`HbmEnergyStorage`、`EnergyStorage64`、`SimpleEnergyStorage`、
  `SidedEnergyStorage`、`EnergyPriority`、`CableTier`、`EnergyUtils`
- `api.fluid`：`HbmFluidStorage`、`HbmFluidTank`（含 `Mode`）、`FluidHandlers`、
  `FluidIds`、`FluidTags`、`FluidTier`、`FluidPriority`、`FluidPortRole`、
  `FluidPortRoleProvider`、`FluidPortConfig`、`FluidSideMode`、`FluidSideView`、
  `SidedFluidHandler`、`FilteredFluidHandler`、`InternalFluidHandler`、`FluidFilter`、
  `FluidUtils`
- `api.network`：`NodeKind`、`NetworkKey`、`NodeNetwork`、`ItemEndpoint`
- `api.machine`：`MachineDefinition`、`SimpleMachineDefinition`、`MachineRole`、
  `MachineBehavior`、`MachineHost`、`MachineShapeProvider`、`SidedItemHandler`
- `api.machine`（Machine Kit）：`MachineKit`、`MachineSpec`、`MachineHandle`
- `api.machine`（每面连接性）：`MachineCapability`、`MachineFaceSpec`、`MachineFaceAuthority`
- `api.machine`（运行时每面配置）：`MachineIoMode`、`MachineFaceConfig`
- `api.machine`（声明式 GUI）：`MachineGuiSpec`、`SlotSpec`、`SlotKind`、`TankSpec`、
  `TankRole`、`BarSpec`、`BarDirection`、`ButtonSpec`、`ButtonStyle`、
  `MachineGuiStateSource`、`MachineGuiButtonHandler`、`MachineMenuFactory`、
  `MachineStatus`、`MachineStatusLine`、`StatusLineProvider`
- `api.machine`（升级）：`UpgradeItem`、`UpgradeType`
- `api.material`：`Material`、`MaterialProps`、`MaterialStack`、`MaterialShape`、
  `MaterialItems`、`MaterialItemProvider`、`MoltenMaterial`、`MoltenMaterials`、
  `CrucibleUtil`、`ICrucibleAcceptor`
- `api.foundry`：`FoundryBase`、`FoundryCastingBase`、`FoundryNetwork`、
  `FoundryNetworkProvider`、`FoundryNode`
- `api.heat`：`IHeatSource`
- `api.hazard`：
  - 物品危害：`HazardType`、`HazardData`、`HazardEntry`、`HazardModifier`、
    `HazardProvider`、`HazardSink`、`HazardRegistry`
  - 防化：`HazmatRegistry`（`BonusProvider`）
  - 防护：`ProtectionClass`、`ProtectionRegistry`（旧 `ArmorRegistry`：物品/tag →
    防护等级，只查头盔；`GasMask` 由注册表原生识别，`FilterProvider` 供非物品型面具接入
    滤芯与黑名单）、`GasMask`
- `api.explosion`：`ExplosionEngine`（core 默认安装；`detonate/detonateScheduled`、
  `addCallback`、`installMaterials`、`addAftermath`、`registerShape`、`shape`、
  `resolveShape`、`prepare`、`notifyFinished`、`isInstalled`）、`ExplosionSpec`、
  `ExplosionType`、`RayMode`、`BlastMaterials`、`ExplosionAftermath`、
  `BlastShape`、`BlastJob`、`ExplosionContext`、`IExplosionCallback`、
  `IExplosionResistant`、`IFalloutReceiver`、`IBlastImmune`、`IBlastConversion`
- `api.radiation`：`RadiationSystem`（core 默认安装；`doseRate/dose/addDose/setDose/
  pulse/pulseArea/field/setField/hotChunks/clear`、`registerEffect`、`registerImmunity`、
  `applyEffects`）、`RadiationEffect`、`RadiationShield`、`RadiationSource`
- `api.pollution`：`PollutionSystem`（core 默认安装；`add/set/get/clear`、`registerEffect`、
  `installLeadEffect`、`registerFluid`/`burnFluid`/`releaseFluid`、`FluidProfile`）、
  `PollutionType`、`PollutionEffect`
- `api.recipe`：`RecipeCatalog`、`RecipeChoice`、`RecipeFilter`、`RecipeSelectionMode`、
  `ModuleSelection`、`SelectedRecipe`、`OutputHint`
- `api.radar`：`IRadarDetectable`、`RadarTarget`、`RadarScanParams`、`RadarDisplay`、
  `RadarService`、`IRadarCommandReceiver`
- `api.satellite`：`Satellite`、`SatelliteType`、`SatelliteRegistry`、`ISatChip`、
  `SatelliteAction`、`SatelliteInterface`
- `api.world`：`MultiblockHelper`、`MultiblockOwner`

### 渲染/动画 API

- `api.render`：`MachineRenderSpec`（Builder）、`MachineRenderDescriptor`、
  `MachineRenderState`、`MachineRenderStateSource`、`MachineRenderIdProvider`、
  `AnimationGroupSpec`、`AnimationMode`、`ItemPoseSpec`、`DisplayItemSpec`、
  `MaterialSpec`、`RenderPassSpec`、`RenderBackend`、`RenderAnchor`、`RenderBlend`、
  `RenderLighting`、`RenderDescriptorParser`、`RenderDescriptorValidator`、
  `RenderDescriptorWriter`
- `client.render.api`（仅客户端）：`AbstractMachineRenderer`、`AnimationContext`、
  `AnimationController`、`CompositeAnimationController`、`TransformController`、
  `MachineOverlayRenderer`、`MachineRenderRegistry`
- 资源约定：模型/贴图/descriptor 放各自命名空间；core 只提供引擎与共享 UI/流体图标。
- 详见 `docs/CORE_RENDER_ANIMATION_API.md`、`docs/CORE_RENDER_CLASS_STRUCTURE.md`。

### core 其它稳定类（虽在 `common`/`client`，按 API 对待）

- `common.datagen`：`MachineDataProvider`（方块/模型/descriptor/lang）、
  `MachineRecipeProvider`（配方 + 解锁 advancement）
- `common.machine`：`AbstractMachineBlock`、`AbstractMachineBlockEntity`（通用机器基类）、
  `MachineBehaviors`（行为注册表）
- `common.machine`（Machine Kit）：`CoreMachineBlock`、`CoreMachineBlockEntity`
  （由 `MachineKit` 创建，addon 一般不直接引用）
- `common.menu.BaseMenu`、`client.screen.BaseScreen`、`client.screen.CoreMachineScreen`
- `common.block.MachinePartBlock`、`common.blockentity.MachinePartBlockEntity`
  （玩家组装多方块 part；物品能力委托 master，能量/流体仍由各机器端口处理）
- `client.machine`：`MultiblockSliceGeometry/BakedModel/Loader`、`StaticMachineGeometry`、
  `StaticMachineLoader`、`SliceManifestRegistry`、`MachinePartModelData`（仅客户端）
- `client.radar.RadarClientData`（客户端缓存，仅客户端）
- `common.network.RadarDataPacket`（由 core `Network.register()` 注册一次）
- `common.network.nodes.EnergyNet` / `FluidNet` / `ItemNet`（网络门面）

### Forge 标准能力

- `IEnergyStorage`、`IFluidHandler`、`IItemHandler`

## 不要依赖（内部实现）

- `common.network.nodes.{NodeGraph, NetworkRegistry, Node, EnergyNetwork, FluidNetwork,
  EnergyScratch, FluidScratch, CapabilityLookup, SettleStrategy, SettlementScratch}`
- `common.blockentity.EnergyBlockEntity`（实现基类；扩展自己实现 BE）
- `common.config.Config`（扩展自己的配置）
- `client/**` 中未在上面列出的类（扩展自己的客户端包）
- `hbm1201machine` 的 `MachineBlockEntity` / `MachineBehavior` / `MachineRegistry` /
  `MachineDef` / `MachinePorts` / `SliceManifests` / 渲染类
  - 例外：Tier 2 扩展在 D24 阶段 2 之后可按 machine 的稳定子集依赖；当前不稳定。

## 扩展注册规则

- 自己的 modid / 根包 / `DeferredRegister` / `ForgeConfigSpec` / `SimpleChannel`。
- 完整机器注册（推荐）：`MachineKit`。addon 自建 4 个 `DeferredRegister`
  （block/item/block entity type/menu type）并传入，`register(MachineSpec)` 一次注册方块、
  BlockItem、共享 BE 类型与行为；`attach(modBus)` 挂到 mod 总线。
  ```java
  public static final MachineKit KIT =
      MachineKit.create(MODID, BLOCKS, ITEMS, BLOCK_ENTITIES, MENUS);

  public static final MachineHandle MY_MACHINE = KIT.register(
      MachineSpec.of("my_machine",
              new SimpleMachineDefinition("my_machine", MachineRole.CONSUMER, 10_000L, 1_000L))
          .behavior(MyBehavior::new)
          .build());

  public AddonTemplate() {
      IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
      KIT.attach(modBus);
      KIT.attachClient();
  }
  ```
  - `MachineSpec.id()` 必须等于 `definition.id()`，且是合法注册路径（不含命名空间）。
  - 一个 kit 只有一台共享 `BlockEntityType`（`<modid>:machine`）；BE 通过方块状态识别 spec。
  - 未指定 `creativeTab(...)` 时默认进入原版 `building_blocks` 分类。
  - `attachClient()` 当前为空实现，后续加入菜单/BER/动画注册，addon 代码无需改动。
- 每面连接性：`.faces(MachineFaceSpec.builder()...build())` 声明机器支持的面；
  禁用面不暴露 Forge capability，管道/电缆不会连接。`MachineBehavior.faceSpec()` 可按实例
  进一步收窄（两者取交集）。`null` 面查询是内部用途，恒可连。
  ```java
  .faces(MachineFaceSpec.builder()
      .deny(Direction.DOWN, MachineCapability.ENERGY, MachineCapability.FLUID)
      .build())
  ```
- 运行时每面配置：`AbstractMachineBlockEntity` 自带 `MachineFaceConfig`，存于方块实体
  NBT `faceSettings`（键 `"x,y,z|face"`，值 `{fluid:"INPUT", item:"NONE", energy:"NONE"}`；
  `INPUT`/`OUTPUT` 是 `IN`/`OUT` 的别名）。优先级：运行时配置 → `fluidSideMode`/行为默认 →
  `MachineFaceSpec`。行为可通过 `MachineHost.faceConfig()` 读取，保持端口角色/overlay 一致。
  ```java
  MachineIoMode mode = host.faceConfig().mode(BlockPos.ZERO, side,
      MachineCapability.FLUID);   // null = use the behaviour default
  ```
- 行为注册（旧入口）：`MachineBehaviors.register(String, Supplier<MachineBehavior>)`，
  在 `FMLCommonSetupEvent` 调用；重复 id 抛异常。
  `MachineKit` 内部以完整 id（`modid:路径`）注册，避免跨 addon 撞名。
- 网络节点：通过 `EnergyNet`/`FluidNet` 门面注册/注销，不直接碰 `NetworkRegistry`。
- 网络通道（二选一）：
  - **推荐给独立发布的 addon**：自建 `SimpleChannel(new ResourceLocation(MODID, "main"))`，
    版本与核心解耦；
  - **内容模块可用 core 共享通道**：`common.network.Network.registerMessage(...)`，
    但必须在 `FMLCommonSetupEvent` 中按确定顺序调用（core 固定占用 id 0–3），
    且该 addon 与 core 的通道协议版本绑定。跨 addon 共用时需自行保证注册顺序一致。
- 端侧：`common` 不 import `client`；用 `DistExecutor.unsafeRunWhenOn`。
- 版本：依赖 `fireflytechcore` 的 `[0.1,0.2)`；API 破坏时 `API_VERSION` 增加。
