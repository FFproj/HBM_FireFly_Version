package com.fireflytech.core.api.hazard;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Old {@code api.hbm.item.IGasMask}: a helmet that takes a filter and blocks the filter's
 * protection classes minus its own blacklist.
 *
 * <p>{@link ProtectionRegistry} understands this interface directly, so an addon only has to
 * implement it on the helmet item and register the filter item's classes.</p>
 */
public interface GasMask {

    /** The installed filter, or an empty stack. */
    ItemStack filter(ItemStack mask, @Nullable LivingEntity entity);

    /** Classes the mask never blocks, subtracted from the filter's set. */
    Set<ProtectionClass> blacklist(ItemStack mask, @Nullable LivingEntity entity);

    /** Stores a copy of {@code filter} on the mask. */
    void installFilter(ItemStack mask, ItemStack filter);

    /** Removes and returns the installed filter, or an empty stack. */
    ItemStack removeFilter(ItemStack mask);
}
