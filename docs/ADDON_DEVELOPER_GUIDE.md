# HBM 1.20.1 附属 Mod 开发者指南（Machine Kit）

> 面向基于 `fireflytechcore` 开发扩展 mod 的开发者。
> 版本基线：`API_VERSION = 2`，Forge 1.20.1 / Java 17 / official 映射。
> 配套：`docs/API.md`、`docs/ADDON_TEMPLATE.md`、`docs/模型与动画_老版与现代对比.md`（移植/差异）、
> `分析/241`（Kit 设计）、`分析/242`（统一性）、`分析/243`（每面连接性）；
> 参考实现：`hbm1.20.1_addon_template/hbmaddontemplate`。

Machine Kit（P1–P5）把“一台单方块机器”的注册、每面连接性、状态、处理循环、升级、GUI、
代码动画和 datagen 收进一段声明式 `MachineSpec`。优先用它；只有需要多方块/自定义渲染管线时
才退回手写 `Block`/`BlockEntity`（见 §9）。

---

## 1. 快速开始

### 1.1 工程依赖

```gradle
dependencies {
    minecraft "net.minecraftforge:forge:1.20.1-47.3.10"
    implementation fg.deobf("com.fireflytech:fireflytechcore:<core_version>")
}
```

core 发布到工程本地 `maven/`；addon **自己**持有 `DeferredRegister`（D22），Kit 只负责挂载。

### 1.2 mod 主类

```java
@Mod(MyAddon.MODID)
public final class MyAddon {
    public static final String MODID = "myaddon";

    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);

    public static final MachineKit KIT =
        MachineKit.create(MODID, BLOCKS, ITEMS, BLOCK_ENTITIES, MENUS);

    public static final MachineHandle PROCESSOR = KIT.register(
        MachineSpec.of("processor",
                new SimpleMachineDefinition("processor", MachineRole.CONSUMER, 100_000L, 1_000L))
            .behavior(ProcessorBehavior::new)
            .displayName("Processor")
            .gui(MachineGuiSpec.builder(176, 186)
                .energyBar(BarSpec.up(8, 17, 16, 52))
                .slot(0, 56, 35, SlotKind.INPUT)
                .progressBar(BarSpec.left(79, 35, 26, 16))
                .slot(1, 116, 35, SlotKind.OUTPUT)
                .playerInventoryY(104)
                .build())
            .render(MachineRenderSpec.builder()
                .model(new ResourceLocation(MODID, "models/machines/processor.obj"))
                .mtl(new ResourceLocation(MODID, "models/machines/processor.mtl"))
                .material("base", new ResourceLocation(MODID, "block/processor"), "cutout", true)
                .staticGroup("Base")
                .controller("Rotor", new ResourceLocation(MODID, "rotor"), 0f, 1f, 0f)
                .build())
            .creativeTab(CreativeModeTabs.BUILDING_BLOCKS.location())
            .build());

    public MyAddon() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        KIT.attach(modBus);        // DeferredRegisters + common setup
        KIT.attachClient();        // 必须在 attach 之后：GUI 屏幕 + 渲染描述符 + BER
    }
}
```

Kit 的行为：

- 一个 Kit 只注册**一个共享 `BlockEntityType`** 和一个共享 `MenuType`；block state 决定 spec。
- `MachineSpec` 的 `id` 必须等于 `MachineDefinition.id()` 且是小写 registry path。
- GUI/渲染/动画都是可选的；不声明 `gui()` 的机器是 GUI-less，不声明 `render()` 的机器沿用
  JSON/手写模型。

---

## 2. 行为（Behavior）

### 2.1 处理机器：`ProcessingMachineBehavior`

最常用。子类只写“能不能做 / 做完做什么”：

