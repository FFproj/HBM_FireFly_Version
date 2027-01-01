package com.fireflytech.core.api.material;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Foundry properties of one material. Ported from {@code com.hbm.inventory.material.NTMMaterial}
 * (smelting behaviour, {@code smeltsInto}, conversion ratio, colors).
 *
 * <p>{@code convIn}/{@code convOut} convert the material into {@link #smeltsInto()}:
 * {@code amount * convOut / convIn} (e.g. coal 2:1 into carbon).
 */
public record MoltenMaterial(
    ResourceLocation id,
    int solidLight,
    int solidDark,
    int moltenColor,
    SmeltingBehavior behavior,
    ResourceLocation smeltsInto,
    int convIn,
    int convOut
) {

    public enum SmeltingBehavior {
        /** Melts and can be poured/cast. */
        SMELTABLE,
        /** Melts, but only as an alloy additive: cannot be poured or cast. */
        ADDITIVE,
        /** Does not melt on its own (it may still convert into another material). */
        NOT_SMELTABLE
    }

    public MoltenMaterial {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(behavior, "behavior");
        Objects.requireNonNull(smeltsInto, "smeltsInto");
        if (convIn <= 0 || convOut <= 0) {
            throw new IllegalArgumentException("conversion must be positive: " + convIn + "/" + convOut);
        }
    }

    /** True when items of this material melt into the crucible. */
    public boolean canMelt() {
        return behavior != SmeltingBehavior.NOT_SMELTABLE;
    }

    /** True when this molten material can be poured into a mold/basin. */
    public boolean isCastable() {
        return behavior == SmeltingBehavior.SMELTABLE;
    }

    public boolean isAdditive() {
        return behavior == SmeltingBehavior.ADDITIVE;
    }

    /** Quanta after conversion into {@link #smeltsInto()}. */
    public int convert(int amount) {
        return (int) ((long) amount * convOut / convIn);
    }

    /** What a stack of this material becomes when smelted, or {@code null} for nothing. */
    @Nullable
    public MaterialStack smelted(int amount) {
        int converted = convert(amount);
        if (converted <= 0) return null;
        return new MaterialStack(smeltsInto, converted);
    }

    public static MoltenMaterial self(ResourceLocation id, int light, int dark, int molten) {
        return new MoltenMaterial(id, light, dark, molten, SmeltingBehavior.SMELTABLE, id, 1, 1);
    }
}
