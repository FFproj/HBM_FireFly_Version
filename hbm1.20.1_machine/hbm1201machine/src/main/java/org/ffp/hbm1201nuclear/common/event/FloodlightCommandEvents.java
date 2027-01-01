package org.ffp.hbm1201nuclear.common.event;

import com.fireflytech.core.api.energy.EnergyStorage64;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.block.FloodlightBlock;
import org.ffp.hbm1201nuclear.common.blockentity.FloodlightBlockEntity;

/** {@code /hbm floodlight selftest <pos>} — powered/starved light toggling. */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FloodlightCommandEvents {

    private FloodlightCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("floodlight")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("selftest")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(FloodlightCommandEvents::selftest)))));
    }

    private static int selftest(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof FloodlightBlockEntity light)
            || !(light.energyStorage() instanceof EnergyStorage64 storage)) {
            source.sendFailure(Component.literal("[floodlight] FAIL no floodlight at " + pos));
            return 0;
        }

        storage.addEnergyInternal(500L);
        FloodlightBlockEntity.tick(level, pos, level.getBlockState(pos), light);
        BlockState lit = level.getBlockState(pos);
        boolean on = lit.getValue(FloodlightBlock.LIT);
        long afterLit = storage.getEnergyStoredLong();

        storage.consumeEnergyInternal(1_000L);
        FloodlightBlockEntity.tick(level, pos, level.getBlockState(pos), light);
        boolean off = level.getBlockState(pos).getValue(FloodlightBlock.LIT);

        if (on && afterLit == 400L && !off) {
            source.sendSuccess(() -> Component.literal(
                "[floodlight] PASS lit at 400 FE, off when unpowered"), false);
            return 1;
        }
        source.sendFailure(Component.literal(
            "[floodlight] FAIL lit=" + on + " energy=" + afterLit + " off=" + off));
        return 0;
    }
}
