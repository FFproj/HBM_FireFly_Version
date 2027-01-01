package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code com.hbm.blocks.generic.BarbedWire}: slows entities like a web and applies the
 * variant's damage / effect on contact. The wire is drawn from the old OBJ model and, like the old
 * block (collision box {@code null}), has no collision at all.
 */
public class BarbedWireBlock extends FacingDecoBlock {

    public enum Kind { NORMAL, FIRE, POISON, ACID, WITHER, ULTRA }

    private final Kind kind;

    public BarbedWireBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.makeStuckInBlock(state, new Vec3(0.25D, 0.05D, 0.25D));
        if (level.isClientSide) return;
        switch (kind) {
            case NORMAL -> entity.hurt(level.damageSources().cactus(), 2.0F);
            case FIRE -> {
                entity.hurt(level.damageSources().cactus(), 2.0F);
                entity.setSecondsOnFire(1);
            }
            case POISON -> {
                entity.hurt(level.damageSources().cactus(), 2.0F);
                if (entity instanceof LivingEntity living) {
                    living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 2));
                }
            }
            case ACID -> {
                entity.hurt(level.damageSources().cactus(), 2.0F);
                if (entity instanceof Player player) {
                    for (ItemStack armor : player.getArmorSlots()) {
                        if (!armor.isEmpty()) armor.hurtAndBreak(1, player, e -> { });
                    }
                }
            }
            case WITHER -> {
                entity.hurt(level.damageSources().cactus(), 2.0F);
                if (entity instanceof LivingEntity living) {
                    living.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 4));
                }
            }
            case ULTRA -> {
                entity.hurt(level.damageSources().cactus(), 5.0F);
                if (entity instanceof LivingEntity living) {
                    living.addEffect(new MobEffectInstance(ModEffects.RADIATION.get(), 100, 9));
                }
            }
        }
    }
}
