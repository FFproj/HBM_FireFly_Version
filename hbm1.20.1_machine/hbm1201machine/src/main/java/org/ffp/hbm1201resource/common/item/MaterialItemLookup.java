package org.ffp.hbm1201resource.common.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;
import com.fireflytech.core.api.material.MaterialShape;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.ffp.hbm1201resource.common.material.MaterialData;
import org.ffp.hbm1201resource.common.material.MaterialInfo;

import java.util.LinkedHashMap;
import java.util.Map;

/** Direct access to the generated material items ({@code <prefix>_<material>}). */
public final class MaterialItemLookup {

    private static final Map<String, MaterialInfo> BY_ID = new LinkedHashMap<>();

    static {
        for (MaterialInfo info : MaterialData.ALL) {
            BY_ID.put(info.id(), info);
        }
    }

    private MaterialItemLookup() {}

    public static ItemStack itemFor(ResourceLocation material, MaterialShape shape, int count) {
        if (count <= 0) return ItemStack.EMPTY;
        RegistryObject<Item> item = ModItems.MATERIAL_ITEMS.get(shape.prefix() + "_" + material.getPath());
        if (item != null) return new ItemStack(item.get(), count);
        // Old HBM resolved mold outputs through the ore dictionary, so a material without an
        // autogen item (iron has no ingot_iron) falls back to the first item of the common tag.
        TagKey<Item> tag = tagFor(material.getPath(), shape);
        if (tag == null) return ItemStack.EMPTY;
        var items = net.minecraftforge.registries.ForgeRegistries.ITEMS.tags();
        if (items == null) return ItemStack.EMPTY;
        var tagItems = items.getTag(tag);
        if (tagItems == null || tagItems.size() == 0) return ItemStack.EMPTY;
        Item fallback = tagItems.iterator().next();
        return fallback == null ? ItemStack.EMPTY : new ItemStack(fallback, count);
    }

    /** Common tag for a shape/material pair, or null when the shape has no tag convention. */
    @org.jetbrains.annotations.Nullable
    public static TagKey<Item> tagFor(String material, MaterialShape shape) {
        String path = switch (shape) {
            case INGOT -> "ingots/" + material;
            case NUGGET -> "nuggets/" + material;
            case DUST -> "dusts/" + material;
            case DUSTTINY -> "dusts/tiny_" + material;
            case PLATE -> "plates/" + material;
            case WIRE -> "wires/" + material;
            case DENSEWIRE -> "wires/dense_" + material;
            case BLOCK -> "storage_blocks/" + material;
            case GEM -> "gems/" + material;
            case BILLET -> "billets/" + material;
            case PIPE -> "pipes/" + material;
            default -> null;
        };
        if (path == null) return null;
        return TagKey.create(net.minecraft.core.registries.Registries.ITEM,
            new ResourceLocation("forge", path));
    }

    public static boolean exists(ResourceLocation material) {
        return BY_ID.containsKey(material.getPath());
    }

    /** Display id of the material (the old {@code hbmmat.*} key body), or null. */
    public static String nameOf(ResourceLocation material) {
        MaterialInfo info = BY_ID.get(material.getPath());
        return info == null ? null : info.id();
    }

    /** Player-facing material name: the ingot item's name, else a title-cased id. */
    public static Component display(ResourceLocation material) {
        RegistryObject<Item> ingot = ModItems.MATERIAL_ITEMS.get("ingot_" + material.getPath());
        if (ingot != null) {
            return ingot.get().getName(new ItemStack(ingot.get()));
        }
        String path = material.getPath().replace('_', ' ');
        if (path.isEmpty()) return Component.literal(material.toString());
        return Component.literal(Character.toUpperCase(path.charAt(0)) + path.substring(1));
    }
}
