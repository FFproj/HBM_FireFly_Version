package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201nuclear.common.block.IBomb;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * Old {@code ItemLaserDetonator}: aim at a bomb block and click, up to 500 blocks away.
 *
 * <p>The old item drew a red dust beam up to 15 blocks long on the client and reported the
 * {@link IBomb.BombReturnCode} in chat; both are kept.</p>
 */
public class LaserDetonatorItem extends Item {

    /** Old {@code Library.rayTrace(player, 500, 1)}. */
    private static final double RANGE = 500.0D;
    /** Old client beam length. */
    private static final double BEAM = 15.0D;

    public LaserDetonatorItem() {
        super(properties());
    }

    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HitResult hit = player.pick(RANGE, 1.0F, false);

        if (level.isClientSide) {
            if (hit.getType() == HitResult.Type.BLOCK) {
                spawnBeam(level, player, (BlockHitResult) hit);
            }
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        IBomb.BombReturnCode code = hit.getType() == HitResult.Type.BLOCK
            ? detonate(level, ((BlockHitResult) hit).getBlockPos())
            : IBomb.BombReturnCode.ERROR_NO_BOMB;

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            code.wasSuccessful() ? ModSounds.TECH_BLEEP.get() : ModSounds.TECH_BOOP.get(),
            SoundSource.PLAYERS, 1.0F, 1.0F);
        ChatFormatting color = code.wasSuccessful() ? ChatFormatting.YELLOW : ChatFormatting.RED;
        player.displayClientMessage(prefix(stack).append(
            Component.translatable(code.translationKey()).withStyle(color)), false);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    /** The laser's effect on the aimed block: only live {@link IBomb}s detonate. */
    public static IBomb.BombReturnCode detonate(Level level, BlockPos pos) {
        if (level.getBlockState(pos).getBlock() instanceof IBomb bomb) {
            return bomb.explode(level, pos);
        }
        return IBomb.BombReturnCode.ERROR_NO_BOMB;
    }

    /** Old client beam: red dust from the player toward the hit point, capped at 15 blocks. */
    private static void spawnBeam(Level level, Player player, BlockHitResult hit) {
        Vec3 start = player.getEyePosition(1.0F);
        Vec3 target = hit.getLocation();
        double length = Math.min(start.distanceTo(target), BEAM);
        Vec3 direction = target.subtract(start);
        if (direction.lengthSqr() < 1.0E-4D) return;
        direction = direction.normalize();

        DustParticleOptions red = new DustParticleOptions(new Vector3f(1.0F, 0.1F, 0.1F), 1.0F);
        for (int i = 0; i < (int) length; i++) {
            double distance = level.random.nextDouble() * length;
            double x = player.getX() + direction.x * distance;
            double y = player.getY() + player.getEyeHeight() + direction.y * distance;
            double z = player.getZ() + direction.z * distance;
            level.addParticle(red, x, y, z, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.hbm1201nuclear.detonator_laser.tooltip"));
    }

    private static MutableComponent prefix(ItemStack stack) {
        return Component.literal("[").withStyle(ChatFormatting.DARK_AQUA)
            .append(stack.getHoverName().copy().withStyle(ChatFormatting.DARK_AQUA))
            .append(Component.literal("] ").withStyle(ChatFormatting.DARK_AQUA));
    }
}
