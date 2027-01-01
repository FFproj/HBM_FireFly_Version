package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.api.satellite.SatelliteType;
import com.fireflytech.core.common.satellite.SatelliteSavedData;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code SatelliteHorizons} (Gerald): single-use coordinator callback. The old entity spawn
 * (EntityTom) is not ported; the broadcast and one-shot flag are kept.
 */
public final class HorizonsSatellite extends Satellite {

    public static final ResourceLocation ID = new ResourceLocation("hbm1201machine", "horizons");

    public static final SatelliteType TYPE = new SatelliteType() {
        @Override
        public @NotNull ResourceLocation id() {
            return ID;
        }

        @Override
        public @NotNull Satellite create() {
            return new HorizonsSatellite();
        }

        @Override
        public Item item() {
            return ModItems.SAT_GERALD.get();
        }
    };

    public boolean used;

    @Override
    public SatelliteType type() {
        return TYPE;
    }

    /** Old {@code SatelliteHorizons.getInfo}: the Gerald name plus spent/ready. */
    @Override
    public java.util.List<Component> info(net.minecraft.world.level.Level level) {
        return java.util.List.of(
            Component.translatable(ModItems.SAT_GERALD.get().getDescriptionId()),
            Component.translatable(used ? "satellite.spent" : "satellite.ready"));
    }

    @Override
    public SatelliteInterface interfaceType() {
        return SatelliteInterface.COORD;
    }

    @Override
    public void writeToNbt(CompoundTag tag) {
        super.writeToNbt(tag);
        tag.putBoolean("used", used);
    }

    @Override
    public void readFromNbt(CompoundTag tag) {
        super.readFromNbt(tag);
        used = tag.getBoolean("used");
    }

    @Override
    public void onCoordAction(ServerLevel level, @Nullable ServerPlayer player, int x, int y, int z) {
        if (used) {
            return;
        }
        used = true;
        SatelliteSavedData data = SatelliteSavedData.get(level);
        data.setDirty();
        if (level.getServer() != null) {
            level.getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("Horizons has been activated."), false);
        }
    }
}
