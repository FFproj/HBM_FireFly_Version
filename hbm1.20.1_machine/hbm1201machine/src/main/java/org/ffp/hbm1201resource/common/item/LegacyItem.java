package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.item.Item;

/** A ported legacy item with a stable legacy registry id and no special behaviour. */
public class LegacyItem extends Item {

    private final String id;

    public LegacyItem(Properties properties, LegacyItemData.LegacyItemInfo info) {
        this(properties, info.id());
    }

    public LegacyItem(Properties properties, String id) {
        super(properties);
        this.id = id;
    }

    public String legacyId() {
        return id;
    }
}
