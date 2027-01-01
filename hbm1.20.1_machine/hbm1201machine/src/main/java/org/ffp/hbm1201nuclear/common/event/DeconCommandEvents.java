package org.ffp.hbm1201nuclear.common.event;

import com.fireflytech.core.api.radiation.RadiationSystem;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.blockentity.DeconBlockEntity;

/** {@code /hbm decon selftest <pos>} — headless check for the decontaminator's dose tick. */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DeconCommandEvents {

    private DeconCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("decon")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("selftest")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(DeconCommandEvents::selftest)))));
    }

    private static int selftest(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof DeconBlockEntity decon)) {
            source.sendFailure(Component.literal("[decon] FAIL no decon block at " + pos));
            return 0;
        }

        // A FakePlayer is not part of the level's entity list, so use a real zombie for the
        // getEntitiesOfClass pass that the block entity performs.
        net.minecraft.world.entity.monster.Zombie probe =
            net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
        if (probe == null) {
            source.sendFailure(Component.literal("[decon] FAIL could not create a test mob"));
            return 0;
        }
        probe.moveTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
        level.addFreshEntity(probe);
        RadiationSystem.setDose(probe, 100.0D);
        DeconBlockEntity.tick(level, pos, level.getBlockState(pos), decon);
        double after = RadiationSystem.dose(probe);
        probe.discard();

        if (Math.abs(after - 99.5D) < 1.0E-6D) {
            source.sendSuccess(() -> Component.literal(
                "[decon] PASS dose 100 -> " + after), false);
            return 1;
        }
        source.sendFailure(Component.literal("[decon] FAIL dose after tick=" + after));
        return 0;
    }
}
