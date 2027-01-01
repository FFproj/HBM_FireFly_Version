package com.fireflytech.core.api.material;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * A quantity of one material in foundry units (quanta). Ported from
 * {@code Mats.MaterialStack}; the amount stays mutable because the pouring/flow code drains it
 * in place, exactly like the old mod.
 */
public final class MaterialStack {

    private final ResourceLocation material;
    private int amount;

    public MaterialStack(ResourceLocation material, int amount) {
        this.material = Objects.requireNonNull(material, "material");
        this.amount = amount;
    }

    public ResourceLocation material() {
        return material;
    }

    public int amount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public MaterialStack copy() {
        return new MaterialStack(material, amount);
    }

    public boolean isEmpty() {
        return amount <= 0;
    }

    public boolean matches(ResourceLocation other) {
        return material.equals(other);
    }

    /** NBT form used by foundry blocks: {@code {Material: "<ns:path>", Amount: <int>}}. */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Material", material.toString());
        tag.putInt("Amount", amount);
        return tag;
    }

    @Nullable
    public static MaterialStack load(CompoundTag tag) {
        if (!tag.contains("Material")) return null;
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Material"));
        if (id == null) return null;
        return new MaterialStack(id, tag.getInt("Amount"));
    }

    @Override
    public String toString() {
        return amount + "q " + material;
    }
}
