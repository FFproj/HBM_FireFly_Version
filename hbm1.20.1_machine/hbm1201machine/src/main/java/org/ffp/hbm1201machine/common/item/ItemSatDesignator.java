package org.ffp.hbm1201machine.common.item;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.common.satellite.SatelliteManager;

/**
 * Old {@code ItemSatDesignator}: ray-traces 300 blocks and sends the clicked block (plus the hit
 * face) to the linked satellite — coordinate actions for SAT_COORD, surface clicks for SAT_PANEL.
 */
public class ItemSatDesignator extends SatChipItem {

    public ItemSatDesignator(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            Satellite satellite = SatelliteManager.get(serverPlayer.serverLevel(), getFreq(stack));
            if (satellite != null) {
                HitResult hit = serverPlayer.pick(300.0D, 1.0F, false);
                if (hit instanceof BlockHitResult blockHit) {
                    BlockPos target = blockHit.getBlockPos().relative(blockHit.getDirection());
                    if (satellite.interfaceType() == SatelliteInterface.COORD) {
                        satellite.onCoordAction(serverPlayer.serverLevel(), serverPlayer,
                            target.getX(), target.getY(), target.getZ());
                    } else if (satellite.interfaceType() == SatelliteInterface.PANEL) {
                        satellite.onClick(serverPlayer.serverLevel(), target.getX(), target.getZ());
                    }
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
