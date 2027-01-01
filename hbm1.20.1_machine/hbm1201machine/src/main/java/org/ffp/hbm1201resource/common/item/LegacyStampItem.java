package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Old {@code ItemStamp}: a single-type press die. Material stamps have a durability; Desh stamps
 * have durability 0 in the old mod, which means they never wear out.
 *
 * <p>Durability is plain {@link Item.Properties#durability(int)}; {@link #wear(ItemStack)} returns
 * true when the stamp broke and the caller must remove it.
 */
public class LegacyStampItem extends Item {

    private final StampType type;

    public LegacyStampItem(Properties properties, StampType type, int durability) {
        super(durability > 0 ? properties.durability(durability) : properties);
        this.type = type;
    }

    public StampType stampType() {
        return type;
    }

    /** One point of wear; returns true when the stamp is used up. Unbreakable stamps return false. */
    public static boolean wear(ItemStack stack) {
        if (!(stack.getItem() instanceof LegacyStampItem)) return false;
        if (!stack.isDamageableItem()) return false;
        int next = stack.getDamageValue() + 1;
        if (next >= stack.getMaxDamage()) return true;
        stack.setDamageValue(next);
        return false;
    }

}
