package com.fireflytech.core.api.fluid;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * Block entities that know the role of the fluid port they represent (分析/212).
 *
 * <p>The fluid net asks this at settlement time, so a machine's per-face configuration can change
 * without re-registering its nodes. A block entity that does not implement this is treated as
 * {@link FluidPortRole#UNSPECIFIED}: a foreign/legacy handler whose capability is probed.
 */
public interface FluidPortRoleProvider {

    FluidPortRole fluidPortRole(@Nullable Direction side);
}
