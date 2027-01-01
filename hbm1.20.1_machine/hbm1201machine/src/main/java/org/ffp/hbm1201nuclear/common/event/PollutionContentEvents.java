package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.api.hazard.ProtectionClass;
import com.fireflytech.core.api.hazard.ProtectionRegistry;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.common.config.Config;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code ModEventHandler.onBlockBreak} heavy-metal branch: breaking a block inside a heavy-metal
 * cloud gives lead poisoning (5/10/25 → level I/II/III), unless the helmet stops fine particles.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PollutionContentEvents {

    private PollutionContentEvents() {}

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!Config.pollutionEnabled || !Config.pollutionLeadFromBlocks) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (ProtectionRegistry.hasProtection(player, ProtectionClass.PARTICLE_FINE)) return;

        BlockPos pos = event.getPos();
        float metal = PollutionSystem.get(level, pos, PollutionType.HEAVYMETAL);
        if (metal < 5.0F) return;

        int amplifier = metal < 10.0F ? 0 : metal < 25.0F ? 1 : 2;
        player.addEffect(new MobEffectInstance(ModEffects.LEAD.get(), 100, amplifier));
    }
}
