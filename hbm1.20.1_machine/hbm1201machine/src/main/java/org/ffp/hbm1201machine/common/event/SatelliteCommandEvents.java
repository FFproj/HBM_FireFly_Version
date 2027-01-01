package org.ffp.hbm1201machine.common.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.api.satellite.ISatChip;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteRegistry;
import com.fireflytech.core.api.satellite.SatelliteType;
import com.fireflytech.core.common.satellite.SatelliteManager;
import com.fireflytech.core.common.satellite.SatelliteSavedData;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.config.FeatureConfig;
import org.ffp.hbm1201machine.common.init.ModItems;

import java.util.Map;

/**
 * Old {@code /ntmsatellites orbit|descend <freq>|list}, moved under {@code /hbm satellite} with
 * permission level 2 (user decision).
 *
 * <p>{@code debug launch <type> <freq>} is an RCON/test helper (no player needed).
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SatelliteCommandEvents {

    private SatelliteCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("satellite")
                .requires(source -> source.hasPermission(2)
                    && FeatureConfig.satellitesEnabled())
                .then(Commands.literal("orbit")
                    .executes(SatelliteCommandEvents::orbit))
                .then(Commands.literal("descend")
                    .then(Commands.argument("freq", IntegerArgumentType.integer(0, 99_999))
                        .executes(SatelliteCommandEvents::descend)))
                .then(Commands.literal("list")
                    .executes(SatelliteCommandEvents::list))
                .then(Commands.literal("debug")
                    .then(Commands.literal("launch")
                        .then(Commands.argument("type", ResourceLocationArgument.id())
                            .then(Commands.argument("freq", IntegerArgumentType.integer(0, 99_999))
                                .executes(SatelliteCommandEvents::debugLaunch))))
                    .then(Commands.literal("click")
                        .then(Commands.argument("freq", IntegerArgumentType.integer(0, 99_999))
                            .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("z", IntegerArgumentType.integer())
                                    .executes(SatelliteCommandEvents::debugClick)))))
                    .then(Commands.literal("coord")
                        .then(Commands.argument("freq", IntegerArgumentType.integer(0, 99_999))
                            .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("y", IntegerArgumentType.integer())
                                    .then(Commands.argument("z", IntegerArgumentType.integer())
                                        .executes(SatelliteCommandEvents::debugCoord))))))
                    .then(Commands.literal("command")
                        .then(Commands.argument("freq", IntegerArgumentType.integer(0, 99_999))
                            .then(Commands.argument("words", StringArgumentType.greedyString())
                                .executes(SatelliteCommandEvents::debugCommand))))
                    .then(Commands.literal("satlink")
                        .then(Commands.argument("pos",
                                net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                            .executes(SatelliteCommandEvents::debugSatLink)))
                    .then(Commands.literal("data")
                        .then(Commands.argument("freq", IntegerArgumentType.integer(0, 99_999))
                            .then(Commands.argument("input", StringArgumentType.word())
                                .then(Commands.argument("output", StringArgumentType.word())
                                    .executes(SatelliteCommandEvents::debugData)))))
                    .then(Commands.literal("linkfreq")
                        .then(Commands.argument("pos",
                                net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                            .then(Commands.argument("freq", IntegerArgumentType.integer(0, 99_999))
                                .executes(SatelliteCommandEvents::debugLinkFreq))))
                    .then(Commands.literal("selftest")
                        .executes(SatelliteCommandEvents::debugSelfTest)))));
    }

    private static int orbit(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("commands.satellite.should_be_run_as_player"));
            return 0;
        }
        ItemStack stack = player.getMainHandItem();
        SatelliteType type = SatelliteRegistry.byItem(stack.getItem());
        if (!(stack.getItem() instanceof ISatChip) || stack.getItem() == ModItems.SAT_CHIP.get()
            || type == null) {
            source.sendFailure(Component.translatable("commands.satellite.not_a_satellite"));
            return 0;
        }
        int freq = ISatChip.getFreqS(stack);
        SatelliteManager.launch(player.serverLevel(), type.id(), freq,
            player.getX(), player.getY(), player.getZ());
        stack.shrink(1);
        source.sendSuccess(() -> Component.translatable("commands.satellite.satellite_orbited"), false);
        return 1;
    }

    private static int descend(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        int freq = IntegerArgumentType.getInteger(ctx, "freq");
        Satellite removed = SatelliteManager.descend(source.getLevel(), freq);
        if (removed == null) {
            source.sendFailure(Component.translatable("commands.satellite.no_satellite"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.satellite.satellite_descended"), false);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        SatelliteSavedData data = SatelliteManager.data(source.getLevel());
        if (data.satellites().isEmpty()) {
            source.sendFailure(Component.translatable("commands.satellite.no_active_satellites"));
            return 0;
        }
        for (Map.Entry<Integer, Satellite> entry : data.satellites().entrySet()) {
            String line = entry.getKey() + " - " + entry.getValue().type().id();
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return data.size();
    }

    /** RCON/test helper: launch a type without a player or held item. */
    private static int debugLaunch(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ResourceLocation typeId = ResourceLocationArgument.getId(ctx, "type");
        int freq = IntegerArgumentType.getInteger(ctx, "freq");
        net.minecraft.world.phys.Vec3 pos = source.getPosition();
        Satellite launched = SatelliteManager.launch(source.getLevel(), typeId, freq,
            pos.x, pos.y, pos.z);
        if (launched == null) {
            source.sendFailure(Component.literal("[satellite] unknown type " + typeId));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(
            "[satellite] launched " + typeId + " freq=" + freq), false);
        return 1;
    }

    private static int debugClick(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        int freq = IntegerArgumentType.getInteger(ctx, "freq");
        int x = IntegerArgumentType.getInteger(ctx, "x");
        int z = IntegerArgumentType.getInteger(ctx, "z");
        Satellite satellite = SatelliteManager.get(source.getLevel(), freq);
        if (satellite == null) {
            source.sendFailure(Component.literal("[satellite] no satellite at freq " + freq));
            return 0;
        }
        satellite.onClick(source.getLevel(), x, z);
        source.sendSuccess(() -> Component.literal(
            "[satellite] click " + satellite.type().id() + " " + x + "," + z), false);
        return 1;
    }

    private static int debugCoord(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        int freq = IntegerArgumentType.getInteger(ctx, "freq");
        int x = IntegerArgumentType.getInteger(ctx, "x");
        int y = IntegerArgumentType.getInteger(ctx, "y");
        int z = IntegerArgumentType.getInteger(ctx, "z");
        Satellite satellite = SatelliteManager.get(source.getLevel(), freq);
        if (satellite == null) {
            source.sendFailure(Component.literal("[satellite] no satellite at freq " + freq));
            return 0;
        }
        satellite.onCoordAction(source.getLevel(), null, x, y, z);
        source.sendSuccess(() -> Component.literal(
            "[satellite] coord " + satellite.type().id() + " " + x + "," + y + "," + z), false);
        return 1;
    }

    /** ROR/test helper: {@code /hbm satellite debug command <freq> <words...>}. */
    private static int debugCommand(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        int freq = IntegerArgumentType.getInteger(ctx, "freq");
        Satellite satellite = SatelliteManager.get(source.getLevel(), freq);
        if (satellite == null) {
            source.sendFailure(Component.literal("[satellite] no satellite at freq " + freq));
            return 0;
        }
        String[] words = StringArgumentType.getString(ctx, "words").trim().split("\\s+");
        satellite.onCommand(source.getLevel(), words);
        String result = satellite.commandResult();
        source.sendSuccess(() -> Component.literal(
            "[satellite] " + satellite.type().id() + " result='" + result + "'"), false);
        return 1;
    }

    /** RCON/test helper: dump one ground station's behaviour state and its connection inputs. */
    private static int debugSatLink(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        net.minecraft.core.BlockPos pos =
            net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(ctx, "pos");
        net.minecraft.world.level.block.entity.BlockEntity be =
            source.getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity machine)) {
            source.sendFailure(Component.literal("[satlink] no machine at " + pos.toShortString()));
            return 0;
        }
        if (!(machine.behavior()
            instanceof org.ffp.hbm1201machine.common.machine.behavior.SatLinkBehavior link)) {
            source.sendFailure(Component.literal("[satlink] not a ground station: "
                + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(
                    machine.getBlockState().getBlock())));
            return 0;
        }
        int height = source.getLevel().getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            pos.getX(), pos.getZ());
        boolean freqTaken = SatelliteManager.isFreqTaken(source.getLevel(), link.freq());
        boolean surface = org.ffp.hbm1201machine.common.machine.behavior.SatLinkBehavior
            .isOnSurface(source.getLevel(), pos);
        source.sendSuccess(() -> Component.literal("[satlink] freq=" + link.freq()
            + " connected=" + link.connected() + " surface=" + surface
            + " height=" + height + " y=" + pos.getY()
            + " freqTaken=" + freqTaken + " info=" + link.info().size()), false);
        return 1;
    }

    /** Queues drive data on a satellite (RCON/test helper for the drive enclosure). */
    private static int debugData(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        int freq = IntegerArgumentType.getInteger(ctx, "freq");
        String input = StringArgumentType.getString(ctx, "input");
        String output = StringArgumentType.getString(ctx, "output");
        Satellite satellite = SatelliteManager.get(source.getLevel(), freq);
        if (satellite == null) {
            source.sendFailure(Component.literal("[satellite] no satellite at freq " + freq));
            return 0;
        }
        satellite.produceData(input, output);
        SatelliteManager.data(source.getLevel()).setDirty();
        source.sendSuccess(() -> Component.literal(
            "[satellite] " + freq + " queued " + input + " -> " + output), false);
        return 1;
    }

    /** Sets a ground station's frequency without a chip in hand (RCON/test helper). */
    private static int debugLinkFreq(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        net.minecraft.core.BlockPos pos =
            net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(ctx, "pos");
        int freq = IntegerArgumentType.getInteger(ctx, "freq");
        net.minecraft.world.level.block.entity.BlockEntity be =
            source.getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity machine)
                || !(machine.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.SatLinkBehavior link)) {
            source.sendFailure(Component.literal("[satlink] no ground station at "
                + pos.toShortString()));
            return 0;
        }
        link.setFreq(machine, freq);
        source.sendSuccess(() -> Component.literal("[satlink] freq set to " + freq
            + " connected=" + link.connected()), false);
        return 1;
    }

    private static int debugSelfTest(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        java.util.List<String> results =
            org.ffp.hbm1201machine.common.satellite.SatelliteTypesSelfTest.run();
        boolean passed =
            org.ffp.hbm1201machine.common.satellite.SatelliteTypesSelfTest.allPassed(results);
        for (String line : results) {
            source.sendSuccess(() -> Component.literal("[sattypes] " + line), false);
        }
        String summary = "[sattypes] " + (passed ? "PASS" : "FAIL") + " tests=" + results.size();
        source.sendSuccess(() -> Component.literal(summary), false);
        return passed ? 1 : 0;
    }
}
