package com.fireflytech.core.common.foundry;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.foundry.FoundryBase;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.material.MoltenMaterial;
import com.fireflytech.core.api.material.MoltenMaterials;
import org.jetbrains.annotations.Nullable;

/**
 * Unit and state helpers for the foundry. The 1.0.27 numbers are fixed by
 * {@code MaterialShapes}: nugget 8, ingot 72, block 648; the channel holds 2 ingots (144) and the
 * tank 4 blocks (2592).
 */
public final class FoundryUtil {

    private FoundryUtil() {}

    public static int nuggets(int count) {
        return MaterialShape.NUGGET.q(count);
    }

    public static int ingots(int count) {
        return MaterialShape.INGOT.q(count);
    }

    public static int blocks(int count) {
        return MaterialShape.BLOCK.q(count);
    }

    /** Old {@code CrucibleUtil.tryPourStack} precondition: the material must be smeltable/castable. */
    public static boolean isCastable(@Nullable ResourceLocation material) {
        if (material == null) return false;
        MoltenMaterial molten = MoltenMaterials.get(material);
        return molten != null && molten.isCastable();
    }

    /** Snapshot of a non-empty buffer as a flow stack, or {@code null} while empty. */
    @Nullable
    public static MaterialStack stackOf(FoundryBase base) {
        ResourceLocation type = base.type();
        if (type == null || base.amount() <= 0) return null;
        return new MaterialStack(type, base.amount());
    }

    /** Reads the {@code type} key written by {@link FoundryBase#saveBase(CompoundTag)}. */
    @Nullable
    public static ResourceLocation typeOf(CompoundTag tag) {
        if (!tag.contains("type")) return null;
        return ResourceLocation.tryParse(tag.getString("type"));
    }
}
