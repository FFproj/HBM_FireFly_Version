package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.level.Level;

/** Green wildfire chicken: a vanilla chicken with a custom texture. AI/attributes are inherited. */
public class WildfireChicken extends Chicken {

    public WildfireChicken(EntityType<? extends Chicken> type, Level level) {
        super(type, level);
    }
}
