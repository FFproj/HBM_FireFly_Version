package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;

/** Green wildfire phantom: a vanilla phantom with a custom texture. AI/attributes are inherited. */
public class WildfirePhantom extends Phantom {

    public WildfirePhantom(EntityType<? extends Phantom> type, Level level) {
        super(type, level);
    }
}
