package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Old {@code SatelliteResonator}: teleports the player to the designated coordinates (no cooldown). */
public final class ResonatorSatellite extends Satellite {

    public static final ResourceLocation ID = new ResourceLocation("hbm1201machine", "resonator");

    public static final SatelliteType TYPE = new SatelliteType() {
        @Override
        public @NotNull ResourceLocation id() {
            return ID;
        }

        @Override
        public @NotNull Satellite create() {
            return new ResonatorSatellite();
        }

        @Override
        public Item item() {
            return ModItems.SAT_RESONATOR.get();
        }
    };

    @Override
    public SatelliteType type() {
        return TYPE;
    }

    @Override
    public SatelliteInterface interfaceType() {
        return SatelliteInterface.COORD;
    }

    @Override
    public void onCoordAction(ServerLevel level, @Nullable ServerPlayer player, int x, int y, int z) {
        if (player == null) {
            return;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.teleportTo(level, x + 0.5D, y, z + 0.5D, player.getYRot(), player.getXRot());
        level.playSound(null, x + 0.5D, y, z + 0.5D,
            SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