```java
public final class ProcessorBehavior extends ProcessingMachineBehavior {
    private final ItemStackHandler inventory = new ItemStackHandler(2);

    @Override public IItemHandler itemHandler() { return inventory; }
    @Override protected int baseDuration(MachineHost host) { return 100; }
    @Override protected double energyPerTick(MachineHost host) { return 20; }
    @Override protected boolean canProcess(MachineHost host) {
        return !inventory.getStackInSlot(0).isEmpty();
    }
    @Override protected boolean canOutput(MachineHost host) {
        return inventory.getStackInSlot(1).isEmpty();
    }
    @Override protected void finishProcess(MachineHost host) {
        ItemStack out = inventory.extractItem(0, 1, false);
        inventory.setStackInSlot(1, out); // 输出槽不要用 insertItem（isItemValid 会拒绝）
    }
}
```

基类统一处理：扣电、进度（速度升级）、红石暂停、输出阻塞（`NO_OUTPUT_SPACE`）、缺料/缺电状态、
NBT（`processing` 子标签，带 `version`）、看向机器的状态行。需要流体配方时覆写
`missingInputStatus` 返回 `NO_FLUID`。

**升级**：在升级槽调用 `MachineUpgrades.scan(inventory, slotA, slotB)` 并覆写 `upgrades(host)`；
识别 `UpgradeItem` 接口（第一方 `upgrade_*` 物品已实现）或物品标签
`fireflytechcore:upgrades/<speed|power|effect|overdrive|fortune|silk_touch|afterburn>`，每族上限 3。

```java
@Override protected MachineUpgrades.Levels upgrades(MachineHost host) {
    return MachineUpgrades.scan(inventory, 2, 3);
}
```

标准倍率：速度 `1 + SPEED/3 + OVERDRIVE`，能耗 `1 - POWER*0.25 + SPEED + OVERDRIVE*10/3`
（下限 0.05）。机器可覆写 `workPerTick` / `energyCostPerTick`。

### 2.2 状态模型

```java
MachineStatus.IDLE/WORKING/PAUSED/NO_ENERGY/NO_INPUT/NO_OUTPUT_SPACE/NO_FLUID/ERROR
```

`ProcessingMachineBehavior` 已实现 `StatusLineProvider`；自定义 behavior 可以直接实现：

```java
public final class MyBehavior implements MachineBehavior, StatusLineProvider {
    @Override public List<String> statusLines(MachineHost host) { ... }
    @Override public MachineStatusLine statusLine(MachineHost host) {
        return MachineStatusLine.of(MachineStatus.WORKING);
    }
}
```

核心的看向机器 overlay 会自动对所有 `MachineHost` + `StatusLineProvider` 生效（含多方块 part）。

### 2.3 物品/流体交互助手

- `MachineItemInteractions.fillTankFromContainer / drainTankToContainer`（simulate 先行）：
  返回 `ContainerTransfer(amount, container)`。helper 在**单件副本**上操作，调用方必须把
  `container()` 放回输出槽、输入槽 `shrink(1)`；旧 `int` 返回值会丢失 `getContainer()`。
  `previewFillTankFromContainer / previewDrainTankToContainer` 只改副本、不动机器罐，用于
  先校验输出槽空间。
- `MachineItemInteractions.chargeItem / dischargeItem`
- `MachineAutoOutput.items / fluid / energy`（相邻方块，simulate 先行）
- `ItemDrops.dropAll(level, pos, handler)`（破坏掉落）

### 2.4 每面连接性

- 静态边界：`MachineSpec.faces(MachineFaceSpec.builder().deny(...).build())`。禁用面不暴露
  capability，管道/电缆不连。
- 运行时每面配置：`MachineFaceConfig`（NBT `faceSettings`，键 `x,y,z|face`）由 BE 持有；
  解析顺序 `faceSettings → 行为默认`。addon 可读 `host.faceConfig()`；玩家 UI 目前由第一方
  machine 模块的配置器/面板提供（kit 暂无内建入口）。

---

## 3. GUI

声明式 `MachineGuiSpec` 由 core 的 `CoreMachineMenu`/`CoreMachineScreen` 渲染：

