package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.level.Level;

/** Blue SA328 chicken: a vanilla chicken with a custom texture. AI/attributes are inherited. */
public class Sa328Chicken extends Chicken {

    public Sa328Chicken(EntityType<? extends Chicken> type, Level level) {
        super(type, level);
    }
}
