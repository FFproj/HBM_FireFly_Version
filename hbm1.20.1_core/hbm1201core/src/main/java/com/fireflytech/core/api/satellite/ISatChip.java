package com.fireflytech.core.api.satellite;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Item that carries a satellite frequency (old {@code com.hbm.items.ISatChip}). Every satellite item,
 * the satellite ID-chip and the interface/designator items implement this.
 *
 * <p>The frequency is stored in the stack's NBT under {@value #FREQ_TAG} (int, default {@code 0}),
 * matching the old mod's key so the semantics are recognizable. The static helpers are item-agnostic
 * and safe to call with any stack (non-chip stacks read {@code 0} and ignore writes).
 */
public interface ISatChip {

    String FREQ_TAG = "freq";

    default int getFreq(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return 0;
        }
        return tag.getInt(FREQ_TAG);
    }

    default void setFreq(ItemStack stack, int freq) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(FREQ_TAG, freq);
    }

    /** Frequency of the stack, or {@code 0} when the stack is not a chip. */
    static int getFreqS(@Nullable ItemStack stack) {
        if (stack == null) {
            return 0;
        }
        if (stack.getItem() instanceof ISatChip chip) {
            return chip.getFreq(stack);
        }
        return 0;
    }

    /** Writes the frequency when the stack is a chip; a no-op otherwise. */
    static void setFreqS(@Nullable ItemStack stack, int freq) {
        if (stack == null) {
            return;
        }
        if (stack.getItem() instanceof ISatChip chip) {
            chip.setFreq(stack, freq);
        }
    }
}
