package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.item.Item;

/**
 * Shredder blades (old {@code ItemBlades}). The item is a plain {@link Item} whose max damage is
 * the blade durability; {@code 0} means infinite (old {@code blades_desh}), which the shredder
 * behaviour detects with {@link Item#getMaxDamage()}.
 */
public class LegacyBladesItem extends LegacyItem {

    public LegacyBladesItem(Item.Properties properties, String id) {
        super(properties, id);
    }

    /** Old {@code ItemBlades(0)}: the blade never accumulates damage. */
    public boolean isInfinite() {
        return getMaxDamage() == 0;
    }
}