```java
MachineGuiSpec.builder(176, 186)
    .title(Component.literal("Processor"))     // 可选；默认方块名
    .texture(new ResourceLocation(MODID, "textures/gui/processor.png")) // 可选；默认平铺面板
    .energyBar(BarSpec.up(8, 17, 16, 52))
    .tank(0, 32, 17, 16, 52, TankRole.BOTH)
    .slot(0, 56, 35, SlotKind.INPUT)
    .progressBar(BarSpec.left(79, 35, 26, 16))
    .slot(1, 116, 35, SlotKind.OUTPUT)
    .slot(2, 152, 17, SlotKind.UPGRADE)
    .playerInventoryY(104)
    .build();
```

- 槽位来自 `MachineBehavior.menuInventory()`（默认 `itemHandler()`）；`OUTPUT` 槽拒绝玩家放入。
- 能量/进度/状态/储罐经 `MenuDataBuilder` + 客户端镜像同步，客户端**不读 BE**。
- 进度来自 `MachineGuiStateSource`（`ProcessingMachineBehavior` 已实现）；状态来自
  `StatusLineProvider`。
- `SlotKind`：NORMAL/INPUT/OUTPUT/BATTERY/FILTER/UPGRADE。除放置规则外，Shift 点击按种类
  路由：能量物品→BATTERY、升级→UPGRADE、其余→INPUT/NORMAL/FILTER；机器槽→玩家背包。

### 3.1 按钮 / 开关

```java
.button(ButtonSpec.toggle(0, 56, 70, 90, 16, Component.literal("Auto Output"))
    .withTooltip(Component.literal("Toggle auto-output")))
```

行为实现 `MachineGuiButtonHandler`：`onGuiButton(host, id)` 处理点击，`guiButtonState(host, id)`
返回 0/1 供开关显示。按钮状态经 `MenuDataBuilder` 镜像，客户端不直接读 BE。`ButtonStyle.BUTTON`
是瞬时按钮，`TOGGLE` 用 `withStateLabels(on, off)` 可给两种文案。

### 3.2 自定义菜单 / 屏幕

声明式 GUI 不够时，`MachineSpec.customMenu(MachineMenuFactory)` 整体替换菜单：

```java
MachineSpec.of("my_machine", definition)
    .behavior(MyBehavior::new)
    .customMenu(MyMenu::new)   // (windowId, Inventory, MachineHost) -> AbstractContainerMenu
    .build();
```

- Kit 为每个 `customMenu` spec 注册 `<id>_menu`；菜单类 `super(MODID_HANDLE.customMenuType(MyMenu.class), windowId)`。
- 屏幕由 addon 在客户端注册：`MenuScreens.register(handle.customMenuType(MyMenu.class), MyScreen::new)`。
- `MachineHost.behavior()` 可取到实例行为（槽位/状态）；客户端重建时 host 可能为 `null`，菜单需容忍。
- 参考实现：`demo_machine` 的 `DemoMachineMenu` + `DemoMachineScreen`。

---

## 4. 渲染与动画

### 4.1 代码描述符

```java
.render(MachineRenderSpec.builder()
    .model(new ResourceLocation(MODID, "models/machines/processor.obj"))
    .mtl(new ResourceLocation(MODID, "models/machines/processor.mtl"))
    .material("base", new ResourceLocation(MODID, "block/processor"), "cutout", true)
    .material("rotor", new ResourceLocation(MODID, "block/processor_rotor"), "cutout", true)
    .staticGroup("Base")
    .controller("Rotor", new ResourceLocation(MODID, "rotor"), 0f, 1f, 0f)
    .build())
```

- `backend` 默认 `HYBRID`（静态组烘焙、动画组 BER）。
- 内置动画：`rotate`、`oscillate`、`door`、`fluidFill`、`progressTranslate`、`conditional`。
- `controller(...)` 只存 controller **id**；工厂在客户端类注册（API 不引用客户端类型）：

```java
@Mod.EventBusSubscriber(modid = MyAddon.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT)
public final class MyAddonClient {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MachineRenderRegistry.registerController(
            new ResourceLocation(MyAddon.MODID, "rotor"), MyRotorController::new));
    }
}
```

