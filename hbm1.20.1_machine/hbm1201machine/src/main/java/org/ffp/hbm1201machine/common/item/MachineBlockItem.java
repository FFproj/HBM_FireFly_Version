package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.machine.MachinePlacement;
import org.ffp.hbm1201machine.common.machine.PlacementRelocation;
import org.ffp.hbm1201machine.common.machine.SoyuzLauncherStructure;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Machine block item. For slices that extend below the master (excavator, mining laser) the
 * placement context is raised so the machine's lowest layer sits on the clicked position instead
 * of burying it. Returning {@code null} from {@link #updatePlacementContext} refuses the
 * placement when the shifted anchor is obstructed (vanilla would otherwise slide one more block
 * up and silently misplace the machine).
 */
public class MachineBlockItem extends BlockItem {

    public MachineBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        // Old SoyuzLauncher.onBlockPlacedBy: the item builds the whole pad, not a single block.
        if (getBlock() == ModBlocks.MACHINES.get("soyuz_launcher").get()) {
            return SoyuzLauncherStructure.place(context);
        }
        String machine = MachinePlacement.machineName(getBlock());
        BlockPlaceContext placement = null;
        if (machine != null && !context.getLevel().isClientSide) {
            // Compute the anchor before placement: updatePlacementContext refuses an occupied
            // master, so it cannot be recomputed after the machine block is in the world.
            placement = updatePlacementContext(new BlockPlaceContext(context));
        }
        InteractionResult result = super.useOn(context);
        if (placement != null && result.consumesAction() && context.getPlayer() != null
            && context.getLevel() instanceof ServerLevel serverLevel) {
            BlockPos master = placement.getClickedPos();
            BlockState state = serverLevel.getBlockState(master);
            if (state.getBlock() == getBlock() && state.hasProperty(MachineBlock.FACING)) {
                PlacementRelocation.relocateIfTrapped(serverLevel, context.getPlayer(), machine,
                    master, state.getValue(MachineBlock.FACING));
            }
        }
        return result;
    }

    /**
     * The storage drum is the only machine whose purpose is not obvious from its name: it holds
     * nuclear waste items in its 24 slots and decays them into depleted items plus waste fluid/gas.
     * The yellow "waste barrel" is an explosive, not storage, so point players at this block.
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (getBlock() == ModBlocks.MACHINES.get("machine_storage_drum").get()) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.storage_drum.usage")
                .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.hbm1201machine.storage_drum.decay")
                .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Nullable
    @Override
    public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        String machine = MachinePlacement.machineName(getBlock());
        if (machine == null) return context;
        BlockPos master = MachinePlacement.masterPos(context, machine);
        if (master.equals(context.getClickedPos())) return context;
        if (!context.getLevel().getBlockState(master).canBeReplaced()) return null;
        return BlockPlaceContext.at(context, master, Direction.UP);
    }
}
