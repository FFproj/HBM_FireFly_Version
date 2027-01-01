package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code detonator_de}: a dead man's explosive. Dropping it detonates a 15-power blast where
 * it lands (old {@code WeaponConfig.dropDead}, default on). The drop handling lives in
 * {@code DeadmanDropEvents}.
 */
public class DeadExplosiveItem extends Item {

    public DeadExplosiveItem() {
        super(properties());
    }

    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    /** Old {@code ItemDrop.onEntityItemUpdate}: a 15-power blast wherever it is dropped. */
    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Level level = entity.level();
        if (level.isClientSide) return false;
        // Old WeaponConfig.dropDead (default true).
        level.explode(entity, entity.getX(), entity.getY(), entity.getZ(), 15.0F,
            Level.ExplosionInteraction.TNT);
        entity.discard();
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.hbm1201nuclear.detonator_de.tooltip"));
    }
}