- 控制器只做变换 + `context.renderGroup("Rotor")`；连续运动用 `context.time()` 在客户端积分，
  服务端只同步 `MachineRenderStateSource` 的语义值（working/progress/speed）。
- 方块模型使用 `fireflytechcore:static_machine`（`mode: whole`、`namespace`、`machine`）；datagen
  自动生成。没有 JSON descriptor 时，静态加载器会读程序化注册表的分组。
- 程序化 descriptor 在资源重载（F3+T）后保留；同 id 的 JSON descriptor 优先。

### 4.2 手写 JSON

也可以继续手写 `assets/<ns>/render/machines/<id>.json`（schema v1）。此时 block model 的
`machine` 键指向该 descriptor；`docs/RENDER_DESCRIPTOR_SCHEMA.md` 是完整字段说明。

### 4.3 雷达（CMD-303）

雷达的扫描/推送/红石数学在 core `api.radar`，拓展只依赖 core 即可加入雷达内容。

**可被探测的实体**：

```java
public class MyDrone extends Entity implements IRadarDetectable {
    @Override public String radarName() { return "My Drone"; }
    @Override public int blipLevel() { return RadarTarget.SPECIAL; }
    @Override public boolean suppliesRedstone() { return true; }   // 可选
    @Override public Category category() { return Category.OTHER; } // MISSILE/SHELL/OTHER
}
```

**雷达机器**（`MachineBehavior.serverTick`）：

```java
List<RadarTarget> targets = RadarService.scan(be.getLevel(), be.getBlockPos(),
    32, 0, RadarScanParams.DEFAULT);                       // range, buffer, filters
// 红石：由 core AbstractMachineBlock 转发
@Override public int analogOutputSignal(MachineHost be) {
    return RadarService.redstoneLevel(targets, be.getBlockPos(), 32, true);
}
// 推送给屏幕（16 格内的已注册 RadarDisplay）
RadarService.broadcast(be.getLevel(), be.getBlockPos(), 32, 16, targets);
```

**雷达屏幕**（服务端实现 `RadarDisplay`，客户端读 core 缓存）：

```java
@Override public void onLoad(MachineHost be) {
    RadarService.registerDisplay(be.getLevel(), be.getBlockPos(), this);
}
@Override public void onUnload(MachineHost be) {
    RadarService.unregisterDisplay(be.getLevel(), be.getBlockPos());
}
@Override public void acceptRadarData(Level level, BlockPos radarPos,
                                     List<RadarTarget> targets, int range) { ... }

// 客户端（BEWLR/控制器）：
RadarClientData.Snapshot snap = RadarClientData.get(pos);
// snap.linked() / snap.targets() / snap.refX() / snap.range()
```

参考实现：`hbmaddontemplate` 的 `DemoDroneEntity` + `demo_radar`（`DemoRadarBehavior`），
冒烟 `hbm_work/gen/smoke_radar_api.sh`。扫描结果是每维度共享缓存（10 tick），不要在
behaviour 里自己遍历实体。

---

## 5. 核爆 / 辐射 / 污染（core 引擎）

这三套引擎的**默认实现由 core 在 common setup 里安装**（`CoreEngines.installDefaults()`），
附属 mod 只依赖 `fireflytechcore` 就能直接调用，不需要 install，也不需要 machine/nuclear。
内容模块只做三件事：注册数据（方块/物品/危害表）、注册效果钩子、提供视觉。

### 5.1 辐射

单位不要混：**场强 = RAD/s**（环境读数），**剂量 = rads**（实体累积，0–2500）。
默认每 20 tick 跑一次：危害表 → 场 → 缓冲/剂量 → 效果 → 缓冲翻转。

