package com.fireflytech.core.api.hazard;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Escape hatch for items whose hazards cannot be described by registry data alone, e.g. a
 * container that reads its contents from NBT. Implemented by the {@code Item} itself; the
 * returned entries are appended after the registry data for the stack.
 */
public interface HazardProvider {

    List<HazardEntry> hazards(ItemStack stack);
}
