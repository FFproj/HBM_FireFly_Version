package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;

/** Blue SA328 phantom: a vanilla phantom with a custom texture. AI/attributes are inherited. */
public class Sa328Phantom extends Phantom {

    public Sa328Phantom(EntityType<? extends Phantom> type, Level level) {
        super(type, level);
    }
}
