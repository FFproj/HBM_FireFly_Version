package org.ffp.hbm1201machine.common.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Old {@code ItemSoyuz} (missile_soyuz): one item id with three skins stored in NBT {@code skin}. */
public class SoyuzItem extends Item {

    public SoyuzItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static int getSkin(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(2, tag.getInt("skin")));
    }

    public static void setSkin(ItemStack stack, int skin) {
        int clamped = Math.max(0, Math.min(2, skin));
        stack.getOrCreateTag().putInt("skin", clamped);
        stack.getOrCreateTag().putInt("CustomModelData", clamped);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        int skin = getSkin(stack);
        tooltip.add(Component.translatable("item.hbm1201machine.missile_soyuz.desc"));
        tooltip.add(Component.translatable("item.hbm1201machine.missile_soyuz.skin." + skin));
    }
}
