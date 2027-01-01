package com.fireflytech.core.common.init;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.fireflytech.core.FireFlyTechCore;

/** Item registry for the core. */
public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, FireFlyTechCore.MODID);

    public static final RegistryObject<Item> TEST_ENERGY_BLOCK_ITEM = ITEMS.register("test_energy_block_item",
        () -> new BlockItem(ModBlocks.TEST_ENERGY_BLOCK.get(), new Item.Properties()));

    /** Player-placed structure block item for machine multiblocks (see {@code MultiblockHelper}). */
    public static final RegistryObject<BlockItem> MACHINE_PART_ITEM = ITEMS.register("machine_part",
        () -> new BlockItem(ModBlocks.MACHINE_PART.get(), new Item.Properties()));

    private ModItems() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
