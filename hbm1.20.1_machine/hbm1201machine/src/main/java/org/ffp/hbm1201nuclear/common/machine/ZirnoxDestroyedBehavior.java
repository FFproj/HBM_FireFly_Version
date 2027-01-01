package org.ffp.hbm1201nuclear.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.fireflytech.core.api.hazard.HazmatRegistry;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.radiation.RadiationSystem;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import com.fireflytech.core.common.radiation.RadiationBuffer;
import com.fireflytech.core.common.radiation.RadiationImmunity;

import java.util.List;

/**
 * Old {@code TileEntityZirnoxDestroyed}: the wreck left after a meltdown.
 *
 * <p>While on fire it emits the old {@code rbmkflame} billboard every 50 ticks and plays the fire
 * sound, radiates everything nearby and slowly cools down (the old {@code rand.nextInt(5000)}
 * extinguish roll). The old foam-extinguish branch is not ported — the foam blocks do not exist in
 * this port yet.</p>
 */
public final class ZirnoxDestroyedBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_zirnox_destroyed";

    private boolean onFire = true;

    public boolean isOnFire() {
        return onFire;
    }

    @Override
    public void serverTick(MachineHost be) {
        if (be.getLevel().isClientSide()) return;
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();

        if (onFire && level.random.nextInt(5000) == 0) {
            onFire = false;
            be.setChanged();
        }

        if (onFire && level.getGameTime() % 50 == 0) {
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ModParticles.RBMK_FLAME.get(),
                    pos.getX() + 0.25D + level.random.nextDouble() * 0.5D,
                    pos.getY() + 1.75D,
                    pos.getZ() + 0.25D + level.random.nextDouble() * 0.5D,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
                1.0F + level.random.nextFloat(), level.random.nextFloat() * 0.7F + 0.3F);
        }

        // Old radiate() ran every tick; this pass runs once per second, so the per-tick amount is
        // multiplied by 20 to keep the same dose per second.
        if (level.getGameTime() % 20 == 0) {
            radiate(level, pos);
        }
    }

    /**
     * Old {@code radiate}: every living entity within 100 blocks receives
     * {@code rads / blockResistance / distance²}, where {@code rads} is 500,000 while burning and
     * 75,000 after cooling. The block resistance is the sum along the line of sight, so walls
     * shield. Players get the old {@code calculateRadiationMod} (hazmat) reduction.
     */
    private void radiate(Level level, BlockPos pos) {
        double rads = onFire ? 500_000.0D : 75_000.0D;
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 0.5D;
        double cz = pos.getZ() + 0.5D;

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
            new AABB(pos).inflate(100.0D))) {
            if (RadiationImmunity.isImmune(entity)) continue;
            Vec3 vec = new Vec3(entity.getX() - cx, entity.getEyeY() - cy, entity.getZ() - cz);
            double len = Math.max(vec.length(), 1.0D);
            Vec3 dir = vec.normalize();

            double resistance = 0.0D;
            for (int i = 1; i < len; i++) {
                BlockPos target = BlockPos.containing(cx + dir.x * i, cy + dir.y * i, cz + dir.z * i);
                resistance += level.getBlockState(target).getBlock().getExplosionResistance();
            }
            if (resistance < 1.0D) resistance = 1.0D;

            double dose = rads / resistance / (len * len) * 20.0D;
            // Old radiate() went through ContaminationUtil.contaminate, so the raw amount also
            // fed the geiger/dosimeter environment buffer.
            RadiationBuffer.add(entity, dose);
            double attenuation = entity instanceof Player player
                ? HazmatRegistry.attenuation(player) : 1.0D;
            RadiationSystem.addDose(entity, dose * attenuation);

            if (onFire && len < 5.0D) {
                entity.setSecondsOnFire(2);
            }
        }
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(
            onFire ? "§cBURNING" : "§7COOLED",
            "§eRadiation field active");
    }

    @Override
    public void onBroken(MachineHost be, Level level, BlockPos pos) {
        // Old getDrops subset that exists in this port (concrete_smooth/pipe/grate/fallout do not).
        Block.popResource(level, pos, new ItemStack(ModItems.DEBRIS_METAL.get(), 6));
        Block.popResource(level, pos, new ItemStack(ModItems.DEBRIS_GRAPHITE.get(), 2));
        Block.popResource(level, pos, new ItemStack(ModItems.DEBRIS_CONCRETE.get(), 2));
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.putBoolean("onFire", onFire);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        onFire = tag.getBoolean("onFire");
    }
}
