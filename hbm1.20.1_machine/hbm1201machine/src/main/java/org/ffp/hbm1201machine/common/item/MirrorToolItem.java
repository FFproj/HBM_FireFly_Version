package org.ffp.hbm1201machine.common.item;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.machine.behavior.SolarBoilerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.SolarMirrorBehavior;

/**
 * Old {@code ItemMirrorTool}: click a solar boiler to store its core (+1 Y), then click a mirror
 * to aim it. Reach is 100 blocks and the mirror must sit below the target (old angle check
 * {@code dx^2 + dz^2 <= dy^2}).
 */
public class MirrorToolItem extends Item {

    public MirrorToolItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        ItemStack stack = context.getItemInHand();

        if (isBoiler(state)) {
            BlockPos master = resolveMaster(level, pos);
            if (master != null) {
                if (!level.isClientSide && context.getPlayer() != null) {
                    CompoundTag tag = stack.getOrCreateTag();
                    tag.putInt("posX", master.getX());
                    tag.putInt("posY", master.getY() + 1);
                    tag.putInt("posZ", master.getZ());
                    context.getPlayer().displayClientMessage(
                        Component.translatable("item.hbm1201machine.mirror_tool.linked"), false);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }

        if (isMirror(state) && stack.hasTag()) {
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.contains("posX")) return InteractionResult.PASS;
            if (!level.isClientSide && context.getPlayer() != null) {
                int tx = tag.getInt("posX");
                int ty = tag.getInt("posY");
                int tz = tag.getInt("posZ");
                double dx = pos.getX() - tx;
                double dy = pos.getY() - ty;
                double dz = pos.getZ() - tz;
                double reach = Math.sqrt(dx * dx + dy * dy + dz * dz);
                String key;
                if (reach > 100.0D) {
                    key = "item.hbm1201machine.mirror_tool.reach";
                } else if (dx * dx + dz * dz > dy * dy) {
                    key = "item.hbm1201machine.mirror_tool.angle";
                } else {
                    key = null;
                }
                if (key != null) {
                    context.getPlayer().displayClientMessage(Component.translatable(key), false);
                } else if (level.getBlockEntity(pos) instanceof MachineBlockEntity be
                    && be.behavior() instanceof SolarMirrorBehavior mirror) {
                    mirror.setTarget(tx, ty, tz);
                    be.setChanged();
                    context.getPlayer().displayClientMessage(
                        Component.translatable("item.hbm1201machine.mirror_tool.aimed"), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    private static boolean isBoiler(BlockState state) {
        if (state.getBlock() == ModBlocks.MACHINES.get(SolarBoilerBehavior.MACHINE).get()) return true;
        return state.getBlock() instanceof SlicedMachinePartBlock part
            && SolarBoilerBehavior.MACHINE.equals(part.machine());
    }

    private static boolean isMirror(BlockState state) {
        return state.getBlock() == ModBlocks.MACHINES.get(SolarMirrorBehavior.MACHINE).get();
    }

    private static BlockPos resolveMaster(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MachinePartBlockEntity part) {
            return part.getMasterPos();
        }
        return pos;
    }
}
