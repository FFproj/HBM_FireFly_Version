package com.fireflytech.core.api.machine;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Result of {@link MachineKit#register(MachineSpec)}: the deferred objects that make up one
 * machine. Addons use it to reference the item (creative tabs, recipes) without re-declaring the
 * block/item registries.
 */
public final class MachineHandle {

    private final MachineSpec spec;
    private final ResourceLocation id;
    private final RegistryObject<Block> block;
    private final RegistryObject<Item> item;
    @Nullable
    private final RegistryObject<MenuType<?>> customMenuType;

    MachineHandle(MachineSpec spec, ResourceLocation id,
                  RegistryObject<Block> block, RegistryObject<Item> item,
                  @Nullable RegistryObject<MenuType<?>> customMenuType) {
        this.spec = spec;
        this.id = id;
        this.block = block;
        this.item = item;
        this.customMenuType = customMenuType;
    }

    public MachineSpec spec() {
        return spec;
    }

    /** Fully qualified id, e.g. {@code myaddon:my_machine}. */
    public ResourceLocation id() {
        return id;
    }

    public RegistryObject<Block> block() {
        return block;
    }

    /** The generated {@code BlockItem} sharing the block's id. */
    public RegistryObject<Item> item() {
        return item;
    }

    /**
     * Menu type for a spec that declared {@link MachineSpec#customMenu()}, or {@code null}. The
     * custom menu class must pass it to {@code super(...)}; the addon registers the matching screen
     * in its client setup.
     */
    @Nullable
    public RegistryObject<MenuType<?>> customMenuType() {
        return customMenuType;
    }

    /**
     * Typed view for {@code super(...)} and {@code MenuScreens.register(...)}. Throws when the spec
     * declared no custom menu; the cast is safe because the spec's factory creates that menu class.
     */
    @SuppressWarnings("unchecked")
    public <M extends AbstractContainerMenu> MenuType<M> customMenuType(Class<M> menuClass) {
        if (customMenuType == null) {
            throw new IllegalStateException("Machine '" + id + "' has no custom menu");
        }
        return (MenuType<M>) customMenuType.get();
    }
}
