package com.fireflytech.core.api.material;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Static access to the installed {@link MaterialItemProvider} plus the shared
 * item-to-molten conversion ([{@code smeltsInto}], quanta).
 */
public final class MaterialItems {

    @Nullable
    private static volatile MaterialItemProvider provider;

    private MaterialItems() {}

    public static void setProvider(@Nullable MaterialItemProvider value) {
        provider = value;
    }

    public static boolean available() {
        return provider != null;
    }

    /** Item stack for a material/shape, or {@link ItemStack#EMPTY}. */
    public static ItemStack itemFor(ResourceLocation material, MaterialShape shape, int count) {
        MaterialItemProvider p = provider;
        if (p == null || count <= 0) return ItemStack.EMPTY;
        ItemStack stack = p.itemFor(material, shape, count);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    /** Base material content of an item stack (no conversion). */
    public static List<MaterialStack> materialsOf(ItemStack stack) {
        MaterialItemProvider p = provider;
        if (p == null || stack.isEmpty()) return List.of();
        List<MaterialStack> list = p.materialsOf(stack);
        return list == null ? List.of() : list;
    }

    /**
     * What the stack smelts into in a crucible: each base material is mapped through
     * {@code smeltsInto} and its conversion ratio, dropping materials that never melt.
     */
    public static List<MaterialStack> smeltedOf(ItemStack stack) {
        List<MaterialStack> base = materialsOf(stack);
        if (base.isEmpty()) return List.of();
        List<MaterialStack> out = new ArrayList<>(base.size());
        for (MaterialStack stack0 : base) {
            MoltenMaterial molten = MoltenMaterials.get(stack0.material());
            if (molten == null) continue;
            MaterialStack smelted = molten.smelted(stack0.amount());
            if (smelted != null) out.add(smelted);
        }
        return out;
    }

    /** True when the stack contains at least one material that melts into the crucible. */
    public static boolean isSmeltable(ItemStack stack) {
        return !smeltedOf(stack).isEmpty();
    }

    @Nullable
    public static String displayName(ResourceLocation material) {
        MaterialItemProvider p = provider;
        return p == null ? null : p.displayName(material);
    }
}
