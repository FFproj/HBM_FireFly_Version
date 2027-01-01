package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Old {@code ItemDemonCore}: the open core closes itself as soon as it comes to rest on the
 * ground.
 *
 * <p>The old code also spawned a screwdriver next to it (the one that popped the lid). The port
 * has no tool batch yet, so only the transformation is kept.</p>
 */
public class DemonCoreItem extends Item {

    public DemonCoreItem() {
        super(properties());
    }

    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Level level = entity.level();
        if (level.isClientSide || !entity.onGround()) return false;
        entity.setItem(new ItemStack(ModItems.DEMON_CORE_CLOSED.get()));
        return true;
    }
}
