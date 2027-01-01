package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 1091: RBMK recycling pellet with the old 0..9 depletion/xenon stage stored in NBT.
 *
 * <p>1.7 used item metadata ({@code 0..4} depletion, {@code 5..9} the same stage xenon-poisoned);
 * CE ported it as a data component. The port has no data-component layer, so the stage lives in
 * the stack tag {@code rbmkStage} (absent = stage 0, fresh). Disassembly writes it and SILEX
 * stage recipes read it.</p>
 */
public class RbmkPelletItem extends Item {

    public static final String TAG_STAGE = "rbmkStage";
    public static final int MAX_STAGE = 9;

    public RbmkPelletItem(Properties properties) {
        super(properties);
    }

    /** 1.7 metadata-style stage 0..9; 0 when absent or the stack is not a pellet. */
    public static int stage(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof RbmkPelletItem)) {
            return 0;
        }
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Mth.clamp(tag.getInt(TAG_STAGE), 0, MAX_STAGE);
    }

    public static boolean isPellet(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof RbmkPelletItem;
    }

    /** Builds a pellet stack at the given 0..9 stage; stage 0 carries no tag (old meta 0). */
    public static ItemStack withStage(Item item, int stage) {
        ItemStack stack = new ItemStack(item);
        int clamped = Mth.clamp(stage, 0, MAX_STAGE);
        if (clamped != 0) {
            stack.getOrCreateTag().putInt(TAG_STAGE, clamped);
            // 1093: item-model overrides select the depletion/xenon overlay by CustomModelData.
            stack.getOrCreateTag().putInt("CustomModelData", clamped);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        int meta = stage(stack);
        tooltip.add(Component.translatable("trait.rbmk.pellet.recycling")
            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        switch (meta % 5) {
            case 0 -> tooltip.add(Component.translatable("trait.rbmk.pellet.brandNew")
                .withStyle(ChatFormatting.GOLD));
            case 1 -> tooltip.add(Component.translatable("trait.rbmk.pellet.barelyDepleted")
                .withStyle(ChatFormatting.YELLOW));
            case 2 -> tooltip.add(Component.translatable("trait.rbmk.pellet.moderatelyDepleted")
                .withStyle(ChatFormatting.GREEN));
            case 3 -> tooltip.add(Component.translatable("trait.rbmk.pellet.highlyDepleted")
                .withStyle(ChatFormatting.DARK_GREEN));
            default -> tooltip.add(Component.translatable("trait.rbmk.pellet.fullyDepleted")
                .withStyle(ChatFormatting.DARK_GRAY));
        }
        if (meta >= 5) {
            tooltip.add(Component.translatable("trait.rbmk.pellet.xenon")
                .withStyle(ChatFormatting.DARK_PURPLE));
        }
    }
}
