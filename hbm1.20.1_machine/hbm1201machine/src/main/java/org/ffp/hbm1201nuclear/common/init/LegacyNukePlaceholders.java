package org.ffp.hbm1201nuclear.common.init;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201nuclear.common.block.PlaceholderBlock;

import java.util.ArrayList;
import java.util.List;

/**
 * Placeholders for the old nuke creative tab (community edition {@code NukeTab}).
 *
 * <p>The goal is a complete old line-up in the "HBM Nukes" tab: every block/item that HBM's
 * nuke tab has and this port has not implemented yet is registered with its old id, texture and
 * display name. They are inert (no GUI, no detonation); the real implementation replaces the
 * placeholder entry when it is ported.</p>
 *
 * <p>Blocks and items are registered into the existing {@link ModBlocks#BLOCKS} and
 * {@link ModItems#ITEMS} deferred registers before they are attached to the mod bus; see
 * {@code ModBlocks.register}/{@code ModItems.register}.</p>
 */
public final class LegacyNukePlaceholders {

    /** Community edition nuke-tab blocks not yet ported (existing nukes are excluded). */
    public static final String[] BLOCK_IDS = {
        "float_bomb",
        "emp_bomb", "block_semtex",
        "machine_telelinker", "book_guide"
    };

    /**
     * Community edition nuke-tab items not yet ported. Empty since the redundant
     * {@code gadget_explosive*}/{@code man_explosive*} texture ids were dropped (the early and
     * standard lenses already cover them).
     */
    public static final String[] ITEM_IDS = {};

    public static final List<RegistryObject<Block>> BLOCKS = new ArrayList<>();
    public static final List<RegistryObject<BlockItem>> BLOCK_ITEMS = new ArrayList<>();
    public static final List<RegistryObject<Item>> ITEMS = new ArrayList<>();

    private static boolean blocksRegistered;
    private static boolean itemsRegistered;

    private LegacyNukePlaceholders() {}

    static void registerBlocks() {
        if (blocksRegistered) return;
        blocksRegistered = true;
        for (String id : BLOCK_IDS) {
            RegistryObject<Block> block =
                ModBlocks.BLOCKS.register(id, PlaceholderBlock::new);
            BLOCKS.add(block);
            BLOCK_ITEMS.add(ModItems.ITEMS.register(id,
                () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    static void registerItems() {
        if (itemsRegistered) return;
        itemsRegistered = true;
        for (String id : ITEM_IDS) {
            ITEMS.add(ModItems.ITEMS.register(id, () -> new Item(new Item.Properties())));
        }
    }

    /** Adds every placeholder to the creative tab, in the old tab order. */
    public static void addToTab(net.minecraft.world.item.CreativeModeTab.Output output) {
        for (RegistryObject<BlockItem> item : BLOCK_ITEMS) {
            output.accept(item.get());
        }
        for (RegistryObject<Item> item : ITEMS) {
            output.accept(item.get());
        }
    }
}
