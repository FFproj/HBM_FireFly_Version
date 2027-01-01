package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code BlockFallout#onBlockClicked}: left-clicking an ash layer contaminates the player with
 * {@code ContaminationEffect(1, 200, false)} — 1 RAD/s for 10 seconds.
 *
 * <p>The port has no timed contamination effects, so the closest equivalent is the shortened
 * radiation effect used by {@code FalloutBlock#stepOn}: level 0 for 10 seconds (10 RAD total at
 * the effect's 0.05 RAD/s). Creative players are exempt, like the old {@code onEntityWalking}
 * check (the old click handler did not check creative, but a creative player never takes the
 * dose anyway).</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FalloutBlockEvents {

    private static final int CLICK_RADIATION_TICKS = 10 * 20;

    private FalloutBlockEvents() {}

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide
            || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) {
            return;
        }
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (!state.is(ModBlocks.BLOCK_FALLOUT.get())) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player && !player.isCreative()) {
            ModEffects.giveRadiation(player, CLICK_RADIATION_TICKS, 0);
        }
    }
}
