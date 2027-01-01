package com.fireflytech.core.api.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Supplies the collision/targeting shape of a machine cell for one horizontal facing.
 * {@code null} means "use the vanilla block shape".
 */
@FunctionalInterface
public interface MachineShapeProvider {

    @Nullable
    VoxelShape shape(Direction facing);
}
