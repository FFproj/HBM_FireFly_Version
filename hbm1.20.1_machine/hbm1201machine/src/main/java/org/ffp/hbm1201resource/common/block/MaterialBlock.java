package org.ffp.hbm1201resource.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.hazard.HazardRegistry;
import com.fireflytech.core.api.hazard.HazardType;
import com.fireflytech.core.api.radiation.RadiationSystem;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201resource.common.material.MaterialInfo;

import java.util.Set;

/**
 * A generated material storage block (old BLOCK autogen shape).
 *
 * <p>Old {@code BlockHazard#onBlockAdded}: {@code rad = item RADIATION level × 0.1}, then a
 * scheduled update every 20 ticks adds that amount to the chunk field and reschedules itself.
 * This is why a block of uranium irradiates its chunk while uranium <em>ore</em> stays inert
 * (the old ore blacklist still applies in {@code ModHazards}).</p>
 *
 * <p>Old {@code ExtDisplayEffect.RADFOG} blocks spawn {@code townaura} on every exposed face in
 * {@code randomDisplayTick}; the port keeps that cue for the same material list.</p>
 */
public class MaterialBlock extends Block {

    /** Old {@code setDisplayEffect(ExtDisplayEffect.RADFOG)} material ids. */
    private static final Set<String> RAD_FOG = Set.of(
        "u233", "u235", "neptunium", "mox_fuel", "plutonium", "pu239", "pu240", "pu_mix",
        "plutonium_fuel");

    /**
     * Old {@code setDisplayEffect(ExtDisplayEffect.SCHRAB)} material ids. The old list also had
     * schraranium and schrabidium fuel blocks; those materials are not generated in this port.
     */
    private static final Set<String> SCHRAB = Set.of(
        "schrabidium", "schrabidate", "solinium");

    private final MaterialInfo material;
    /** Lazily resolved old {@code rad}; constant per block type. */
    private float radiation = -1.0F;

    public MaterialBlock(BlockBehaviour.Properties properties, MaterialInfo material) {
        super(properties);
        this.material = material;
    }

    public MaterialInfo material() {
        return material;
    }

    private float radiation() {
        if (radiation < 0.0F) {
            radiation = HazardRegistry.level(new ItemStack(this), HazardType.RADIATION) * 0.1F;
        }
        return radiation;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && radiation() > 0.0F) {
            level.scheduleTick(pos, this, 20);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        float rad = radiation();
        if (rad <= 0.0F) return;
        RadiationSystem.pulse(level, pos, rad);
        level.scheduleTick(pos, this, 20);
    }

    /**
     * Old {@code BlockHazard.sPart}: one particle per exposed face. RADFOG blocks spawn the town
     * aura (now {@code MYCELIUM}) and SCHRAB blocks spawn the cyan {@code schrabfog} aura. Along
     * the face axis the old offset is a {@code [0,1)} roll in the step direction; the other two
     * axes get a ±1.5 spread.
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean radFog = RAD_FOG.contains(material.id());
        boolean schrab = SCHRAB.contains(material.id());
        if (!radFog && !schrab) return;

        for (Direction dir : Direction.values()) {
            if (!level.getBlockState(pos.relative(dir)).isAir()) continue;

            double x = pos.getX() + 0.5D + dir.getStepX() * 0.5D
                + (dir.getStepX() != 0 ? random.nextDouble() * dir.getStepX()
                                       : random.nextDouble() * 3.0D - 1.5D);
            double y = pos.getY() + 0.5D + dir.getStepY() * 0.5D
                + (dir.getStepY() != 0 ? random.nextDouble() * dir.getStepY()
                                       : random.nextDouble() * 3.0D - 1.5D);
            double z = pos.getZ() + 0.5D + dir.getStepZ() * 0.5D
                + (dir.getStepZ() != 0 ? random.nextDouble() * dir.getStepZ()
                                       : random.nextDouble() * 3.0D - 1.5D);

            if (radFog) {
                level.addParticle(ParticleTypes.MYCELIUM, x, y, z, 0.0D, 0.0D, 0.0D);
            }
            if (schrab) {
                level.addParticle(ModParticles.SCHRAB_FOG.get(), x, y, z, 0.0D, 0.0D, 0.0D);
            }
        }
    }
}
