package com.fireflytech.core.client.machine;

import net.minecraft.core.BlockPos;
import net.minecraftforge.client.model.data.ModelProperty;

/**
 * Client-only model-data keys shared by the generic sliced-machine renderer. {@code OFFSET} is the
 * master-local cell of a {@code SlicedMachinePartBlockEntity}.
 *
 * <p>This is the D15 controlled exception to the common→client rule: only block entities that
 * supply model data import it.
 */
public final class MachinePartModelData {

    public static final ModelProperty<BlockPos> OFFSET = new ModelProperty<>();
    /** World position of the part, used to mark its section dirty after a main-thread bake. */
    public static final ModelProperty<BlockPos> POS = new ModelProperty<>();

    private MachinePartModelData() {
    }
}