```java
// 读环境（RAD/s）与实体剂量
double field = RadiationSystem.doseRate(level, pos);
double dose  = RadiationSystem.dose(entity);

// 写入：单点脉冲 / 带距离衰减的区域脉冲 / 直接设区块场
RadiationSystem.pulse(level, pos, 50.0D);
RadiationSystem.pulseArea(level, pos, 500.0D, 32.0D);
RadiationSystem.setField(level, new ChunkPos(pos), 120.0D);

// 工具：热区块列表（世界破坏/雾/HUD 用）
List<ChunkPos> hot = RadiationSystem.hotChunks(level, 100.0D);

// 治疗/调试
RadiationSystem.addDose(entity, -10.0D);
```

扩展点（在 `FMLCommonSetupEvent` 注册一次）：

```java
// 自定义辐射免疫（原版僵尸/骷髅/哞菇/豹猫已内置）
RadiationSystem.registerImmunity(e -> e instanceof MyMob);

// 每秒效果；返回 true 表示“本秒已处理”，跳过内置辐射病效果
RadiationSystem.registerEffect((level, entity, dose, rate) -> {
    if (entity instanceof MyMob && dose > 500) { /* ... */ return true; }
    return false;
});
```

### 5.2 污染

四个通道固定：`SOOT` / `POISON` / `HEAVYMETAL` / `FALLOUT`，按 64×64 方块网格存储。

```java
PollutionSystem.add(level, pos, PollutionType.SOOT, 5.0F);   // 受 core 配置倍率影响
PollutionSystem.set(level, pos, PollutionType.POISON, 20.0F); // 不受倍率
float soot = PollutionSystem.get(level, pos, PollutionType.SOOT);
PollutionSystem.clear(level);
```

扩展点：

```java
PollutionSystem.registerEffect(new PollutionEffect() {
    @Override
    public void onDestroy(ServerLevel level, BlockPos pos, PollutionType type, float value) {
        // 例如把高污染区的草方块替换成自己的方块
    }
});
```

默认的扩散（每 3 秒）、破坏（每秒）与刷怪强化在 core 里已经启用；
关掉整个系统用 `fireflytechcore-common.toml` 的 `pollution.enabled`。

**生物效果（core 默认）**：旧 `EntityEffectHandler` 的三条检查已内置，每秒/每 3 秒执行：

| 通道 | 阈值 | 结果 |
|---|---|---|
| `POISON` | > 10 / > 25 / > 50 | 中毒 I / 中毒 II / 凋零 |
| `HEAVYMETAL` | > 25 / > 50 | 铅中毒 I / III（旧版 50 与 75 都是 III） |
| `SOOT` | > 30 | 按旧公式咳嗽 `max(1000 - 950×min(soot/100,1), 20)` tick |

开关：`pollution.poison`、`pollution.lead`、`pollution.soot`、`pollution.leadFromBlocks`。
铅中毒效果本身由内容模块通过 `PollutionSystem.installLeadEffect(() -> MY_EFFECT.get())` 提供；
core-only 的 addon 不装也能用，只是没有铅中毒这一项。

**防护（旧 `ArmorRegistry`）**：只查头盔槽。

```java
ProtectionRegistry.register(MY_HELMET.get(), ProtectionClass.PARTICLE_FINE);
ProtectionRegistry.register(TagKey.create(Registries.ITEM, id("my_masks")),
    ProtectionClass.SAND, ProtectionClass.LIGHT);

boolean safe = ProtectionRegistry.hasProtection(player, ProtectionClass.GAS_BLISTERING);
```

- 旧表里 hazmat 四套只给 `SAND`/`LIGHT`，**不防毒气也不防铅**；
- 防毒面具通过 `ProtectionRegistry.installFilterProvider(...)` 接入：滤芯提供等级，
  面具的黑名单再把它剥掉（旧版所有普通面具都黑名单 `GAS_BLISTERING`）。

**防毒面具与滤芯（旧 `IGasMask` + `ItemFilter`）**：头盔实现 `GasMask`，注册表会自动叠加滤芯等级：

