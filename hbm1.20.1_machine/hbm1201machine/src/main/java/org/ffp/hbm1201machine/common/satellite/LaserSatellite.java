package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteAction;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Set;

/** Old {@code SatelliteLaser}: surface strike with a 10 s cooldown (tooltip says 15 s). */
public final class LaserSatellite extends Satellite {

    public static final ResourceLocation ID = new ResourceLocation("hbm1201machine", "laser");
    public static final long COOLDOWN_MS = 10_000L;

    public static final SatelliteType TYPE = new SatelliteType() {
        @Override
        public @NotNull ResourceLocation id() {
            return ID;
        }

        @Override
        public @NotNull Satellite create() {
            return new LaserSatellite();
        }

        @Override
        public Item item() {
            return ModItems.SAT_LASER.get();
        }
    };

    public long lastOp;

    @Override
    public SatelliteType type() {
        return TYPE;
    }

    @Override
    public SatelliteInterface interfaceType() {
        return SatelliteInterface.PANEL;
    }

    @Override
    public Set<SatelliteAction> actions() {
        return EnumSet.of(SatelliteAction.HAS_MAP, SatelliteAction.SHOW_COORDS,
            SatelliteAction.CAN_CLICK);
    }

    @Override
    public void writeToNbt(CompoundTag tag) {
        super.writeToNbt(tag);
        tag.putLong("lastOp", lastOp);
    }

    @Override
    public void readFromNbt(CompoundTag tag) {
        super.readFromNbt(tag);
        lastOp = tag.getLong("lastOp");
    }

    @Override
    public void onClick(ServerLevel level, int x, int z) {
        // Feature gate (分析/1030): orbital strikes can be disabled without disabling satellites.
        if (!org.ffp.hbm1201machine.common.config.FeatureConfig.strikesEnabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (lastOp + COOLDOWN_MS > now) {
            return;
        }
        lastOp = now;
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        level.explode(null, x + 0.5D, y, z + 0.5D, 10.0F, true,
            Level.ExplosionInteraction.TNT);
    }
}
