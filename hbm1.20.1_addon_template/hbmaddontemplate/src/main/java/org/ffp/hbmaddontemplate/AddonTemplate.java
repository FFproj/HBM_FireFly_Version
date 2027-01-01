package org.ffp.hbmaddontemplate;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.network.chat.Component;
import com.fireflytech.core.api.machine.BarSpec;
import com.fireflytech.core.api.machine.ButtonSpec;
import com.fireflytech.core.api.machine.MachineCapability;
import com.fireflytech.core.api.machine.MachineFaceSpec;
import com.fireflytech.core.api.machine.MachineGuiSpec;
import com.fireflytech.core.api.machine.MachineHandle;
import com.fireflytech.core.api.machine.MachineKit;
import com.fireflytech.core.api.machine.MachineRole;
import com.fireflytech.core.api.machine.MachineSpec;
import com.fireflytech.core.api.machine.SimpleMachineDefinition;
import com.fireflytech.core.api.machine.SlotKind;

/**
 * Reference addon for the Machine Kit (分析/241): one {@link MachineSpec} registers the block,
 * block item, shared block entity type and behaviour. The block still uses the hand-written OBJ
 * model/descriptor in {@code assets/hbmaddontemplate}; the P3/P4 stages add the declarative GUI
 * and code-authored animation on top.
 */
@Mod(AddonTemplate.MODID)
public final class AddonTemplate {

    public static final String MODID = "hbmaddontemplate";

    // D22: the addon owns the DeferredRegisters; the kit only attaches them.
    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);

    /** CMD-303: a detectable demo entity for the core radar API. */
    public static final RegistryObject<EntityType<?>> DEMO_DRONE = ENTITIES.register("demo_drone",
        () -> EntityType.Builder.of(DemoDroneEntity::new, MobCategory.MISC)
            .sized(0.6F, 0.6F)
            .clientTrackingRange(8)
            .build("demo_drone"));

    /** P3 reference: paced blast through the core engine with an addon-defined shape. */
    public static final RegistryObject<Item> DEMO_NUKE =
        ITEMS.register("demo_nuke", DemoNukeItem::new);

    public static final MachineKit KIT =
        MachineKit.create(MODID, BLOCKS, ITEMS, BLOCK_ENTITIES, MENUS);

    public static final MachineHandle DEMO_MACHINE = KIT.register(
        MachineSpec.of("demo_machine",
                new SimpleMachineDefinition("demo_machine", MachineRole.PASSIVE, 0L, 0L))
            .behavior(DemoMachineBehavior::new)
            // P2a example: the vertical faces expose no item handler, so hoppers there cannot
            // insert. The four horizontal faces keep the default (connected). Vanilla hoppers
            // cannot face up, so the smoke uses the top face as the denied one.
            .faces(MachineFaceSpec.builder()
                .deny(Direction.DOWN, MachineCapability.ITEM)
                .deny(Direction.UP, MachineCapability.ITEM)
                .build())
            // P3 escape hatch: the addon owns this menu and its screen (see AddonTemplateClient).
            .customMenu(DemoMachineMenu::new)
            .creativeTab(CreativeModeTabs.BUILDING_BLOCKS.location())
            .build());

    /**
     * P2c reference: consumes FE, advances progress and moves one input item to the output after
     * 100 ticks. The look overlay reports the shared {@code MachineStatus} states.
     */
    public static final MachineHandle DEMO_PROCESSING = KIT.register(
        MachineSpec.of("demo_processing_machine",
                new SimpleMachineDefinition("demo_processing_machine",
                    MachineRole.CONSUMER, 100_000L, 1_000L))
            .behavior(DemoProcessingBehavior::new)
            .render(com.fireflytech.core.api.render.MachineRenderSpec.builder()
                .model(new net.minecraft.resources.ResourceLocation(MODID,
                    "models/machines/demo_machine.obj"))
                .mtl(new net.minecraft.resources.ResourceLocation(MODID,
                    "models/machines/demo_machine.mtl"))
                .material("base", new net.minecraft.resources.ResourceLocation(MODID,
                    "block/demo_machine"), "cutout", true)
                .material("rotor", new net.minecraft.resources.ResourceLocation(MODID,
                    "block/demo_machine_rotor"), "cutout", true)
                .staticGroup("Base")
                .controller("Rotor", new net.minecraft.resources.ResourceLocation(MODID,
                    "demo_rotor"), 0.0F, 1.0F, 0.0F)
                .build())
            .gui(MachineGuiSpec.builder(176, 186)
                .title(Component.literal("Demo Processor"))
                .energyBar(BarSpec.up(8, 17, 16, 52))
                .tank(0, 32, 17, 16, 52, com.fireflytech.core.api.machine.TankRole.BOTH)
                .slot(DemoProcessingBehavior.INPUT, 56, 35, SlotKind.INPUT)
                .progressBar(BarSpec.left(79, 35, 26, 16))
                .slot(DemoProcessingBehavior.OUTPUT, 116, 35, SlotKind.OUTPUT)
                .slot(DemoProcessingBehavior.UPGRADE_A, 152, 17, SlotKind.UPGRADE)
                .slot(DemoProcessingBehavior.UPGRADE_B, 152, 35, SlotKind.UPGRADE)
                .button(ButtonSpec.toggle(DemoProcessingBehavior.BUTTON_AUTO_OUTPUT,
                        56, 70, 90, 16, Component.literal("Auto Output"))
                    .withTooltip(Component.literal(
                        "Toggle: push products into adjacent containers")))
                .playerInventoryY(104)
                .build())
            .creativeTab(CreativeModeTabs.BUILDING_BLOCKS.location())
            .build());

    /**
     * CMD-303 reference: an addon radar built only on the core {@code RadarService}. It scans every
     * second, reports targets in its status line and outputs redstone while targets exist.
     */
    public static final MachineHandle DEMO_RADAR = KIT.register(
        MachineSpec.of("demo_radar",
                new SimpleMachineDefinition("demo_radar", MachineRole.PASSIVE, 0L, 0L))
            .behavior(DemoRadarBehavior::new)
            .creativeTab(CreativeModeTabs.BUILDING_BLOCKS.location())
            .build());

    public AddonTemplate() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        KIT.attach(modBus);
        ENTITIES.register(modBus);
        // The custom blast shape must exist before the first DEMO_NUKE is used.
        modBus.addListener((FMLCommonSetupEvent event) ->
            event.enqueueWork(DemoNukeShape::register));
        modBus.addListener(AddonTemplate::onBuildCreativeTabs);
        KIT.attachClient();
    }

    private static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(DEMO_NUKE.get());
        }
    }
}