```java
public class MyMask extends ArmorItem implements GasMask {
    public ItemStack filter(ItemStack mask, LivingEntity entity) { return readFromTag(mask); }
    public Set<ProtectionClass> blacklist(ItemStack mask, LivingEntity entity) {
        return EnumSet.of(ProtectionClass.GAS_BLISTERING);
    }
    public void installFilter(ItemStack mask, ItemStack filter) { writeToTag(mask, filter); }
    public ItemStack removeFilter(ItemStack mask) { return popFromTag(mask); }
}

ProtectionRegistry.register(MY_FILTER.get(), ProtectionClass.PARTICLE_FINE);
```

滤芯物品只要在 `use` 里调用 `mask.installFilter(...)` 即可。主 mod 已实现 5 种面具
（含液体处理服头罩）、5 种滤芯、护目镜/防灰烬镜、防火头盔、施拉比德/奥义头盔；
滤芯沿用旧 `hfrFilter` NBT 键，右键安装、潜行右键拆卸。

**流体 trait（旧 `FT_Polluting`）**：注册一次，机器直接调用：

```java
FluidProfile profile = new FluidProfile(
    Map.of(PollutionType.SOOT, 0.004F),      // 燃烧系数 / mB
    Map.of(PollutionType.POISON, 0.00005F)); // 泄漏系数 / mB
PollutionSystem.registerFluid(myFluid, profile);

PollutionSystem.burnFluid(level, pos, myFluid, burnedMb);
PollutionSystem.releaseFluid(level, pos, myFluid, spilledMb);
```

系数是"每 mB 的污染量"，倍率仍由 `pollution.multiplier` 统一乘。

主 mod 已接入的参考发射源：烟囱（三种烟 → SOOT/HEAVYMETAL/POISON）、炼焦机、炼油厂、
铁/钢/砖/组合熔炉、热风火箱、烟火炉、木燃气化炉、坩埚（SOOT）、电弧炉（每次完成 SOOT 10）、
柴油机/燃烧引擎/燃气轮机/燃气轮/燃油加热器（按流体 BURN）、气炬（BURN/SPILL）、排液口（SPILL）。
addon 的机器照同样的 `PollutionSystem.add/burnFluid/releaseFluid` 写法即可。

### 5.3 核爆

爆炸引擎（即时爆炸、分帧柱状/球形弹坑、伤害、落尘场、冲击波）已经由 core 默认安装，
`ExplosionEngine.detonate` / `detonateScheduled` 在 core-only 环境里也能直接工作。

```java
// 小爆炸：即时
ExplosionEngine.detonate(level, pos, ExplosionSpec.builder(ExplosionType.STANDARD)
    .radius(8).radiation(50).build());

// 核爆：分帧弹坑 + 落尘 + 伤害 + 蘑菇云回调
ExplosionEngine.detonateScheduled(level, pos, ExplosionSpec.builder(ExplosionType.NUKE)
    .radius(40)
    .radiation(2000)
    .entityDamage(2.0)
    .spawnCloud(true)
    .build());
```

扩展点（都在 `FMLCommonSetupEvent` 注册一次）：

```java
// 弹坑用的方块：火焰 / 熔渣 / 矿石簇转化（不装则只有原版火、无熔渣）
ExplosionEngine.installMaterials(new BlastMaterials() {
    public BlockState flame(boolean green) { return MyBlocks.FLAME.defaultBlockState(); }
    public BlockState sellafield() { return MyBlocks.SLAG.defaultBlockState(); }
    public BlockState convertCluster(BlockState state) { return null; }
});

// 弹坑前后：水蒸发、实体转化、落尘雨
ExplosionEngine.addAftermath(new ExplosionAftermath() {
    public void onCraterStart(ServerLevel l, BlockPos c, float r, ExplosionSpec s, boolean b) { }
    public boolean onCraterComplete(ServerLevel l, BlockPos c, float r, ExplosionSpec s,
                                    boolean b, int innerChunks) { return false; }
});

// 云、屏幕效果
ExplosionEngine.addCallback((level, x, y, z, spec) -> { /* ... */ });
```

