package org.ffp.hbm1201machine.common.recipe;

import com.fireflytech.core.api.material.MaterialShape;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201resource.common.item.MaterialItemLookup;
import org.ffp.hbm1201resource.common.item.Mold;
import org.ffp.hbm1201resource.common.item.MoldItem;
import org.ffp.hbm1201resource.common.material.MaterialData;
import org.ffp.hbm1201resource.common.material.MaterialInfo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 1099: enumerates every valid foundry casting combination (mold x material) from the same
 * runtime hooks the casting machines use ({@link Mold#accepts}, {@link Mold#output}). The JEI
 * plugin turns these entries into the synthetic "Foundry Casting" category, so items such as
 * {@code plate_cast_steel} that only come from casting have a visible source recipe in JEI.
 *
 * <p>Kept free of JEI API types so the dedicated server probe can validate the same listing.
 */
public final class FoundryCastListing {

    public static final String MOD_MATERIAL_NS = "hbm1201resource";

    /**
     * One casting entry. {@code materialStack} is a representative item of the molten material
     * (normally its ingot); the real foundry input is {@code cost} quanta of that material.
     */
    public record Entry(String moldId, String material, int cost, boolean large,
                        ItemStack moldStack, ItemStack materialStack, ItemStack output) {
    }

    private FoundryCastListing() {}

    public static List<Entry> build() {
        Map<String, Entry> unique = new LinkedHashMap<>();
        for (Map.Entry<String, RegistryObject<Item>> moldEntry
                : org.ffp.hbm1201resource.common.init.ModItems.MOLD_ITEMS.entrySet()) {
            Item item = moldEntry.getValue().get();
            if (!(item instanceof MoldItem moldItem)) continue;
            Mold mold = moldItem.mold();
            for (MaterialInfo info : MaterialData.ALL) {
                ResourceLocation materialId = new ResourceLocation(MOD_MATERIAL_NS, info.id());
                if (!mold.accepts(materialId)) continue;
                ItemStack output = mold.output(materialId);
                if (output.isEmpty()) continue;
                ItemStack materialStack = materialStack(materialId, info, output);
                String key = moldEntry.getKey() + "|" + info.id();
                unique.putIfAbsent(key, new Entry(moldEntry.getKey(), info.id(), mold.cost(),
                    mold.large(), new ItemStack(item), materialStack, output.copy()));
            }
        }
        return List.copyOf(unique.values());
    }

    /**
     * Representative item for the molten side of a casting recipe. Prefer the ingot (including
     * the common ingot tag fallback), then any shape the material actually has, then the
     * vanilla stone/obsidian/iron/gold cases and finally the cast output itself.
     */
    private static ItemStack materialStack(ResourceLocation materialId, MaterialInfo info,
                                           ItemStack output) {
        ItemStack ingot = MaterialItemLookup.itemFor(materialId, MaterialShape.INGOT, 1);
        if (!ingot.isEmpty()) return ingot;
        for (MaterialShape shape : info.shapes()) {
            ItemStack stack = MaterialItemLookup.itemFor(materialId, shape, 1);
            if (!stack.isEmpty()) return stack;
        }
        switch (materialId.getPath()) {
            case "stone" -> { return new ItemStack(Items.STONE); }
            case "obsidian" -> { return new ItemStack(Items.OBSIDIAN); }
            case "iron" -> { return new ItemStack(Items.IRON_INGOT); }
            case "gold" -> { return new ItemStack(Items.GOLD_INGOT); }
            default -> { }
        }
        ItemStack block = MaterialItemLookup.itemFor(materialId, MaterialShape.BLOCK, 1);
        if (!block.isEmpty()) return block;
        ItemStack fallback = output.copy();
        fallback.setCount(1);
        return fallback;
    }
}
