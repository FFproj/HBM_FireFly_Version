package com.fireflytech.core.api.foundry;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.material.MaterialStack;
import org.jetbrains.annotations.Nullable;

/**
 * Shared molten-material buffer contract, ported from {@code TileEntityFoundryBase}.
 *
 * <p>One material at a time, a capacity in quanta, and the two standard operations:
 * <ul>
 *   <li>{@link #standardCheck}: accept the same material (or anything when empty) below capacity;</li>
 *   <li>{@link #standardAdd}: add what fits and return the remainder ({@code null} = all fit).</li>
 * </ul>
 * Pours come from above only unless a subtype overrides {@link #pourSideAllowed(Direction)} (the
 * crucible is the one 1.0.27 exception — it accepts from any side).
 *
 * <p>Blocks keep their own {@code type}/{@code amount} fields and implement the four accessors;
 * the defaults below give the exact old foundry semantics.
 */
public interface FoundryBase {

    /** Material currently held, or {@code null} while empty. */
    @Nullable
    ResourceLocation type();

    int amount();

    int capacity();

    void setType(@Nullable ResourceLocation type);

    void setAmount(int amount);

    /** Old {@code standardCheck}: one material at a time and not full. */
    default boolean standardCheck(MaterialStack stack) {
        ResourceLocation type = type();
        if (type != null && !type.equals(stack.material()) && amount() > 0) return false;
        return amount() < capacity();
    }

    /**
     * Old {@code standardAdd}: fill up to {@link #capacity()} and leave the remainder in
     * {@code stack}; returns {@code null} when everything was accepted.
     */
    @Nullable
    default MaterialStack standardAdd(MaterialStack stack) {
        setType(stack.material());
        int room = capacity() - amount();
        if (stack.amount() <= room) {
            setAmount(amount() + stack.amount());
            return null;
        }
        setAmount(capacity());
        stack.setAmount(stack.amount() - room);
        return stack;
    }

    /** Old {@code canAcceptPartialPour}: UP only, except subtypes that opt out. */
    default boolean pourSideAllowed(Direction side) {
        return side == Direction.UP;
    }

    default boolean canAcceptPartialPour(Direction side, MaterialStack stack) {
        return pourSideAllowed(side) && standardCheck(stack);
    }

    /** Old {@code pour}: no side handling, the caller checked first. */
    @Nullable
    default MaterialStack pour(MaterialStack stack) {
        return standardAdd(stack);
    }

    default boolean canAcceptPartialFlow(MaterialStack stack) {
        return standardCheck(stack);
    }

    @Nullable
    default MaterialStack flow(MaterialStack stack) {
        return standardAdd(stack);
    }

    /** NBT form used by the foundry blocks: {@code type} (string id) and {@code amount}. */
    default void saveBase(CompoundTag tag) {
        ResourceLocation type = type();
        if (type != null) tag.putString("type", type.toString());
        tag.putInt("amount", amount());
    }

    /** Restores {@link #saveBase(CompoundTag)} and clamps to the current capacity. */
    default void loadBase(CompoundTag tag) {
        ResourceLocation parsed = tag.contains("type") ? ResourceLocation.tryParse(tag.getString("type")) : null;
        setType(parsed);
        int loaded = tag.getInt("amount");
        int capacity = capacity();
        if (capacity > 0 && loaded > capacity) loaded = capacity;
        setAmount(Math.max(0, loaded));
    }
}
