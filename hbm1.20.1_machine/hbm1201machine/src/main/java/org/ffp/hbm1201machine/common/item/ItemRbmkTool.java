package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkDisplayBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkDisplayBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemRBMKTool}: right-click an RBMK column to store its position, then right-click a
 * console, display or crane console to bind that position (the display can also be rotated).
 */
public class ItemRbmkTool extends Item {

    private static final String TAG_X = "posX";
    private static final String TAG_Y = "posY";
    private static final String TAG_Z = "posZ";

    public ItemRbmkTool(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        // Console/crane volumes are 2x4x5 / 2x2x3 structure cells whose own `use` forwards to the
        // master GUI. While holding this tool, resolve the master first so right-clicking a part
        // binds instead of opening the screen.
        if (state.getBlock() instanceof
            org.ffp.hbm1201machine.common.rbmk.RbmkStructurePartBlock
            && level.getBlockEntity(pos) instanceof
            com.fireflytech.core.common.blockentity.MachinePartBlockEntity part
            && part.getMasterPos() != null) {
            BlockPos master = part.getMasterPos();
            BlockState masterState = level.getBlockState(master);
            if (masterState.getBlock() instanceof RbmkCraneConsoleBlock
                || masterState.getBlock() instanceof RbmkConsoleBlock
                || masterState.getBlock() instanceof RbmkDisplayBlock) {
                pos = master;
                state = masterState;
            }
        }

        // Display: sneak rotates, normal click binds the stored target.
        if (state.getBlock() instanceof RbmkDisplayBlock) {
            if (level.getBlockEntity(pos) instanceof RbmkDisplayBlockEntity display
                && !level.isClientSide && player != null) {
                if (player.isShiftKeyDown()) {
                    display.rotate();
                    player.displayClientMessage(Component.translatable(
                        "item.hbm1201machine.rbmk_tool.rotated",
                        display.rotation() * 90).withStyle(ChatFormatting.YELLOW), false);
                    return InteractionResult.sidedSuccess(false);
                }
                CompoundTag tag = stack.getTag();
                if (tag != null && tag.contains(TAG_X)) {
                    BlockPos target = new BlockPos(tag.getInt(TAG_X), tag.getInt(TAG_Y),
                        tag.getInt(TAG_Z));
                    display.setTarget(target);
                    player.displayClientMessage(Component.translatable(
                        "item.hbm1201machine.rbmk_tool.set", target.toShortString())
                        .withStyle(ChatFormatting.YELLOW), false);
                    return InteractionResult.sidedSuccess(false);
                }
            }
            return InteractionResult.PASS;
        }

        // Crane console: bind the stored column as the crane centre.
        if (state.getBlock() instanceof RbmkCraneConsoleBlock) {
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.contains(TAG_X)) return InteractionResult.PASS;
            if (!level.isClientSide && player != null
                && level.getBlockEntity(pos) instanceof RbmkCraneConsoleBlockEntity crane) {
                BlockPos target = new BlockPos(tag.getInt(TAG_X), tag.getInt(TAG_Y),
                    tag.getInt(TAG_Z));
                crane.setTarget(target);
                player.displayClientMessage(Component.translatable(
                    "item.hbm1201machine.rbmk_tool.crane_set", target.toShortString())
                    .withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // Console: RbmkConsoleBlock extends RbmkColumnBlock.
        if (state.getBlock() instanceof RbmkConsoleBlock) {
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.contains(TAG_X)) return InteractionResult.PASS;
            if (!level.isClientSide && player != null
                && level.getBlockEntity(pos) instanceof RbmkConsoleBlockEntity console) {
                BlockPos target = new BlockPos(tag.getInt(TAG_X), tag.getInt(TAG_Y),
                    tag.getInt(TAG_Z));
                console.setTarget(target);
                player.displayClientMessage(Component.translatable(
                    "item.hbm1201machine.rbmk_tool.set", target.toShortString())
                    .withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (state.getBlock() instanceof RbmkColumnBlock) {
            if (!level.isClientSide && player != null) {
                CompoundTag tag = stack.getOrCreateTag();
                tag.putInt(TAG_X, pos.getX());
                tag.putInt(TAG_Y, pos.getY());
                tag.putInt(TAG_Z, pos.getZ());
                player.displayClientMessage(Component.translatable(
                    "item.hbm1201machine.rbmk_tool.linked", pos.toShortString())
                    .withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.hbm1201machine.rbmk_tool.desc")
            .withStyle(ChatFormatting.GRAY));
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_X)) {
            tooltip.add(Component.translatable("item.hbm1201machine.rbmk_tool.linked_at",
                    tag.getInt(TAG_X) + ", " + tag.getInt(TAG_Y) + ", " + tag.getInt(TAG_Z))
                .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
