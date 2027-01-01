package org.ffp.hbm1201nuclear.common.event;

import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.world.level.ChunkPos;
import org.ffp.hbm1201nuclear.common.ecology.SculkEcology;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.common.ecology.EcologyRules;
import org.ffp.hbm1201nuclear.common.ecology.EcologySavedData;
import org.ffp.hbm1201nuclear.common.ecology.EcologyStage;

/** {@code /hbm ecology ...} debug surface for the succession skeleton. */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EcologyCommandEvents {

    private EcologyCommandEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("ecology")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("stage")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(EcologyCommandEvents::stage)))
                .then(Commands.literal("advance")
                    .then(Commands.argument("stage",
                            IntegerArgumentType.integer(0, EcologyStage.VALUES.length - 1))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(EcologyCommandEvents::advance))))
                .then(Commands.literal("convert")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(EcologyCommandEvents::convert)))
                .then(Commands.literal("sculk")
                    .then(Commands.literal("absorb")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(EcologyCommandEvents::sculkAbsorb)))
                    .then(Commands.literal("spread")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(EcologyCommandEvents::sculkSpread))))
                .then(Commands.literal("debug")
                    .then(Commands.literal("selftest")
                        .executes(EcologyCommandEvents::selftest)))));
    }

    private static int stage(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        EcologyStage stage = EcologyStage.byOrdinal(
            EcologySavedData.get(level).stageAt(pos.getX(), pos.getZ()));
        float[] values = new float[PollutionType.VALUES.length];
        for (PollutionType type : PollutionType.VALUES) {
            values[type.ordinal()] = PollutionSystem.get(level, pos, type);
        }
        source.sendSuccess(() -> Component.literal(String.format(
            "[ecology] cell=(%d,%d) stage=%s severity=%.1f poison=%.1f fallout=%.1f",
            pos.getX() >> EcologySavedData.CELL_SHIFT,
            pos.getZ() >> EcologySavedData.CELL_SHIFT,
            stage, EcologyRules.severity(values),
            values[PollutionType.POISON.ordinal()],
            values[PollutionType.FALLOUT.ordinal()])), false);
        return 1;
    }

    private static int advance(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        int stage = IntegerArgumentType.getInteger(context, "stage");
        EcologySavedData.get(source.getLevel()).setStageAt(pos.getX(), pos.getZ(), stage);
        source.sendSuccess(() -> Component.literal("[ecology] stage set to "
            + EcologyStage.byOrdinal(stage)), false);
        return 1;
    }

    private static int convert(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        EcologyStage stage = EcologyStage.byOrdinal(
            EcologySavedData.get(level).stageAt(pos.getX(), pos.getZ()));
        boolean changed = EcologyRules.convertColumn(level, pos, stage);
        source.sendSuccess(() -> Component.literal("[ecology] convert " + pos.toShortString()
            + " stage=" + stage + " changed=" + changed), false);
        return changed ? 1 : 0;
    }

    private static int sculkAbsorb(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        ChunkPos chunk = new ChunkPos(pos);
        double before = RadiationSystem.field(level, chunk);
        int count = SculkEcology.absorb(level, chunk);
        double after = RadiationSystem.field(level, chunk);
        source.sendSuccess(() -> Component.literal(String.format(
            "[ecology] sculk absorb blocks=%d field %.2f -> %.2f", count, before, after)), false);
        return count;
    }

    private static int sculkSpread(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        ChunkPos chunk = new ChunkPos(pos);
        int changed = SculkEcology.spread(level, chunk, 16, true);
        source.sendSuccess(() -> Component.literal(
            "[ecology] sculk spread changed=" + changed), false);
        return changed;
    }

    private static int selftest(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        int cellX = source.getPlayer() != null
            ? source.getPlayer().getBlockX() >> EcologySavedData.CELL_SHIFT
            : 0;
        int cellZ = source.getPlayer() != null
            ? source.getPlayer().getBlockZ() >> EcologySavedData.CELL_SHIFT
            : 0;
        EcologySavedData data = EcologySavedData.get(level);
        int old = data.stage(cellX, cellZ);
        boolean ok;
        try {
            data.setStage(cellX, cellZ, 2);
            ok = data.stage(cellX, cellZ) == 2;
        } finally {
            data.setStage(cellX, cellZ, old);
        }
        boolean finalOk = ok;
        source.sendSuccess(() -> Component.literal("[ecology] selftest "
            + (finalOk ? "PASS" : "FAIL")), false);
        return finalOk ? 1 : 0;
    }
}
