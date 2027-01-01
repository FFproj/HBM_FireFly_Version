# 扩展 Mod 模板（core-only / Tier 2）

> 2026-10-22。配合 `docs/API.md`、`分析/26_扩展mod与代码结构规划.md`、`分析/31_机器框架下沉完成.md`。

## 1. Gradle / mods.toml

`gradle.properties`：

```properties
mod_id=myaddon
mod_version=0.1.0
core_version=0.1.0
```

`build.gradle`（仓库指向本项目 `maven/` 或正式 maven）：

```gradle
repositories {
    maven { url "file:///C:/Users/Administrator/Desktop/HBM-1.20.1重置方案/maven" }
}
dependencies {
    implementation fg.deobf("com.fireflytech:fireflytechcore:${core_version}")
    // Tier 2 only:
    // implementation fg.deobf("org.ffp:hbm1201machine:${machine_version}")
}
```

`META-INF/mods.toml`：

```toml
[[dependencies.myaddon]]
modId = "fireflytechcore"
mandatory = true
versionRange = "[0.1,0.2)"
ordering = "AFTER"
side = "BOTH"
```

## 2. core-only 机器（推荐）

```java
public final class MyAddon {
    public static final String MODID = "myaddon";
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);

    public static final MachineDefinition MY_MACHINE =
        new SimpleMachineDefinition("my_machine", MachineRole.CONSUMER, 10_000L, 1_000L);

    public static final RegistryObject<BlockEntityType<MyMachineBlockEntity>> MY_BE =
        BLOCK_ENTITIES.register("my_machine", () -> BlockEntityType.Builder
            .of(MyMachineBlockEntity::new, MY_BLOCK.get()).build(null));
}
```

`MyMachineBlockEntity`：

```java
public final class MyMachineBlockEntity extends AbstractMachineBlockEntity {
    public MyMachineBlockEntity(BlockPos pos, BlockState state) {
        super(MyAddon.MY_BE.get(), pos, state, MyAddon.MY_MACHINE, MyBehavior::new);
    }
}
```

`MyMachineBlock`：

```java
public final class MyMachineBlock extends AbstractMachineBlock {
    public MyMachineBlock() {
        super(MyAddon.MY_MACHINE, BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(3.5f).noOcclusion(),
            facing -> Shapes.block()); // 或自己的 VoxelShape
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MyMachineBlockEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(...) {
        return createTickerHelper(type, MyAddon.MY_BE.get(),
            (lvl, pos, st, be) -> be.tick());
    }
}
```

注册/行为：

```java
event.enqueueWork(() -> {
    MachineBehaviors.register(MyAddon.MY_MACHINE.id(), MyBehavior::new);
});
```

`MyBehavior` 实现 `MachineBehavior`，参数是 `MachineHost`（不要依赖 `hbm1201machine` 的 BE）。

## 3. Tier 2（复用第一方机器框架）

依赖 `hbm1201machine`，继承 `MachineBlock` / `MachineBlockEntity`：

```java
public class MyTier2BlockEntity extends MachineBlockEntity {
    public MyTier2BlockEntity(BlockPos pos, BlockState state) {
        super(MyAddon.MY_TIER2_BE.get(), pos, state, MY_DEF);
    }
}
```

- `MachineDef` 是 machine 模块的公开记录；用 `new MachineDef("my_machine", MachineRole.CONSUMER, ...)`。
- 自己的 `MachineBlock` 子类 override `newBlockEntity` / `getTicker`。
- 行为仍通过 core `MachineBehaviors.register`。
- 注意 Tier 2 与 `hbm1201machine` 版本强绑定。

## 4. 多方块渲染（core loader）

模型 JSON：

```json
{
  "loader": "fireflytechcore:slice",
  "namespace": "myaddon",
  "machine": "my_machine",
  "slices": "models/machines/slices/my_machine",
  "mtl": "myaddon:models/machines/slices/my_machine/shared.mtl"
}
```

客户端 setup：

```java
SliceManifestRegistry.register(new ResourceLocation("myaddon", "my_machine"), cells);
```

Part BE 需提供 `MachinePartModelData.OFFSET`（master-local cell）通过 `getModelData()`。

## 4b. 渲染 descriptor（R0 schema v1）

模型 JSON 必须显式写 `namespace`（新 addon 不再使用 `hbm1201machine` 默认值）：

```json
{
  "loader": "fireflytechcore:slice",
  "namespace": "myaddon",
  "machine": "my_machine",
  "descriptor": "myaddon:render/machines/my_machine"
}
```

`assets/myaddon/render/machines/my_machine.json`：

```json
{
  "schema_version": 1,
  "machine": "myaddon:my_machine",
  "backend": "HYBRID",
  "model": "myaddon:models/machines/my_machine.obj",
  "materials": {
    "hbm": { "texture": "myaddon:block/my_machine", "render_type": "cutout" }
  },
  "static_groups": ["Base"],
  "animated_groups": [
    {
      "group": "Fan",
      "pivot": [0.0, 1.5, 0.0],
      "axis": "X",
      "mode": "continuous",
      "state": "working"
    }
  ],
  "item_pose": { "pose": "static", "groups": "all" }
}
```

- 完整字段/规则见 `docs/RENDER_DESCRIPTOR_SCHEMA.md`；
- 特殊曲线：实现 `AnimationController` 并注册：

```java
MachineRenderRegistry.registerController(
    new ResourceLocation("myaddon", "my_controller"), MyController::new);
```

- 整条管线自定义才继承 `AbstractMachineRenderer` 并注册 factory；不要为每种动画建子类；
- descriptor 由 core 自动加载，addon 不需要自己写资源监听器。

## 5. 可编译模板（R0.6）

实际模板在 `hbm1.20.1_addon_template/hbmaddontemplate/`：

- `@Mod` + 方块/物品注册；
- `client/DemoRotorController`：`AnimationController` 组合示例；
- `models/machines/demo_machine.obj`（Base + Rotor 两个组）+ MTL + 两张贴图；
- `render/machines/demo_machine.json`：schema v1 的 HYBRID + CUSTOM controller；
- `models/block|item`：当前用 `forge:obj` 静态加载，等 R1/R2 统一 loader/BER。

构建：

```bash
cd hbm1.20.1_core/hbm1201core && ./gradlew publish --offline
cd ../../hbm1.20.1_addon_template/hbmaddontemplate && ./gradlew build --offline
node ../../hbm_work/gen/audit_render.mjs
```

## 6. 检查清单

- [ ] 自己的 modid/根包/DeferredRegister/Config/SimpleChannel。
- [ ] 只依赖 `api/**` + 公开门面；不碰 `NodeGraph/NetworkRegistry`。
- [ ] 行为用 `MachineBehaviors.register`，在 `FMLCommonSetupEvent`。
- [ ] 渲染用 `fireflytechcore:slice` + 自己的 `SliceManifestRegistry` 注册。
- [ ] `common` 不 import `client`；服务端启动通过。
- [ ] 版本区间 `[0.1,0.2)`；破坏性改动看 `FireFlyTechCore.API_VERSION`。
