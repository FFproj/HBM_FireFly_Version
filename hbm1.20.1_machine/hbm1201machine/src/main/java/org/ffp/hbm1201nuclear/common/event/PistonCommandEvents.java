package org.ffp.hbm1201nuclear.common.event;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.IItemHandler;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.block.PistonInserterBlock;
import org.ffp.hbm1201nuclear.common.blockentity.PistonInserterBlockEntity;

/** {@code /hbm piston selftest <pos>} — redstone edge moves one item into the chest in front. */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PistonCommandEvents {

    private PistonCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("piston")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("selftest")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(PistonCommandEvents::selftest)))));
    }

    private static int selftest(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        BlockState state = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof PistonInserterBlockEntity inserter)
            || !(state.getBlock() instanceof PistonInserterBlock)) {
            source.sendFailure(Component.literal("[piston] FAIL no inserter at " + pos));
            return 0;
        }

        Direction facing = state.getValue(PistonInserterBlock.FACING);
        BlockPos front = pos.relative(facing);
        level.setBlock(front, Blocks.CHEST.defaultBlockState(), 3);
        BlockEntity chestBe = level.getBlockEntity(front);
        IItemHandler chest = chestBe == null ? null
            : chestBe.getCapability(ForgeCapabilities.ITEM_HANDLER,
                facing.getOpposite()).orElse(null);
        if (chest == null) {
            source.sendFailure(Component.literal("[piston] FAIL chest has no item handler"));
            return 0;
        }

        inserter.inventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 2));
        BlockPos powerPos = pos.above();
        level.setBlock(powerPos, Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        PistonInserterBlockEntity.tick(level, pos, state, inserter);
        level.removeBlock(powerPos, false);

        int inChest = 0;
        for (int slot = 0; slot < chest.getSlots(); slot++) {
            if (chest.getStackInSlot(slot).is(Items.IRON_INGOT)) {
                inChest += chest.getStackInSlot(slot).getCount();
            }
        }
        ItemStack left = inserter.inventory().getStackInSlot(0);
        if (inChest == 1 && left.getCount() == 1) {
            source.sendSuccess(() -> Component.literal(
                "[piston] PASS inserted 1 ingot, 1 left in the inserter"), false);
            return 1;
        }
        source.sendFailure(Component.literal(
            "[piston] FAIL chest=" + inChest + " left=" + left.getCount()));
        return 0;
    }
}
