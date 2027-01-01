package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.block.LanternBlock;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/**
 * Old {@code TileEntityLantern}: once a second blinds every glyphid within 7.5 blocks of the lamp
 * at y+5.5. This port has no glyphid mob yet, so the sweep only matches glyphid entities
 * (registry path / class name) if any are added later; the ladder itself stays decorative.
 */
public class LanternBlockEntity extends BlockEntity {

    private static final int SWEEP_INTERVAL = 20;
    private static final double SWEEP_RADIUS = 7.5D;
    private static final double LAMP_HEIGHT = 5.5D;
    private static final int BLINDNESS_TICKS = 100;

    public LanternBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LANTERN.get(), pos, state);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
            worldPosition.getX() + 1.0D, worldPosition.getY() + 6.0D,
            worldPosition.getZ() + 1.0D);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  LanternBlockEntity lantern) {
        if (level.isClientSide || state.getValue(LanternBlock.CELL)) return;
        if (level.getGameTime() % SWEEP_INTERVAL != 0L) return;
        AABB sphere = new AABB(
            pos.getX() + 0.5D, pos.getY() + LAMP_HEIGHT, pos.getZ() + 0.5D,
            pos.getX() + 0.5D, pos.getY() + LAMP_HEIGHT, pos.getZ() + 0.5D)
            .inflate(SWEEP_RADIUS);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, sphere)) {
            if (isGlyphid(mob)) {
                mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLINDNESS_TICKS, 0));
            }
        }
    }

    private static boolean isGlyphid(Mob mob) {
        var key = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        return (key != null && key.getPath().contains("glyphid"))
            || mob.getClass().getName().toLowerCase(java.util.Locale.ROOT).contains("glyphid");
    }
}
