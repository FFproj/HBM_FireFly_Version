package org.ffp.hbm1201machine.common.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemKeyPin}: a key/lock-pin item whose 3-digit pin code lives in NBT. The locksmith
 * table copies it between keys; {@code key_fake} can neither be changed nor copied.
 */
public class KeyPinItem extends Item {

    public static final String TAG_PINS = "pins";

    private final boolean canTransfer;

    public KeyPinItem(Properties properties, boolean canTransfer) {
        super(properties.stacksTo(1));
        this.canTransfer = canTransfer;
    }

    public boolean canTransfer() {
        return canTransfer;
    }

    public static int getPins(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(TAG_PINS);
    }

    public static void setPins(ItemStack stack, int pins) {
        stack.getOrCreateTag().putInt(TAG_PINS, pins);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        int pins = getPins(stack);
        tooltip.add(pins == 0
            ? Component.translatable("message.hbm1201machine.key_pin.not_set")
            : Component.translatable("message.hbm1201machine.key_pin.config", pins));
        if (!canTransfer) {
            tooltip.add(Component.translatable("message.hbm1201machine.key_pin.immutable"));
        }
    }
}
