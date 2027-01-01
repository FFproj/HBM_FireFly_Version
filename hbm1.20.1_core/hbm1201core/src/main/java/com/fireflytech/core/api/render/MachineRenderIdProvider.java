package com.fireflytech.core.api.render;

import net.minecraft.resources.ResourceLocation;

/** Implemented by a block entity that can name its render descriptor. */
public interface MachineRenderIdProvider {

    ResourceLocation renderMachineId();

    /**
     * Blockstate Y rotation applied to the baked model, in degrees. Descriptor pivots/axes are in
     * the model's canonical frame; the BER rotates them by this angle to match the baked quads.
     */
    default float renderYRotation() {
        return 0.0F;
    }
}
