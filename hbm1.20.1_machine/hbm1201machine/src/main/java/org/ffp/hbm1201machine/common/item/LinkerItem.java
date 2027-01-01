package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.machine.behavior.TeleporterBehavior;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemTeleLink} (registered as {@code linker}): right-click any block to store that
 * position/dimension as the exit, then right-click a teleporter to write it into the machine.
 * The port stores the dimension as a {@link ResourceKey} string instead of the old int id.
 */
public class LinkerItem extends Item {

    private static final String X = "x";
    private static final String Y = "y";
    private static final String Z = "z";
    private static final String DIM = "dim";

    public LinkerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        var player = context.getPlayer();
        if (player == null || player.isShiftKeyDown()) return InteractionResult.PASS;

        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.behavior() instanceof TeleporterBehavior) {
            applyToTeleporter(machine, stack, player);
            player.swing(context.getHand());
            return InteractionResult.SUCCESS;
        }

        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(X, pos.getX());
        tag.putInt(Y, pos.getY());
        tag.putInt(Z, pos.getZ());
        tag.putString(DIM, level.dimension().location().toString());
        play(level, player, true);
        player.displayClientMessage(Component.literal(ChatFormatting.AQUA
            + "[TeleLink] Set teleporter exit to " + pos.getX() + ", " + pos.getY() + ", "
            + pos.getZ() + "."), false);
        player.swing(context.getHand());
        return InteractionResult.SUCCESS;
    }

    /**
     * Writes the stack's stored exit into a teleporter. Shared by {@link #useOn} and the
     * teleporter's own {@code onUse} fallback (the block may receive the click if the item path
     * is skipped, e.g. while sneaking or with a stale client prediction).
     */
    public static boolean applyToTeleporter(MachineBlockEntity machine, ItemStack stack,
                                            net.minecraft.world.entity.player.Player player) {
        Level level = machine.getLevel();
        if (level == null || level.isClientSide) return false;
        if (machine.behavior() instanceof TeleporterBehavior teleporter) {
            if (!stack.hasTag()) {
                play(level, player, false);
                player.displayClientMessage(Component.literal(
                    ChatFormatting.RED + "[TeleLink] No destination set!"), false);
                return true;
            }
            CompoundTag tag = stack.getTag();
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString(DIM));
            ResourceKey<Level> dimension = dim == null ? Level.OVERWORLD
                : ResourceKey.create(Registries.DIMENSION, dim);
            teleporter.setTarget(new BlockPos(tag.getInt(X), tag.getInt(Y), tag.getInt(Z)),
                dimension);
            machine.setChanged();
            level.sendBlockUpdated(machine.getBlockPos(), machine.getBlockState(),
                machine.getBlockState(), 3);
            play(level, player, true);
            player.displayClientMessage(Component.literal(ChatFormatting.AQUA
                + "[TeleLink] Teleporters destination has been set!"), false);
            return true;
        }
        return false;
    }

    private static void play(Level level, net.minecraft.world.entity.player.Player player,
                             boolean bleep) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            (bleep ? ModSounds.TECH_BLEEP : ModSounds.TECH_BOOP).get(),
            SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        if (!stack.hasTag()) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.linker.none")
                .withStyle(ChatFormatting.RED));
            return;
        }
        CompoundTag tag = stack.getTag();
        tooltip.add(Component.literal("X: " + tag.getInt(X)));
        tooltip.add(Component.literal("Y: " + tag.getInt(Y)));
        tooltip.add(Component.literal("Z: " + tag.getInt(Z)));
        tooltip.add(Component.literal("D: " + tag.getString(DIM)));
    }
}
