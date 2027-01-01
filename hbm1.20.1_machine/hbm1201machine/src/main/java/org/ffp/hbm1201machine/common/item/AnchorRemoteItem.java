package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemAnchorRemote}: a 1M FE / 10k-rate battery that binds a {@code teleanchor} block
 * and teleports the player back to it (10k FE per use).
 *
 * <ul>
 *   <li>right-click a teleport anchor: store its coordinates;</li>
 *   <li>right-click air (not sneaking): jump to the stored anchor (x+0.5, y+1, z+0.5),
 *       clear fall distance, portal particles + enderman sound, spend 10k FE;</li>
 *   <li>unbound / anchor missing / &lt;10k FE: vanilla orb "error" sound, no teleport.</li>
 * </ul>
 * Same dimension only (the old item stored bare x/y/z).
 */
public class AnchorRemoteItem extends BatteryItem {

    public static final int CAPACITY = 1_000_000;
    public static final int RATE = 10_000;
    public static final int COST = 10_000;

    private static final String X = "x";
    private static final String Y = "y";
    private static final String Z = "z";

    public AnchorRemoteItem(Properties properties) {
        super(properties.stacksTo(1), CAPACITY, RATE, RATE);
    }

    private static Block anchor() {
        return ModBlocks.MACHINES.get("teleanchor").get();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.getBlockState(pos).is(anchor())) return InteractionResult.PASS;
        if (!level.isClientSide && context.getPlayer() != null) {
            CompoundTag tag = context.getItemInHand().getOrCreateTag();
            tag.putInt(X, pos.getX());
            tag.putInt(Y, pos.getY());
            tag.putInt(Z, pos.getZ());
            level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,
                0.25F, 0.75F);
            context.getPlayer().displayClientMessage(Component.translatable(
                "message.hbm1201machine.anchor_remote.bound", pos.getX(), pos.getY(),
                pos.getZ()).withStyle(ChatFormatting.AQUA), false);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.contains(X)) {
                error(level, player);
                return InteractionResultHolder.success(stack);
            }
            BlockPos pos = new BlockPos(tag.getInt(X), tag.getInt(Y), tag.getInt(Z));
            if (!level.isLoaded(pos) || !level.getBlockState(pos).is(anchor())) {
                error(level, player);
                return InteractionResultHolder.success(stack);
            }
            int stored = BatteryItem.getStored(stack, capacity());
            if (stored < COST) {
                error(level, player);
                return InteractionResultHolder.success(stack);
            }
            BatteryItem.setStored(stack, stored - COST);

            if (player.isPassenger()) player.stopRiding();
            player.teleportTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
            player.fallDistance = 0.0F;
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
            if (level instanceof ServerLevel server) {
                for (int i = 0; i < 32; i++) {
                    server.sendParticles(ParticleTypes.PORTAL,
                        player.getX(), player.getY() + player.getRandom().nextDouble() * 2.0D,
                        player.getZ(), 1,
                        player.getRandom().nextGaussian(), 0.0D,
                        player.getRandom().nextGaussian(), 0.1D);
                }
            }
        }
        return InteractionResultHolder.success(stack);
    }

    private static void error(Level level, Player player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.25F, 0.75F);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(X)) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.anchor_remote.bound",
                tag.getInt(X), tag.getInt(Y), tag.getInt(Z)).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.anchor_remote.unbound")
                .withStyle(ChatFormatting.RED));
        }
    }
}
