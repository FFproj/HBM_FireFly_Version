package org.ffp.hbm1201nuclear.common.event;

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
import org.ffp.hbm1201nuclear.common.blockentity.CargoElevatorBlockEntity;

/** {@code /hbm elevator selftest <pos>} — platform extends to its height and back. */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CargoElevatorCommandEvents {

    private CargoElevatorCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("elevator")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("selftest")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(CargoElevatorCommandEvents::selftest)))));
    }

    private static int selftest(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof CargoElevatorBlockEntity elevator)) {
            source.sendFailure(Component.literal("[elevator] FAIL no elevator at " + pos));
            return 0;
        }
        BlockState state = level.getBlockState(pos);

        elevator.setHeight(5);
        elevator.toggle();
        for (int tick = 0; tick < 60; tick++) {
            CargoElevatorBlockEntity.tick(level, pos, state, elevator);
        }
        double up = elevator.extension();

        elevator.toggle();
        for (int tick = 0; tick < 60; tick++) {
            CargoElevatorBlockEntity.tick(level, pos, state, elevator);
        }
        double down = elevator.extension();

        if (Math.abs(up - 5.0D) < 1.0E-6D && Math.abs(down) < 1.0E-6D) {
            source.sendSuccess(() -> Component.literal(
                "[elevator] PASS up=5.0 down=0.0"), false);
            return 1;
        }
        source.sendFailure(Component.literal(
            "[elevator] FAIL up=" + up + " down=" + down));
        return 0;
    }
}
