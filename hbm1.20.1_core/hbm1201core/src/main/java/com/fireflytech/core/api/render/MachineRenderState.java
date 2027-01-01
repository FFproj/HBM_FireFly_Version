package com.fireflytech.core.api.render;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Semantic render state exposed by a machine block entity. Only low-frequency values belong here;
 * continuous motion is interpolated on the client and must not be sent every tick.
 */
public interface MachineRenderState {

    float[] EMPTY_ARRAY = new float[0];

    boolean working();

    int progress();

    int duration();

    int speed();

    float lid();

    /** Fluid type currently shown by a tank/screen; {@code null} when empty or not applicable. */
    @Nullable
    default ResourceLocation fluidType() {
        return null;
    }

    /** Fluid fill in 0..1, for dynamic tank surfaces. */
    default float fill() {
        return 0.0F;
    }

    /** 0xRRGGBB fluid tint used by FLUID fill rendering; white when unknown. */
    default int fluidColor() {
        return 0xFFFFFF;
    }

    /**
     * Compact auxiliary channel for machine-specific discrete state (electrode states, flags).
     * Values are small non-negative integers; indices are assigned by the machine behavior.
     */
    default int aux(int index) {
        return 0;
    }

    /** Named scalar state; built-in keys fall back to the typed accessors. */
    default float scalar(String key) {
        return switch (key) {
            case "progress" -> progress();
            case "duration" -> duration();
            case "speed" -> speed();
            case "lid" -> lid();
            case "fill" -> fill();
            // Arc furnace: aux[0..2] electrode states, aux[3] progressing, aux[4] hasMaterial.
            case "electrode0" -> aux(0);
            case "electrode1" -> aux(1);
            case "electrode2" -> aux(2);
            case "progressing" -> aux(3);
            case "has_material" -> aux(4);
            // Generic channels for descriptor visible_if predicates (`aux0==1`); the foundry
            // outlet uses aux0 = filter set, aux1 = closed.
            case "aux0" -> aux(0);
            case "aux1" -> aux(1);
            case "aux2" -> aux(2);
            case "aux3" -> aux(3);
            case "aux4" -> aux(4);
            case "aux5" -> aux(5);
            case "aux6" -> aux(6);
            case "aux7" -> aux(7);
            default -> 0.0F;
        };
    }

    /** Named array state (control rods, striker arms, ...). */
    default float[] array(String key) {
        return EMPTY_ARRAY;
    }

    /** Item shown in-world by the BER; {@code "display"} is the only key used today. */
    default ItemStack item(String key) {
        return ItemStack.EMPTY;
    }

    /** Named boolean state; defaults to {@link #working()} for the "working" key. */
    default boolean flag(String key) {
        return "working".equals(key) && working();
    }
}
