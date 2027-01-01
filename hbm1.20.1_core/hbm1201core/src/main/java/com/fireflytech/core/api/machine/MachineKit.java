package com.fireflytech.core.api.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import com.fireflytech.core.common.machine.CoreMachineBlock;
import com.fireflytech.core.common.machine.CoreMachineBlockEntity;
import com.fireflytech.core.common.machine.MachineBehaviors;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Registers complete machines from {@link MachineSpec}s (D1, 分析/241 P1).
 *
 * <p>Ownership stays with the addon (D22): the mod creates its own {@link DeferredRegister}s and
 * passes them in; core never registers content under another namespace. All machines in one kit
 * share a single {@link BlockEntityType} and (from P3) a single {@link MenuType}; the block state
 * identifies the spec, so one type can serve every machine.
 *
 * <p>Lifecycle: {@code create(...)} → {@code register(...) * n} → {@code attach(modBus)} from the
 * mod constructor, then {@code attachClient()} (client-only registrations: screen, renderer,
 * animation descriptors). A spec with {@link MachineSpec#customMenu()} gets an extra menu type
 * under {@code <id>_menu}, exposed through {@link MachineHandle#customMenuType()}.
 */
public final class MachineKit {

    private static final ResourceLocation DEFAULT_TAB = CreativeModeTabs.BUILDING_BLOCKS.location();

    private final String modid;
    private final DeferredRegister<Block> blocks;
    private final DeferredRegister<Item> items;
    private final DeferredRegister<BlockEntityType<?>> blockEntities;
    private final DeferredRegister<MenuType<?>> menus;

    private final List<MachineHandle> handles = new ArrayList<>();
    private final Set<String> ids = new HashSet<>();
    private final RegistryObject<BlockEntityType<?>> sharedBlockEntityType;
    /**
     * One menu type per kit (D1). The block state identifies the spec, so every GUI machine in the
     * kit opens the same {@code CoreMachineMenu} factory.
     */
    private final RegistryObject<MenuType<com.fireflytech.core.common.menu.CoreMachineMenu>>
        sharedMenuType;
    /** Captured by {@link #attach} for client-only registrations in {@link #attachClient()}. */
    private IEventBus modBus;

    private MachineKit(String modid,
                       DeferredRegister<Block> blocks,
                       DeferredRegister<Item> items,
                       DeferredRegister<BlockEntityType<?>> blockEntities,
                       DeferredRegister<MenuType<?>> menus) {
        this.modid = modid;
        this.blocks = blocks;
        this.items = items;
        this.blockEntities = blockEntities;
        this.menus = menus;
        // The supplier runs during the BLOCK_ENTITY_TYPES registry event, after every register()
        // call has populated `handles`.
        this.sharedBlockEntityType = blockEntities.register("machine", () -> {
            Block[] valid = handles.stream()
                .map(handle -> handle.block().get())
                .toArray(Block[]::new);
            return BlockEntityType.Builder.of(CoreMachineBlockEntity::new, valid).build(null);
        });
        this.sharedMenuType = menus.register("machine",
            () -> net.minecraftforge.common.extensions.IForgeMenuType.create(
                com.fireflytech.core.common.menu.CoreMachineMenu::new));
    }

    public static MachineKit create(String modid,
                                    DeferredRegister<Block> blocks,
                                    DeferredRegister<Item> items,
                                    DeferredRegister<BlockEntityType<?>> blockEntities,
                                    DeferredRegister<MenuType<?>> menus) {
        Objects.requireNonNull(modid, "modid");
        return new MachineKit(modid, Objects.requireNonNull(blocks, "blocks"),
            Objects.requireNonNull(items, "items"),
            Objects.requireNonNull(blockEntities, "blockEntities"),
            Objects.requireNonNull(menus, "menus"));
    }

    /** Registers the block, its BlockItem and collects the spec. Call before {@link #attach}. */
    public MachineHandle register(MachineSpec spec) {
        Objects.requireNonNull(spec, "spec");
        if (!ids.add(spec.id())) {
            throw new IllegalArgumentException("Duplicate machine id '" + spec.id() + "' in kit "
                + modid);
        }
        RegistryObject<Block> block = blocks.register(spec.id(),
            () -> new CoreMachineBlock(spec, sharedBlockEntityType));
        RegistryObject<Item> item = items.register(spec.id(),
            () -> new BlockItem(block.get(), new Item.Properties()));
        RegistryObject<MenuType<?>> customMenuType = registerCustomMenu(spec);
        MachineHandle handle = new MachineHandle(spec, new ResourceLocation(modid, spec.id()),
            block, item, customMenuType);
        handles.add(handle);
        return handle;
    }

    /**
     * Registers one menu type for a spec with a custom menu (分析/241 P3 收尾). The client recreates
     * the menu from the written block position, so the factory sees the same host the server used.
     */
    @Nullable
    private RegistryObject<MenuType<?>> registerCustomMenu(MachineSpec spec) {
        MachineMenuFactory factory = spec.customMenu();
        if (factory == null) return null;
        return menus.register(spec.id() + "_menu",
            () -> net.minecraftforge.common.extensions.IForgeMenuType.create(
                (windowId, inventory, buf) -> {
                    BlockPos pos = buf.readBlockPos();
                    MachineHost host = inventory.player.level()
                        .getBlockEntity(pos) instanceof MachineHost machine ? machine : null;
                    return factory.create(windowId, inventory, host);
                }));
    }

    /** Registers every DeferredRegister and the kit's common listeners. */
    public void attach(IEventBus modBus) {
        Objects.requireNonNull(modBus, "modBus");
        this.modBus = modBus;
        blocks.register(modBus);
        items.register(modBus);
        blockEntities.register(modBus);
        menus.register(modBus);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onBuildCreativeTabContents);
        modBus.addListener(this::onClientSetup);
    }

    /**
     * Client-only registrations (screen, renderer, animation descriptors). P3 registers the
     * declarative GUI screen; P4 adds the render descriptor hook here.
     */
    public void attachClient() {
        // Screen registration runs from the mod-bus FMLClientSetupEvent (see onClientSetup).
        if (modBus == null) {
            throw new IllegalStateException("MachineKit.attachClient() requires attach(modBus) first");
        }
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
            net.minecraftforge.api.distmarker.Dist.CLIENT,
            () -> () -> com.fireflytech.core.client.machine.CoreKitRenderers.install(
                modBus, modid, sharedBlockEntityType, specs()));
    }

    private void onClientSetup(
        net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
            net.minecraftforge.api.distmarker.Dist.CLIENT,
            () -> () -> com.fireflytech.core.client.machine.CoreKitMenus.register(
                sharedMenuType.get()));
    }

    public String modid() {
        return modid;
    }

    public List<MachineSpec> specs() {
        List<MachineSpec> specs = new ArrayList<>(handles.size());
        for (MachineHandle handle : handles) specs.add(handle.spec());
        return Collections.unmodifiableList(specs);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            com.fireflytech.core.common.menu.CoreMachineMenu.bindType(sharedMenuType.get());
            for (MachineHandle handle : handles) {
                Supplier<MachineBehavior> factory = handle.spec().behaviorFactory();
                if (factory != null) {
                    // Qualified so two addons cannot collide on a bare machine id.
                    MachineBehaviors.register(handle.id().toString(), factory);
                }
            }
        });
    }

    private void onBuildCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        for (MachineHandle handle : handles) {
            ResourceLocation tab = handle.spec().creativeTab();
            if (tab == null) tab = DEFAULT_TAB;
            if (tab.equals(event.getTabKey())) {
                event.accept(handle.item());
            }
        }
    }
}
