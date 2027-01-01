package org.ffp.hbm1201machine.common.item;

import net.minecraft.world.item.Item;

/** One of the eleven old {@code drive} subtypes (see {@link DriveType}). */
public class DriveItem extends Item {

    private final DriveType type;

    public DriveItem(DriveType type) {
        super(properties());
        this.type = type;
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Item.Properties properties() {
        return new Item.Properties();
    }

    public DriveType type() {
        return type;
    }
}
