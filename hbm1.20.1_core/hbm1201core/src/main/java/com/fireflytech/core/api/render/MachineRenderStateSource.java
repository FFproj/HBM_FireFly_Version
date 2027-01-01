package com.fireflytech.core.api.render;

import net.minecraft.world.item.ItemStack;

/**
 * Server-side semantic state source implemented by a machine behavior. The engine samples it and
 * sends {@link MachineRenderStatePacket}-style updates; it must not expose per-tick transforms.
 */
public interface MachineRenderStateSource {

    boolean renderWorking();

    int renderProgress();

    int renderDuration();

    default float renderLid() {
        return 0.0F;
    }

    default int renderSpeed() {
        return 0;
    }

    /** Compact discrete state channel, see {@link MachineRenderState#aux(int)}. */
    default int[] renderAux() {
        return new int[0];
    }

    /** Item lying on the machine (press table); empty when nothing should be shown. */
    default ItemStack renderDisplayItem() {
        return ItemStack.EMPTY;
    }

    /** Fluid fill 0..1 for dynamic tank surfaces. */
    default float renderFill() {
        return 0.0F;
    }

    /** Displayed fluid id; {@code null} when the tank is empty/untyped. */
    default net.minecraft.resources.ResourceLocation renderFluidType() {
        return null;
    }

    /** 0xRRGGBB tint for the displayed fluid; white when unknown. */
    default int renderFluidColor() {
        return 0xFFFFFF;
    }
}
