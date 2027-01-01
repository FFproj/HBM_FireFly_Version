package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201nuclear.common.block.IBomb;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code detonator_deadman} (an {@code ItemDrop}): link one bomb with shift-right-click, then
 * the switch fires when the item is dropped — including the automatic drop when the carrier dies.
 * The drop handling lives in {@code DeadmanDropEvents}.
 */
public class DeadmanDetonatorItem extends Item {

    private static final String X = "x";
    private static final String Y = "y";
    private static final String Z = "z";

    public DeadmanDetonatorItem() {
        super(properties());
    }

    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;

        BlockPos pos = context.getClickedPos();
        link(context.getItemInHand(), pos);

        Level level = context.getLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            ModSounds.TECH_BOOP.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
        if (!level.isClientSide) {
            player.displayClientMessage(prefix(context.getItemInHand()).append(
                Component.translatable("item.hbm1201nuclear.detonator.position_set")
                    .withStyle(ChatFormatting.GREEN)), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.hbm1201nuclear.detonator_deadman.tooltip.set"));
        tooltip.add(Component.translatable("item.hbm1201nuclear.detonator_deadman.tooltip.drop"));

        BlockPos pos = linkedPos(stack);
        if (pos == null) {
            tooltip.add(Component.translatable("item.hbm1201nuclear.detonator.no_position")
                .withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.translatable("item.hbm1201nuclear.detonator.linked",
                    pos.getX(), pos.getY(), pos.getZ())
                .withStyle(ChatFormatting.YELLOW));
        }
    }

    /** Old {@code ItemDrop.onEntityItemUpdate}: dropping the switch fires its linked bomb. */
    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Level level = entity.level();
        if (level.isClientSide) return false;
        BlockPos pos = linkedPos(stack);
        if (pos != null && level.isLoaded(pos)
            && level.getBlockState(pos).getBlock() instanceof IBomb bomb) {
            bomb.explode(level, pos);
        }
        // Old createExplosion(..., 0, true): a small puff where the switch lands.
        level.explode(entity, entity.getX(), entity.getY(), entity.getZ(), 0.0F,
            Level.ExplosionInteraction.NONE);
        entity.discard();
        return true;
    }

    public static void link(ItemStack stack, BlockPos pos) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(X, pos.getX());
        tag.putInt(Y, pos.getY());
        tag.putInt(Z, pos.getZ());
    }

    /** The linked bomb position, or {@code null} when the switch was never set. */
    @Nullable
    public static BlockPos linkedPos(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(X)) return null;
        return new BlockPos(tag.getInt(X), tag.getInt(Y), tag.getInt(Z));
    }

    private static MutableComponent prefix(ItemStack stack) {
        return Component.literal("[").withStyle(ChatFormatting.DARK_AQUA)
            .append(stack.getHoverName().copy().withStyle(ChatFormatting.DARK_AQUA))
            .append(Component.literal("] ").withStyle(ChatFormatting.DARK_AQUA));
    }
}