#### 自定义弹坑形状

`BlastShape` 决定地形怎么挖；core 负责调度、存档和每 tick 推进。实现 `BlastJob`
即可，不需要碰射线或保存逻辑：

```java
ExplosionEngine.registerShape(new BlastShape() {
    @Override
    public ResourceLocation id() {
        return new ResourceLocation("myaddon", "ring");
    }

    @Override
    public BlastJob create(ServerLevel level, BlockPos center, ExplosionSpec spec) {
        return new MyRingJob(level, center, spec);   // start/tick/finish/save/load
    }
});

// 使用
ExplosionEngine.detonateScheduled(level, pos, ExplosionSpec.builder(ExplosionType.NUKE)
    .radius(40)
    .shape(new ResourceLocation("myaddon", "ring"))
    .build());
```

core 内置：`fireflytechcore:column`（核爆柱状）、`fireflytechcore:sphere`（调试球）、
`fireflytechcore:rays`（射线收集器）。`spec.shape() == null` 时按弹种取默认。

#### ExplosionSpec 的其它开关

| 方法 | 作用 |
|---|---|
| `.shape(id)` | 自定义形状；null = 默认 |
| `.craterDepth(n)` | 柱状弹坑深度；0 = 按半径推导 |
| `.falloutField(bool)` | 是否写区块辐射场；省略 = `radiation > 0` |
| `.falloutRain(bool)` | 是否生成落尘雨/余波；省略 = `radiation > 0` |

#### 方块与生命周期

- `IExplosionResistant`：方块自定义抗性；
- `IFalloutReceiver`：方块接收落尘而不是写区块场；
- `IBlastImmune`：块免疫，弹坑不挖它（旧 `DecoBlockAlt`）；
- `IBlastConversion`：被炸时转成另一个方块而不是消失（sellafield/废土）；
- `IExplosionCallback.beforeExplosion(ctx)`：可返回修改后的 spec，返回 null 取消爆炸
  （安全区、哑弹）；
- `IExplosionCallback.onBlastFinished(ctx)`：弹坑与余波完成；
- `RayMode` / `explosion.rayMode`：`fireflytechcore:rays` 使用的射线算法。

### 5.4 配置与存档

- 开关：`fireflytechcore-common.toml` 的 `explosion.*`、`radiation.*`、`contamination.*`、
  `pollution.*`；内容相关参数（弹种半径、云样式、落尘雨细节）仍在
  `hbm1201nuclear-common.toml`。
- 存档名保持 `hbm1201nuclear_nuke_blasts` / `hbm1201nuclear_radiation` /
  `hbm1201nuclear_pollution`，升级不会丢数据。

---

## 6. datagen

Kit 提供 `MachineDataProvider`（core `common/datagen`），从 `MachineSpec` 生成：

```
assets/<ns>/blockstates/<id>.json
assets/<ns>/models/block/<id>.json        # fireflytechcore:static_machine
assets/<ns>/models/item/<id>.json         # forge:obj + 标准 display
assets/<ns>/render/machines/<id>.json     # 由 MachineRenderSpec 生成
assets/<ns>/lang/en_us.json               # block.<ns>.<id> = displayName/title-case
```

接入：

```java
@Mod.EventBusSubscriber(modid = MyAddon.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MyAddonDataGen {
    @SubscribeEvent
    public static void gather(GatherDataEvent event) {
        event.getGenerator().addProvider(event.includeClient(),
            new MachineDataProvider(event.getGenerator().getPackOutput(),
                MyAddon.MODID, MyAddon.KIT.specs()));
        event.getGenerator().addProvider(event.includeServer(),
            new MyAddonRecipeProvider(event.getGenerator().getPackOutput()));
    }
}
```

配方 datagen 用 core 的 `MachineRecipeProvider`（继承原版 `RecipeProvider`，自动写配方与解锁
advancement）：

