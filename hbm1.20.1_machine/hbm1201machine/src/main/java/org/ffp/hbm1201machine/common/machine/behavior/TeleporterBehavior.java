package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.item.LinkerItem;
import org.joml.Vector3f;

import java.util.List;

/**
 * Old {@code TileEntityMachineTeleporter}: a 1.5M FE pad that teleports every entity standing in
 * its 0.5×2×0.5 column to a stored destination, costing 1M FE per entity.
 *
 * <p>The destination is written by {@code LinkerItem} (old {@code ItemTeleLink}, id {@code linker}).
 * Cross-dimension jumps use {@link ServerPlayer#teleportTo(ServerLevel, double, double, double,
 * float, float)} for players and {@link Entity#changeDimension(ServerLevel)} for other entities.
 * The behaviour NBT is pushed to tracking clients every 15 ticks for the particle effect, mirroring
 * the old {@code networkPackNT(15)}.
 */
public final class TeleporterBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_teleporter";
    public static final long CAPACITY = 1_500_000L;
    public static final long CONSUMPTION = 1_000_000L;
    private static final int SYNC_INTERVAL = 15;

    /** {@code null} = no destination (old targetY == -1). */
    private BlockPos target;
    private ResourceKey<Level> targetDim = Level.OVERWORLD;
    private int syncTicks;

    public void setTarget(BlockPos target, ResourceKey<Level> dimension) {
        this.target = target.immutable();
        this.targetDim = dimension;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (target != null) {
            BlockPos pos = be.getBlockPos();
            AABB area = new AABB(pos.getX() + 0.25D, pos.getY(), pos.getZ() + 0.25D,
                pos.getX() + 0.75D, pos.getY() + 2.0D, pos.getZ() + 0.75D);
            for (Entity entity : level.getEntities(null, area)) {
                teleport(be, entity);
            }
        }
        if (++syncTicks >= SYNC_INTERVAL) {
            syncTicks = 0;
            level.sendBlockUpdated(be.getBlockPos(), be.getLevel().getBlockState(be.getBlockPos()),
                be.getLevel().getBlockState(be.getBlockPos()), Block.UPDATE_CLIENTS);
        }
    }

    private void teleport(MachineHost be, Entity entity) {
        if (target == null) return;
        if (be.getEnergyStoredLong() < CONSUMPTION) return;
        if (!(be.getLevel() instanceof ServerLevel level)) return;
        ServerLevel destination = level.getServer().getLevel(targetDim);
        if (destination == null) return;

        double x = target.getX() + 0.5D;
        // 1.7 Entity#getYOffset no longer exists; getMyRidingOffset is the closest equivalent
        // (0 for players/most mobs, which is what the old default returned).
        double y = target.getY() + 1.5D + entity.getMyRidingOffset();
        double z = target.getZ() + 0.5D;
        level.playSound(null, entity.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
            SoundSource.PLAYERS, 1.0F, 1.0F);

        if (entity instanceof ServerPlayer player) {
            player.teleportTo(destination, x, y, z, player.getYRot(), player.getXRot());
        } else if (destination == level) {
            entity.teleportTo(x, y, z);
            entity.setDeltaMovement(Vec3.ZERO);
        } else {
            Entity moved = entity.changeDimension(destination);
            if (moved == null) return;
            moved.teleportTo(x, y, z);
            moved.setDeltaMovement(Vec3.ZERO);
        }

        level.playSound(null, be.getBlockPos(), SoundEvents.ENDERMAN_TELEPORT,
            SoundSource.BLOCKS, 1.0F, 1.0F);
        be.extractEnergyLong(CONSUMPTION);
    }

    /**
     * Fallback for the linker: if the item's {@code useOn} did not consume the click (sneaking,
     * stale client prediction, ...), the block still receives it and binds here.
     */
    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        if (!(be instanceof MachineBlockEntity machine)) return false;
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(ModItems.LINKER.get())) return false;
        if (machine.getLevel() != null && machine.getLevel().isClientSide) return true;
        return LinkerItem.applyToTeleporter(machine, held, player);
    }

    @Override
    public void clientTick(MachineHost be) {
        if (target == null || be.getEnergyStoredLong() < CONSUMPTION) return;
        Level level = be.getLevel();
        if (level == null) return;
        BlockPos pos = be.getBlockPos();
        double x = pos.getX() + 0.5D + level.random.nextGaussian() * 0.25D;
        double y = pos.getY() + 1.0D + level.random.nextDouble() * 2.0D;
        double z = pos.getZ() + 0.5D + level.random.nextGaussian() * 0.25D;
        level.addParticle(new DustParticleOptions(new Vector3f(0.4F, 0.8F, 1.0F), 1.0F),
            x, y, z, 0.0D, 0.0D, 0.0D);
    }

    @Override
    public void save(net.minecraft.nbt.CompoundTag tag, MachineHost be) {
        tag.putInt("targetX", target == null ? -1 : target.getX());
        tag.putInt("targetY", target == null ? -1 : target.getY());
        tag.putInt("targetZ", target == null ? -1 : target.getZ());
        tag.putString("targetDim", targetDim.location().toString());
    }

    @Override
    public void load(net.minecraft.nbt.CompoundTag tag, MachineHost be) {
        int x = tag.getInt("targetX");
        int y = tag.getInt("targetY");
        int z = tag.getInt("targetZ");
        target = y < 0 ? null : new BlockPos(x, y, z);
        ResourceLocation dim = ResourceLocation.tryParse(tag.getString("targetDim"));
        targetDim = dim == null ? Level.OVERWORLD
            : ResourceKey.create(Registries.DIMENSION, dim);
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        if (target == null) {
            return List.of(Component.translatable(
                "status.hbm1201machine.machine_teleporter.no_target").getString());
        }
        return List.of(Component.translatable("status.hbm1201machine.machine_teleporter.line",
            host.getEnergyStoredLong(), CAPACITY, target.getX(), target.getY(), target.getZ(),
            targetDim.location().toString()).getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(target == null ? MachineStatus.IDLE : MachineStatus.WORKING,
            Component.translatable(target == null
                ? "status.hbm1201machine.machine_teleporter.no_target"
                : "status.hbm1201machine.machine_teleporter.name"));
    }
}
