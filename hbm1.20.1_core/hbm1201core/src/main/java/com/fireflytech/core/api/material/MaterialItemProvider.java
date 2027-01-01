package com.fireflytech.core.api.material;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Bridge between the foundry and the content module that owns material items. Core cannot know
 * the resource module's item registry, so the resource module installs an implementation with
 * {@link MaterialItems#setProvider(MaterialItemProvider)} during setup.
 */
public interface MaterialItemProvider {

    /** One {@code count}-sized stack of the given material/shape, or {@link ItemStack#EMPTY}. */
    ItemStack itemFor(net.minecraft.resources.ResourceLocation material, MaterialShape shape, int count);

    /**
     * Material content of an item stack (count-aware, base material — no {@code smeltsInto}
     * conversion). Empty when the stack is not a material item.
     */
    List<MaterialStack> materialsOf(ItemStack stack);

    /** Human-readable material name for tooltips, or {@code null}. */
    @Nullable
    default String displayName(net.minecraft.resources.ResourceLocation material) {
        return null;
    }
}