```java
public final class MyAddonRecipeProvider extends MachineRecipeProvider {
    public MyAddonRecipeProvider(PackOutput output) { super(output, MyAddon.MODID); }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> writer) {
        saveOut(writer, id("processor"),
            shaped(RecipeCategory.MISC, MyAddon.PROCESSOR.item().get(), 1,
                "IRI", "RFR", "IRI")
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .define('F', Items.FURNACE),
            Items.REDSTONE);
    }
}
```

`saveOut` 会补上必需的 `unlockedBy`；`id(path)` 自动加 modid 前缀。`shapeless(...)` 同样可用。

`build.gradle`：

```gradle
minecraft {
    runs {
        data {
            workingDirectory project.file('run-data')
            args '--mod', mod_id, '--all',
                '--output', file('src/generated/resources/'),
                '--existing', file('src/main/resources/')
            mods { "${mod_id}" { source sourceSets.main } }
        }
    }
}
sourceSets.main.resources { srcDir 'src/generated/resources' }
```

`./gradlew runData` 后把 `src/generated/resources` 提交。OBJ/MTL/PNG 仍需手写；不要同时保留
手写与生成的同一路径文件（会重复）。

---

## 7. 测试

最小 DoD：编译 + `dev_gate.sh` + 服务端/客户端冒烟。参考 addon 的冒烟脚本：

- `smoke_machine_kit_server.sh`：放置/共享 BE/loot/移除；
- `smoke_face_access.sh`：静态每面连接性；
- `smoke_processing_behavior.sh`：耗电→进度→产出、输出满/缺料/缺电/红石暂停、升级、自动输出；
- `smoke_kit_gui.sh`：菜单数据层（槽位/储罐/能量/进度/状态/按钮）+ 双向 Shift 点击 + 自定义菜单；
- `smoke_kit_gui_client.sh`：客户端启动、descriptor/模型/屏幕/BER 注册；
- `smoke_kit_recipes.sh`：`runData` 生成配方/advancement 且 JSON 可解析。

---

## 8. 边界与限制（v1）

- Kit 只注册**单方块**机器；多方块/切片/端口表留给第一方 machine 模块或自定义 block factory
  （`MachineSpec` 之后可加，当前未开放）。
- 同一 Kit 的机器共享 BE 类型与声明式 MenuType；`customMenu` spec 各有一个 `<id>_menu`。
  不同 addon 之间天然隔离。
- 端口/每端口角色/切片 manifest 不在 Kit API 内。
- 配方选择面板仍未提供（处理配方匹配由行为子类负责）。
- API 新增字段是追加式的；删除/改签名需要 core API 版本变更。

---

## 9. 版本与兼容

- `API_VERSION = 2`；P1–P5 的类都在 `com.fireflytech.core.api.*` 下。
- `MachineSpec`/`MachineGuiSpec`/`MachineRenderSpec`/`MachineDataProvider` 的已有方法保持兼容。
- 旧的手写 Tier 1（自定义 `Block`/`BlockEntity`）仍可用，但新内容优先 Kit。

---

## 10. 退回手写 Tier 1

需要以下能力时：

- 多方块/切片/端口表；
- 每端口角色 UI、配方选择面板；
- 完全自定义的 BlockEntity/渲染管线（`RenderBackend.CUSTOM` + `AbstractMachineRenderer`）；
- 与第一方 machine 数据/几何强绑定。

此时参考第一方 `hbm1201machine` 的 `MachineBlock`/`MachineBlockEntity`/behavior 结构，
把 Block/BlockEntity/Menu 注册写在自己的 `DeferredRegister` 里；不要把自己的类放进
`org.ffp.hbm1201*` 包。

---

## 11. 参考实现

`hbm1.20.1_addon_template/hbmaddontemplate` 是完整参考：

- `demo_machine`：最小 GUI-less 机器 + 每面静态连接性示例；
- `demo_processing_machine`：`ProcessingMachineBehavior`、升级槽、自动输出、声明式 GUI、
  代码动画、datagen 全套。

`docs/ADDON_TEMPLATE.md` 给出可复制的目录骨架。
