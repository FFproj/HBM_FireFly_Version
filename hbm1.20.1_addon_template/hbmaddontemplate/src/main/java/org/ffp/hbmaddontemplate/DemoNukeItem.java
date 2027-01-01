package org.ffp.hbmaddontemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.radiation.RadiationSystem;

/**
 * Reference item: right-click a block to run a paced blast with the addon's own shape, then add
 * radiation and pollution through the core APIs. Everything here is addon-side; core installs the
 * engines, scheduler and saved data.
 */
public class DemoNukeItem extends Item {

    public DemoNukeItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
            ExplosionEngine.detonateScheduled(level, pos,
                ExplosionSpec.builder(ExplosionType.NUKE)
                    .radius(12.0F)
                    .radiation(200.0F)
                    .entityDamage(1.0D)
                    .shape(DemoNukeShape.ID)
                    .build());
            RadiationSystem.pulseArea(level, pos, 50.0D, 12.0D);
            PollutionSystem.add(level, pos, PollutionType.SOOT, 2.0F);

            if (context.getPlayer() == null || !context.getPlayer().isCreative()) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
