package org.ffp.hbm1201nuclear.common.event;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.api.hazard.HazmatRegistry;
import com.fireflytech.core.api.radiation.RadiationSystem;
import com.fireflytech.core.common.config.Config;
import org.ffp.hbm1201nuclear.common.entity.NuclearCreeper;
import org.ffp.hbm1201nuclear.common.init.ModEffects;
import org.ffp.hbm1201nuclear.common.init.ModEntities;
import com.fireflytech.core.common.radiation.RadiationBuffer;
import com.fireflytech.core.common.radiation.RadiationEffects;
import com.fireflytech.core.common.radiation.RadiationImmunity;
import com.fireflytech.core.common.radiation.RadiationSavedData;

/**
 * {@code /hbm radiation get|set|add <amount>} plus {@code field set|clear} and a threshold
 * self-test. The player commands are the debug surface for the dose; {@code field} mirrors the old
 * {@code /ntmrad set|clear} by editing the chunk field.
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RadiationCommandEvents {

    private RadiationCommandEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var fieldAt = Commands.literal("at")
            .then(Commands.argument("x", IntegerArgumentType.integer())
                .then(Commands.argument("y", IntegerArgumentType.integer())
                    .then(Commands.argument("z", IntegerArgumentType.integer())
                        .executes(RadiationCommandEvents::fieldAt))));

        // Console/RCON-friendly chunk field setter (old /ntmrad set worked without a player).
        var fieldChunk = Commands.literal("field")
            .then(Commands.argument("x", IntegerArgumentType.integer())
                .then(Commands.argument("z", IntegerArgumentType.integer())
                    .then(Commands.argument("amount",
                            DoubleArgumentType.doubleArg(0.0D, RadiationSavedData.MAX_VALUE))
                        .executes(RadiationCommandEvents::debugFieldChunk))));

        var debug = Commands.literal("debug")
            .then(Commands.literal("selftest").executes(RadiationCommandEvents::selftest))
            .then(fieldAt)
            .then(fieldChunk);

        var radiation = Commands.literal("radiation")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("get").executes(RadiationCommandEvents::get))
            .then(Commands.literal("add")
                .then(Commands.argument("amount",
                        DoubleArgumentType.doubleArg(-RadiationSystem.MAX_DOSE, RadiationSystem.MAX_DOSE))
                    .executes(RadiationCommandEvents::add)))
            .then(Commands.literal("set")
                .then(Commands.argument("amount",
                        DoubleArgumentType.doubleArg(0.0D, RadiationSystem.MAX_DOSE))
                    .executes(RadiationCommandEvents::set)))
            .then(Commands.literal("field")
                .then(Commands.literal("clear").executes(RadiationCommandEvents::clearField))
                .then(Commands.argument("amount",
                        DoubleArgumentType.doubleArg(0.0D, RadiationSavedData.MAX_VALUE))
                    .executes(RadiationCommandEvents::setField)))
            .then(debug);

        event.getDispatcher().register(Commands.literal("hbm").then(radiation));
    }

    /** Console/RCON-friendly field probe: {@code /hbm radiation debug at <x> <y> <z>}. */
    private static int fieldAt(CommandContext<CommandSourceStack> context) {
        int x = IntegerArgumentType.getInteger(context, "x");
        int y = IntegerArgumentType.getInteger(context, "y");
        int z = IntegerArgumentType.getInteger(context, "z");
        ServerLevel level = context.getSource().getLevel();
        double value = RadiationSystem.doseRate(level, new net.minecraft.core.BlockPos(x, y, z));
        context.getSource().sendSuccess(() -> Component.literal(
            "[radiation] field (" + x + "," + y + "," + z + ") = "
                + String.format("%.3f", value) + " RAD/s"), false);
        return (int) (value * 1000.0D);
    }

    /** Console/RCON field probe/setter: {@code /hbm radiation debug field <x> <z> <amount>}. */
    private static int debugFieldChunk(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        int x = IntegerArgumentType.getInteger(context, "x");
        int z = IntegerArgumentType.getInteger(context, "z");
        double amount = DoubleArgumentType.getDouble(context, "amount");
        ChunkPos chunk = new ChunkPos(x, z);
        RadiationSavedData data = RadiationSavedData.get(level);
        data.set(chunk, amount);
        context.getSource().sendSuccess(() -> Component.literal(String.format(
            "field chunk (%d,%d) = %.2f RAD/s, contaminated chunks=%d",
            x, z, amount, data.size())), false);
        return (int) amount;
    }

    private static ServerPlayer player(CommandSourceStack source) {
        return source.getPlayer();
    }

    private static int get(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = player(source);
        if (player == null) {
            source.sendFailure(Component.literal("Player only."));
            return 0;
        }
        double dose = RadiationSystem.dose(player);
        double field = RadiationSystem.doseRate(player.level(), player.blockPosition());
        double env = RadiationBuffer.get(player);
        source.sendSuccess(() -> Component.literal(String.format(
            "dose=%.2f rads (stage %d) field=%.2f RAD/s env=%.2f RAD/s hazmat=%.1f%%",
            dose, RadiationEffects.stage(dose), field, env,
            HazmatRegistry.protectionPercent(player))), false);
        return (int) dose;
    }

    private static int add(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = player(source);
        if (player == null) {
            source.sendFailure(Component.literal("Player only."));
            return 0;
        }
        double amount = DoubleArgumentType.getDouble(context, "amount");
        RadiationSystem.addDose(player, amount);
        return get(context);
    }

    private static int set(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = player(source);
        if (player == null) {
            source.sendFailure(Component.literal("Player only."));
            return 0;
        }
        double amount = DoubleArgumentType.getDouble(context, "amount");
        RadiationSystem.setDose(player, amount);
        return get(context);
    }

    /** Old {@code /ntmrad set <amount>}: overwrite the chunk under the player. */
    private static int setField(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = player(source);
        if (player == null) {
            source.sendFailure(Component.literal("Player only."));
            return 0;
        }
        if (!(player.level() instanceof ServerLevel level)) return 0;
        double amount = DoubleArgumentType.getDouble(context, "amount");
        RadiationSavedData data = RadiationSavedData.get(level);
        ChunkPos chunk = new ChunkPos(player.blockPosition());
        data.set(chunk, amount);
        source.sendSuccess(() -> Component.literal(String.format(
            "field chunk (%d,%d) = %.2f RAD/s, contaminated chunks=%d",
            chunk.x, chunk.z, amount, data.size())), false);
        return (int) amount;
    }

    /** Old {@code /ntmrad clear}: wipe the field of the player's dimension. */
    private static int clearField(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = player(source);
        if (player == null) {
            source.sendFailure(Component.literal("Player only."));
            return 0;
        }
        if (!(player.level() instanceof ServerLevel level)) return 0;
        RadiationSavedData data = RadiationSavedData.get(level);
        int before = data.size();
        data.clear();
        source.sendSuccess(() -> Component.literal("Cleared radiation field (" + before + " chunks)."), false);
        return before;
    }

    /** Deterministic check of the stage thresholds, the old chunk diffusion and the dose clamp. */
    private static int selftest(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        int fails = 0;
        int checks = 0;
        int[] doses = {0, 199, 200, 399, 400, 599, 600, 799, 800, 999, 1000, 2500};
        int[] stages = {0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5};
        for (int i = 0; i < doses.length; i++) {
            checks++;
            int got = RadiationEffects.stage(doses[i]);
            if (got != stages[i]) {
                final int dose = doses[i];
                final int expected = stages[i];
                source.sendFailure(Component.literal(
                    "[radiation] FAIL stage(" + dose + ")=" + got + " expected " + expected));
                fails++;
            }
        }

        // Old ChunkRadiationHandlerSimple#updateSystem: a 100 RAD/s chunk decays itself to
        // 100*0.6*0.99-0.05 = 59.35 and gives each orthogonal neighbour 100*0.075 = 7.5.
        RadiationSavedData field = RadiationSavedData.load(new net.minecraft.nbt.CompoundTag());
        field.set(new ChunkPos(0, 0), 100.0D);
        field.spreadTick(chunk -> true);
        checks += 2;
        fails += check(source, "field self", field.doseAt(new net.minecraft.core.BlockPos(0, 0, 0)), 59.35D);
        fails += check(source, "field neighbour", field.doseAt(new net.minecraft.core.BlockPos(16, 0, 0)), 7.5D);

        // Loaded-only pass: an unloaded origin is dropped from memory (its value is in chunk NBT).
        RadiationSavedData unloaded = RadiationSavedData.load(new net.minecraft.nbt.CompoundTag());
        unloaded.set(new ChunkPos(1, 1), 50.0D);
        unloaded.spreadTick(chunk -> chunk.x != 1 || chunk.z != 1);
        checks += 1;
        fails += check(source, "field unloaded dropped", unloaded.doseAtChunk(new ChunkPos(1, 1)), 0.0D);

        // Config gate: the live field reads normally, and as zero while enableChunkRads is off
        // (old ChunkRadiationManager never ran in that case).
        ServerLevel level = source.getLevel();
        RadiationSavedData world = RadiationSavedData.get(level);
        ChunkPos probe = new ChunkPos(0, 0);
        net.minecraft.core.BlockPos probePos = new net.minecraft.core.BlockPos(0, 0, 0);
        double before = world.doseAt(probePos);
        world.set(probe, 123.0D);
        double live = RadiationSystem.doseRate(level, probePos);
        boolean savedChunkRads = Config.radiationChunkField;
        Config.radiationChunkField = false;
        double gated = RadiationSystem.doseRate(level, probePos);
        Config.radiationChunkField = savedChunkRads;
        world.set(probe, before);
        checks += 2;
        fails += check(source, "config field live", live, 123.0D);
        fails += check(source, "config field gated", gated, 0.0D);

        // Old ContaminationUtil.contaminate() fed radEnv before the creative / young-player
        // exemption. An exempt holder (the shared FakePlayer is tickCount 0) must not gain dose,
        // but the environmental buffer — what the geiger, dosimeter and HUD read — has to track
        // the field. Regression for "counter reads 0 while the chunk is still hot" (2026-11-13).
        FakePlayer probePlayer = FakePlayerFactory.getMinecraft(level);
        probePlayer.moveTo(probe.getMinBlockX() + 0.5D, 64.0D, probe.getMinBlockZ() + 0.5D);
        RadiationSystem.setDose(probePlayer, 0.0D);
        RadiationBuffer.rotate(probePlayer);
        world.set(probe, 50.0D);
        com.fireflytech.core.common.radiation.RadiationDefaults.exposeToField(level, probePlayer);
        RadiationBuffer.rotate(probePlayer);
        double exemptEnv = RadiationBuffer.get(probePlayer);
        double exemptDose = RadiationSystem.dose(probePlayer);
        world.set(probe, before);
        checks += 2;
        fails += check(source, "exempt env buffer", exemptEnv, 50.0D);
        fails += check(source, "exempt dose untouched", exemptDose, 0.0D);

        // Real MobEffect migration: the radiation effect ticks per tick and feeds radEnv first.
        // One second at level 0 (20 ticks) is exactly 1 RAD/s into the environmental buffer; the
        // FakePlayer is dose-exempt, so only the buffer moves.
        ModEffects.giveRadiation(probePlayer, 20, 0);
        checks++;
        fails += check(source, "radiation effect applied",
            probePlayer.hasEffect(ModEffects.RADIATION.get()) ? 1.0D : 0.0D, 1.0D);
        for (int i = 0; i < 20; i++) {
            ModEffects.RADIATION.get().applyEffectTick(probePlayer, 0);
        }
        RadiationBuffer.rotate(probePlayer);
        double potionEnv = RadiationBuffer.get(probePlayer);
        double potionDose = RadiationSystem.dose(probePlayer);
        probePlayer.removeEffect(ModEffects.RADIATION.get());
        checks += 2;
        fails += check(source, "effect env buffer", potionEnv, 1.0D);
        fails += check(source, "effect dose exempt", potionDose, 0.0D);

        // Old HazmatRegistry: +0.2 resistance while radx is active; removing the effect clears it.
        double baseResistance = HazmatRegistry.resistance(probePlayer);
        ModEffects.giveRadX(probePlayer, 200);
        double radxResistance = HazmatRegistry.resistance(probePlayer);
        probePlayer.removeEffect(ModEffects.RADX.get());
        double expiredResistance = HazmatRegistry.resistance(probePlayer);
        checks += 2;
        fails += check(source, "radx resistance", radxResistance - baseResistance, 0.2D);
        fails += check(source, "radx expiry", expiredResistance, baseResistance);

        // Old radaway potion: -(amplifier + 1) RAD per tick.
        RadiationSystem.setDose(probePlayer, 100.0D);
        ModEffects.giveRadAway(probePlayer, 200);
        ModEffects.RADAWAY.get().applyEffectTick(probePlayer, 0);
        double radawayDose = RadiationSystem.dose(probePlayer);
        probePlayer.removeEffect(ModEffects.RADAWAY.get());
        RadiationSystem.setDose(probePlayer, 0.0D);
        checks++;
        fails += check(source, "radaway tick", radawayDose, 99.0D);

        // Core-owned engine: the default installation must be active, and the extended field API
        // (pulseArea / field / hotChunks) must work without the nuclear module installing it.
        checks++;
        fails += check(source, "core engine installed", RadiationSystem.isInstalled() ? 1 : 0, 1);

        ChunkPos pulseChunk = new ChunkPos(200, 200);
        double savedPulse = world.doseAtChunk(pulseChunk);
        world.set(pulseChunk, 0.0D);
        RadiationSystem.pulseArea(level,
            new net.minecraft.core.BlockPos(pulseChunk.getMinBlockX() + 8, 64,
                pulseChunk.getMinBlockZ() + 8), 100.0D, 24.0D);
        double centrePulse = RadiationSystem.field(level, pulseChunk);
        double farPulse = RadiationSystem.field(level, new ChunkPos(pulseChunk.x + 6, pulseChunk.z));
        checks += 2;
        fails += check(source, "pulseArea centre", centrePulse > 0.0D ? 1 : 0, 1);
        fails += check(source, "pulseArea falloff", farPulse, 0.0D);

        world.set(pulseChunk, 100.0D);
        boolean hot = RadiationSystem.hotChunks(level, 50.0D).contains(pulseChunk);
        world.set(pulseChunk, savedPulse);
        checks++;
        fails += check(source, "hotChunks", hot ? 1 : 0, 1);

        // Old handleRadiationEffect transformations: cow >= 50 -> mushroom cow, villager >= 500
        // -> zombie, before the 200-rad gate. Driven directly; the RCON smoke version depended on
        // chunk-load timing for freshly summoned entities and was flaky.
        checks += 3;
        fails += transformationChecks(source, level, probe);

        if (fails == 0) {
            final int total = checks;
            source.sendSuccess(() -> Component.literal("[radiation] PASS checks=" + total), false);
        } else {
            source.sendFailure(Component.literal("[radiation] FAIL fails=" + fails));
        }
        return fails;
    }

    /** Old radiation transformations, checked without relying on chunk-load/entity-tick timing. */
    private static int transformationChecks(CommandSourceStack source, ServerLevel level,
                                            ChunkPos probe) {
        int fails = 0;
        Cow cow = EntityType.COW.create(level);
        Villager villager = EntityType.VILLAGER.create(level);
        if (cow == null || villager == null) {
            source.sendFailure(Component.literal("[radiation] FAIL could not create test mobs"));
            return 2;
        }

        int x = probe.getMinBlockX() + 3;
        int z = probe.getMinBlockZ() + 3;
        cow.moveTo(x + 0.5D, 64.0D, z + 0.5D);
        villager.moveTo(x + 0.5D, 64.0D, z + 2.5D);
        level.addFreshEntity(cow);
        level.addFreshEntity(villager);
        RadiationSystem.setDose(cow, 60.0D);
        RadiationSystem.setDose(villager, 600.0D);
        RadiationEffects.apply(cow, level.random);
        RadiationEffects.apply(villager, level.random);

        AABB cowBox = new AABB(x, 62.0D, z, x + 1.0D, 66.0D, z + 1.0D);
        AABB villagerBox = new AABB(x, 62.0D, z + 2.0D, x + 1.0D, 66.0D, z + 3.0D);
        boolean mooshroom = !level.getEntitiesOfClass(MushroomCow.class, cowBox).isEmpty();
        boolean zombie = !level.getEntitiesOfClass(Zombie.class, villagerBox).isEmpty();
        level.getEntitiesOfClass(MushroomCow.class, cowBox).forEach(Entity::discard);
        level.getEntitiesOfClass(Zombie.class, villagerBox).forEach(Entity::discard);

        fails += check(source, "cow transformation", mooshroom ? 1.0D : 0.0D, 1.0D);
        fails += check(source, "villager transformation", zombie ? 1.0D : 0.0D, 1.0D);

        NuclearCreeper nuclearCreeper = ModEntities.NUCLEAR_CREEPER.get().create(level);
        boolean immune = nuclearCreeper != null && RadiationImmunity.isImmune(nuclearCreeper);
        if (nuclearCreeper != null) nuclearCreeper.discard();
        fails += check(source, "nuclear creeper immune", immune ? 1.0D : 0.0D, 1.0D);
        return fails;
    }

    private static int check(CommandSourceStack source, String name, double got, double expected) {
        if (Math.abs(got - expected) <= 1.0E-6D) return 0;
        source.sendFailure(Component.literal(
            "[radiation] FAIL " + name + "=" + got + " expected " + expected));
        return 1;
    }
}
