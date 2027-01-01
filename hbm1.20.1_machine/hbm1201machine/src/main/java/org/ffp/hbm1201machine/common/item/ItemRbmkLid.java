package org.ffp.hbm1201machine.common.item;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity;

/** Old {@code ItemRBMKLid}: adds a lid to an uncovered RBMK column. */
public class ItemRbmkLid extends Item {

    private final boolean glass;

    public ItemRbmkLid(Properties properties) {
        this(properties, false);
    }

    public ItemRbmkLid(Properties properties, boolean glass) {
        super(properties);
        this.glass = glass;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof RbmkColumnBlockEntity column)
            || column.hasLid()) {
            return InteractionResult.PASS;
        }
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!level.isClientSide) {
            column.setLid(true, glass);
            context.getItemInHand().shrink(1);
            level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS,
                0.8F, 1.0F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
