package org.ffp.hbm1201nuclear.common.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.api.explosion.BlastJob;
import com.fireflytech.core.api.explosion.BlastShape;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import com.fireflytech.core.api.hazard.HazardEntry;
import com.fireflytech.core.api.hazard.HazardRegistry;
import com.fireflytech.core.api.hazard.HazardType;
import com.fireflytech.core.api.radiation.RadiationSystem;
import com.fireflytech.core.api.rbmk.RbmkColumn;
import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import com.fireflytech.core.api.rbmk.RbmkColumnSnapshot;
import com.fireflytech.core.api.rbmk.RbmkControlRod;
import com.fireflytech.core.api.rbmk.RbmkEvents;
import com.fireflytech.core.api.rbmk.RbmkFuelDefinition;
import com.fireflytech.core.api.rbmk.RbmkFuelRod;
import com.fireflytech.core.api.rbmk.RbmkFuels;
import com.fireflytech.core.api.rbmk.RbmkFlux;
import com.fireflytech.core.api.rbmk.RbmkMeltdownCause;
import com.fireflytech.core.api.rbmk.RbmkMeltdownContext;
import com.fireflytech.core.api.rbmk.RbmkNeutronType;
import com.fireflytech.core.api.rbmk.RbmkReactor;
import com.fireflytech.core.api.rbmk.RbmkReactorSnapshot;
import com.fireflytech.core.api.rbmk.RbmkReactorStatus;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkReactors;
import com.fireflytech.core.api.rbmk.RbmkRules;
import com.fireflytech.core.api.rbmk.RbmkTickContext;
import com.fireflytech.core.common.satellite.SatelliteDetection;
import org.ffp.hbm1201machine.common.network.RbmkConsolePacket;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleCell;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleColumnType;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.ffp.hbm1201machine.common.ror.IRORInteractive;
import org.ffp.hbm1201machine.common.ror.RadioTorchControllerBlock;
import org.ffp.hbm1201machine.common.ror.RadioTorchControllerBlockEntity;
import org.ffp.hbm1201machine.common.ror.RadioTorchReaderBlock;
import org.ffp.hbm1201machine.common.ror.RadioTorchReaderBlockEntity;
import org.ffp.hbm1201machine.common.satellite.DetectorSatellite;
import org.ffp.hbm1201nuclear.common.block.IBomb;
import org.ffp.hbm1201nuclear.common.block.SellafieldBlock;
import org.ffp.hbm1201nuclear.common.blockentity.NukeBoyBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.NukeFstbmbBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.NukeN2BlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.NukeTsarBlockEntity;
import org.ffp.hbm1201nuclear.common.entity.NukeMukeEntity;
import org.ffp.hbm1201nuclear.common.entity.FalloutDryingEntity;
import org.ffp.hbm1201nuclear.common.entity.FalloutRainEntity;
import org.ffp.hbm1201nuclear.common.entity.FalloutUnderGroundEntity;
import org.ffp.hbm1201nuclear.common.entity.GlowingOneEntity;
import org.ffp.hbm1201nuclear.common.entity.NukeTorexEntity;
import com.fireflytech.core.common.config.Config;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import com.fireflytech.core.common.explosion.NukeExplosionSavedData;
import com.fireflytech.core.common.explosion.NukeExplosionScheduler;
import com.fireflytech.core.common.explosion.ScheduledNukeExplosion;
import com.fireflytech.core.common.explosion.ShockwavePass;
import org.ffp.hbm1201nuclear.common.init.ComponentNukeSpecs;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.init.NuclearFluids;
import org.ffp.hbm1201nuclear.common.world.FalloutBiomes;
import org.ffp.hbm1201nuclear.common.world.WinterQuench;
import org.ffp.hbm1201nuclear.common.world.FalloutRules;
import org.ffp.hbm1201nuclear.common.world.FalloutStomp;

/**
 * {@code /hbm explosion debug test} — places two stone blocks at a fixed high position, detonates
 * a small blast next to them and checks that the crater and the fallout were produced.
 * RCON/console friendly; never touches the world outside that spot.
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ExplosionCommandEvents {

    /** Air above any normal terrain in the smoke worlds. */
    private static final BlockPos CENTER = new BlockPos(0, 200, 0);

    private ExplosionCommandEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("explosion")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("debug")
                    .then(Commands.literal("test").executes(ExplosionCommandEvents::test))
                    .then(Commands.literal("nuke")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .then(Commands.argument("radius",
                                    IntegerArgumentType.integer(1, 1000))
                                .executes(ExplosionCommandEvents::nuke))))
                    .then(Commands.literal("balefire")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .then(Commands.argument("radius",
                                    IntegerArgumentType.integer(8, 500))
                                .executes(ExplosionCommandEvents::balefire))))
                    .then(Commands.literal("sellafield")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .then(Commands.argument("radius",
                                    IntegerArgumentType.integer(1, 100))
                                .executes(ExplosionCommandEvents::sellafield))))
                    .then(Commands.literal("pending")
                        .executes(ExplosionCommandEvents::pending))
                    .then(Commands.literal("bench")
                        .then(Commands.argument("radius",
                                IntegerArgumentType.integer(8, 120))
                            .executes(ExplosionCommandEvents::bench)))
                    .then(Commands.literal("clear")
                        .executes(ExplosionCommandEvents::clear)))));
    }

    private static int test(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        int checks = 0;
        int fails = 0;

        // 0. The core installs the explosion engine itself, and the nuclear module only adds
        // blocks/aftermath on top (the default materials would have no slag).
        checks++;
        if (!ExplosionEngine.isInstalled()) {
            source.sendFailure(Component.literal("[explosion] FAIL core engine not installed"));
            fails++;
        }
        checks++;
        if (ExplosionEngine.materials().sellafield() == null) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL nuclear blast materials not registered"));
            fails++;
        }
        checks++;
        if (ExplosionEngine.aftermaths().isEmpty()) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL explosion aftermath not registered"));
            fails++;
        }

        // 1. Builder defaults follow the type.
        checks++;
        float nukeRadius = ExplosionSpec.builder(ExplosionType.NUKE).build().radius();
        if (Math.abs(nukeRadius - 35.0F) > 1e-4F) {
            source.sendFailure(Component.literal("[explosion] FAIL nuke default radius=" + nukeRadius));
            fails++;
        }

        // 2. Crater: two stone blocks inside a small blast must be gone.
        checks++;
        BlockPos target = CENTER.east();
        // Dirt, not stone: vanilla blast power 4 only reliably breaks blocks with a resistance
        // below ~4, and stone sits at 6 (it is destroyed only on a lucky roll).
        level.setBlockAndUpdate(CENTER, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(target, Blocks.DIRT.defaultBlockState());
        ExplosionEngine.detonate(level, CENTER, ExplosionSpec.builder(ExplosionType.STANDARD)
            .radius(4.0F)
            .radiation(100.0F)
            .fire(false)
            .build());
        if (!level.getBlockState(CENTER).isAir() || !level.getBlockState(target).isAir()) {
            source.sendFailure(Component.literal("[explosion] FAIL crater did not clear the blocks"));
            fails++;
        }

        // 3. Fallout: the blast must leave field contamination at the centre.
        checks++;
        double dose = RadiationSystem.doseRate(level, CENTER);
        if (dose <= 0.0D) {
            source.sendFailure(Component.literal("[explosion] FAIL no fallout at centre"));
            fails++;
        }

        // 4. Scheduled entry point falls back to an instant blast below the threshold.
        checks++;
        BlockPos below = CENTER.above(2);
        level.setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
        ExplosionEngine.detonateScheduled(level, below, ExplosionSpec.builder(ExplosionType.STANDARD)
            .radius(4.0F)
            .radiation(0.0F)
            .fire(false)
            .build());
        if (!level.getBlockState(below).isAir()) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL small scheduled blast was not immediate"));
            fails++;
        }

        // 5. Large blasts queue instead of running in the calling tick.
        if (Config.explosionScheduledRadiusThreshold > 0) {
            checks++;
            BlockPos sky = new BlockPos(0, 300, 0);
            ExplosionEngine.detonateScheduled(level, sky, ExplosionSpec.builder(ExplosionType.NUKE)
                .radius(30.0F)
                .radiation(10.0F)
                .build());
            if (NukeExplosionScheduler.pending(level) <= 0) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL large blast was not scheduled"));
                fails++;
            }
            NukeExplosionScheduler.clear(level);
            if (NukeExplosionScheduler.pending(level) != 0) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL scheduled blast was not cleared"));
                fails++;
            }
        }

        // 6. The detonator path (IBomb): an empty Little Boy refuses and stays.
        checks++;
        BlockPos bombPos = new BlockPos(0, 310, 0);
        level.setBlockAndUpdate(bombPos, ModBlocks.NUKE_BOY.get().defaultBlockState());
        if (!(level.getBlockState(bombPos).getBlock() instanceof IBomb bomb)) {
            source.sendFailure(Component.literal("[explosion] FAIL nuke_boy is not an IBomb"));
            fails++;
        } else {
            IBomb.BombReturnCode unarmed = bomb.explode(level, bombPos);
            if (unarmed != IBomb.BombReturnCode.ERROR_MISSING_COMPONENT
                || level.getBlockState(bombPos).isAir()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL unarmed blast code=" + unarmed));
                fails++;
            }

            // 7. With all five components the same call detonates and queues the blast.
            checks++;
            BlockEntity be = level.getBlockEntity(bombPos);
            if (be instanceof NukeBoyBlockEntity nuke) {
                nuke.items().setItem(0, new ItemStack(ModItems.BOY_SHIELDING.get()));
                nuke.items().setItem(1, new ItemStack(ModItems.BOY_TARGET.get()));
                nuke.items().setItem(2, new ItemStack(ModItems.BOY_BULLET.get()));
                nuke.items().setItem(3, new ItemStack(ModItems.BOY_PROPELLANT.get()));
                nuke.items().setItem(4, new ItemStack(ModItems.BOY_IGNITER.get()));
            }
            IBomb.BombReturnCode armed = bomb.explode(level, bombPos);
            if (armed != IBomb.BombReturnCode.DETONATED || !level.getBlockState(bombPos).isAir()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL armed blast code=" + armed));
                fails++;
            }
            NukeExplosionScheduler.clear(level);

            // 8. The cloud callback spawned a cloud entity (MUKE by default, TOREX if configured).
            checks++;
            java.util.List<NukeMukeEntity> mukes = level.getEntitiesOfClass(
                NukeMukeEntity.class, new AABB(bombPos).inflate(64.0D));
            java.util.List<NukeTorexEntity> clouds = level.getEntitiesOfClass(
                NukeTorexEntity.class, new AABB(bombPos).inflate(64.0D));
            if (mukes.isEmpty() && clouds.isEmpty()) {
                source.sendFailure(Component.literal("[explosion] FAIL no nuke cloud entity"));
                fails++;
            } else {
                // 9. The muke cloud spawns the old 18 stem + 100 ground + 75 cap puffs (the old
                // `for (d = 0; d <= 1.8; d += 0.1)` loop yields 18 due to float accumulation).
                checks++;
                NukeMukeEntity muke = NukeMukeEntity.spawn(level,
                    bombPos.getX() + 0.5D, bombPos.getY(), bombPos.getZ() + 0.5D, 120.0F);
                muke.tickCount = NukeMukeEntity.SPAWN_TICK;
                muke.debugTickClient();
                if (muke.puffs.size() != 193) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL muke puffs=" + muke.puffs.size()));
                    fails++;
                }
                muke.discard();

                // 10. The cloudlet alpha curve must not recurse into itself (the client crash).
                checks++;
                NukeTorexEntity torex = NukeTorexEntity.spawn(level,
                    bombPos.getX() + 0.5D, bombPos.getY(), bombPos.getZ() + 0.5D, 120.0F);
                NukeTorexEntity.Cloudlet puff = torex.new Cloudlet(
                    0.0D, 0.0D, 0.0D, 0.0F, 100, NukeTorexEntity.TorexType.STANDARD);
                float alpha = puff.getAlpha();
                if (!(alpha >= 0.0F && alpha <= 1.0F)) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL cloudlet alpha=" + alpha));
                    fails++;
                }

                // 11. The old condensation collars spawn from tick 195 (lower) and 300 (upper).
                checks++;
                torex.cloudlets.clear();
                torex.tickCount = 200;
                torex.debugTickClient();
                long condensation = torex.cloudlets.stream()
                    .filter(c -> c.type == NukeTorexEntity.TorexType.CONDENSATION).count();
                if (condensation <= 0) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL no condensation puffs"));
                    fails++;
                }

                // 12. The ground shock ring spawns the old tick*5 puffs (capped by config).
                checks++;
                torex.cloudlets.clear();
                torex.tickCount = 10;
                torex.debugTickClient();
                long shock = torex.cloudlets.stream()
                    .filter(c -> c.type == NukeTorexEntity.TorexType.SHOCK).count();
                if (shock != 50) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL shock puffs=" + shock));
                    fails++;
                }
                torex.discard();
            }

            // 13. Spherical crater mode: water/ice inside the sphere evaporates, bedrock survives.
            checks++;
            BlockPos sphereCenter = new BlockPos(0, 250, 0);
            level.setBlockAndUpdate(sphereCenter, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(sphereCenter.below(6), Blocks.WATER.defaultBlockState());
            level.setBlockAndUpdate(sphereCenter.above(2), Blocks.BEDROCK.defaultBlockState());
            ScheduledNukeExplosion sphere = ScheduledNukeExplosion.create(sphereCenter,
                ExplosionSpec.builder(ExplosionType.NUKE)
                    .radius(8.0F)
                    .radiation(0.0F)
                    .fire(false)
                    .entityDamage(0.0D)
                    .spawnCloud(false)
                    .build(), 999_001L, true);
            sphere.start(level);
            for (int i = 0; i < 200 && !sphere.tick(level); i++) {
                // drive the sphere carve to completion
            }
            boolean waterGone = level.getBlockState(sphereCenter.below(6)).isAir();
            boolean stoneGone = level.getBlockState(sphereCenter).isAir();
            boolean bedrockKept = level.getBlockState(sphereCenter.above(2)).is(Blocks.BEDROCK);
            if (!waterGone || !stoneGone || !bedrockKept) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL sphere carve water=" + waterGone + " stone=" + stoneGone
                        + " bedrock=" + bedrockKept));
                fails++;
            }
            sphere.cancel(level);
        }

        // 14. Both collectors must produce identical tips on the same terrain.
        checks++;
        BlockPos agreeCenter = new BlockPos(0, 260, 0);
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                level.setBlockAndUpdate(agreeCenter.offset(dx, 0, dz),
                    Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(agreeCenter.offset(dx, -1, dz),
                    Blocks.DIRT.defaultBlockState());
            }
        }
        String agreement = com.fireflytech.core.common.explosion.NukeRayAgreement
            .compare(level, agreeCenter, 8);
        if (!agreement.startsWith("agree")) {
            source.sendFailure(Component.literal("[explosion] FAIL ray engines: " + agreement));
            fails++;
        }

        // 15. Tsar Bomba: an empty bomb refuses and stays.
        checks++;
        BlockPos tsarPos = new BlockPos(0, 315, 0);
        level.setBlockAndUpdate(tsarPos, ModBlocks.NUKE_TSAR.get().defaultBlockState());
        if (!(level.getBlockState(tsarPos).getBlock() instanceof IBomb tsarBomb)) {
            source.sendFailure(Component.literal("[explosion] FAIL nuke_tsar is not an IBomb"));
            fails++;
        } else {
            IBomb.BombReturnCode empty = tsarBomb.explode(level, tsarPos);
            if (empty != IBomb.BombReturnCode.ERROR_MISSING_COMPONENT
                || level.getBlockState(tsarPos).isAir()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL empty tsar code=" + empty));
                fails++;
            }

            // 16. Four lenses + plutonium core: "ready", man-radius detonation.
            checks++;
            BlockEntity tsarBe = level.getBlockEntity(tsarPos);
            if (tsarBe instanceof NukeTsarBlockEntity tsar) {
                for (int slot = NukeTsarBlockEntity.LENS_0;
                     slot <= NukeTsarBlockEntity.LENS_3; slot++) {
                    tsar.items().setItem(slot,
                        new ItemStack(ModItems.EXPLOSIVE_LENSES.get()));
                }
                tsar.items().setItem(NukeTsarBlockEntity.MAN_CORE,
                    new ItemStack(ModItems.MAN_CORE.get()));
                if (!tsar.isReady() || tsar.isFilled()) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL tsar ready=" + tsar.isReady()
                            + " filled=" + tsar.isFilled()));
                    fails++;
                }
                IBomb.BombReturnCode man = tsarBomb.explode(level, tsarPos);
                if (man != IBomb.BombReturnCode.DETONATED
                    || !level.getBlockState(tsarPos).isAir()
                    || NukeExplosionScheduler.pending(level) <= 0) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL tsar man code=" + man));
                    fails++;
                }
                NukeExplosionScheduler.clear(level);
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL nuke_tsar has no block entity"));
                fails++;
            }

            // 17. Adding the Tsar core raises it to "filled" (tsar-radius branch).
            checks++;
            BlockPos filledPos = new BlockPos(0, 316, 0);
            level.setBlockAndUpdate(filledPos, ModBlocks.NUKE_TSAR.get().defaultBlockState());
            BlockEntity filledBe = level.getBlockEntity(filledPos);
            if (filledBe instanceof NukeTsarBlockEntity tsar
                && level.getBlockState(filledPos).getBlock() instanceof IBomb filledBomb) {
                for (int slot = NukeTsarBlockEntity.LENS_0;
                     slot <= NukeTsarBlockEntity.LENS_3; slot++) {
                    tsar.items().setItem(slot,
                        new ItemStack(ModItems.EXPLOSIVE_LENSES.get()));
                }
                tsar.items().setItem(NukeTsarBlockEntity.MAN_CORE,
                    new ItemStack(ModItems.MAN_CORE.get()));
                tsar.items().setItem(NukeTsarBlockEntity.TSAR_CORE,
                    new ItemStack(ModItems.TSAR_CORE.get()));
                if (!tsar.isFilled()) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL tsar core did not fill the bomb"));
                    fails++;
                }
                IBomb.BombReturnCode tsarCode = filledBomb.explode(level, filledPos);
                if (tsarCode != IBomb.BombReturnCode.DETONATED
                    || !level.getBlockState(filledPos).isAir()) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL filled tsar code=" + tsarCode));
                    fails++;
                }
                NukeExplosionScheduler.clear(level);
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL filled tsar has no block entity"));
                fails++;
            }
        }

        // 18. Tsar block → MK5 engine → actual block removal, at a test-sized radius.
        // The default 500 takes minutes to collect, so this test temporarily lowers both Tsar
        // radii to 32, drives the scheduler to completion and checks the crater.
        checks++;
        int oldManRadius = NuclearConfig.tsarManRadius;
        int oldTsarRadius = NuclearConfig.tsarRadius;
        // A fresh, empty column: the Balefire engine digs from the heightmap top, so a platform
        // below other test structures would be skipped.
        // Keep this far from the smoke test's radiation sheep at (100, 200, 100): the new
        // detonation-time field would otherwise contaminate that chunk before the radbuf check.
        BlockPos blastPos = new BlockPos(400, 240, 400);
        try {
            level.getChunk(blastPos.getX() >> 4, blastPos.getZ() >> 4);
            NuclearConfig.tsarManRadius = 32;
            NuclearConfig.tsarRadius = 32;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    for (int dy = 0; dy <= 2; dy++) {
                        level.setBlockAndUpdate(blastPos.offset(dx, -1 + dy, dz),
                            Blocks.STONE.defaultBlockState());
                    }
                }
            }
            level.setBlockAndUpdate(blastPos, ModBlocks.NUKE_TSAR.get().defaultBlockState());
            if (!(level.getBlockEntity(blastPos) instanceof NukeTsarBlockEntity blastTsar)
                || !(level.getBlockState(blastPos).getBlock() instanceof IBomb blastBomb)) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL tsar blast setup has no block entity"));
                fails++;
            } else {
                for (int slot = NukeTsarBlockEntity.LENS_0;
                     slot <= NukeTsarBlockEntity.LENS_3; slot++) {
                    blastTsar.items().setItem(slot,
                        new ItemStack(ModItems.EXPLOSIVE_LENSES.get()));
                }
                blastTsar.items().setItem(NukeTsarBlockEntity.MAN_CORE,
                    new ItemStack(ModItems.MAN_CORE.get()));
                blastBomb.explode(level, blastPos);

                for (int tick = 0; tick < 2000 && NukeExplosionScheduler.pending(level) > 0;
                     tick++) {
                    NukeExplosionScheduler.tick(level);
                    try {
                        Thread.sleep(1L);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                int removed = 0;
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            if (level.getBlockState(blastPos.offset(dx, dy, dz)).isAir()) {
                                removed++;
                            }
                        }
                    }
                }
                if (NukeExplosionScheduler.pending(level) != 0 || removed < 8) {
                    int h = level.getHeight(
                        net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                        blastPos.getX(), blastPos.getZ());
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL tsar crater pending="
                            + NukeExplosionScheduler.pending(level) + " removed=" + removed
                            + " height=" + h));
                    fails++;
                }
            }
        } finally {
            NukeExplosionScheduler.clear(level);
            NuclearConfig.tsarManRadius = oldManRadius;
            NuclearConfig.tsarRadius = oldTsarRadius;
        }

        // 19. N² Mine: twelve charges arm it; an empty mine refuses.
        checks++;
        BlockPos n2Pos = new BlockPos(0, 240, 0);
        level.setBlockAndUpdate(n2Pos, ModBlocks.NUKE_N2.get().defaultBlockState());
        if (!(level.getBlockState(n2Pos).getBlock() instanceof IBomb n2Bomb)) {
            source.sendFailure(Component.literal("[explosion] FAIL nuke_n2 is not an IBomb"));
            fails++;
        } else {
            IBomb.BombReturnCode empty = n2Bomb.explode(level, n2Pos);
            if (empty != IBomb.BombReturnCode.ERROR_MISSING_COMPONENT
                || level.getBlockState(n2Pos).isAir()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL empty n2 code=" + empty));
                fails++;
            }
            BlockEntity n2Be = level.getBlockEntity(n2Pos);
            if (n2Be instanceof NukeN2BlockEntity n2) {
                for (int slot = 0; slot < NukeN2BlockEntity.SLOTS; slot++) {
                    n2.items().setItem(slot, new ItemStack(ModItems.N2_CHARGE.get()));
                }
                if (!n2.isReady()) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL n2 twelve charges did not arm the mine"));
                    fails++;
                }
                IBomb.BombReturnCode armed = n2Bomb.explode(level, n2Pos);
                if (armed != IBomb.BombReturnCode.DETONATED
                    || !level.getBlockState(n2Pos).isAir()
                    || NukeExplosionScheduler.pending(level) <= 0) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL n2 armed code=" + armed));
                    fails++;
                }
                NukeExplosionScheduler.clear(level);
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL nuke_n2 has no block entity"));
                fails++;
            }
        }

        // 20. Balefire is fire logic, not a decorative block: it is a BaseFireBlock, it survives
        // on a solid floor and refuses to float in the air.
        checks++;
        BlockPos fireFloor = new BlockPos(96, 300, 96);
        level.setBlockAndUpdate(fireFloor.below(), Blocks.STONE.defaultBlockState());
        net.minecraft.world.level.block.state.BlockState fireState =
            ModBlocks.BALEFIRE.get().defaultBlockState();
        boolean fireOnFloor = fireState.canSurvive(level, fireFloor);
        boolean fireFloating = fireState.canSurvive(level, fireFloor.above(3));
        if (!(ModBlocks.BALEFIRE.get() instanceof net.minecraft.world.level.block.BaseFireBlock)
            || !fireOnFloor || fireFloating) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL balefire is not fire logic floor=" + fireOnFloor
                    + " floating=" + fireFloating));
            fails++;
        }

        // 21. Balefire bomb: egg + battery arm it; the ExplosionBalefire column engine digs the
        // platform and leaves green flames + a slaked sellafield floor.
        checks++;
        int oldBalefireRadius = NuclearConfig.balefireRadius;
        BlockPos fstbmbPos = new BlockPos(64, 240, 64);
        try {
            NuclearConfig.balefireRadius = 24;
            for (int dx = -14; dx <= 14; dx++) {
                for (int dz = -14; dz <= 14; dz++) {
                    for (int dy = -20; dy <= -1; dy++) {
                        level.setBlockAndUpdate(fstbmbPos.offset(dx, dy, dz),
                            Blocks.STONE.defaultBlockState());
                    }
                }
            }
            level.setBlockAndUpdate(fstbmbPos, ModBlocks.NUKE_FSTBMB.get().defaultBlockState());
            if (!(level.getBlockState(fstbmbPos).getBlock() instanceof IBomb fstbmbBomb)) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL nuke_fstbmb is not an IBomb"));
                fails++;
            } else {
                IBomb.BombReturnCode empty = fstbmbBomb.explode(level, fstbmbPos);
                if (empty != IBomb.BombReturnCode.ERROR_MISSING_COMPONENT
                    || level.getBlockState(fstbmbPos).isAir()) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL empty fstbmb code=" + empty));
                    fails++;
                }
                BlockEntity fstbmbBe = level.getBlockEntity(fstbmbPos);
                if (fstbmbBe instanceof NukeFstbmbBlockEntity bomb) {
                    bomb.items().setItem(
                        NukeFstbmbBlockEntity.EGG,
                        new ItemStack(ModItems.EGG_BALEFIRE.get()));
                    bomb.items().setItem(
                        NukeFstbmbBlockEntity.BATTERY,
                        new ItemStack(org.ffp.hbm1201resource.common.init.ModItems.LEGACY_M5_ITEMS
                            .get("battery_spark").get()));
                    if (!bomb.isLoaded()) {
                        source.sendFailure(Component.literal(
                            "[explosion] FAIL fstbmb egg+battery did not arm the bomb"));
                        fails++;
                    }
                    IBomb.BombReturnCode armed = fstbmbBomb.explode(level, fstbmbPos);
                    if (armed != IBomb.BombReturnCode.DETONATED
                        || !level.getBlockState(fstbmbPos).isAir()
                        || NukeExplosionScheduler.pending(level) <= 0) {
                        source.sendFailure(Component.literal(
                            "[explosion] FAIL fstbmb armed code=" + armed));
                        fails++;
                    }
                    for (int tick = 0; tick < 2000 && NukeExplosionScheduler.pending(level) > 0;
                         tick++) {
                        NukeExplosionScheduler.tick(level);
                        try {
                            Thread.sleep(1L);
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                    int removed = 0;
                    int placedFire = 0;
                    int placedSlaked = 0;
                    for (int dx = -6; dx <= 6; dx++) {
                        for (int dz = -6; dz <= 6; dz++) {
                            if (level.getBlockState(fstbmbPos.offset(dx, -1, dz)).isAir()) {
                                removed++;
                            }
                            for (int dy = -20; dy <= -1; dy++) {
                                net.minecraft.world.level.block.state.BlockState state =
                                    level.getBlockState(fstbmbPos.offset(dx, dy, dz));
                                if (state.is(ModBlocks.BALEFIRE.get())) {
                                    placedFire++;
                                } else if (state.is(ModBlocks.SELLAFIELD_SLAKED.get())) {
                                    placedSlaked++;
                                }
                            }
                        }
                    }
                    if (NukeExplosionScheduler.pending(level) != 0
                        || removed < 8 || placedFire <= 0 || placedSlaked <= 0) {
                        source.sendFailure(Component.literal(
                            "[explosion] FAIL balefire crater pending="
                                + NukeExplosionScheduler.pending(level)
                                + " removed=" + removed + " fire=" + placedFire
                                + " slaked=" + placedSlaked));
                        fails++;
                    }
                } else {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL nuke_fstbmb has no block entity"));
                    fails++;
                }
            }
        } finally {
            NukeExplosionScheduler.clear(level);
            NuclearConfig.balefireRadius = oldBalefireRadius;
        }

        // 22. Sellafite crater generator: one core, rings of sellafield_0..4 and slaked blocks.
        checks++;
        BlockPos sfCenter = new BlockPos(160, 240, 160);
        for (int dx = -20; dx <= 20; dx++) {
            for (int dz = -20; dz <= 20; dz++) {
                for (int dy = -6; dy <= -1; dy++) {
                    level.setBlockAndUpdate(sfCenter.offset(dx, dy, dz),
                        Blocks.STONE.defaultBlockState());
                }
            }
        }
        org.ffp.hbm1201nuclear.common.world.SellafieldCrater
            .generate(level, sfCenter, 12, 4);
        int cores = 0;
        int sellafite = 0;
        for (int dx = -20; dx <= 20; dx++) {
            for (int dz = -20; dz <= 20; dz++) {
                for (int dy = -10; dy <= 1; dy++) {
                    net.minecraft.world.level.block.state.BlockState state =
                        level.getBlockState(sfCenter.offset(dx, dy, dz));
                    if (state.is(ModBlocks.SELLAFIELD_CORE.get())) {
                        cores++;
                    } else if (state.is(ModBlocks.SELLAFIELD_SLAKED.get())
                        || state.is(ModBlocks.SELLAFIELD_0.get())
                        || state.is(ModBlocks.SELLAFIELD_1.get())
                        || state.is(ModBlocks.SELLAFIELD_2.get())
                        || state.is(ModBlocks.SELLAFIELD_3.get())
                        || state.is(ModBlocks.SELLAFIELD_4.get())) {
                        sellafite++;
                    }
                }
            }
        }
        if (cores != 1 || sellafite < 20) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL sellafield crater core=" + cores + " blocks=" + sellafite));
            fails++;
        }

        // 23a. Ring scheme: the Little Boy path (plain schedule) carves the ExplosionBalefire
        // column field with vanilla fire and no green flames.
        checks++;
        BlockPos boyFirePos = new BlockPos(192, 240, 192);
        try {
            for (int dx = -16; dx <= 16; dx++) {
                for (int dz = -16; dz <= 16; dz++) {
                    for (int dy = -10; dy <= -1; dy++) {
                        level.setBlockAndUpdate(boyFirePos.offset(dx, dy, dz),
                            Blocks.STONE.defaultBlockState());
                    }
                }
            }
            NukeExplosionScheduler.schedule(level, boyFirePos, ExplosionSpec
                .builder(ExplosionType.NUKE)
                .radius(12.0F)
                .radiation(0.0F)
                .entityDamage(0.0D)
                .spawnCloud(false)
                .build());
            for (int tick = 0; tick < 2000 && NukeExplosionScheduler.pending(level) > 0;
                 tick++) {
                NukeExplosionScheduler.tick(level);
                try {
                    Thread.sleep(1L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            int crater = 0;
            int normalFire = 0;
            int greenFire = 0;
            for (int dx = -16; dx <= 16; dx++) {
                for (int dz = -16; dz <= 16; dz++) {
                    // The platform's top layer is y-1; the air above it is not a crater.
                    if (level.getBlockState(boyFirePos.offset(dx, -1, dz)).isAir()) {
                        crater++;
                    }
                    for (int dy = -12; dy <= 1; dy++) {
                        net.minecraft.world.level.block.state.BlockState state =
                            level.getBlockState(boyFirePos.offset(dx, dy, dz));
                        if (state.is(Blocks.FIRE)) {
                            normalFire++;
                        } else if (state.is(ModBlocks.BALEFIRE.get())) {
                            greenFire++;
                        }
                    }
                }
            }
            if (crater <= 0 || normalFire <= 0 || greenFire != 0) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL column little boy crater=" + crater
                        + " fire=" + normalFire + " balefire=" + greenFire));
                fails++;
            }
        } finally {
            NukeExplosionScheduler.clear(level);
        }

        // 23b. Balefire flames: the same column engine with the green balefire block.
        checks++;
        BlockPos balePos = new BlockPos(240, 240, 192);
        try {
            for (int dx = -16; dx <= 16; dx++) {
                for (int dz = -16; dz <= 16; dz++) {
                    for (int dy = -10; dy <= -1; dy++) {
                        level.setBlockAndUpdate(balePos.offset(dx, dy, dz),
                            Blocks.STONE.defaultBlockState());
                    }
                }
            }
            NukeExplosionScheduler.scheduleBalefire(level, balePos, ExplosionSpec
                .builder(ExplosionType.BALEFIRE)
                .radius(12.0F)
                .radiation(0.0F)
                .entityDamage(0.0D)
                .spawnCloud(false)
                .build());
            for (int tick = 0; tick < 2000 && NukeExplosionScheduler.pending(level) > 0;
                 tick++) {
                NukeExplosionScheduler.tick(level);
                try {
                    Thread.sleep(1L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            int greenFire = 0;
            for (int dx = -16; dx <= 16; dx++) {
                for (int dz = -16; dz <= 16; dz++) {
                    for (int dy = -12; dy <= 1; dy++) {
                        if (level.getBlockState(balePos.offset(dx, dy, dz))
                            .is(ModBlocks.BALEFIRE.get())) {
                            greenFire++;
                        }
                    }
                }
            }
            if (greenFire <= 0) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL balefire tips=" + greenFire));
                fails++;
            }
        } finally {
            NukeExplosionScheduler.clear(level);
        }

        // 24. Fallout stomp: community edition sellafite bands by distance and stone depth.
        checks++;
        BlockPos stompBase = new BlockPos(224, 240, 224);
        for (int dx = 0; dx < 8; dx++) {
            for (int dz = 0; dz < 8; dz++) {
                for (int dy = -8; dy <= 4; dy++) {
                    level.setBlockAndUpdate(stompBase.offset(dx, dy, dz),
                        Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int dy = 0; dy >= -7; dy--) {
            level.setBlockAndUpdate(stompBase.offset(0, dy, 0),
                Blocks.STONE.defaultBlockState());
            if (dy >= -2) {
                level.setBlockAndUpdate(stompBase.offset(1, dy, 0),
                    Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(stompBase.offset(2, dy, 0),
                    Blocks.STONE.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(stompBase.offset(3, 0, 0),
            Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(stompBase.offset(3, -1, 0), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(stompBase.offset(4, 0, 0),
            Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(stompBase.offset(4, -1, 0),
            Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(stompBase.offset(4, 1, 0),
            Blocks.OAK_LOG.defaultBlockState());
        level.setBlockAndUpdate(stompBase.offset(4, 2, 0),
            Blocks.OAK_LEAVES.defaultBlockState());
        level.setBlockAndUpdate(stompBase.offset(5, 0, 0),
            ModBlocks.SELLAFIELD_SLAKED.get().defaultBlockState());
        level.setBlockAndUpdate(stompBase.offset(6, 0, 0), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(stompBase.offset(6, 1, 0),
            Blocks.OAK_LEAVES.defaultBlockState());
        net.minecraft.world.level.block.Block uraniumOre =
            net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
                new net.minecraft.resources.ResourceLocation("hbm1201resource", "ore_uranium"));
        if (uraniumOre != null) {
            level.setBlockAndUpdate(stompBase.offset(7, 0, 0),
                uraniumOre.defaultBlockState());
            level.setBlockAndUpdate(stompBase.offset(7, -1, 0),
                Blocks.STONE.defaultBlockState());
        }

        FalloutStomp.stompColumn(level, stompBase.getX(), stompBase.getZ(), 1.0D, 100.0D);
        FalloutStomp.stompColumn(level, stompBase.getX() + 1, stompBase.getZ(), 70.0D, 100.0D);
        FalloutStomp.stompColumn(level, stompBase.getX() + 2, stompBase.getZ(), 78.0D, 100.0D);
        FalloutStomp.stompColumn(level, stompBase.getX() + 3, stompBase.getZ(), 10.0D, 100.0D);
        FalloutStomp.stompColumn(level, stompBase.getX() + 4, stompBase.getZ(), 1.0D, 100.0D);
        FalloutStomp.stompColumn(level, stompBase.getX() + 5, stompBase.getZ(), 1.0D, 100.0D);
        FalloutStomp.stompColumn(level, stompBase.getX() + 6, stompBase.getZ(), 1.0D, 100.0D);
        if (uraniumOre != null) {
            FalloutStomp.stompColumn(level, stompBase.getX() + 7, stompBase.getZ(), 1.0D, 100.0D);
        }

        boolean stompOk = true;
        stompOk &= level.getBlockState(stompBase).is(ModBlocks.SELLAFIELD_CORE.get());
        stompOk &= level.getBlockState(stompBase.offset(0, -1, 0))
            .is(ModBlocks.SELLAFIELD_4.get());
        stompOk &= level.getBlockState(stompBase.offset(0, -2, 0))
            .is(ModBlocks.SELLAFIELD_3.get());
        stompOk &= level.getBlockState(stompBase.offset(0, -3, 0))
            .is(ModBlocks.SELLAFIELD_2.get());
        stompOk &= level.getBlockState(stompBase.offset(0, -4, 0))
            .is(ModBlocks.SELLAFIELD_1.get());
        stompOk &= level.getBlockState(stompBase.offset(0, -5, 0))
            .is(ModBlocks.SELLAFIELD_0.get());
        stompOk &= level.getBlockState(stompBase.offset(0, -6, 0))
            .is(ModBlocks.SELLAFIELD_SLAKED.get());
        stompOk &= level.getBlockState(stompBase.offset(0, -7, 0)).is(Blocks.STONE);
        // 70 blocks out (s2..s1): only the surface layer is hot, the next one is slaked.
        stompOk &= level.getBlockState(stompBase.offset(1, 0, 0))
            .is(ModBlocks.SELLAFIELD_0.get());
        stompOk &= level.getBlockState(stompBase.offset(1, -1, 0))
            .is(ModBlocks.SELLAFIELD_SLAKED.get());
        stompOk &= level.getBlockState(stompBase.offset(1, -2, 0)).is(Blocks.STONE);
        // 78 blocks out (s1..s0): only slaked.
        stompOk &= level.getBlockState(stompBase.offset(2, 0, 0))
            .is(ModBlocks.SELLAFIELD_SLAKED.get());
        stompOk &= level.getBlockState(stompBase.offset(2, -1, 0)).is(Blocks.STONE);
        // Grass becomes waste earth; the stone under it gets the band for its distance.
        stompOk &= level.getBlockState(stompBase.offset(3, 0, 0))
            .is(ModBlocks.WASTE_EARTH.get());
        stompOk &= level.getBlockState(stompBase.offset(3, -1, 0))
            .is(ModBlocks.SELLAFIELD_3.get());
        // Log -> waste log, leaves -> air, grass -> waste earth, stone below -> core.
        // The leaves are removed; the surface fire above the log may already occupy the spot.
        stompOk &= level.getBlockState(stompBase.offset(4, 2, 0)).isAir()
            || level.getBlockState(stompBase.offset(4, 2, 0)).is(Blocks.FIRE);
        stompOk &= level.getBlockState(stompBase.offset(4, 1, 0))
            .is(ModBlocks.WASTE_LOG.get());
        stompOk &= level.getBlockState(stompBase.offset(4, 0, 0))
            .is(ModBlocks.WASTE_EARTH.get());
        stompOk &= level.getBlockState(stompBase.offset(4, -1, 0))
            .is(ModBlocks.SELLAFIELD_CORE.get());
        // An existing slaked deposit heats one step per pass.
        stompOk &= level.getBlockState(stompBase.offset(5, 0, 0))
            .is(ModBlocks.SELLAFIELD_0.get());
        // Leaves over stone are removed outright (nothing flammable is left below them).
        stompOk &= level.getBlockState(stompBase.offset(6, 1, 0)).isAir();
        stompOk &= level.getBlockState(stompBase.offset(6, 0, 0))
            .is(ModBlocks.SELLAFIELD_CORE.get());
        // A surface uranium ore follows the old ore table: schrabidium or scorched uranium.
        if (uraniumOre != null) {
            var oreState = level.getBlockState(stompBase.offset(7, 0, 0));
            stompOk &= oreState.is(ModBlocks.ORE_SELLAFIELD_SCHRABIDIUM.get())
                || oreState.is(ModBlocks.ORE_SELLAFIELD_URANIUM_SCORCHED.get());
        }
        if (!stompOk) {
            java.util.function.Function<BlockPos, String> id = p -> String.valueOf(
                net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(
                    level.getBlockState(p).getBlock()));
            source.sendFailure(Component.literal(
                "[explosion] FAIL fallout stomp bands did not match the CE table"
                    + " top=" + level.getHeight(
                        net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
                        stompBase.getX(), stompBase.getZ())
                    + " center=" + id.apply(stompBase)
                    + "," + id.apply(stompBase.offset(0, -1, 0))
                    + "," + id.apply(stompBase.offset(0, -2, 0))
                    + " mid=" + id.apply(stompBase.offset(1, 0, 0))
                    + "," + id.apply(stompBase.offset(1, -1, 0))
                    + " out=" + id.apply(stompBase.offset(2, 0, 0))
                    + " grass=" + id.apply(stompBase.offset(3, 0, 0))
                    + "," + id.apply(stompBase.offset(3, -1, 0))
                    + " log=" + id.apply(stompBase.offset(4, 2, 0))
                    + "," + id.apply(stompBase.offset(4, 1, 0))
                    + "," + id.apply(stompBase.offset(4, 0, 0))
                    + "," + id.apply(stompBase.offset(4, -1, 0))
                    + " slaked=" + id.apply(stompBase.offset(5, 0, 0))));
            fails++;
        }

        // 25. Fallout collapse: unsupported blocks above a shallow gap drop into it (old letFall).
        checks++;
        BlockPos collapseBase = stompBase.offset(0, 0, 1);
        for (int y = collapseBase.getY(); y >= collapseBase.getY() - 10; y--) {
            boolean gap = y == collapseBase.getY() - 3 || y == collapseBase.getY() - 4;
            level.setBlockAndUpdate(new BlockPos(collapseBase.getX(), y,
                    collapseBase.getZ()),
                gap ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState());
        }
        FalloutStomp.stompColumn(level, collapseBase.getX(), collapseBase.getZ(),
            1.0D, 100.0D, 10);
        boolean collapseOk = true;
        // The gap stays empty, the three surface layers above it settle onto its floor.
        collapseOk &= !level.getBlockState(collapseBase.offset(0, -3, 0)).isAir();
        collapseOk &= level.getBlockState(collapseBase.offset(0, -2, 0))
            .is(ModBlocks.SELLAFIELD_CORE.get());
        collapseOk &= level.getBlockState(collapseBase).isAir();
        collapseOk &= level.getBlockState(collapseBase.offset(0, -1, 0)).isAir();
        if (!collapseOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL fallout collapse did not drop the unsupported blocks"));
            fails++;
        }

        // 26. Underground fallout sphere: sellafite bands by ray length and a real ray pass.
        checks++;
        boolean undergroundOk = true;
        undergroundOk &= FalloutUnderGroundEntity.bandFor(0.5D, 10)
            == ModBlocks.SELLAFIELD_CORE.get();
        undergroundOk &= FalloutUnderGroundEntity.bandFor(1.5D, 10)
            == ModBlocks.SELLAFIELD_4.get();
        undergroundOk &= FalloutUnderGroundEntity.bandFor(3.5D, 10)
            == ModBlocks.SELLAFIELD_2.get();
        undergroundOk &= FalloutUnderGroundEntity.bandFor(5.0D, 10)
            == ModBlocks.SELLAFIELD_1.get();
        undergroundOk &= FalloutUnderGroundEntity.bandFor(9.0D, 10)
            == ModBlocks.SELLAFIELD_SLAKED.get();
        BlockPos sphereCenter = new BlockPos(240, 240, 240);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    level.setBlockAndUpdate(sphereCenter.offset(dx, dy, dz),
                        Blocks.STONE.defaultBlockState());
                }
            }
        }
        FalloutUnderGroundEntity sphere =
            FalloutUnderGroundEntity.spawn(level, sphereCenter, 4);
        for (int tick = 0; tick < 20 && !sphere.isRemoved(); tick++) {
            sphere.tick();
        }
        undergroundOk &= sphere.isRemoved();
        undergroundOk &= level.getBlockState(sphereCenter)
            .is(ModBlocks.SELLAFIELD_CORE.get());
        if (!undergroundOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL underground fallout bands/ray pass"));
            fails++;
        }

        // 27. Water pass: the drying entity removes water, the fill mode floods to a level.
        checks++;
        BlockPos waterBase = new BlockPos(252, 240, 252);
        level.setBlockAndUpdate(waterBase, Blocks.WATER.defaultBlockState());
        FalloutDryingEntity evaporate =
            FalloutDryingEntity.spawnEvaporate(level, waterBase, 1);
        for (int tick = 0; tick < 10 && !evaporate.isRemoved(); tick++) {
            evaporate.tick();
        }
        boolean waterOk = evaporate.isRemoved() && level.getBlockState(waterBase).isAir();
        for (int dy = 0; dy <= 2; dy++) {
            level.setBlockAndUpdate(waterBase.above(dy), Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(waterBase.below(), Blocks.STONE.defaultBlockState());
        FalloutDryingEntity fill = FalloutDryingEntity.spawnFill(level, waterBase, 1);
        fill.setWaterLevel(242);
        for (int tick = 0; tick < 10 && !fill.isRemoved(); tick++) {
            fill.tick();
        }
        waterOk &= fill.isRemoved() && level.getBlockState(waterBase).is(Blocks.WATER);
        if (!waterOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL water pass evaporateRemoved=" + evaporate.isRemoved()
                    + " fillRemoved=" + fill.isRemoved()
                    + " base=" + level.getBlockState(waterBase)));
            fails++;
        }

        // 28. Glowing one conversion: a zombie in the radius becomes the irradiated variant.
        checks++;
        BlockPos glowBase = new BlockPos(260, 240, 260);
        level.setBlockAndUpdate(glowBase.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(glowBase, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(glowBase.above(), Blocks.AIR.defaultBlockState());
        net.minecraft.world.entity.monster.Zombie zombie =
            new net.minecraft.world.entity.monster.Zombie(
                net.minecraft.world.entity.EntityType.ZOMBIE, level);
        zombie.moveTo(glowBase.getX() + 0.5D, glowBase.getY(), glowBase.getZ() + 0.5D, 0.0F, 0.0F);
        boolean zombieAdded = level.addFreshEntity(zombie);
        GlowingOneEntity glow = GlowingOneEntity.convert(level, zombie);
        boolean glowOk = zombieAdded && glow != null && zombie.isRemoved();
        glowOk &= glow != null && glow.getMaxHealth() >= 250.0F;
        if (!glowOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL glowing one conversion added=" + zombieAdded
                    + " glow=" + (glow == null ? "null" : glow.getMaxHealth())
                    + " zombieRemoved=" + zombie.isRemoved()));
            fails++;
        }

        // 29. Crater biomes: the first detonation builds the ring, the second promotes it to
        // nuclear winter without ever lowering the tier.
        checks++;
        java.util.Set<net.minecraft.world.level.ChunkPos> biomeChunks = new java.util.HashSet<>();
        int biomeChunkX = 18;
        int biomeChunkZ = 18;
        net.minecraft.world.level.chunk.LevelChunk biomeChunk =
            level.getChunk(biomeChunkX, biomeChunkZ);
        int biomeBaseX = biomeChunkX << 4;
        int biomeBaseZ = biomeChunkZ << 4;
        FalloutBiomes.applyCell(level, biomeChunk, 0, 0, 10.0D, 150, biomeChunks);
        FalloutBiomes.applyCell(level, biomeChunk, 1, 0, 40.0D, 150, biomeChunks);
        FalloutBiomes.applyCell(level, biomeChunk, 2, 0, 90.0D, 150, biomeChunks);
        int biomeY0 = level.getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
            biomeBaseX + 2, biomeBaseZ + 2);
        int biomeY1 = level.getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
            biomeBaseX + 6, biomeBaseZ + 2);
        int biomeY2 = level.getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
            biomeBaseX + 10, biomeBaseZ + 2);
        boolean biomesOk = FalloutBiomes.cellKeyAt(level, biomeBaseX + 2, biomeY0,
            biomeBaseZ + 2) == FalloutBiomes.CRATER_INNER;
        biomesOk &= FalloutBiomes.cellKeyAt(level, biomeBaseX + 6, biomeY1,
            biomeBaseZ + 2) == FalloutBiomes.CRATER;
        biomesOk &= FalloutBiomes.cellKeyAt(level, biomeBaseX + 10, biomeY2,
            biomeBaseZ + 2) == FalloutBiomes.CRATER_OUTER;
        // Second detonation: a small one on the inner cell must not downgrade the tier.
        FalloutBiomes.applyCell(level, biomeChunk, 0, 0, 90.0D, 40, biomeChunks);
        FalloutBiomes.applyCell(level, biomeChunk, 1, 0, 40.0D, 150, biomeChunks);
        FalloutBiomes.applyCell(level, biomeChunk, 2, 0, 90.0D, 150, biomeChunks);
        biomesOk &= FalloutBiomes.cellKeyAt(level, biomeBaseX + 2, biomeY0,
            biomeBaseZ + 2) == FalloutBiomes.CRATER_WINTER_INNER;
        biomesOk &= FalloutBiomes.cellKeyAt(level, biomeBaseX + 6, biomeY1,
            biomeBaseZ + 2) == FalloutBiomes.CRATER_WINTER;
        biomesOk &= FalloutBiomes.cellKeyAt(level, biomeBaseX + 10, biomeY2,
            biomeBaseZ + 2) == FalloutBiomes.CRATER_WINTER_OUTER;
        if (!biomesOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL crater biomes inner=" + FalloutBiomes.cellKeyAt(
                    level, biomeBaseX + 2, biomeY0, biomeBaseZ + 2)
                    + " crater=" + FalloutBiomes.cellKeyAt(
                    level, biomeBaseX + 6, biomeY1, biomeBaseZ + 2)
                    + " outer=" + FalloutBiomes.cellKeyAt(
                    level, biomeBaseX + 10, biomeY2, biomeBaseZ + 2)));
            fails++;
        }

        // 30. Balefire fallout switch: the port runs the aftermath for the Balefire too, without
        // giving it airburst radiation; nuke.balefireFallout toggles it.
        checks++;
        ExplosionSpec balefireSpec = ExplosionSpec.builder(ExplosionType.BALEFIRE)
            .radius(100)
            .radiation(0.0F)
            .build();
        boolean savedBalefireFallout = Config.explosionBalefireFallout;
        Config.explosionBalefireFallout = true;
        boolean balefireOn = ScheduledNukeExplosion.wantsFallout(balefireSpec, true);
        float balefireField = ScheduledNukeExplosion.falloutRadiation(balefireSpec, true);
        float expectedField = (float) (balefireSpec.radius() * Config.explosionBalefireRadiation);
        Config.explosionBalefireFallout = false;
        boolean balefireOff = ScheduledNukeExplosion.wantsFallout(balefireSpec, true);
        Config.explosionBalefireFallout = savedBalefireFallout;
        boolean normalOn = ScheduledNukeExplosion.wantsFallout(ExplosionSpec.builder(
            ExplosionType.NUKE).radius(100).radiation(100.0F).build(), false);
        if (!balefireOn || balefireOff || !normalOn
            || Math.abs(balefireField - expectedField) > 0.01F) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL balefire fallout on=" + balefireOn
                    + " off=" + balefireOff + " normal=" + normalOn
                    + " field=" + balefireField + "/" + expectedField));
            fails++;
        }

        // 31. Large-blast streaming fallback: above the parallel snapshot cap the batched ray set
        // must remove blocks while the spiral is still being traced, and the final removed set
        // must equal the cache-everything collector's (分析/439).
        checks++;
        BlockPos streamA = new BlockPos(0, 280, 0);
        BlockPos streamB = new BlockPos(0, 300, 0);
        for (BlockPos base : new BlockPos[]{streamA, streamB}) {
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    level.setBlockAndUpdate(base.offset(dx, 0, dz),
                        Blocks.STONE.defaultBlockState());
                    level.setBlockAndUpdate(base.offset(dx, -1, dz),
                        Blocks.DIRT.defaultBlockState());
                }
            }
        }
        int batchedBlocks =
            com.fireflytech.core.common.explosion.NukeRayAgreement.batchedCraterBlocks(
                level, streamA, 8);
        com.fireflytech.core.common.explosion.NukeRayAgreement.CraterCheck streamed =
            com.fireflytech.core.common.explosion.NukeRayAgreement.streamingCrater(
                level, streamB, 8);
        if (streamed.early <= 0 || streamed.total <= 0 || streamed.total != batchedBlocks) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL streaming crater early=" + streamed.early
                    + " total=" + streamed.total + " batched=" + batchedBlocks));
            fails++;
        }

        // 32. Fallout block loot: the ash layer drops one item_fallout (old getItemDropped).
        checks++;
        BlockPos falloutPos = new BlockPos(320, 240, 320);
        level.setBlockAndUpdate(falloutPos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(falloutPos, ModBlocks.BLOCK_FALLOUT.get().defaultBlockState());
        java.util.List<ItemStack> falloutDrops = ModBlocks.BLOCK_FALLOUT.get().getDrops(
            level.getBlockState(falloutPos), level, falloutPos, null, null, ItemStack.EMPTY);
        boolean falloutDropOk = falloutDrops.stream()
            .anyMatch(stack -> stack.is(ModItems.ITEM_FALLOUT.get()));
        if (!falloutDropOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL fallout drops=" + falloutDrops));
            fails++;
        }

        // 33. Ring scheme: the three nukes' pollution/biome ring is exactly 1.25x their blast
        // radius (Little Boy 120→150, Tsar man 175→219, Tsar full 500→625, Balefire 250→313).
        checks++;
        int savedFalloutRange = Config.explosionFalloutRange;
        Config.explosionFalloutRange = 100;
        int boyRing = FalloutRainEntity.falloutScale(
            org.ffp.hbm1201nuclear.common.block.NukeBoyBlock.RADIUS);
        int tsarManRing = FalloutRainEntity.falloutScale(NuclearConfig.tsarManRadius);
        int tsarFullRing = FalloutRainEntity.falloutScale(NuclearConfig.tsarRadius);
        int balefireRing = FalloutRainEntity.falloutScale(NuclearConfig.balefireRadius);
        Config.explosionFalloutRange = savedFalloutRange;
        if (boyRing != 150 || tsarManRing != 219 || tsarFullRing != 625
            || balefireRing != 313) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL ring radii boy=" + boyRing + " tsarMan=" + tsarManRing
                    + " tsarFull=" + tsarFullRing + " balefire=" + balefireRing));
            fails++;
        }

        // 34. Fallout weather: scale > 160 thunder, scale > 80 rain, smaller stays dry. Check the
        // weather flags (Level.isRaining() interpolates rainLevel and only rises on later ticks).
        checks++;
        FalloutRainEntity.applyWeather(level, 200);
        boolean thunder = level.getLevelData().isRaining()
            && level.getLevelData().isThundering();
        level.setWeatherParameters(6000, 0, false, false);
        FalloutRainEntity.applyWeather(level, 100);
        boolean rain = level.getLevelData().isRaining()
            && !level.getLevelData().isThundering();
        level.setWeatherParameters(6000, 0, false, false);
        FalloutRainEntity.applyWeather(level, 10);
        boolean dry = !level.getLevelData().isRaining();
        if (!thunder || !rain || !dry) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL fallout weather thunder=" + thunder
                    + " rain=" + rain + " dry=" + dry
                    + " enabled=" + NuclearConfig.falloutWeather
                    + " ticks=" + NuclearConfig.falloutWeatherTicks));
            fails++;
        }

        // 35. Detector satellite: an MK5 report shows up in survey/count/gettype/getposition and
        // expired bursts are pruned.
        checks++;
        SatelliteDetection.clear();
        SatelliteDetection.report(level, SatelliteDetection.DURATION_HIGH,
            SatelliteDetection.Intensity.HIGH, 400.5D, 400.5D);
        DetectorSatellite detector = new DetectorSatellite();
        detector.onCommand(level, DetectorSatellite.CMD_SURVEY);
        detector.onCommand(level, DetectorSatellite.CMD_COUNT);
        String detectorCount = detector.commandResult();
        detector.onCommand(level, DetectorSatellite.CMD_GETTYPE, "1");
        String detectorType = detector.commandResult();
        detector.onCommand(level, DetectorSatellite.CMD_GETPOSITION, "1");
        String detectorPos = detector.commandResult();
        SatelliteDetection.report(level, -5, SatelliteDetection.Intensity.LOW, 0.0D, 0.0D);
        detector.onCommand(level, DetectorSatellite.CMD_SURVEY);
        detector.onCommand(level, DetectorSatellite.CMD_COUNT);
        String detectorCountAfterExpiry = detector.commandResult();
        SatelliteDetection.clear();
        if (!"1".equals(detectorCount) || !"HIGH".equals(detectorType)
            || detectorPos.isEmpty() || !"1".equals(detectorCountAfterExpiry)) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL detector count=" + detectorCount
                    + " type=" + detectorType + " pos=" + detectorPos
                    + " afterExpiry=" + detectorCountAfterExpiry));
            fails++;
        }

        // 36. Fallout aftermath items are registered (item_fallout, cap_rad).
        checks++;
        if (ModItems.ITEM_FALLOUT.get() == null || ModItems.CAP_RAD.get() == null) {
            source.sendFailure(Component.literal("[explosion] FAIL aftermath items missing"));
            fails++;
        }

        // 37. Blast freeze: an active zone suppresses neighbour updates and clears scheduled
        // fluid ticks, so water cannot flow back into a crater that is still being carved.
        checks++;
        BlockPos freezePos = new BlockPos(500, 240, 500);
        com.fireflytech.core.common.explosion.NuclearBlastFreeze.freeze(
            level, -12345L, freezePos, 8);
        boolean frozen = com.fireflytech.core.common.explosion.NuclearBlastFreeze
            .isFrozen(level, freezePos);
        level.scheduleTick(freezePos,
            net.minecraft.world.level.material.Fluids.WATER, 1);
        com.fireflytech.core.common.explosion.NuclearBlastFreeze.tick(level);
        boolean cleared = !level.getFluidTicks().willTickThisTick(freezePos,
            net.minecraft.world.level.material.Fluids.WATER);
        com.fireflytech.core.common.explosion.NuclearBlastFreeze.thaw(level, -12345L);
        boolean thawed = !com.fireflytech.core.common.explosion.NuclearBlastFreeze
            .isFrozen(level, freezePos);
        if (!frozen || !cleared || !thawed) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL blast freeze frozen=" + frozen
                    + " cleared=" + cleared + " thawed=" + thawed));
            fails++;
        }

        // 38. Early radiation: a scheduled nuke deposits its chunk field at detonation, before the
        // crater is carved, so a full Tsar is not dark/uncontaminated for minutes.
        checks++;
        BlockPos earlyCenter = new BlockPos(600, 240, 600);
        NukeExplosionScheduler.schedule(level, earlyCenter,
            ExplosionSpec.builder(ExplosionType.NUKE)
                .radius(32.0F)
                .radiation(320.0F)
                .build());
        double earlyDose = com.fireflytech.core.common.radiation.RadiationSavedData
            .get(level).doseAt(earlyCenter);
        NukeExplosionScheduler.clear(level);
        if (earlyDose <= 0.0D) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL no early radiation dose=" + earlyDose
                    + " chunkFallout=" + Config.explosionChunkFallout));
            fails++;
        }

        // 39. Deepslate/tuff transition chain: deepslate -> scorched -> contaminated ->
        // sellafite bands; tuff/calcite/dripstone share waste_tuff.
        checks++;
        Block scorched = FalloutRules.transitionStone(Blocks.DEEPSLATE.defaultBlockState(),
            90.0D, 100.0D);
        Block contaminated = FalloutRules.transitionStone(Blocks.DEEPSLATE.defaultBlockState(),
            50.0D, 100.0D);
        Block inner = FalloutRules.transitionStone(Blocks.DEEPSLATE.defaultBlockState(),
            10.0D, 100.0D);
        Block tuff = FalloutRules.transitionStone(Blocks.TUFF.defaultBlockState(),
            50.0D, 100.0D);
        if (scorched != ModBlocks.SCORCHED_DEEPSLATE.get()
            || contaminated != ModBlocks.WASTE_DEEPSLATE.get()
            || inner != null
            || tuff != ModBlocks.WASTE_TUFF.get()
            || !FalloutRules.isRockLike(Blocks.DEEPSLATE.defaultBlockState())
            || !FalloutRules.isRockLike(Blocks.TUFF.defaultBlockState())) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL P1 stone chain scorched=" + scorched
                    + " contaminated=" + contaminated + " inner=" + inner
                    + " tuff=" + tuff));
            fails++;
        }

        // 40. Sand/snow/ice: 5% sand roll, inner glass, outer trinitite, snow -> air,
        // ice -> water.
        checks++;
        net.minecraft.util.RandomSource sandRandom = net.minecraft.util.RandomSource.create(1234L);
        boolean gotGlass = false;
        boolean gotTrinitite = false;
        for (int i = 0; i < 400; i++) {
            Block innerSandTarget = FalloutRules.sandTarget(Blocks.SAND.defaultBlockState(),
                10.0D, 100.0D, sandRandom);
            if (innerSandTarget == ModBlocks.TRINITITE_GLASS.get()) gotGlass = true;
            if (innerSandTarget == ModBlocks.WASTE_TRINITITE.get()) gotTrinitite = true;
        }
        boolean outerGlass = false;
        for (int i = 0; i < 400; i++) {
            Block outerSandTarget = FalloutRules.sandTarget(Blocks.SAND.defaultBlockState(),
                90.0D, 100.0D, sandRandom);
            if (outerSandTarget == ModBlocks.TRINITITE_GLASS.get()) outerGlass = true;
            if (outerSandTarget == ModBlocks.WASTE_TRINITITE.get()) gotTrinitite = true;
        }
        Block snow = FalloutRules.snowIceTarget(Blocks.SNOW.defaultBlockState());
        Block ice = FalloutRules.snowIceTarget(Blocks.ICE.defaultBlockState());
        if (!gotGlass || !gotTrinitite || outerGlass
            || snow != Blocks.AIR || ice != Blocks.WATER) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL P1 sand/snow/ice glass=" + gotGlass
                    + " trinitite=" + gotTrinitite + " outerGlass=" + outerGlass
                    + " snow=" + snow + " ice=" + ice));
            fails++;
        }

        // 41. The four P1 transition blocks are registered and have block items.
        checks++;
        if (ModBlocks.SCORCHED_DEEPSLATE.get() == null
            || ModBlocks.WASTE_DEEPSLATE.get() == null
            || ModBlocks.WASTE_TUFF.get() == null
            || ModBlocks.TRINITITE_GLASS.get() == null
            || ModItems.SCORCHED_DEEPSLATE.get() == null
            || ModItems.WASTE_DEEPSLATE.get() == null
            || ModItems.WASTE_TUFF.get() == null
            || ModItems.TRINITITE_GLASS.get() == null) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL P1 transition blocks not registered"));
            fails++;
        }

        // 42. Old ore table: coal -> diamond/emerald, uranium -> schrabidium/scorched,
        // diamond -> radgem, bedrock -> sellafield_bedrock.
        checks++;
        net.minecraft.util.RandomSource oreRandom = net.minecraft.util.RandomSource.create(42L);
        boolean coalDiamond = false;
        boolean coalEmerald = false;
        boolean coalNull = false;
        for (int i = 0; i < 200; i++) {
            Block coalTarget = FalloutRules.oreTarget(Blocks.COAL_ORE.defaultBlockState(),
                oreRandom);
            if (coalTarget == ModBlocks.ORE_SELLAFIELD_DIAMOND.get()) coalDiamond = true;
            else if (coalTarget == ModBlocks.ORE_SELLAFIELD_EMERALD.get()) coalEmerald = true;
            else if (coalTarget == null) coalNull = true;
        }
        Block uraniumOreBlock = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
            new net.minecraft.resources.ResourceLocation("hbm1201resource", "ore_uranium"));
        boolean uraniumSchrab = false;
        boolean uraniumScorched = false;
        if (uraniumOreBlock != null) {
            for (int i = 0; i < 200; i++) {
                Block uraniumTarget = FalloutRules.oreTarget(uraniumOreBlock.defaultBlockState(),
                    oreRandom);
                if (uraniumTarget == ModBlocks.ORE_SELLAFIELD_SCHRABIDIUM.get()) {
                    uraniumSchrab = true;
                }
                if (uraniumTarget == ModBlocks.ORE_SELLAFIELD_URANIUM_SCORCHED.get()) {
                    uraniumScorched = true;
                }
            }
        }
        Block diamondOre = FalloutRules.oreTarget(Blocks.DIAMOND_ORE.defaultBlockState(),
            oreRandom);
        Block berylliumOre = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
            new net.minecraft.resources.ResourceLocation("hbm1201resource", "ore_beryllium"));
        Block berylliumTarget = berylliumOre == null ? null
            : FalloutRules.oreTarget(berylliumOre.defaultBlockState(), oreRandom);
        Block titaniumOre = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
            new net.minecraft.resources.ResourceLocation("hbm1201resource", "ore_titanium"));
        Block titaniumTarget = titaniumOre == null ? null
            : FalloutRules.oreTarget(titaniumOre.defaultBlockState(), oreRandom);
        Block bedrockTarget = FalloutRules.bedrockTarget(Blocks.BEDROCK.defaultBlockState());
        if (!coalDiamond || !coalEmerald || !coalNull
            || !uraniumSchrab || !uraniumScorched
            || diamondOre != ModBlocks.ORE_SELLAFIELD_RADGEM.get()
            || berylliumTarget != ModBlocks.ORE_SELLAFIELD_EMERALD.get()
            || titaniumTarget != ModBlocks.SELLAFIELD_ORES.get("titanium").get()
            || bedrockTarget != ModBlocks.SELLAFIELD_BEDROCK.get()) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL P2 ore table coalD=" + coalDiamond
                    + " coalE=" + coalEmerald + " coalNull=" + coalNull
                    + " uSchrab=" + uraniumSchrab + " uScorched=" + uraniumScorched
                    + " diamond=" + diamondOre + " beryllium=" + berylliumTarget
                    + " bedrock=" + bedrockTarget));
            fails++;
        }

        // 43. Sellafield bedrock is unbreakable.
        checks++;
        BlockPos bedrockProbe = new BlockPos(600, 240, 600);
        float bedrockSpeed = ModBlocks.SELLAFIELD_BEDROCK.get().defaultBlockState()
            .getDestroySpeed(level, bedrockProbe);
        if (bedrockSpeed >= 0.0F) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL sellafield_bedrock speed=" + bedrockSpeed));
            fails++;
        }

        // 44. Corium blocks and fluid registered.
        checks++;
        if (ModBlocks.BLOCK_CORIUM.get() == null
            || ModBlocks.BLOCK_CORIUM_COBBLE.get() == null
            || NuclearFluids.CORIUM.get() == null
            || NuclearFluids.CORIUM_FLOWING.get() == null
            || NuclearFluids.CORIUM_BLOCK.get() == null) {
            source.sendFailure(Component.literal("[explosion] FAIL corium registration"));
            fails++;
        }

        // 45. Shockwave tags: glass/leaves are fragile, chest/obsidian are not.
        checks++;
        BlockPos shockProbe = new BlockPos(600, 240, 600);
        boolean glassFragile = ShockwavePass.isFragile(Blocks.GLASS.defaultBlockState(),
            level, shockProbe);
        boolean leavesFragile = ShockwavePass.isFragile(Blocks.OAK_LEAVES.defaultBlockState(),
            level, shockProbe);
        boolean chestSafe = !ShockwavePass.isFragile(Blocks.CHEST.defaultBlockState(),
            level, shockProbe);
        boolean obsidianSafe = !ShockwavePass.isFragile(Blocks.OBSIDIAN.defaultBlockState(),
            level, shockProbe);
        if (!glassFragile || !leavesFragile || !chestSafe || !obsidianSafe) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL shockwave tags glass=" + glassFragile
                    + " leaves=" + leavesFragile + " chestSafe=" + chestSafe
                    + " obsidianSafe=" + obsidianSafe));
            fails++;
        }

        // 46. Direct break: glass breaks at 100%, obsidian is blacklisted.
        checks++;
        BlockPos shockGlass = new BlockPos(601, 240, 600);
        level.setBlockAndUpdate(shockGlass, Blocks.GLASS.defaultBlockState());
        boolean glassBroken = ShockwavePass.tryBreak(level, shockGlass, 1.0D);
        boolean glassAir = level.getBlockState(shockGlass).isAir();
        level.setBlockAndUpdate(shockGlass, Blocks.OBSIDIAN.defaultBlockState());
        boolean obsidianBroken = ShockwavePass.tryBreak(level, shockGlass, 1.0D);
        level.setBlockAndUpdate(shockGlass, Blocks.AIR.defaultBlockState());
        if (!glassBroken || !glassAir || obsidianBroken) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL shockwave break glass=" + glassBroken
                    + " air=" + glassAir + " obsidian=" + obsidianBroken));
            fails++;
        }

        // 47. Crater biome temperatures: inner 2.0, crater 1.5, outer 1.0 (hot wasteland,
        // no snow/ice freezing).
        checks++;
        var biomes = level.registryAccess()
            .registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        float innerTemp = biomes.getHolderOrThrow(FalloutBiomes.CRATER_INNER)
            .value().getBaseTemperature();
        float craterTemp = biomes.getHolderOrThrow(FalloutBiomes.CRATER)
            .value().getBaseTemperature();
        float outerTemp = biomes.getHolderOrThrow(FalloutBiomes.CRATER_OUTER)
            .value().getBaseTemperature();
        if (Math.abs(innerTemp - 2.0F) > 1.0E-4F
            || Math.abs(craterTemp - 1.5F) > 1.0E-4F
            || Math.abs(outerTemp - 1.0F) > 1.0E-4F) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL crater temperatures inner=" + innerTemp
                    + " crater=" + craterTemp + " outer=" + outerTemp));
            fails++;
        }

        // 48. Sellafield cooling: a core tick with a seeded "0" roll drops one level.
        checks++;
        BlockPos coolPos = new BlockPos(602, 240, 600);
        level.setBlockAndUpdate(coolPos, ModBlocks.SELLAFIELD_CORE.get().defaultBlockState());
        boolean cooled = false;
        if (ModBlocks.SELLAFIELD_CORE.get() instanceof SellafieldBlock core) {
            for (long seed = 0L; seed < 10_000L; seed++) {
                if (net.minecraft.util.RandomSource.create(seed).nextInt(15) != 0) continue;
                net.minecraft.util.RandomSource coolRandom =
                    net.minecraft.util.RandomSource.create(seed);
                core.tick(level.getBlockState(coolPos), level, coolPos, coolRandom);
                cooled = level.getBlockState(coolPos).is(ModBlocks.SELLAFIELD_4.get());
                break;
            }
        }
        level.setBlockAndUpdate(coolPos, Blocks.AIR.defaultBlockState());
        if (!cooled) {
            source.sendFailure(Component.literal("[explosion] FAIL sellafield cooling"));
            fails++;
        }

        // 49. Burning earth always turns into impact dirt after a random tick.
        checks++;
        BlockPos burnPos = new BlockPos(603, 240, 600);
        level.setBlockAndUpdate(burnPos,
            ModBlocks.BURNING_EARTH.get().defaultBlockState());
        level.getBlockState(burnPos).randomTick(level, burnPos,
            net.minecraft.util.RandomSource.create(7L));
        boolean burned = level.getBlockState(burnPos).is(ModBlocks.IMPACT_DIRT.get());
        level.setBlockAndUpdate(burnPos, Blocks.AIR.defaultBlockState());
        if (!burned) {
            source.sendFailure(Component.literal("[explosion] FAIL burning earth -> impact dirt"));
            fails++;
        }

        // 50. Impact dirt regrows into grass at light >= 9 (a torch pins the light check).
        checks++;
        BlockPos impactPos = new BlockPos(604, 240, 600);
        level.setBlockAndUpdate(impactPos,
            ModBlocks.IMPACT_DIRT.get().defaultBlockState());
        level.setBlockAndUpdate(impactPos.above(), Blocks.TORCH.defaultBlockState());
        level.getBlockState(impactPos).randomTick(level, impactPos,
            net.minecraft.util.RandomSource.create(1L));
        boolean regrown = level.getBlockState(impactPos).is(Blocks.GRASS_BLOCK);
        level.setBlockAndUpdate(impactPos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(impactPos, Blocks.AIR.defaultBlockState());
        if (!regrown) {
            source.sendFailure(Component.literal("[explosion] FAIL impact dirt regrowth"));
            fails++;
        }

        // 51. Leaves layer needs leaves/sturdy support; it is replaceable and drops nothing.
        checks++;
        BlockPos layerPos = new BlockPos(605, 240, 600);
        level.setBlockAndUpdate(layerPos.below(), Blocks.STONE.defaultBlockState());
        var layerState = ModBlocks.LEAVES_LAYER.get().defaultBlockState();
        boolean layerOnStone = layerState.canSurvive(level, layerPos);
        level.setBlockAndUpdate(layerPos.below(), Blocks.AIR.defaultBlockState());
        boolean layerInAir = layerState.canSurvive(level, layerPos);
        boolean layerReplaceable = layerState.canBeReplaced();
        if (!layerOnStone || layerInAir || !layerReplaceable) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL leaves layer stone=" + layerOnStone
                    + " air=" + layerInAir + " replaceable=" + layerReplaceable));
            fails++;
        }

        // 52. The new waste blocks all have BlockItems (block_fallout included).
        checks++;
        boolean wasteItems = ModItems.BURNING_EARTH.get() != null
            && ModItems.FROZEN_GRASS.get() != null
            && ModItems.FROZEN_DIRT.get() != null
            && ModItems.FROZEN_LOG.get() != null
            && ModItems.FROZEN_PLANKS.get() != null
            && ModItems.IMPACT_DIRT.get() != null
            && ModItems.LEAVES_LAYER.get() != null
            && ModItems.BLOCK_FALLOUT.get() != null;
        if (!wasteItems) {
            source.sendFailure(Component.literal("[explosion] FAIL waste block items"));
            fails++;
        }

        // 53. Nuclear winter biomes: cold + precipitating, and the second-hit promotion keeps
        // the tier (a small nuke on an inner crater still ends up winter-inner).
        checks++;
        var biomeRegistry = level.registryAccess().registryOrThrow(
            net.minecraft.core.registries.Registries.BIOME);
        var winterInner = biomeRegistry.getHolderOrThrow(
            FalloutBiomes.CRATER_WINTER_INNER).value();
        var winterMid = biomeRegistry.getHolderOrThrow(
            FalloutBiomes.CRATER_WINTER).value();
        var winterOuter = biomeRegistry.getHolderOrThrow(
            FalloutBiomes.CRATER_WINTER_OUTER).value();
        boolean winterOk = winterInner.getBaseTemperature() < 0.15F
            && winterMid.getBaseTemperature() < 0.15F
            && winterOuter.getBaseTemperature() < 0.15F
            && winterInner.hasPrecipitation()
            && winterMid.hasPrecipitation()
            && winterOuter.hasPrecipitation();
        winterOk &= FalloutBiomes.resolveTarget(FalloutBiomes.CRATER_INNER, 90.0D, 40)
            == FalloutBiomes.CRATER_WINTER_INNER;
        winterOk &= FalloutBiomes.resolveTarget(FalloutBiomes.CRATER_OUTER, 10.0D, 150)
            == FalloutBiomes.CRATER_WINTER_INNER;
        winterOk &= FalloutBiomes.resolveTarget(FalloutBiomes.CRATER_WINTER, 40.0D, 150)
            == FalloutBiomes.CRATER_WINTER;
        winterOk &= FalloutBiomes.resolveTarget(
            net.minecraft.world.level.biome.Biomes.PLAINS, 10.0D, 150)
            == FalloutBiomes.CRATER_INNER;
        if (!winterOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL winter biomes temps=" + winterInner.getBaseTemperature()
                    + "/" + winterMid.getBaseTemperature()
                    + "/" + winterOuter.getBaseTemperature()));
            fails++;
        }

        // 54. Winter quench: fire out, molten blocks slaked, molten ore cooled to normal ore.
        checks++;
        BlockPos q0 = new BlockPos(289, 240, 289);
        BlockPos q1 = new BlockPos(290, 240, 289);
        BlockPos q2 = new BlockPos(291, 240, 289);
        BlockPos q3 = new BlockPos(292, 240, 289);
        BlockPos q4 = new BlockPos(293, 240, 289);
        BlockPos q5 = new BlockPos(294, 240, 289);
        level.setBlockAndUpdate(q0, ModBlocks.SELLAFIELD_CORE.get().defaultBlockState());
        level.setBlockAndUpdate(q1, ModBlocks.SCORCHED_DEEPSLATE.get().defaultBlockState());
        level.setBlockAndUpdate(q2, ModBlocks.BLOCK_CORIUM.get().defaultBlockState());
        level.setBlockAndUpdate(q3.below(), Blocks.NETHERRACK.defaultBlockState());
        level.setBlockAndUpdate(q3, Blocks.FIRE.defaultBlockState());
        level.setBlockAndUpdate(q4, ModBlocks.BURNING_EARTH.get().defaultBlockState());
        Block moltenTitanium = ModBlocks.SELLAFIELD_ORES.get("titanium").get();
        level.setBlockAndUpdate(q5, moltenTitanium.defaultBlockState());
        WinterQuench.quenchChunk(level, level.getChunk(q0.getX() >> 4, q0.getZ() >> 4));
        Block cooledTitanium = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
            new net.minecraft.resources.ResourceLocation("hbm1201resource", "ore_titanium"));
        boolean quenchOk = level.getBlockState(q0).is(ModBlocks.SELLAFIELD_SLAKED.get())
            && level.getBlockState(q1).is(ModBlocks.WASTE_TUFF.get())
            && level.getBlockState(q2).is(ModBlocks.BLOCK_CORIUM_COBBLE.get())
            && level.getBlockState(q3).isAir()
            && level.getBlockState(q4).is(ModBlocks.IMPACT_DIRT.get())
            && cooledTitanium != null && level.getBlockState(q5).is(cooledTitanium);
        for (BlockPos probe : new BlockPos[] {q0, q1, q2, q3, q3.below(), q4, q5}) {
            level.setBlockAndUpdate(probe, Blocks.AIR.defaultBlockState());
        }
        if (!quenchOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL winter quench sellafield=" + level.getBlockState(q0)
                    + " ore=" + level.getBlockState(q5)));
            fails++;
        }

        // 55. Winter vegetation death: surface grass -> dirt, leaves/bushes removed.
        checks++;
        BlockPos v0 = new BlockPos(289, 240, 290);
        BlockPos v1 = new BlockPos(290, 240, 290);
        BlockPos v2 = new BlockPos(291, 240, 290);
        level.setBlockAndUpdate(v0, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(v1, Blocks.OAK_LEAVES.defaultBlockState());
        level.setBlockAndUpdate(v2.below(), Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(v2, Blocks.GRASS.defaultBlockState());
        WinterQuench.quenchChunk(level, level.getChunk(v0.getX() >> 4, v0.getZ() >> 4));
        boolean vegetationOk = level.getBlockState(v0).is(Blocks.DIRT)
            && level.getBlockState(v1).isAir()
            && level.getBlockState(v2).isAir();
        for (BlockPos probe : new BlockPos[] {v0, v1, v2, v2.below()}) {
            level.setBlockAndUpdate(probe, Blocks.AIR.defaultBlockState());
        }
        if (!vegetationOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL winter vegetation grass=" + level.getBlockState(v0)
                    + " leaves=" + level.getBlockState(v1)
                    + " bush=" + level.getBlockState(v2)));
            fails++;
        }

        // 56. Winter spawn rule: natural land mobs denied, water mobs and spawners allowed.
        checks++;
        boolean spawnRules =
            WinterEffectsEvents.deniesSpawn(net.minecraft.world.entity.MobCategory.MONSTER,
                net.minecraft.world.entity.MobSpawnType.NATURAL)
            && WinterEffectsEvents.deniesSpawn(net.minecraft.world.entity.MobCategory.CREATURE,
                net.minecraft.world.entity.MobSpawnType.NATURAL)
            && !WinterEffectsEvents.deniesSpawn(
                net.minecraft.world.entity.MobCategory.WATER_CREATURE,
                net.minecraft.world.entity.MobSpawnType.NATURAL)
            && !WinterEffectsEvents.deniesSpawn(
                net.minecraft.world.entity.MobCategory.WATER_AMBIENT,
                net.minecraft.world.entity.MobSpawnType.NATURAL)
            && !WinterEffectsEvents.deniesSpawn(net.minecraft.world.entity.MobCategory.MONSTER,
                net.minecraft.world.entity.MobSpawnType.SPAWNER)
            && FalloutBiomes.isWinter(FalloutBiomes.CRATER_WINTER_INNER)
            && !FalloutBiomes.isWinter(FalloutBiomes.CRATER);
        if (!spawnRules) {
            source.sendFailure(Component.literal("[explosion] FAIL winter spawn rules"));
            fails++;
        }

        // 57. Component nukes: the old readiness patterns, Ivy Mike's optional deuterium stage and
        // the yields tied to NuclearConfig.
        checks++;
        var gadget = new net.minecraft.world.SimpleContainer(ComponentNukeSpecs.GADGET.slots());
        gadget.setItem(0, new ItemStack(ModItems.GADGET_WIREING.get()));
        for (int i = 1; i <= 4; i++) {
            gadget.setItem(i, new ItemStack(ModItems.EARLY_EXPLOSIVE_LENSES.get()));
        }
        gadget.setItem(5, new ItemStack(ModItems.GADGET_CORE.get()));
        boolean componentOk = ComponentNukeSpecs.GADGET.isReady(gadget)
            && !ComponentNukeSpecs.GADGET.isFilled(gadget)
            && ComponentNukeSpecs.GADGET.readyRadius() == NuclearConfig.gadgetRadius;

        var man = new net.minecraft.world.SimpleContainer(ComponentNukeSpecs.MAN.slots());
        man.setItem(0, new ItemStack(ModItems.MAN_IGNITER.get()));
        for (int i = 1; i <= 4; i++) {
            man.setItem(i, new ItemStack(ModItems.EARLY_EXPLOSIVE_LENSES.get()));
        }
        man.setItem(5, new ItemStack(ModItems.MAN_CORE.get()));
        componentOk &= ComponentNukeSpecs.MAN.isReady(man)
            && ComponentNukeSpecs.MAN.readyRadius() == NuclearConfig.manRadius;

        var mike = new net.minecraft.world.SimpleContainer(ComponentNukeSpecs.MIKE.slots());
        for (int i = 0; i <= 3; i++) {
            mike.setItem(i, new ItemStack(ModItems.EXPLOSIVE_LENSES.get()));
        }
        mike.setItem(4, new ItemStack(ModItems.MAN_CORE.get()));
        componentOk &= ComponentNukeSpecs.MIKE.isReady(mike)
            && !ComponentNukeSpecs.MIKE.isFilled(mike);
        mike.setItem(5, new ItemStack(ModItems.MIKE_CORE.get()));
        mike.setItem(6, new ItemStack(ModItems.MIKE_DEUT.get()));
        mike.setItem(7, new ItemStack(ModItems.MIKE_COOLING_UNIT.get()));
        componentOk &= ComponentNukeSpecs.MIKE.isFilled(mike)
            && ComponentNukeSpecs.MIKE.filledRadius() == NuclearConfig.mikeRadius;

        var fleija = new net.minecraft.world.SimpleContainer(ComponentNukeSpecs.FLEIJA.slots());
        fleija.setItem(0, new ItemStack(ModItems.FLEIJA_IGNITER.get()));
        fleija.setItem(1, new ItemStack(ModItems.FLEIJA_IGNITER.get()));
        for (int i = 2; i <= 4; i++) {
            fleija.setItem(i, new ItemStack(ModItems.FLEIJA_PROPELLANT.get()));
        }
        for (int i = 5; i <= 10; i++) {
            fleija.setItem(i, new ItemStack(ModItems.FLEIJA_CORE.get()));
        }
        componentOk &= ComponentNukeSpecs.FLEIJA.isReady(fleija)
            && ComponentNukeSpecs.FLEIJA.readyRadius() == NuclearConfig.fleijaRadius;

        var solinium = new net.minecraft.world.SimpleContainer(
            ComponentNukeSpecs.SOLINIUM.slots());
        for (int slot : new int[] {0, 3, 5, 8}) {
            solinium.setItem(slot, new ItemStack(ModItems.SOLINIUM_IGNITER.get()));
        }
        for (int slot : new int[] {1, 2, 6, 7}) {
            solinium.setItem(slot, new ItemStack(ModItems.SOLINIUM_PROPELLANT.get()));
        }
        solinium.setItem(4, new ItemStack(ModItems.SOLINIUM_CORE.get()));
        componentOk &= ComponentNukeSpecs.SOLINIUM.isReady(solinium)
            && ComponentNukeSpecs.SOLINIUM.readyRadius() == NuclearConfig.soliniumRadius;

        // A wrong item in a mandatory slot must disarm the bomb again.
        gadget.setItem(0, new ItemStack(ModItems.MIKE_CORE.get()));
        componentOk &= !ComponentNukeSpecs.GADGET.isReady(gadget);
        if (!componentOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL component nuke specs gadget="
                    + ComponentNukeSpecs.GADGET.isReady(gadget)
                    + " mikeFilled=" + ComponentNukeSpecs.MIKE.isFilled(mike)
                    + " fleija=" + ComponentNukeSpecs.FLEIJA.isReady(fleija)
                    + " solinium=" + ComponentNukeSpecs.SOLINIUM.isReady(solinium)));
            fails++;
        }

        // 58. The five classic warheads are real component blocks with block items.
        checks++;
        boolean warheadsRegistered =
            ModBlocks.NUKE_GADGET.get() instanceof org.ffp.hbm1201nuclear.common.block.ComponentNukeBlock gadgetBlock
                && gadgetBlock.spec() == ComponentNukeSpecs.GADGET
            && ModBlocks.NUKE_MAN.get() instanceof org.ffp.hbm1201nuclear.common.block.ComponentNukeBlock manBlock
                && manBlock.spec() == ComponentNukeSpecs.MAN
            && ModBlocks.NUKE_MIKE.get() instanceof org.ffp.hbm1201nuclear.common.block.ComponentNukeBlock mikeBlock
                && mikeBlock.spec() == ComponentNukeSpecs.MIKE
            && ModBlocks.NUKE_FLEIJA.get() instanceof org.ffp.hbm1201nuclear.common.block.ComponentNukeBlock fleijaBlock
                && fleijaBlock.spec() == ComponentNukeSpecs.FLEIJA
            && ModBlocks.NUKE_SOLINIUM.get() instanceof org.ffp.hbm1201nuclear.common.block.ComponentNukeBlock soliniumBlock
                && soliniumBlock.spec() == ComponentNukeSpecs.SOLINIUM
            && ModItems.NUKE_GADGET.get() != null
            && ModItems.NUKE_MAN.get() != null
            && ModItems.NUKE_MIKE.get() != null
            && ModItems.NUKE_FLEIJA.get() != null
            && ModItems.NUKE_SOLINIUM.get() != null;
        if (!warheadsRegistered) {
            source.sendFailure(Component.literal("[explosion] FAIL component nuke registration"));
            fails++;
        }

        // 59. Blue Rinse: grass -> dirt, wood/leaves removed, stone untouched (no crater).
        checks++;
        BlockPos solCentre = new BlockPos(300, 240, 300);
        BlockPos solLog = solCentre.offset(1, 0, 0);
        BlockPos solLeaves = solCentre.offset(2, 0, 0);
        BlockPos solStone = solCentre.offset(3, 0, 0);
        level.setBlockAndUpdate(solCentre, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(solLog, Blocks.OAK_LOG.defaultBlockState());
        level.setBlockAndUpdate(solLeaves, Blocks.OAK_LEAVES.defaultBlockState());
        level.setBlockAndUpdate(solStone, Blocks.STONE.defaultBlockState());
        org.ffp.hbm1201nuclear.common.explosion.SoliniumBlast solBlast =
            new org.ffp.hbm1201nuclear.common.explosion.SoliniumBlast(solCentre, 4);
        for (int tick = 0; tick < 8 && !solBlast.tick(level); tick++) {
            // The spiral finishes on the first tick at this radius; the cloud keeps it alive.
        }
        boolean soliniumOk = level.getBlockState(solCentre).is(Blocks.DIRT)
            && level.getBlockState(solLog).isAir()
            && level.getBlockState(solLeaves).isAir()
            && level.getBlockState(solStone).is(Blocks.STONE)
            && ComponentNukeSpecs.SOLINIUM.style()
                == org.ffp.hbm1201nuclear.common.nuke.ComponentNukeSpec.BlastStyle.SOLINIUM
            && ComponentNukeSpecs.GADGET.style()
                == org.ffp.hbm1201nuclear.common.nuke.ComponentNukeSpec.BlastStyle.NUKE;
        for (BlockPos probe : new BlockPos[] {solCentre, solLog, solLeaves, solStone}) {
            level.setBlockAndUpdate(probe, Blocks.AIR.defaultBlockState());
        }
        if (!soliniumOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL solinium grass=" + level.getBlockState(solCentre)
                    + " log=" + level.getBlockState(solLog)
                    + " leaves=" + level.getBlockState(solLeaves)
                    + " stone=" + level.getBlockState(solStone)));
            fails++;
        }

        // 60. Blue Rinse cloud entity: registered, max age synced, server discards at lifetime.
        checks++;
        boolean cloudOk = org.ffp.hbm1201nuclear.common.init.ModEntities.SOLINIUM_CLOUD.get()
            != null;
        var solCloud = new org.ffp.hbm1201nuclear.common.entity.SoliniumCloudEntity(
            org.ffp.hbm1201nuclear.common.init.ModEntities.SOLINIUM_CLOUD.get(), level);
        solCloud.setMaxAge(7);
        cloudOk &= solCloud.maxAge() == 7;
        solCloud.moveTo(300.5D, 240.5D, 300.5D, 0.0F, 0.0F);
        level.addFreshEntity(solCloud);
        for (int tick = 0; tick < 9 && !solCloud.isRemoved(); tick++) {
            // ServerLevel owns the tickCount increment, so drive the real entity tick path.
            level.tickNonPassenger(solCloud);
        }
        cloudOk &= solCloud.isRemoved();
        if (!cloudOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL solinium cloud maxAge=" + solCloud.maxAge()
                    + " removed=" + solCloud.isRemoved()));
            fails++;
        }

        // 61. Fleija radiation regression: old statFacFleija had waste=false, so the blast must
        // carry no radiation and therefore no chunk field, fallout rain, pollution or conversion.
        // The other warheads keep the radius * 10 convention.
        checks++;
        var fleijaSpec = org.ffp.hbm1201nuclear.common.block.ComponentNukeBlock
            .explosionSpecFor(ComponentNukeSpecs.FLEIJA, NuclearConfig.fleijaRadius);
        var gadgetSpec = org.ffp.hbm1201nuclear.common.block.ComponentNukeBlock
            .explosionSpecFor(ComponentNukeSpecs.GADGET, NuclearConfig.gadgetRadius);
        boolean fleijaRadiationOk = ComponentNukeSpecs.FLEIJA.style()
                == org.ffp.hbm1201nuclear.common.nuke.ComponentNukeSpec.BlastStyle.FLEIJA
            && fleijaSpec.radiation() == 0.0F
            && !com.fireflytech.core.common.explosion.ScheduledNukeExplosion
                .wantsFallout(fleijaSpec, false)
            && gadgetSpec.radiation() == NuclearConfig.gadgetRadius * 10.0F
            && com.fireflytech.core.common.explosion.ScheduledNukeExplosion
                .wantsFallout(gadgetSpec, false);
        if (!fleijaRadiationOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL fleija radiation=" + fleijaSpec.radiation()
                    + " style=" + ComponentNukeSpecs.FLEIJA.style()
                    + " gadgetRadiation=" + gadgetSpec.radiation()));
            fails++;
        }

        // 62. Fleija sphere: old ExplosionFleija carved +dist..-dist (bottom exclusive) of every
        // column, ignored resistance (bedrock included) and placed nothing. Radius 3 keeps the
        // probe inside one loaded chunk.
        checks++;
        BlockPos fleijaCentre = new BlockPos(300, 240, 300);
        BlockPos fleijaBoundary = fleijaCentre.offset(3, 0, 0);   // x^2+z^2 == R^2, stays
        BlockPos fleijaInside = fleijaCentre.offset(2, 0, 0);     // inside, removed
        BlockPos fleijaTop = fleijaCentre.offset(0, 3, 0);        // +dist, removed
        BlockPos fleijaAbove = fleijaCentre.offset(0, 4, 0);      // above the sphere, stays
        BlockPos fleijaBottom = fleijaCentre.offset(0, -3, 0);    // bottom layer excluded, stays
        BlockPos fleijaUnder = fleijaCentre.offset(0, -2, 0);     // -dist+1, removed
        BlockPos fleijaBedrock = fleijaCentre.offset(1, 0, 0);    // inside, must be removed
        for (BlockPos probe : new BlockPos[] {fleijaCentre, fleijaBoundary, fleijaInside,
            fleijaTop, fleijaAbove, fleijaBottom, fleijaUnder}) {
            level.setBlockAndUpdate(probe, Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(fleijaBedrock, Blocks.BEDROCK.defaultBlockState());
        org.ffp.hbm1201nuclear.common.explosion.FleijaBlast fleijaBlast =
            new org.ffp.hbm1201nuclear.common.explosion.FleijaBlast(fleijaCentre, 3, 12.5D);
        boolean fleijaDone = false;
        for (int tick = 0; tick < 4 && !fleijaDone; tick++) {
            fleijaDone = fleijaBlast.tick(level);
        }
        boolean fleijaSphereOk = fleijaDone
            && fleijaBlast.radius() == 3
            && level.getBlockState(fleijaCentre).isAir()
            && level.getBlockState(fleijaInside).isAir()
            && level.getBlockState(fleijaTop).isAir()
            && level.getBlockState(fleijaUnder).isAir()
            && level.getBlockState(fleijaBedrock).isAir()
            && level.getBlockState(fleijaBoundary).is(Blocks.STONE)
            && level.getBlockState(fleijaAbove).is(Blocks.STONE)
            && level.getBlockState(fleijaBottom).is(Blocks.STONE);
        for (BlockPos probe : new BlockPos[] {fleijaCentre, fleijaBoundary, fleijaInside,
            fleijaTop, fleijaAbove, fleijaBottom, fleijaUnder, fleijaBedrock}) {
            level.setBlockAndUpdate(probe, Blocks.AIR.defaultBlockState());
        }
        if (!fleijaSphereOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL fleija sphere done=" + fleijaDone
                    + " centre=" + level.getBlockState(fleijaCentre)
                    + " boundary=" + level.getBlockState(fleijaBoundary)
                    + " above=" + level.getBlockState(fleijaAbove)
                    + " bottom=" + level.getBlockState(fleijaBottom)
                    + " bedrock=" + level.getBlockState(fleijaBedrock)));
            fails++;
        }

        // 63. Fleija cloud entity: registered, max age synced, server discards at lifetime.
        checks++;
        boolean fleijaCloudOk = org.ffp.hbm1201nuclear.common.init.ModEntities.FLEIJA_CLOUD.get()
            != null;
        var fleijaCloud = new org.ffp.hbm1201nuclear.common.entity.FleijaCloudEntity(
            org.ffp.hbm1201nuclear.common.init.ModEntities.FLEIJA_CLOUD.get(), level);
        fleijaCloud.setMaxAge(7);
        fleijaCloudOk &= fleijaCloud.maxAge() == 7;
        fleijaCloud.moveTo(300.5D, 240.5D, 300.5D, 0.0F, 0.0F);
        level.addFreshEntity(fleijaCloud);
        for (int tick = 0; tick < 9 && !fleijaCloud.isRemoved(); tick++) {
            level.tickNonPassenger(fleijaCloud);
        }
        fleijaCloudOk &= fleijaCloud.isRemoved();
        if (!fleijaCloudOk) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL fleija cloud maxAge=" + fleijaCloud.maxAge()
                    + " removed=" + fleijaCloud.isRemoved()));
            fails++;
        }

        // 64. Shape registry: the three core shapes are registered.
        checks++;
        if (ExplosionEngine.shape(ExplosionEngine.SHAPE_COLUMN) == null
            || ExplosionEngine.shape(ExplosionEngine.SHAPE_SPHERE) == null
            || ExplosionEngine.shape(ExplosionEngine.SHAPE_RAYS) == null) {
            source.sendFailure(Component.literal("[explosion] FAIL core shapes not registered"));
            fails++;
        }

        // 65. Spec fallout flags: derived from radiation by default, overridable.
        checks += 3;
        ExplosionSpec derived = ExplosionSpec.builder(ExplosionType.NUKE).build();
        if (!derived.falloutField() || !derived.falloutRain()) {
            source.sendFailure(Component.literal("[explosion] FAIL fallout defaults"));
            fails++;
        }
        ExplosionSpec clean = ExplosionSpec.builder(ExplosionType.NUKE).radiation(0.0F).build();
        if (clean.falloutField() || clean.falloutRain()) {
            source.sendFailure(Component.literal("[explosion] FAIL fallout zero-radiation"));
            fails++;
        }
        ExplosionSpec overridden = ExplosionSpec.builder(ExplosionType.NUKE)
            .radiation(0.0F).falloutField(true).falloutRain(true).build();
        if (!overridden.falloutField() || !overridden.falloutRain()) {
            source.sendFailure(Component.literal("[explosion] FAIL fallout override"));
            fails++;
        }

        // 66. Custom shape: scheduled through the registry, started/ticked/finished, then removed.
        registerTestShape();
        testStarts = 0;
        testTicks = 0;
        testFinishes = 0;
        BlockPos shapePos = new BlockPos(700, 240, 700);
        ExplosionEngine.detonateScheduled(level, shapePos,
            ExplosionSpec.builder(ExplosionType.STANDARD)
                .radius(2.0F)
                .crater(false)
                .radiation(0.0F)
                .shape(TEST_SHAPE)
                .build());
        NukeExplosionScheduler.tick(level);
        checks += 3;
        if (testStarts != 1) {
            source.sendFailure(Component.literal("[explosion] FAIL custom shape starts="
                + testStarts));
            fails++;
        }
        if (testTicks < 1) {
            source.sendFailure(Component.literal("[explosion] FAIL custom shape ticks="
                + testTicks));
            fails++;
        }
        if (testFinishes != 1) {
            source.sendFailure(Component.literal("[explosion] FAIL custom shape finishes="
                + testFinishes));
            fails++;
        }

        // 67. Saved data: a job survives save/load and resumes through the shape registry.
        NukeExplosionSavedData data = NukeExplosionSavedData.load(new CompoundTag());
        data.add(TEST_SHAPE, shapePos, ExplosionSpec.builder(ExplosionType.STANDARD)
            .radius(2.0F).crater(false).radiation(0.0F).shape(TEST_SHAPE).build(),
            new TestBlastJob());
        CompoundTag saved = data.save(new CompoundTag());
        NukeExplosionSavedData restored = NukeExplosionSavedData.load(saved);
        testLoaded = false;
        restored.tick(level);
        checks += 2;
        if (!testLoaded || !restored.isEmpty()) {
            source.sendFailure(Component.literal("[explosion] FAIL shape save/load loaded="
                + testLoaded + " empty=" + restored.isEmpty()));
            fails++;
        }

        // 68. Custom nuke: stage levels, gates and the spill-over adjusted levels.
        checks += 5;
        net.minecraft.world.SimpleContainer rods =
            new net.minecraft.world.SimpleContainer(
                org.ffp.hbm1201nuclear.common.blockentity.NukeCustomBlockEntity.SLOTS);
        for (int i = 0; i < 8; i++) {
            rods.setItem(i, new ItemStack(net.minecraft.world.item.Items.GUNPOWDER));
        }
        org.ffp.hbm1201nuclear.common.nuke.CustomNukeData.Stats conventional =
            org.ffp.hbm1201nuclear.common.nuke.CustomNukeData.compute(rods);
        if (Math.abs(conventional.tnt() - 6.4F) > 1e-4F || conventional.nuke() != 0
            || !conventional.armed()) {
            source.sendFailure(Component.literal("[explosion] FAIL custom tnt="
                + conventional.tnt() + " nuke=" + conventional.nuke()));
            fails++;
        }

        for (int i = 0; i < 20; i++) {
            rods.setItem(i, new ItemStack(net.minecraft.world.item.Items.GUNPOWDER));
        }
        rods.setItem(20, new ItemStack(ModItems.CUSTOM_NUKE.get(), 4));
        org.ffp.hbm1201nuclear.common.nuke.CustomNukeData.Stats nuclear =
            org.ffp.hbm1201nuclear.common.nuke.CustomNukeData.compute(rods);
        if (nuclear.nuke() != 120.0F || nuclear.hydro() != 0
            || Math.abs(nuclear.nukeAdj() - 128.0F) > 1e-4F) {
            source.sendFailure(Component.literal("[explosion] FAIL custom nuke="
                + nuclear.nuke() + " adj=" + nuclear.nukeAdj()));
            fails++;
        }

        rods.setItem(21, new ItemStack(
            org.ffp.hbm1201resource.common.init.ModItems.CELL_DEUTERIUM.get()));
        org.ffp.hbm1201nuclear.common.nuke.CustomNukeData.Stats hydro =
            org.ffp.hbm1201nuclear.common.nuke.CustomNukeData.compute(rods);
        if (hydro.hydro() != 20.0F || Math.abs(hydro.hydroAdj() - 84.0F) > 1e-4F) {
            source.sendFailure(Component.literal("[explosion] FAIL custom hydro="
                + hydro.hydro() + " adj=" + hydro.hydroAdj()));
            fails++;
        }

        rods.setItem(22, new ItemStack(ModItems.EGG_BALEFIRE.get()));
        org.ffp.hbm1201nuclear.common.nuke.CustomNukeData.Stats bale =
            org.ffp.hbm1201nuclear.common.nuke.CustomNukeData.compute(rods);
        if (bale.bale() != 150.0F || bale.schrab() != 0 || bale.sol() != 0) {
            source.sendFailure(Component.literal("[explosion] FAIL custom bale="
                + bale.bale() + " schrab=" + bale.schrab() + " sol=" + bale.sol()));
            fails++;
        }

        rods.setItem(23, new ItemStack(ModItems.CUSTOM_SCHRAB.get()));
        org.ffp.hbm1201nuclear.common.nuke.CustomNukeData.Stats schrabStats =
            org.ffp.hbm1201nuclear.common.nuke.CustomNukeData.compute(rods);
        if (schrabStats.schrab() != 15.0F
            || schrabStats.schrabAdj() < schrabStats.schrab()) {
            source.sendFailure(Component.literal("[explosion] FAIL custom schrab="
                + schrabStats.schrab() + " adj=" + schrabStats.schrabAdj()));
            fails++;
        }

        // 69. P3 landmines / det cord / det charge: all IBombs, and the blast removes the block.
        checks += 4;
        BlockPos minePos = new BlockPos(800, 240, 800);
        level.setBlockAndUpdate(minePos, ModBlocks.MINE_AP.get().defaultBlockState());
        if (!(level.getBlockState(minePos).getBlock() instanceof IBomb mineBomb)) {
            source.sendFailure(Component.literal("[explosion] FAIL mine_ap is not an IBomb"));
            fails++;
        } else {
            IBomb.BombReturnCode mineCode = mineBomb.explode(level, minePos);
            if (mineCode != IBomb.BombReturnCode.DETONATED
                || !level.getBlockState(minePos).isAir()) {
                source.sendFailure(Component.literal("[explosion] FAIL mine_ap code="
                    + mineCode));
                fails++;
            }
        }

        BlockPos cordPos = new BlockPos(804, 240, 800);
        level.setBlockAndUpdate(cordPos, ModBlocks.DET_CORD.get().defaultBlockState());
        if (!(level.getBlockState(cordPos).getBlock() instanceof IBomb cordBomb)) {
            source.sendFailure(Component.literal("[explosion] FAIL det_cord is not an IBomb"));
            fails++;
        } else {
            cordBomb.explode(level, cordPos);
            if (!level.getBlockState(cordPos).isAir()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL det_cord did not detonate"));
                fails++;
            }
        }

        BlockPos chargePos = new BlockPos(808, 240, 800);
        level.setBlockAndUpdate(chargePos, ModBlocks.DET_CHARGE.get().defaultBlockState());
        if (!(level.getBlockState(chargePos).getBlock() instanceof IBomb chargeBomb)) {
            source.sendFailure(Component.literal("[explosion] FAIL det_charge is not an IBomb"));
            fails++;
        } else {
            chargeBomb.explode(level, chargePos);
            if (!level.getBlockState(chargePos).isAir()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL det_charge did not detonate"));
                fails++;
            }
            NukeExplosionScheduler.clear(level);
        }

        if (!(ModBlocks.MINE_NAVAL.get() instanceof IBomb)) {
            source.sendFailure(Component.literal("[explosion] FAIL mine_naval is not an IBomb"));
            fails++;
        }

        // 70. Landmine arming loop: primes when empty, stays armed, detonates on a zombie.
        checks += 3;
        BlockPos armPos = new BlockPos(820, 240, 820);
        level.setBlockAndUpdate(armPos, ModBlocks.MINE_AP.get().defaultBlockState());
        if (level.getBlockEntity(armPos)
            instanceof org.ffp.hbm1201nuclear.common.blockentity.LandmineBlockEntity armMine) {
            org.ffp.hbm1201nuclear.common.blockentity.LandmineBlockEntity.tick(
                level, armPos, level.getBlockState(armPos), armMine);
            if (!armMine.isPrimed()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL mine did not prime in an empty area"));
                fails++;
            }
            org.ffp.hbm1201nuclear.common.blockentity.LandmineBlockEntity.tick(
                level, armPos, level.getBlockState(armPos), armMine);
            if (!level.getBlockState(armPos).is(ModBlocks.MINE_AP.get())) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL armed mine detonated without a trigger"));
                fails++;
            }
            net.minecraft.world.entity.monster.Zombie mineZombie =
                new net.minecraft.world.entity.monster.Zombie(
                    net.minecraft.world.entity.EntityType.ZOMBIE, level);
            mineZombie.moveTo(armPos.getX() + 0.5D, armPos.getY(), armPos.getZ() + 0.5D);
            level.addFreshEntity(mineZombie);
            org.ffp.hbm1201nuclear.common.blockentity.LandmineBlockEntity.tick(
                level, armPos, level.getBlockState(armPos), armMine);
            if (!level.getBlockState(armPos).isAir()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL mine did not detonate on the zombie"));
                fails++;
            }
            mineZombie.discard();
        } else {
            source.sendFailure(Component.literal(
                "[explosion] FAIL landmine has no block entity"));
            fails += 3;
        }

        // 71. Multi purpose bomb: charge detection, modifier mapping and detonation.
        checks += 4;
        BlockPos multiPos = new BlockPos(840, 240, 840);
        level.setBlockAndUpdate(multiPos, ModBlocks.BOMB_MULTI.get().defaultBlockState());
        if (level.getBlockEntity(multiPos)
            instanceof org.ffp.hbm1201nuclear.common.blockentity.BombMultiBlockEntity multiBomb) {
            if (multiBomb.isLoaded()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL bomb_multi armed without TNT charges"));
                fails++;
            }
            for (int slot : new int[] {0, 1, 3, 4}) {
                multiBomb.setItem(slot, new ItemStack(net.minecraft.world.item.Items.TNT));
            }
            if (!multiBomb.isLoaded()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL bomb_multi did not arm with four TNT"));
                fails++;
            }
            net.minecraft.world.item.Item pellet =
                org.ffp.hbm1201resource.common.init.ModItems.LEGACY_M2_ITEMS
                    .get("pellet_cluster").get();
            multiBomb.setItem(2, new ItemStack(pellet));
            if (multiBomb.primaryType()
                != org.ffp.hbm1201nuclear.common.bomb.MultiBombBlast.CLUSTER) {
                source.sendFailure(Component.literal("[explosion] FAIL bomb_multi modifier type="
                    + multiBomb.primaryType()));
                fails++;
            }
            // Detonate with a harmless gunpowder modifier so the test does not queue 50 clusters.
            multiBomb.setItem(2, new ItemStack(net.minecraft.world.item.Items.GUNPOWDER));
            IBomb.BombReturnCode multiCode =
                ((IBomb) level.getBlockState(multiPos).getBlock()).explode(level, multiPos);
            if (multiCode != IBomb.BombReturnCode.DETONATED
                || !level.getBlockState(multiPos).isAir()) {
                source.sendFailure(Component.literal("[explosion] FAIL bomb_multi code="
                    + multiCode));
                fails++;
            }
            org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler.clear(level);
            NukeExplosionScheduler.clear(level);
        } else {
            source.sendFailure(Component.literal(
                "[explosion] FAIL bomb_multi has no block entity"));
            fails += 4;
        }

        // 72. P4 detonators: multi links + fires, dead man's switch fires on drop, laser and the
        // dead man's explosive. All checks are player-free so they run on a headless server.
        checks += 4;
        BlockPos multiTarget = new BlockPos(860, 240, 860);
        level.setBlockAndUpdate(multiTarget, ModBlocks.DET_CHARGE.get().defaultBlockState());
        ItemStack multiStack = new ItemStack(ModItems.DETONATOR_MULTI.get());
        org.ffp.hbm1201nuclear.common.item.MultiDetonatorItem.addLocation(multiStack, multiTarget);
        int[] multiResult = org.ffp.hbm1201nuclear.common.item.MultiDetonatorItem
            .fire(level, multiStack);
        if (multiResult[0] != 1 || multiResult[1] != 1
            || !level.getBlockState(multiTarget).isAir()) {
            source.sendFailure(Component.literal("[explosion] FAIL detonator_multi fired "
                + multiResult[0] + "/" + multiResult[1]));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        // Dead man's switch: a linked switch detonates its bomb as soon as it is dropped.
        BlockPos deadTarget = new BlockPos(880, 240, 880);
        level.setBlockAndUpdate(deadTarget, ModBlocks.DET_CHARGE.get().defaultBlockState());
        ItemStack deadStack = new ItemStack(ModItems.DETONATOR_DEADMAN.get());
        org.ffp.hbm1201nuclear.common.item.DeadmanDetonatorItem.link(deadStack, deadTarget);
        net.minecraft.world.entity.item.ItemEntity deadSwitch =
            new net.minecraft.world.entity.item.ItemEntity(level,
                deadTarget.getX() + 0.5D, deadTarget.getY() + 3.0D, deadTarget.getZ() + 0.5D,
                deadStack);
        level.addFreshEntity(deadSwitch);
        deadSwitch.tick(); // ItemEntity#tick calls IForgeItem#onEntityItemUpdate
        if (!level.getBlockState(deadTarget).isAir()) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL detonator_deadman did not fire on drop"));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        // Laser detonator: the aimed block detonates, an empty block reports no bomb.
        BlockPos laserTarget = new BlockPos(900, 240, 900);
        level.setBlockAndUpdate(laserTarget, ModBlocks.DET_CHARGE.get().defaultBlockState());
        IBomb.BombReturnCode laserCode = org.ffp.hbm1201nuclear.common.item.LaserDetonatorItem
            .detonate(level, laserTarget);
        if (laserCode != IBomb.BombReturnCode.DETONATED
            || !level.getBlockState(laserTarget).isAir()) {
            source.sendFailure(Component.literal("[explosion] FAIL detonator_laser code="
                + laserCode));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        // Dead man's explosive: the dropped item entity is consumed by its own blast.
        net.minecraft.world.entity.item.ItemEntity deadExplosive =
            new net.minecraft.world.entity.item.ItemEntity(level,
                940.5D, 240.0D, 940.5D, new ItemStack(ModItems.DETONATOR_DE.get()));
        level.addFreshEntity(deadExplosive);
        deadExplosive.tick();
        if (!deadExplosive.isRemoved()) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL detonator_de survived being dropped"));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        // 73. P5 cheap content: the det_nuke warhead, starter kits and the demon core.
        checks += 3;
        int oldMissileRadius =
            org.ffp.hbm1201nuclear.common.config.NuclearConfig.missileRadius;
        // Keep the test blast small; the scheduled job is cancelled right after.
        org.ffp.hbm1201nuclear.common.config.NuclearConfig.missileRadius = 20;
        BlockPos nukeCharge = new BlockPos(960, 240, 960);
        level.setBlockAndUpdate(nukeCharge, ModBlocks.DET_NUKE.get().defaultBlockState());
        IBomb.BombReturnCode nukeChargeCode =
            ((IBomb) level.getBlockState(nukeCharge).getBlock()).explode(level, nukeCharge);
        org.ffp.hbm1201nuclear.common.config.NuclearConfig.missileRadius = oldMissileRadius;
        if (nukeChargeCode != IBomb.BombReturnCode.DETONATED
            || !level.getBlockState(nukeCharge).isAir()) {
            source.sendFailure(Component.literal("[explosion] FAIL det_nuke code="
                + nukeChargeCode));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        if (ModItems.MULTI_KIT.get() instanceof org.ffp.hbm1201nuclear.common.item.KitItem kit
            && kit.contents().size() == 7) {
            ItemStack kitBomb = kit.contents().get(0).get();
            if (!kitBomb.is(ModItems.BOMB_MULTI.get()) || kitBomb.getCount() != 6) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL multi_kit does not hand out 6 bomb_multi"));
                fails++;
            }
        } else {
            source.sendFailure(Component.literal("[explosion] FAIL multi_kit contents"));
            fails++;
        }

        // Demon core: an open core lying on the ground closes itself.
        net.minecraft.world.entity.item.ItemEntity demonCore =
            new net.minecraft.world.entity.item.ItemEntity(level,
                980.5D, 240.0D, 980.5D, new ItemStack(ModItems.DEMON_CORE_OPEN.get()));
        demonCore.setOnGround(true);
        demonCore.tick();
        if (!demonCore.getItem().is(ModItems.DEMON_CORE_CLOSED.get())) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL demon_core_open did not close on the ground"));
            fails++;
        }
        demonCore.discard();

        // 74. P5 category B: thermobaric pair, flame war, mining charge, barrels, fireworks.
        checks += 7;

        BlockPos thermExoPos = new BlockPos(1000, 240, 1000);
        level.setBlockAndUpdate(thermExoPos, ModBlocks.THERM_EXO.get().defaultBlockState());
        ((IBomb) level.getBlockState(thermExoPos).getBlock()).explode(level, thermExoPos);
        if (!level.getBlockState(thermExoPos).isAir()) {
            source.sendFailure(Component.literal("[explosion] FAIL therm_exo did not detonate"));
            fails++;
        }

        BlockPos thermEndoPos = new BlockPos(1000, 240, 1020);
        level.setBlockAndUpdate(thermEndoPos, ModBlocks.THERM_ENDO.get().defaultBlockState());
        ((IBomb) level.getBlockState(thermEndoPos).getBlock()).explode(level, thermEndoPos);
        if (!level.getBlockState(thermEndoPos).isAir()) {
            source.sendFailure(Component.literal("[explosion] FAIL therm_endo did not detonate"));
            fails++;
        }

        BlockPos flamePos = new BlockPos(1100, 240, 1100);
        level.setBlockAndUpdate(flamePos, ModBlocks.FLAME_WAR.get().defaultBlockState());
        ((IBomb) level.getBlockState(flamePos).getBlock()).explode(level, flamePos);
        if (!level.getBlockState(flamePos).isAir()
            || org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler.pending(level) == 0) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL flame_war did not queue its barrage"));
            fails++;
        }
        NukeExplosionScheduler.clear(level);
        org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler.clear(level);

        BlockPos minerPos = new BlockPos(1200, 240, 1200);
        level.setBlockAndUpdate(minerPos, ModBlocks.DET_MINER.get().defaultBlockState());
        level.setBlockAndUpdate(minerPos.offset(1, 0, 0),
            Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(minerPos.offset(0, 1, 0),
            Blocks.STONE.defaultBlockState());
        int dropsBefore = level.getEntitiesOfClass(
            net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(minerPos).inflate(6.0D)).size();
        ((IBomb) level.getBlockState(minerPos).getBlock()).explode(level, minerPos);
        int dropsAfter = level.getEntitiesOfClass(
            net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(minerPos).inflate(6.0D)).size();
        if (!level.getBlockState(minerPos.offset(1, 0, 0)).isAir()
            || !level.getBlockState(minerPos.offset(0, 1, 0)).isAir()
            || dropsAfter <= dropsBefore) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL det_miner did not break and drop blocks"));
            fails++;
        }

        BlockPos redBarrelPos = new BlockPos(1300, 240, 1300);
        level.setBlockAndUpdate(redBarrelPos,
            ModBlocks.BARREL_RED.get().defaultBlockState());
        ((IBomb) level.getBlockState(redBarrelPos).getBlock()).explode(level, redBarrelPos);
        if (!level.getBlockState(redBarrelPos).isAir()) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL red_barrel did not detonate"));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        BlockPos yellowBarrelPos = new BlockPos(1310, 240, 1310);
        level.setBlockAndUpdate(yellowBarrelPos,
            ModBlocks.BARREL_YELLOW.get().defaultBlockState());
        double radBefore = com.fireflytech.core.common.radiation.RadiationSavedData
            .get(level).doseAtChunk(new net.minecraft.world.level.ChunkPos(yellowBarrelPos));
        ((org.ffp.hbm1201nuclear.common.block.BarrelBlock)
            ModBlocks.BARREL_YELLOW.get()).tick(level.getBlockState(yellowBarrelPos), level,
                yellowBarrelPos, level.random);
        double radAfter = com.fireflytech.core.common.radiation.RadiationSavedData
            .get(level).doseAtChunk(new net.minecraft.world.level.ChunkPos(yellowBarrelPos));
        if (radAfter <= radBefore) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL yellow_barrel emitted no radiation"));
            fails++;
        }
        level.removeBlock(yellowBarrelPos, false);

        BlockPos fireworksPos = new BlockPos(990, 240, 990);
        level.setBlockAndUpdate(fireworksPos,
            ModBlocks.FIREWORKS.get().defaultBlockState());
        level.setBlockAndUpdate(fireworksPos.offset(1, 0, 0),
            Blocks.REDSTONE_BLOCK.defaultBlockState());
        if (level.getBlockEntity(fireworksPos)
            instanceof org.ffp.hbm1201nuclear.common.blockentity.FireworksBlockEntity fireworks) {
            fireworks.charges = 3;
            org.ffp.hbm1201nuclear.common.blockentity.FireworksBlockEntity.tick(
                level, fireworksPos, level.getBlockState(fireworksPos), fireworks);
            int rockets = level.getEntitiesOfClass(
                org.ffp.hbm1201nuclear.common.entity.FireworksRocketEntity.class,
                new net.minecraft.world.phys.AABB(fireworksPos).inflate(4.0D)).size();
            if (rockets == 0) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL fireworks did not launch a letter powered="
                        + level.hasNeighborSignal(fireworksPos) + " charges="
                        + fireworks.charges));
                fails++;
            }
            for (org.ffp.hbm1201nuclear.common.entity.FireworksRocketEntity rocket
                    : level.getEntitiesOfClass(
                        org.ffp.hbm1201nuclear.common.entity.FireworksRocketEntity.class,
                        new net.minecraft.world.phys.AABB(fireworksPos).inflate(4.0D))) {
                rocket.discard();
            }
        } else {
            source.sendFailure(Component.literal(
                "[explosion] FAIL fireworks has no block entity"));
            fails++;
        }
        level.removeBlock(fireworksPos.offset(1, 0, 0), false);
        level.removeBlock(fireworksPos, false);
        org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler.clear(level);

        // 75. P3 tail: detonation chains, shrapnel fragments, water-only naval blast, AP camo.
        checks += 4;
        BlockPos chainPos = new BlockPos(770, 240, 770);
        level.setBlockAndUpdate(chainPos, ModBlocks.DET_CORD.get().defaultBlockState());
        ModBlocks.DET_CORD.get().wasExploded(level, chainPos, null);
        org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler.tick(level);
        if (!level.getBlockState(chainPos).isAir()) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL det_cord did not chain from another blast"));
            fails++;
        }

        BlockPos shrapPos = new BlockPos(824, 240, 824);
        level.setBlockAndUpdate(shrapPos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(shrapPos, ModBlocks.MINE_SHRAP.get().defaultBlockState());
        if (level.getBlockState(shrapPos).getBlock() instanceof IBomb shrapBomb) {
            shrapBomb.explode(level, shrapPos);
        } else {
            source.sendFailure(Component.literal("[explosion] FAIL mine_shrap not placed at "
                + shrapPos + " state=" + level.getBlockState(shrapPos)));
            fails++;
        }
        int fragments = level.getEntitiesOfClass(
            org.ffp.hbm1201nuclear.common.entity.ShrapnelEntity.class,
            new net.minecraft.world.phys.AABB(shrapPos).inflate(8.0D)).size();
        if (fragments == 0) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL mine_shrap spawned no fragments"));
            fails++;
        }
        for (org.ffp.hbm1201nuclear.common.entity.ShrapnelEntity fragment
                : level.getEntitiesOfClass(
                    org.ffp.hbm1201nuclear.common.entity.ShrapnelEntity.class,
                    new net.minecraft.world.phys.AABB(shrapPos).inflate(8.0D))) {
            fragment.discard();
        }

        BlockPos navalPos = new BlockPos(1350, 240, 1350);
        level.setBlockAndUpdate(navalPos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(navalPos, ModBlocks.MINE_NAVAL.get().defaultBlockState());
        level.setBlockAndUpdate(navalPos.offset(1, 0, 0), Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(navalPos.offset(2, 0, 0), Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(navalPos.offset(0, 0, 1), Blocks.STONE.defaultBlockState());
        if (level.getBlockState(navalPos).getBlock() instanceof IBomb navalBomb) {
            navalBomb.explode(level, navalPos);
        } else {
            source.sendFailure(Component.literal("[explosion] FAIL mine_naval not placed at "
                + navalPos + " state=" + level.getBlockState(navalPos)));
            fails++;
        }
        if (!level.getBlockState(navalPos.offset(1, 0, 0)).isAir()
            || !level.getBlockState(navalPos.offset(2, 0, 0)).isAir()
            || level.getBlockState(navalPos.offset(0, 0, 1)).isAir()) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL mine_naval did not remove only water"));
            fails++;
        }

        net.minecraft.world.level.block.state.BlockState apDefault =
            ModBlocks.MINE_AP.get().defaultBlockState();
        if (!apDefault.hasProperty(
                org.ffp.hbm1201nuclear.common.block.ApLandmineBlock.AP_VARIANT)
            || apDefault.setValue(
                org.ffp.hbm1201nuclear.common.block.ApLandmineBlock.AP_VARIANT,
                org.ffp.hbm1201nuclear.common.block.ApLandmineBlock.ApVariant.SNOW)
                .getValue(org.ffp.hbm1201nuclear.common.block.ApLandmineBlock.AP_VARIANT)
                != org.ffp.hbm1201nuclear.common.block.ApLandmineBlock.ApVariant.SNOW) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL mine_ap has no camo variant property"));
            fails++;
        }

        // 76. P5 category A: prototype, duds, taint, toxic/radon barrels, falling custom nuke.
        checks += 10;
        BlockPos protoPos = new BlockPos(1500, 240, 1500);
        level.setBlockAndUpdate(protoPos, ModBlocks.NUKE_PROTOTYPE.get().defaultBlockState());
        if (level.getBlockEntity(protoPos)
            instanceof org.ffp.hbm1201nuclear.common.blockentity.NukePrototypeBlockEntity proto) {
            net.minecraft.world.item.Item sas3 =
                org.ffp.hbm1201resource.common.init.ModItems.CELL_SAS3.get();
            for (int slot : new int[] {0, 1, 12, 13}) {
                proto.setItem(slot, new ItemStack(sas3));
            }
            for (int slot : new int[] {2, 3, 10, 11}) {
                proto.setItem(slot, new ItemStack(ModItems.ROD_QUAD_URANIUM.get()));
            }
            for (int slot : new int[] {4, 5, 8, 9}) {
                proto.setItem(slot, new ItemStack(ModItems.ROD_QUAD_LEAD.get()));
            }
            for (int slot : new int[] {6, 7}) {
                proto.setItem(slot, new ItemStack(ModItems.ROD_QUAD_NP237.get()));
            }
            if (!proto.isReady()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL prototype not ready with the full load"));
                fails++;
            }
            ItemStack savedRod = proto.getItem(7);
            proto.setItem(7, ItemStack.EMPTY);
            if (proto.isReady()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL prototype ready with a missing rod"));
                fails++;
            }
            proto.setItem(7, savedRod);
            IBomb.BombReturnCode protoCode =
                ((IBomb) level.getBlockState(protoPos).getBlock()).explode(level, protoPos);
            if (protoCode != IBomb.BombReturnCode.DETONATED
                || !level.getBlockState(protoPos).isAir()) {
                source.sendFailure(Component.literal("[explosion] FAIL prototype code="
                    + protoCode));
                fails++;
            }
            org.ffp.hbm1201nuclear.common.explosion.FleijaScheduler.clear(level);
        } else {
            source.sendFailure(Component.literal(
                "[explosion] FAIL prototype has no block entity"));
            fails += 3;
        }

        BlockPos dudBalefirePos = new BlockPos(1510, 240, 1510);
        level.setBlockAndUpdate(dudBalefirePos,
            ModBlocks.CRASHED_BALEFIRE.get().defaultBlockState());
        ((IBomb) level.getBlockState(dudBalefirePos).getBlock())
            .explode(level, dudBalefirePos);
        if (!level.getBlockState(dudBalefirePos).isAir()) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL crashed balefire dud did not detonate"));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        BlockPos dudConventionalPos = new BlockPos(1514, 240, 1514);
        level.setBlockAndUpdate(dudConventionalPos,
            ModBlocks.CRASHED_BOMB_CONVENTIONAL.get().defaultBlockState());
        ((IBomb) level.getBlockState(dudConventionalPos).getBlock())
            .explode(level, dudConventionalPos);
        if (!level.getBlockState(dudConventionalPos).isAir()) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL crashed conventional dud did not detonate"));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        BlockPos taintPos = new BlockPos(1550, 240, 1550);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    level.setBlockAndUpdate(taintPos.offset(dx, dy, dz),
                        Blocks.STONE.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(taintPos, ModBlocks.TAINT.get().defaultBlockState()
            .setValue(org.ffp.hbm1201nuclear.common.block.TaintBlock.LEVEL, 5));
        ModBlocks.TAINT.get().randomTick(level.getBlockState(taintPos), level, taintPos,
            level.random);
        boolean spread = false;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (level.getBlockState(taintPos.offset(dx, dy, dz))
                        .is(ModBlocks.TAINT.get())) {
                        spread = true;
                    }
                }
            }
        }
        if (!spread) {
            source.sendFailure(Component.literal("[explosion] FAIL taint did not spread"));
            fails++;
        }

        BlockPos taintBarrelPos = new BlockPos(1560, 240, 1560);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    level.setBlockAndUpdate(taintBarrelPos.offset(dx, dy, dz),
                        Blocks.STONE.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(taintBarrelPos,
            ModBlocks.BARREL_TAINT.get().defaultBlockState());
        ((IBomb) level.getBlockState(taintBarrelPos).getBlock())
            .explode(level, taintBarrelPos);
        boolean converted = false;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (level.getBlockState(taintBarrelPos.offset(dx, dy, dz))
                        .is(ModBlocks.TAINT.get())) {
                        converted = true;
                    }
                }
            }
        }
        if (!converted) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL taint_barrel did not convert blocks"));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        BlockPos yellowGasPos = new BlockPos(1570, 240, 1570);
        level.setBlockAndUpdate(yellowGasPos,
            ModBlocks.BARREL_YELLOW.get().defaultBlockState());
        ((IBomb) level.getBlockState(yellowGasPos).getBlock()).explode(level, yellowGasPos);
        boolean residue = false;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -5; dy <= 5; dy++) {
                for (int dz = -5; dz <= 5; dz++) {
                    if (level.getBlockState(yellowGasPos.offset(dx, dy, dz))
                        .is(ModBlocks.GAS_RADON_DENSE.get())
                        || level.getBlockState(yellowGasPos.offset(dx, dy, dz))
                            .is(ModBlocks.TOXIC_BLOCK.get())) {
                        residue = true;
                    }
                }
            }
        }
        if (!residue) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL yellow_barrel left no gas or ooze"));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        BlockPos fallingPos = new BlockPos(996, 240, 996);
        level.setBlockAndUpdate(fallingPos, ModBlocks.NUKE_CUSTOM.get().defaultBlockState());
        if (level.getBlockEntity(fallingPos)
            instanceof org.ffp.hbm1201nuclear.common.blockentity.NukeCustomBlockEntity custom) {
            custom.setItem(0, new ItemStack(ModItems.CUSTOM_TNT.get(), 2));
            custom.setItem(1, new ItemStack(ModItems.CUSTOM_FALL.get()));
            IBomb.BombReturnCode fallCode =
                ((IBomb) level.getBlockState(fallingPos).getBlock())
                    .explode(level, fallingPos);
            int fallers = level.getEntitiesOfClass(
                org.ffp.hbm1201nuclear.common.entity.FallingNukeEntity.class,
                new net.minecraft.world.phys.AABB(fallingPos).inflate(4.0D)).size();
            if (fallCode != IBomb.BombReturnCode.TRIGGERED || fallers == 0) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL custom_fall code=" + fallCode + " entity=" + fallers));
                fails++;
            }
            for (org.ffp.hbm1201nuclear.common.entity.FallingNukeEntity faller
                    : level.getEntitiesOfClass(
                        org.ffp.hbm1201nuclear.common.entity.FallingNukeEntity.class,
                        new net.minecraft.world.phys.AABB(fallingPos).inflate(4.0D))) {
                faller.discard();
            }
        } else {
            source.sendFailure(Component.literal(
                "[explosion] FAIL nuke_custom has no block entity"));
            fails++;
        }
        NukeExplosionScheduler.clear(level);

        BlockPos residuePos = new BlockPos(1580, 240, 1580);
        level.setBlockAndUpdate(residuePos, ModBlocks.RESIDUE.get().defaultBlockState());
        for (int i = 0; i < 1000; i++) {
            if (level.getBlockState(residuePos).isAir()) break;
            ModBlocks.RESIDUE.get().randomTick(level.getBlockState(residuePos), level,
                residuePos, level.random);
        }
        if (!level.getBlockState(residuePos).isAir()) {
            source.sendFailure(Component.literal("[explosion] FAIL residue did not fade"));
            fails++;
        }

        // 77. Volcano core: a ten-tick cycle surrounds the core with lava.
        checks++;
        BlockPos volcanoPos = new BlockPos(1600, 240, 1600);
        level.setBlockAndUpdate(volcanoPos, ModBlocks.VOLCANO_CORE.get().defaultBlockState());
        if (level.getBlockEntity(volcanoPos)
            instanceof org.ffp.hbm1201nuclear.common.blockentity.VolcanoCoreBlockEntity core) {
            for (int i = 0; i < 10; i++) {
                org.ffp.hbm1201nuclear.common.blockentity.VolcanoCoreBlockEntity.tick(
                    level, volcanoPos, level.getBlockState(volcanoPos), core);
            }
            if (!level.getBlockState(volcanoPos).is(ModBlocks.VOLCANO_CORE.get())
                || !level.getBlockState(volcanoPos.east()).is(Blocks.LAVA)) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL volcano core did not run its cycle"));
                fails++;
            }
            level.removeBlock(volcanoPos, false);
        } else {
            source.sendFailure(Component.literal(
                "[explosion] FAIL volcano core has no block entity"));
            fails++;
        }

        try {
        // 78. Stage-1 barrel: 16,000 mB capacity, empty/full item swap on fill and drain.
        checks++;
        net.minecraft.world.item.ItemStack barrel =
            new net.minecraft.world.item.ItemStack(
                org.ffp.hbm1201resource.common.init.ModItems.FLUID_BARREL_EMPTY.get());
        var barrelHandler = barrel.getCapability(
            net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER_ITEM)
            .orElse(null);
        if (barrelHandler == null) {
            source.sendFailure(Component.literal("[explosion] FAIL barrel has no fluid handler"));
            fails++;
        } else {
            int filled = barrelHandler.fill(
                new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 20_000),
                net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            net.minecraft.world.item.ItemStack filledBarrel = barrelHandler.getContainer();
            int amount = org.ffp.hbm1201resource.common.item.ResourceFluidContainerItem
                .getAmount(filledBarrel);
            var drained = barrelHandler.drain(16_000,
                net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            net.minecraft.world.item.ItemStack emptied = barrelHandler.getContainer();
            if (filled != 16_000 || amount != 16_000
                || filledBarrel.getItem() != org.ffp.hbm1201resource.common.init.ModItems
                    .FLUID_BARREL_FULL.get()
                || drained.getAmount() != 16_000
                || emptied.getItem() != org.ffp.hbm1201resource.common.init.ModItems
                    .FLUID_BARREL_EMPTY.get()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL barrel fill=" + filled + " amount=" + amount
                        + " drained=" + drained.getAmount() + " item=" + emptied.getItem()));
                fails++;
            }
        }

        // 79. Stage-1 tools report their legacy category.
        checks++;
        if (!(new net.minecraft.world.item.ItemStack(
                org.ffp.hbm1201resource.common.init.ModItems.WRENCH.get()).getItem()
                instanceof com.fireflytech.core.api.machine.MachineTool wrench
                && wrench.machineToolType() == com.fireflytech.core.api.machine.MachineToolType.WRENCH)
            || !(new net.minecraft.world.item.ItemStack(
                org.ffp.hbm1201resource.common.init.ModItems.SCREWDRIVER.get()).getItem()
                instanceof com.fireflytech.core.api.machine.MachineTool screwdriver
                && screwdriver.machineToolType()
                    == com.fireflytech.core.api.machine.MachineToolType.SCREWDRIVER)
            || !(new net.minecraft.world.item.ItemStack(
                org.ffp.hbm1201resource.common.init.ModItems.HAND_DRILL_DESH.get()).getItem()
                instanceof com.fireflytech.core.api.machine.MachineTool drill
                && drill.machineToolType()
                    == com.fireflytech.core.api.machine.MachineToolType.HAND_DRILL)) {
            source.sendFailure(Component.literal("[explosion] FAIL tool types"));
            fails++;
        }

        // 80. Screwdriver toggles the fan through onToolUse (old IToolable path).
        checks++;
        BlockPos fanPos = new BlockPos(1640, 240, 1640);
        BlockPos rotPos = new BlockPos(1660, 240, 1660);
        level.setBlockAndUpdate(fanPos,
            org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("fan").get()
                .defaultBlockState());
        if (level.getBlockEntity(fanPos)
            instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity fan
            && fan.behavior() != null) {
            net.minecraftforge.common.util.FakePlayer player =
                net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.item.ItemStack(
                    org.ffp.hbm1201resource.common.init.ModItems.SCREWDRIVER.get()));
            CompoundTag before = new CompoundTag();
            fan.behavior().save(before, fan);
            boolean handled = fan.behavior().onToolUse(fan, player,
                net.minecraft.world.InteractionHand.MAIN_HAND,
                com.fireflytech.core.api.machine.MachineToolType.SCREWDRIVER,
                net.minecraft.core.Direction.NORTH);
            CompoundTag after = new CompoundTag();
            fan.behavior().save(after, fan);
            if (!handled || before.getBoolean("suck") == after.getBoolean("suck")) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL screwdriver did not toggle the fan"));
                fails++;
            }
        } else {
            source.sendFailure(Component.literal("[explosion] FAIL fan has no behavior"));
            fails++;
        }

        // 81. Wrench rotates a one-block machine (FACING follows the player).
        checks++;
        level.setBlockAndUpdate(rotPos,
            org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("fan").get()
                .defaultBlockState());
        var rotState = level.getBlockState(rotPos);
        net.minecraft.core.Direction rotBefore = rotState.getValue(
            org.ffp.hbm1201machine.common.block.SixWayMachineBlock.FACING);
        net.minecraftforge.common.util.FakePlayer rotPlayer =
            net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
        rotPlayer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
            new net.minecraft.world.item.ItemStack(
                org.ffp.hbm1201resource.common.init.ModItems.WRENCH.get()));
        rotPlayer.setYRot(180.0F);
        rotPlayer.setXRot(0.0F);
        // The fake player's yaw is not reliable across ticks; derive the expected facing from the
        // same view vector the rotation uses.
        net.minecraft.world.phys.Vec3 rotLook = rotPlayer.getViewVector(1.0F);
        net.minecraft.core.Direction rotExpected =
            net.minecraft.core.Direction.getNearest(rotLook.x, rotLook.y, rotLook.z);
        rotState.use(level, rotPlayer, net.minecraft.world.InteractionHand.MAIN_HAND,
            new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(rotPos),
                net.minecraft.core.Direction.UP, rotPos, false));
        net.minecraft.core.Direction rotAfter = level.getBlockState(rotPos).getValue(
            org.ffp.hbm1201machine.common.block.SixWayMachineBlock.FACING);
        if (rotAfter == rotBefore || rotAfter != rotExpected) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL wrench rotation " + rotBefore + " -> " + rotAfter));
            fails++;
        }

        // 82. Infinite barrel keeps its fluid and never empties.
        checks++;
        net.minecraft.world.item.ItemStack infinite =
            new net.minecraft.world.item.ItemStack(
                org.ffp.hbm1201resource.common.init.ModItems.FLUID_BARREL_INFINITE.get());
        var infiniteHandler = infinite.getCapability(
            net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER_ITEM)
            .orElse(null);
        if (infiniteHandler == null) {
            source.sendFailure(Component.literal(
                "[explosion] FAIL infinite barrel has no fluid handler"));
            fails++;
        } else {
            net.minecraftforge.fluids.FluidStack water =
                new net.minecraftforge.fluids.FluidStack(
                    net.minecraft.world.level.material.Fluids.WATER, 1_000);
            infiniteHandler.fill(water,
                net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            var first = infiniteHandler.drain(5_000,
                net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            var second = infiniteHandler.drain(5_000,
                net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            if (first.getAmount() != 5_000 || second.getAmount() != 5_000
                || infiniteHandler.getContainer().getItem()
                    != org.ffp.hbm1201resource.common.init.ModItems
                        .FLUID_BARREL_INFINITE.get()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL infinite barrel drained "
                        + first.getAmount() + "/" + second.getAmount()));
                fails++;
            }
        }

        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL stage1 " + t));
            t.printStackTrace();
        }

        try {
            // 83. Enrichment chain: centrifuge JSON recipes load.
            checks++;
            int centrifugeRecipes = level.getRecipeManager()
                .getAllRecipesFor(org.ffp.hbm1201machine.common.init.ModRecipeTypes.CENTRIFUGE.get())
                .size();
            if (centrifugeRecipes < 20) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL centrifuge recipes=" + centrifugeRecipes));
                fails++;
            }

            // 84. Centrifuge: iron ore -> powder iron after 200 ticks with FE.
            checks++;
            BlockPos centPos = new BlockPos(1680, 240, 1680);
            level.setBlockAndUpdate(centPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_centrifuge")
                    .get().defaultBlockState());
            if (level.getBlockEntity(centPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity cent
                && cent.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.CentrifugeBehavior
                        centrifuge) {
                centrifuge.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.CentrifugeBehavior.INPUT,
                    new ItemStack(net.minecraft.world.item.Items.IRON_ORE, 1));
                cent.addEnergyLong(100_000L);
                for (int i = 0; i < 220; i++) centrifuge.serverTick(cent);
                ItemStack output = centrifuge.inventory().getStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.CentrifugeBehavior.OUTPUT_0);
                if (output.isEmpty() || !output.is(
                    org.ffp.hbm1201resource.common.init.ModItems.MATERIAL_ITEMS
                        .get("powder_iron").get())) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL centrifuge output=" + output));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL centrifuge has no behavior"));
                fails++;
            }

            // 85. Gas centrifuge: UF6 -> NUF6 stage and uranium-238 nuggets.
            checks++;
            BlockPos gasPos = new BlockPos(1700, 240, 1700);
            level.setBlockAndUpdate(gasPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_gascent")
                    .get().defaultBlockState());
            if (level.getBlockEntity(gasPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity gas
                && gas.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.GasCentrifugeBehavior
                        gascent) {
                net.minecraft.world.level.material.Fluid uf6 = net.minecraftforge.registries
                    .ForgeRegistries.FLUIDS.getValue(
                        new ResourceLocation("hbm1201resource", "uf6"));
                gascent.tank().setFluid(uf6);
                gascent.tank().setAmount(2_000);
                gas.addEnergyLong(100_000L);
                for (int i = 0; i < 200; i++) gascent.serverTick(gas);
                if (gascent.stageId().isEmpty() || gascent.inputAmount() <= 0) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL gascent stage=" + gascent.stageId()
                            + " input=" + gascent.inputAmount()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL gascent has no behavior"));
                fails++;
            }
            // 86. Crystallizer: iron ore + FE -> iron crystal after the recipe duration.
            checks++;
            BlockPos crystalPos = new BlockPos(1720, 240, 1720);
            level.setBlockAndUpdate(crystalPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_crystallizer")
                    .get().defaultBlockState());
            if (level.getBlockEntity(crystalPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity crystalBe
                && crystalBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior
                        crystallizer) {
                crystallizer.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior.INPUT,
                    new ItemStack(net.minecraft.world.item.Items.IRON_ORE, 1));
                crystalBe.addEnergyLong(1_000_000L);
                for (int i = 0; i < 700; i++) crystallizer.serverTick(crystalBe);
                ItemStack crystal = crystallizer.inventory().getStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior.OUTPUT);
                if (crystal.isEmpty() || !crystal.is(
                    org.ffp.hbm1201resource.common.init.ModItems.LEGACY_M2_ITEMS
                        .get("crystal_iron").get())) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL crystallizer output=" + crystal));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL crystallizer has no behavior"));
                fails++;
            }
            // 87. Battery slot: an energy item in the centrifuge battery slot charges the buffer.
            checks++;
            BlockPos batteryPos = new BlockPos(1740, 240, 1740);
            level.setBlockAndUpdate(batteryPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_centrifuge")
                    .get().defaultBlockState());
            if (level.getBlockEntity(batteryPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity batteryBe
                && batteryBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.CentrifugeBehavior
                        batteryCent) {
                ItemStack battery = new ItemStack(
                    org.ffp.hbm1201resource.common.init.ModItems.LEGACY_BATTERY_ITEMS
                        .get("battery_redstone").get());
                batteryCent.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.CentrifugeBehavior.BATTERY,
                    battery);
                batteryCent.serverTick(batteryBe);
                if (batteryBe.getEnergyStoredLong() <= 0) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL battery slot did not charge"));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL battery test machine missing"));
                fails++;
            }
            // 88. Rotary furnace: iron ingot + coal + solid fuel -> molten steel.
            checks++;
            BlockPos rotaryPos = new BlockPos(1760, 240, 1760);
            level.setBlockAndUpdate(rotaryPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_rotary_furnace")
                    .get().defaultBlockState());
            if (level.getBlockEntity(rotaryPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity rotaryBe
                && rotaryBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior
                        rotary) {
                rotary.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior.INPUT_START,
                    new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 1));
                rotary.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior.INPUT_START + 1,
                    new ItemStack(net.minecraft.world.item.Items.COAL, 1));
                rotary.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior.FUEL_SLOT,
                    new ItemStack(net.minecraft.world.item.Items.COAL, 2));
                rotary.steamTank().setAmount(
                    org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior.STEAM_CAPACITY);
                for (int i = 0; i < 140; i++) rotary.serverTick(rotaryBe);
                if (rotary.output() == null
                    || !rotary.output().material().equals(
                        new ResourceLocation("hbm1201resource", "steel"))
                    || rotary.output().amount() <= 0) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL rotary output=" + rotary.output()
                            + " burn=" + rotary.burnTime() + " progress=" + rotary.progress()
                            + " steam=" + rotary.steamTank().getAmount()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rotary furnace has no behavior"));
                fails++;
            }
            // 89. Rotary ports route to their own tank: steam into the steam port must not land
            // in the (untyped) recipe-fluid tank, and fluid from the fluid port must.
            checks++;
            if (level.getBlockEntity(rotaryPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity steamBe
                && steamBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior
                        steamRotary) {
                net.minecraft.world.level.material.Fluid steamFluid =
                    net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(
                        new ResourceLocation("hbm1201resource", "steam"));
                net.minecraft.world.level.material.Fluid lightOil =
                    net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(
                        new ResourceLocation("hbm1201resource", "lightoil"));
                steamRotary.steamTank().setAmount(0);
                steamRotary.fluidTank().setAmount(0);
                steamRotary.fluidTank().setFluid(null);
                net.minecraftforge.fluids.capability.IFluidHandler steamPort =
                    steamRotary.fluidHandlerForPort(steamBe,
                        org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior
                            .PORT_STEAM_A, null);
                net.minecraftforge.fluids.capability.IFluidHandler fluidPort =
                    steamRotary.fluidHandlerForPort(steamBe,
                        org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior
                            .PORT_FLUID_A, null);
                int steamFilled = steamPort == null ? 0 : steamPort.fill(
                    new net.minecraftforge.fluids.FluidStack(steamFluid, 1_000),
                    net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                int oilFilled = fluidPort == null ? 0 : fluidPort.fill(
                    new net.minecraftforge.fluids.FluidStack(lightOil, 100),
                    net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                // 89b: a bucket/automation fill on the master must also route steam to tank 1.
                int masterSteam = steamRotary.fluidHandler() == null ? 0
                    : steamRotary.fluidHandler().fill(
                        new net.minecraftforge.fluids.FluidStack(steamFluid, 1_000),
                        net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                if (steamFilled != 1_000 || steamRotary.steamTank().getAmount() != 2_000
                    || masterSteam != 1_000
                    || oilFilled != 100 || steamRotary.fluidTank().getAmount() != 100) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL rotary port routing steam=" + steamFilled
                            + "/" + steamRotary.steamTank().getAmount()
                            + " master=" + masterSteam
                            + " fluid=" + oilFilled + "/"
                            + steamRotary.fluidTank().getAmount()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rotary port routing: machine missing"));
                fails++;
            }
            // 90. Static port probe: a fresh gas-centrifuge behaviour must still advertise the
            // UF6/PUF6 port fluids, otherwise pipes and the port overlay disappear.
            checks++;
            net.minecraft.world.level.material.Fluid uf6ForPort =
                net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(
                    new ResourceLocation("hbm1201resource", "uf6"));
            java.util.List<net.minecraft.world.level.material.Fluid> gasTypes =
                com.fireflytech.core.common.machine.MachineBehaviors
                    .fluidTypesOf("machine_gascent");
            if (!gasTypes.contains(uf6ForPort)) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL gascent static fluid types=" + gasTypes));
                fails++;
            }
            // 91. SILEX: a uranium ingot + 16,000 mB peroxide + a visible laser beam yields an
            // isotope nugget in the output (or its queue).
            checks++;
            BlockPos silexPos = new BlockPos(1800, 240, 1800);
            level.setBlockAndUpdate(silexPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_silex")
                    .get().defaultBlockState());
            if (level.getBlockEntity(silexPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity silexBe
                && silexBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.SilexBehavior silex) {
                net.minecraft.world.level.material.Fluid peroxide =
                    net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(
                        new ResourceLocation("hbm1201resource", "peroxide"));
                net.minecraft.world.item.Item uraniumIngot =
                    net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                        new ResourceLocation("hbm1201resource", "ingot_uranium"));
                silex.tank().setFluid(peroxide);
                silex.tank().setAmount(
                    org.ffp.hbm1201machine.common.machine.behavior.SilexBehavior.TANK_CAPACITY);
                silex.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.SilexBehavior.INPUT,
                    new ItemStack(uraniumIngot, 1));
                for (int i = 0; i < 260; i++) {
                    silex.setLaser(
                        org.ffp.hbm1201machine.common.item.FelCrystalItem.Wavelength.VISIBLE);
                    silex.serverTick(silexBe);
                }
                boolean hasOutput = !silex.inventory().getStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.SilexBehavior.OUTPUT).isEmpty();
                for (int q = 5; q <= 10 && !hasOutput; q++) {
                    hasOutput = !silex.inventory().getStackInSlot(q).isEmpty();
                }
                if (!hasOutput) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL silex output buffer=" + silex.currentFill()
                            + " progress=" + silex.progress()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL silex has no behavior"));
                fails++;
            }
            // 92. FEL beam: with a visible crystal, energy and the machine switched on, a SILEX
            // four blocks down the beam receives the wavelength.
            checks++;
            BlockPos felPos = new BlockPos(1830, 240, 1830);
            BlockPos felSilexPos = new BlockPos(1830, 241, 1834);
            net.minecraft.core.Direction south = net.minecraft.core.Direction.SOUTH;
            level.setBlockAndUpdate(felPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_fel")
                    .get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties
                        .HORIZONTAL_FACING, south));
            level.setBlockAndUpdate(felSilexPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_silex")
                    .get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties
                        .HORIZONTAL_FACING, south));
            if (level.getBlockEntity(felPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity felBe
                && felBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.FelBehavior fel
                && level.getBlockEntity(felSilexPos)
                    instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity
                        felSilexBe
                && felSilexBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.SilexBehavior
                        felSilex) {
                fel.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.FelBehavior.CRYSTAL,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                        .LASER_CRYSTAL_BISMUTH.get()));
                felBe.addEnergyLong(1_000_000L);
                if (!fel.isOn()) fel.toggle();
                fel.serverTick(felBe);
                if (felSilex.mode()
                    != org.ffp.hbm1201machine.common.item.FelCrystalItem.Wavelength.VISIBLE) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL fel beam mode=" + felSilex.mode()
                            + " missing=" + fel.missingValidSilex()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL fel/silex beam setup missing"));
                fails++;
            }
            // 93. Deuterium extractor: 1,000 mB water + 10,000 FE -> 20 mB heavy water, 500 FE.
            checks++;
            BlockPos deuteriumPos = new BlockPos(1860, 240, 1860);
            level.setBlockAndUpdate(deuteriumPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_deuterium_extractor").get().defaultBlockState());
            if (level.getBlockEntity(deuteriumPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity deutBe
                && deutBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.DeuteriumBehavior
                        deuterium) {
                deuterium.water().setAmount(1_000);
                deuterium.heavyWater().setAmount(0);
                deutBe.addEnergyLong(10_000L);
                deuterium.serverTick(deutBe);
                // Old formula uses the OUTPUT tank capacity in the min: min(100, 1000)/50 = 2.
                if (deuterium.heavyWater().getAmount() != 2
                    || deuterium.water().getAmount() != 900
                    || deutBe.getEnergyStoredLong() != 9_500L) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL deuterium heavy=" + deuterium.heavyWater().getAmount()
                            + " water=" + deuterium.water().getAmount()
                            + " power=" + deutBe.getEnergyStoredLong()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL deuterium extractor has no behavior"));
                fails++;
            }
            // 94. Deuterium tower: 40-cell shell + the same 50:1 conversion at its own rates.
            checks++;
            BlockPos towerPos = new BlockPos(1880, 240, 1880);
            level.setBlockAndUpdate(towerPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_deuterium_tower").get().defaultBlockState());
            if (level.getBlockEntity(towerPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity towerBe
                && towerBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.DeuteriumBehavior
                        tower) {
                tower.water().setAmount(5_000);
                tower.heavyWater().setAmount(0);
                towerBe.addEnergyLong(100_000L);
                tower.serverTick(towerBe);
                int cells = org.ffp.hbm1201machine.common.init.SliceManifests.CELLS
                    .get("machine_deuterium_tower") == null ? 0
                    : org.ffp.hbm1201machine.common.init.SliceManifests.CELLS
                        .get("machine_deuterium_tower").size();
                if (tower.heavyWater().getAmount() != 100 || cells != 40) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL deuterium tower heavy="
                            + tower.heavyWater().getAmount() + " cells=" + cells));
                    fails++;
                }
                // 94b. The tower's base ports are BOTH in the old setupAllPorts model, so they
                // must expose ENERGY as well as FLUID (P2 report: cable refused on the tower).
                checks++;
                org.ffp.hbm1201machine.common.init.MachinePortType towerType =
                    org.ffp.hbm1201machine.common.init.MachinePortViews
                        .typeOf("machine_deuterium_tower", BlockPos.ZERO);
                java.util.List<net.minecraft.core.Direction> towerDirs =
                    org.ffp.hbm1201machine.common.init.MachinePortDirections.worldOf(
                        towerBe, "machine_deuterium_tower", BlockPos.ZERO);
                net.minecraft.core.Direction towerFace =
                    towerDirs == null || towerDirs.isEmpty()
                        ? net.minecraft.core.Direction.UP : towerDirs.get(0);
                boolean towerEnergy = towerType.allows(
                        org.ffp.hbm1201machine.common.init.MachinePortType.ENERGY)
                    && towerType.allows(
                        org.ffp.hbm1201machine.common.init.MachinePortType.FLUID)
                    && towerBe.supportsFaceCapability(BlockPos.ZERO, towerFace,
                        com.fireflytech.core.api.machine.MachineCapability.ENERGY)
                    && towerBe.getCapability(
                        net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY,
                        towerFace).isPresent();
                if (!towerEnergy) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL deuterium tower energy port type=" + towerType));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL deuterium tower has no behavior"));
                fails++;
            }
            // 95. Radiolysis: a lead RTG pellet (heat 200) cracks 100 mB water into
            // 80 mB peroxide + 20 mB hydrogen within one crack period.
            checks++;
            BlockPos radPos = new BlockPos(1900, 240, 1900);
            level.setBlockAndUpdate(radPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_radiolysis").get().defaultBlockState());
            if (level.getBlockEntity(radPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity radBe
                && radBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.RadiolysisBehavior
                        radiolysis) {
                radiolysis.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.RadiolysisBehavior.PELLET_START,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                        .PELLET_RTG_LEAD.get()));
                radiolysis.inputTank().setFluid(net.minecraft.world.level.material.Fluids.WATER);
                radiolysis.inputTank().setAmount(1_000);
                // Heat 200 -> crackTime 20; 80 ticks = four cracks (320 / 80, water 600).
                for (int i = 0; i < 80; i++) radiolysis.serverTick(radBe);
                if (radiolysis.outputTank1().getAmount() != 320
                    || radiolysis.outputTank2().getAmount() != 80
                    || radiolysis.inputTank().getAmount() != 600) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL radiolysis peroxide="
                            + radiolysis.outputTank1().getAmount() + " hydrogen="
                            + radiolysis.outputTank2().getAmount() + " water="
                            + radiolysis.inputTank().getAmount()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL radiolysis has no behavior"));
                fails++;
            }
            // 96. RTG generator: one short-lived waste item starts a queue and produces
            // 1,500 FE/t (the queue's full 30-minute run is too long for a selftest).
            checks++;
            BlockPos radgenPos = new BlockPos(1930, 240, 1930);
            level.setBlockAndUpdate(radgenPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_radgen").get().defaultBlockState());
            if (level.getBlockEntity(radgenPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity radgenBe
                && radgenBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.RadgenBehavior
                        radgen) {
                ItemStack waste = new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                    .NUCLEAR_WASTE_SHORT.get());
                CompoundTag wasteTag = new CompoundTag();
                wasteTag.putInt("WasteClass", 3);
                waste.setTag(wasteTag);
                radgen.inventory().setStackInSlot(0, waste);
                radgen.serverTick(radgenBe);
                radgen.serverTick(radgenBe);
                if (!radgen.isOn() || radgen.power() != 3_000L
                    || radgen.maxProgress(0) != 36_000) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL radgen on=" + radgen.isOn()
                            + " power=" + radgen.power()
                            + " max=" + radgen.maxProgress(0)));
                    fails++;
                }
                // Render state drives the old RenderRadGen animation: rotor spins only while
                // generating, Light is 0x00FF00 on / 0x001A00 off (descriptor color_state aux0).
                int[] radgenAux = radgen.renderAux();
                if (!radgen.renderWorking() || radgenAux.length < 1
                    || radgenAux[0] != 0x00FF00) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL radgen render state working="
                            + radgen.renderWorking() + " aux="
                            + java.util.Arrays.toString(radgenAux)));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL radgen has no behavior"));
                fails++;
            }
            // 96b. Grey RTG: five polonium pellets are 250 heat, capped at 200, and produce
            // 200 * 5 = 1,000 FE/t into the 100k buffer.
            checks++;
            BlockPos rtgPos = new BlockPos(1940, 240, 1940);
            level.setBlockAndUpdate(rtgPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_rtg_grey").get().defaultBlockState());
            if (level.getBlockEntity(rtgPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity rtgBe
                && rtgBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.RtgBehavior rtg) {
                for (int i = 0; i < 5; i++) {
                    rtg.inventory().setStackInSlot(i, new ItemStack(
                        org.ffp.hbm1201machine.common.init.ModItems
                            .PELLET_RTG_POLONIUM.get()));
                }
                rtg.serverTick(rtgBe);
                if (rtg.heat() != 200 || rtg.power() != 1_000L
                    || rtgBe.getEnergyStoredLong() != 1_000L) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL rtg heat=" + rtg.heat()
                            + " power=" + rtg.power()
                            + " stored=" + rtgBe.getEnergyStoredLong()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rtg has no behavior"));
                fails++;
            }
            // 96c. Battery socket: output pushes 1,000 FE from a full battery into the adjacent
            // battery block; input pulls it back into an empty battery.
            checks++;
            BlockPos socketPos = new BlockPos(2000, 240, 2000);
            BlockPos sinkPos = new BlockPos(2001, 240, 2000);
            level.setBlockAndUpdate(socketPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_battery_socket").get().defaultBlockState());
            level.setBlockAndUpdate(sinkPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_battery").get().defaultBlockState());
            if (level.getBlockEntity(socketPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity socketBe
                && socketBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior
                        .BatterySocketBehavior socket
                && level.getBlockEntity(sinkPos)
                    instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity sinkBe) {
                ItemStack battery = new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.BATTERY.get());
                socket.inventory().setStackInSlot(0, battery);
                socket.cycleLow();
                socket.cycleLow(); // input (0) -> buffer -> output (2)
                socket.serverTick(socketBe);
                int pushed = org.ffp.hbm1201machine.common.item.BatteryItem
                    .getStored(battery, 100_000);
                long sinkAfterPush = sinkBe.getEnergyStoredLong();
                org.ffp.hbm1201machine.common.item.BatteryItem.setStored(battery, 0);
                socket.cycleLow();
                socket.cycleLow(); // output (2) -> none -> input (0)
                socket.serverTick(socketBe);
                int pulled = org.ffp.hbm1201machine.common.item.BatteryItem
                    .getStored(battery, 100_000);
                long sinkAfterPull = sinkBe.getEnergyStoredLong();
                boolean socketOk = pushed == 99_000 && sinkAfterPush == 1_000L
                    && pulled == 1_000 && sinkAfterPush - sinkAfterPull == 1_000L;
                if (!socketOk) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL battery socket pushed=" + pushed
                            + " sink=" + sinkAfterPush + " pulled=" + pulled
                            + " sink2=" + sinkAfterPull));
                    fails++;
                }
                level.removeBlock(socketPos, false);
                level.removeBlock(sinkPos, false);
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL battery socket has no behavior"));
                fails++;
            }
            // 96d. Waste drum: one short-lived Pu-239 item becomes the depleted variant and keeps
            // its class tag; the slots are single-item only.
            checks++;
            BlockPos wasteDrumPos = new BlockPos(2020, 240, 2020);
            level.setBlockAndUpdate(wasteDrumPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_waste_drum").get().defaultBlockState());
            if (level.getBlockEntity(wasteDrumPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity drumWasteBe
                && drumWasteBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.WasteDrumBehavior
                        wasteDrum) {
                ItemStack waste = new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                    .NUCLEAR_WASTE_SHORT.get());
                CompoundTag wasteTag = new CompoundTag();
                wasteTag.putInt("WasteClass", 3);
                waste.setTag(wasteTag);
                wasteDrum.inventory().setStackInSlot(0, waste);
                boolean decayed = wasteDrum.decayNow(level, 0);
                ItemStack result = wasteDrum.inventory().getStackInSlot(0);
                boolean depleted = result.getItem()
                    == org.ffp.hbm1201machine.common.init.ModItems
                        .NUCLEAR_WASTE_SHORT_DEPLETED.get();
                boolean classKept = result.getTag() != null
                    && result.getTag().getInt("WasteClass") == 3;
                if (!decayed || !depleted || !classKept
                    || wasteDrum.inventory().getSlotLimit(0) != 1) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL waste drum decayed=" + decayed
                            + " item=" + result + " classKept=" + classKept));
                    fails++;
                }
                level.removeBlock(wasteDrumPos, false);
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL waste drum has no behavior"));
                fails++;
            }
            // 96e. T1a items: key pins copy through NBT, the counterfeit key refuses transfer,
            // and the particle capsules are single-stack.
            checks++;
            ItemStack keySource = new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.KEY.get());
            org.ffp.hbm1201machine.common.item.KeyPinItem.setPins(keySource, 123);
            ItemStack keyCopy = new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.KEY.get());
            org.ffp.hbm1201machine.common.item.KeyPinItem.setPins(keyCopy,
                org.ffp.hbm1201machine.common.item.KeyPinItem.getPins(keySource));
            boolean keyTransfer = ((org.ffp.hbm1201machine.common.item.KeyPinItem)
                org.ffp.hbm1201machine.common.init.ModItems.KEY.get()).canTransfer();
            boolean fakeLocked = !((org.ffp.hbm1201machine.common.item.KeyPinItem)
                org.ffp.hbm1201machine.common.init.ModItems.KEY_FAKE.get()).canTransfer();
            boolean particlesSingle = new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.PARTICLE_HIGGS.get())
                .getMaxStackSize() == 1;
            if (org.ffp.hbm1201machine.common.item.KeyPinItem.getPins(keyCopy) != 123
                || !keyTransfer || !fakeLocked || !particlesSingle) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL t1a items pins="
                        + org.ffp.hbm1201machine.common.item.KeyPinItem.getPins(keyCopy)
                        + " transfer=" + keyTransfer + " fake=" + fakeLocked
                        + " particleStack=" + particlesSingle));
                fails++;
            }
            // 96f. Key forge: slot 0 copies its pins into slot 1; slot 2 gets a 100..999 code.
            checks++;
            BlockPos keyForgePos = new BlockPos(2040, 240, 2040);
            level.setBlockAndUpdate(keyForgePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_keyforge").get().defaultBlockState());
            if (level.getBlockEntity(keyForgePos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity keyForgeBe
                && keyForgeBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.KeyForgeBehavior
                        keyForge) {
                ItemStack forgeSource = new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.KEY.get());
                org.ffp.hbm1201machine.common.item.KeyPinItem.setPins(forgeSource, 456);
                ItemStack forgeTarget = new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.KEY.get());
                ItemStack forgeRandom = new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.KEY.get());
                keyForge.inventory().setStackInSlot(0, forgeSource);
                keyForge.inventory().setStackInSlot(1, forgeTarget);
                keyForge.inventory().setStackInSlot(2, forgeRandom);
                keyForge.serverTick(keyForgeBe);
                int copied = org.ffp.hbm1201machine.common.item.KeyPinItem
                    .getPins(keyForge.inventory().getStackInSlot(1));
                int random = org.ffp.hbm1201machine.common.item.KeyPinItem
                    .getPins(keyForge.inventory().getStackInSlot(2));
                if (copied != 456 || random < 100 || random > 999) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL key forge copied=" + copied + " random=" + random));
                    fails++;
                }
                level.removeBlock(keyForgePos, false);
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL key forge has no behavior"));
                fails++;
            }
            // 96g. Exposure chamber: a Higgs capsule loads eight shots and the first uranium
            // ingot becomes schraranium after 200 ticks at 10k FE/t.
            checks++;
            BlockPos exposurePos = new BlockPos(2060, 240, 2060);
            level.setBlockAndUpdate(exposurePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_exposure_chamber").get().defaultBlockState());
            if (level.getBlockEntity(exposurePos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity exposureBe
                && exposureBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior
                        .ExposureChamberBehavior exposure) {
                net.minecraft.world.item.Item uranium = net.minecraftforge.registries
                    .ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(
                        "hbm1201resource", "ingot_uranium"));
                net.minecraft.world.item.Item schraranium = net.minecraftforge.registries
                    .ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(
                        "hbm1201resource", "ingot_schraranium"));
                exposure.inventory().setStackInSlot(0, new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.PARTICLE_HIGGS.get()));
                exposure.inventory().setStackInSlot(3, new ItemStack(uranium));
                exposure.serverTick(exposureBe);
                boolean loaded = exposure.savedParticles() == 8;
                for (int i = 0; i < 200; i++) {
                    exposureBe.receiveEnergyLong(10_000L);
                    exposure.serverTick(exposureBe);
                }
                ItemStack out = exposure.inventory().getStackInSlot(4);
                boolean exposureOk = loaded && out.getItem() == schraranium
                    && exposure.savedParticles() == 7;
                if (!exposureOk) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL exposure loaded=" + loaded
                            + " out=" + out + " particles=" + exposure.savedParticles()));
                    fails++;
                }
                level.removeBlock(exposurePos, false);
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL exposure chamber has no behavior"));
                fails++;
            }
            // 96h. Cyclotron: one lithium-part + lithium-dust lane produces beryllium dust after
            // 690 ticks, consuming water and adding 50 mB AMAT.
            checks++;
            BlockPos cyclotronPos = new BlockPos(2080, 240, 2080);
            level.setBlockAndUpdate(cyclotronPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_cyclotron").get().defaultBlockState());
            if (level.getBlockEntity(cyclotronPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity cycloBe
                && cycloBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.CyclotronBehavior
                        cyclotron) {
                net.minecraft.world.item.Item lithiumDust = net.minecraftforge.registries
                    .ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(
                        "hbm1201resource", "powder_lithium"));
                net.minecraft.world.item.Item berylliumDust = net.minecraftforge.registries
                    .ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(
                        "hbm1201resource", "powder_beryllium"));
                cyclotron.inventory().setStackInSlot(0, new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.PART_LITHIUM.get()));
                cyclotron.inventory().setStackInSlot(3, new ItemStack(lithiumDust));
                for (int i = 0; i < 690; i++) {
                    cyclotron.water().setAmount(
                        org.ffp.hbm1201machine.common.machine.behavior.CyclotronBehavior
                            .WATER_CAPACITY);
                    cyclotron.steam().setAmount(0);
                    cycloBe.receiveEnergyLong(1_000_000L);
                    cyclotron.serverTick(cycloBe);
                }
                ItemStack out = cyclotron.inventory().getStackInSlot(6);
                boolean cycloOk = out.getItem() == berylliumDust
                    && cyclotron.amat().getAmount() == 50
                    && cyclotron.inventory().getStackInSlot(0).isEmpty()
                    && cyclotron.inventory().getStackInSlot(3).isEmpty();
                if (!cycloOk) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL cyclotron out=" + out + " amat="
                            + cyclotron.amat().getAmount() + " progress="
                            + cyclotron.progress()));
                    fails++;
                }
                level.removeBlock(cyclotronPos, false);
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL cyclotron has no behavior"));
                fails++;
            }
            // 96i. RBMK pellets: 32 pellet items plus the empty rod are registered.
            checks++;
            boolean pelletsOk = org.ffp.hbm1201machine.common.init.ModItems.RBMK_PELLETS.size() == 32
                && org.ffp.hbm1201machine.common.init.ModItems.RBMK_PELLETS.values().stream()
                    .allMatch(pellet -> pellet.get() != null)
                && !org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_EMPTY.get()
                    .getDefaultInstance().isEmpty();
            if (!pelletsOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk pellets="
                        + org.ffp.hbm1201machine.common.init.ModItems.RBMK_PELLETS.size()));
                fails++;
            }
            // 96j. Pribris: digamma debris converts an adjacent plain debris pile.
            checks++;
            BlockPos digammaPos = new BlockPos(2100, 240, 2100);
            BlockPos plainPribrisPos = new BlockPos(2101, 240, 2100);
            level.setBlockAndUpdate(digammaPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.PRIBRIS_DIGAMMA.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(plainPribrisPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.PRIBRIS.get()
                    .defaultBlockState());
            net.minecraft.world.level.block.state.BlockState digammaState =
                level.getBlockState(digammaPos);
            digammaState.getBlock().tick(digammaState, level, digammaPos, level.random);
            boolean digammaConverted = level.getBlockState(plainPribrisPos).getBlock()
                == org.ffp.hbm1201machine.common.init.ModBlocks.PRIBRIS_DIGAMMA.get();
            if (!digammaConverted) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL pribris digamma did not convert neighbour: "
                        + level.getBlockState(plainPribrisPos)));
                fails++;
            }
            level.removeBlock(digammaPos, false);
            level.removeBlock(plainPribrisPos, false);
            // 96k. Burning pribris is smothered by adjacent water (10% per scheduled tick).
            checks++;
            BlockPos burningPos = new BlockPos(2110, 240, 2110);
            BlockPos waterPos = new BlockPos(2111, 240, 2110);
            level.setBlockAndUpdate(burningPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.PRIBRIS_BURNING.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(waterPos,
                net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
            net.minecraft.world.level.block.state.BlockState burningState =
                level.getBlockState(burningPos);
            for (int i = 0; i < 300 && level.getBlockState(burningPos).getBlock()
                == org.ffp.hbm1201machine.common.init.ModBlocks.PRIBRIS_BURNING.get(); i++) {
                burningState.getBlock().tick(burningState, level, burningPos, level.random);
            }
            boolean smothered = level.getBlockState(burningPos).getBlock()
                == org.ffp.hbm1201machine.common.init.ModBlocks.PRIBRIS.get();
            if (!smothered) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL pribris not smothered: "
                        + level.getBlockState(burningPos)));
                fails++;
            }
            level.removeBlock(burningPos, false);
            level.removeBlock(waterPos, false);
            // 96l. PWR: a 5x5x5 casing shell with three fuel rods and three neutron sources
            // assembles via flood fill, heats up, converts coolant, and restores its original
            // blocks when the controller is dismantled.
            checks++;
            BlockPos pwrOrigin = new BlockPos(2120, 240, 2120);
            for (int px = 0; px < 5; px++) {
                for (int pz = 0; pz < 5; pz++) {
                    for (int py = 0; py < 5; py++) {
                        boolean shell = px == 0 || px == 4 || pz == 0 || pz == 4
                            || py == 0 || py == 4;
                        net.minecraft.world.level.block.Block block;
                        if (shell) {
                            block = org.ffp.hbm1201machine.common.init.ModBlocks.PWR_CASING
                                .get();
                        } else if (px == 2 && pz == 2) {
                            block = org.ffp.hbm1201machine.common.init.ModBlocks.PWR_FUEL
                                .get();
                        } else if (px == 2 && pz == 1) {
                            block = org.ffp.hbm1201machine.common.init.ModBlocks
                                .PWR_NEUTRON_SOURCE.get();
                        } else if (px == 1 && pz == 2) {
                            block = org.ffp.hbm1201machine.common.init.ModBlocks.PWR_CHANNEL
                                .get();
                        } else if (px == 3 && pz == 2) {
                            block = org.ffp.hbm1201machine.common.init.ModBlocks.PWR_HEATEX
                                .get();
                        } else {
                            block = org.ffp.hbm1201machine.common.init.ModBlocks.PWR_FUEL
                                .get();
                        }
                        level.setBlockAndUpdate(pwrOrigin.offset(px, py, pz),
                            block.defaultBlockState());
                    }
                }
            }
            BlockPos pwrControllerPos = pwrOrigin.offset(2, 2, 0);
            level.setBlockAndUpdate(pwrControllerPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.PWR_CONTROLLER.get()
                    .defaultBlockState().setValue(
                        org.ffp.hbm1201machine.common.reactor.pwr.PwrControllerBlock.FACING,
                        net.minecraft.core.Direction.NORTH));
            level.setBlockAndUpdate(pwrOrigin.offset(4, 2, 2),
                org.ffp.hbm1201machine.common.init.ModBlocks.PWR_PORT.get()
                    .defaultBlockState());
            if (level.getBlockEntity(pwrControllerPos)
                instanceof org.ffp.hbm1201machine.common.reactor.pwr
                    .PwrControllerBlockEntity pwr) {
                boolean pwrFormed = pwr.assemble(level, null);
                boolean pwrParts = level.getBlockState(pwrOrigin.offset(1, 1, 1))
                    .getBlock() == org.ffp.hbm1201machine.common.init.ModBlocks.PWR_BLOCK
                        .get();
                pwr.inventory().setStackInSlot(0, new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.PWR_FUELS.get("meu")
                        .get(), 64));
                net.minecraft.world.level.material.Fluid coolant =
                    com.fireflytech.core.api.fluid.FluidIds
                        .byNameOrWaterWithNamespace("coolant", "hbm1201resource");
                pwr.coolantTank().setFluid(coolant);
                for (int i = 0; i < 3_000; i++) {
                    pwr.coolantTank().setAmount(10_000);
                    pwr.serverTick();
                }
                boolean pwrHot = pwr.coreHeat() > 0 && pwr.flux() > 0.0D;
                boolean pwrCooled = pwr.hotTank().getAmount() > 0;
                int pwrRods = pwr.rodCount();
                pwr.disassembleAll();
                boolean pwrRestored = level.getBlockState(pwrOrigin)
                    .getBlock() == org.ffp.hbm1201machine.common.init.ModBlocks.PWR_CASING
                        .get();
                if (!pwrFormed || !pwrParts || pwrRods != 18 || !pwrHot || !pwrCooled
                    || !pwrRestored) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL pwr formed=" + pwrFormed + " parts=" + pwrParts
                            + " rods=" + pwrRods + " loaded=" + pwr.amountLoaded()
                            + " heat=" + pwr.coreHeat()
                            + " flux=" + pwr.flux() + " hot="
                            + pwr.hotTank().getAmount() + " restored=" + pwrRestored));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL pwr controller has no block entity"));
                fails++;
            }
            // Clean up the test reactor (some cells were already restored to casing).
            for (int px = 0; px < 5; px++) {
                for (int pz = 0; pz < 5; pz++) {
                    for (int py = 0; py < 5; py++) {
                        BlockPos cell = pwrOrigin.offset(px, py, pz);
                        if (!level.getBlockState(cell).isAir()) level.removeBlock(cell, false);
                    }
                }
            }
            // 96m. Fusion torus: the hand-built component shell converts at struct_torus_core,
            // and a powered klystron ignites the DD recipe.
            checks++;
            BlockPos fusionPos = new BlockPos(2140, 240, 2140);
            net.minecraft.world.level.block.Block componentBlock =
                org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_COMPONENT.get();
            for (org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusLayout.Cell cell
                : org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusLayout.cells()) {
                level.setBlockAndUpdate(fusionPos.offset(cell.dx(), cell.dy(), cell.dz()),
                    componentBlock.defaultBlockState().setValue(
                        org.ffp.hbm1201machine.common.reactor.fusion.FusionComponentBlock
                            .VARIANT,
                        org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusLayout
                            .variantFor(cell.value())));
            }
            level.setBlockAndUpdate(fusionPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_STRUCT.get()
                    .defaultBlockState());
            boolean fusionFormed = false;
            if (level.getBlockEntity(fusionPos)
                instanceof org.ffp.hbm1201machine.common.reactor.fusion
                    .FusionStructBlockEntity fusionCore) {
                fusionCore.scanNow();
            }
            if (level.getBlockEntity(fusionPos)
                instanceof org.ffp.hbm1201machine.common.reactor.fusion
                    .FusionTorusBlockEntity fusionTorus) {
                fusionFormed = fusionTorus.formed();
                BlockPos klystronPos = fusionPos.offset(3, 1, 0);
                level.setBlockAndUpdate(klystronPos,
                    org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_KLYSTRON.get()
                        .defaultBlockState());
                if (level.getBlockEntity(klystronPos)
                    instanceof org.ffp.hbm1201machine.common.reactor.fusion
                        .FusionKlystronBlockEntity klystron) {
                    klystron.airTank().setAmount(klystron.airTank().getCapacity());
                    klystron.getCapability(
                        net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
                        .ifPresent(energy -> energy.receiveEnergy(1_000_000_000, false));
                    fusionTorus.tank(0).setFluid(
                        com.fireflytech.core.api.fluid.FluidIds
                            .byNameOrWaterWithNamespace("deuterium", "hbm1201resource"));
                    fusionTorus.tank(0).setAmount(20);
                    for (int i = 0; i < 60; i++) {
                        // Cold perfluoromethyl has to keep flowing until the vessel cools to
                        // 123 K; then the klystron energy can ignite the plasma.
                        fusionTorus.tank(4).setAmount(fusionTorus.tank(4).getCapacity());
                        klystron.serverTick();
                        fusionTorus.serverTick();
                    }
                    boolean torusShell = level.getBlockState(
                        fusionPos.offset(0, 1, 0)).getBlock()
                        == org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_TORUS.get();
                    boolean fusionOk = fusionFormed && torusShell && fusionTorus.ignited()
                        && fusionTorus.plasmaEnergy() > 0;
                    if (!fusionOk) {
                        source.sendFailure(Component.literal(
                            "[explosion] FAIL fusion formed=" + fusionFormed
                                + " shell=" + torusShell + " ignited="
                                + fusionTorus.ignited() + " plasma="
                                + fusionTorus.plasmaEnergy()));
                        fails++;
                    }
                } else {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL fusion klystron has no block entity"));
                    fails++;
                }
                fusionTorus.deform();
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL fusion torus did not form"));
                fails++;
            }
            for (org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusLayout.Cell cell
                : org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusLayout.cells()) {
                BlockPos pos = fusionPos.offset(cell.dx(), cell.dy(), cell.dz());
                if (!level.getBlockState(pos).isAir()) level.removeBlock(pos, false);
            }
            level.removeBlock(fusionPos, false);
            level.removeBlock(fusionPos.offset(3, 1, 0), false);
            // 96n. Fusion outputs: boiler water -> superhot steam, MHDT plasma -> FE with
            // coolant, breeder neutron flux -> irradiated fluid.
            checks++;
            BlockPos boilerPos = new BlockPos(2160, 240, 2160);
            BlockPos mhdtPos = new BlockPos(2170, 240, 2160);
            BlockPos breederPos = new BlockPos(2180, 240, 2160);
            level.setBlockAndUpdate(boilerPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_BOILER.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(mhdtPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_MHDT.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(breederPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_BREEDER.get()
                    .defaultBlockState());
            boolean boilerOk = false;
            boolean mhdtOk = false;
            boolean breederOk = false;
            if (level.getBlockEntity(boilerPos)
                instanceof org.ffp.hbm1201machine.common.reactor.fusion
                    .FusionBoilerBlockEntity boiler) {
                boiler.waterTank().setAmount(1_000);
                boiler.receiveFusionPower(30_000L, 0.0D, 1.0F, 0.0F, 0.0F);
                boilerOk = boiler.steamTank().getAmount() == 100
                    && boiler.waterTank().getAmount() == 900;
            }
            if (level.getBlockEntity(mhdtPos)
                instanceof org.ffp.hbm1201machine.common.reactor.fusion
                    .FusionMhdtBlockEntity mhdt) {
                mhdt.coldTank().setAmount(1_000);
                mhdt.receiveFusionPower(10_000_000L, 0.0D, 1.0F, 0.0F, 0.0F);
                mhdt.serverTick();
                mhdtOk = mhdt.energyStored() == 13_500_000L
                    && mhdt.coldTank().getAmount() == 950
                    && mhdt.hotTank().getAmount() == 50;
            }
            if (level.getBlockEntity(breederPos)
                instanceof org.ffp.hbm1201machine.common.reactor.fusion
                    .FusionBreederBlockEntity breeder) {
                breeder.inputTank().setFluid(
                    com.fireflytech.core.api.fluid.FluidIds
                        .byNameOrWaterWithNamespace("gas", "hbm1201resource"));
                breeder.inputTank().setAmount(1_000);
                breeder.receiveFusionPower(0L, 10_001.0D, 0.0F, 0.0F, 1.0F);
                breederOk = breeder.inputTank().getAmount() == 0
                    && breeder.outputTank().getAmount() == 1_000;
            }
            if (!boilerOk || !mhdtOk || !breederOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL fusion outputs boiler=" + boilerOk + " mhdt=" + mhdtOk
                        + " breeder=" + breederOk));
                fails++;
            }
            level.removeBlock(boilerPos, false);
            level.removeBlock(mhdtPos, false);
            level.removeBlock(breederPos, false);
            // 96o. Watz: the 7x7x3 element/cooler/end shell converts at struct_watz_core and a
            // schrabidium pellet burns into heat, flux and watz mud.
            checks++;
            BlockPos watzPos = new BlockPos(2200, 240, 2200);
            for (int[] cell
                : org.ffp.hbm1201machine.common.reactor.watz.WatzStructBlockEntity
                    .layoutForTest()) {
                net.minecraft.world.level.block.Block block =
                    org.ffp.hbm1201machine.common.init.ModBlocks.WATZ_ELEMENT.get();
                if (cell[3] == 1) {
                    block = org.ffp.hbm1201machine.common.init.ModBlocks.WATZ_COOLER.get();
                } else if (cell[3] == 2) {
                    block = org.ffp.hbm1201machine.common.init.ModBlocks.WATZ_END.get();
                }
                level.setBlockAndUpdate(watzPos.offset(cell[0], cell[1], cell[2]),
                    block.defaultBlockState());
            }
            level.setBlockAndUpdate(watzPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.WATZ_STRUCT.get()
                    .defaultBlockState());
            boolean watzFormed = false;
            if (level.getBlockEntity(watzPos)
                instanceof org.ffp.hbm1201machine.common.reactor.watz
                    .WatzStructBlockEntity watzCore) {
                watzCore.scanNow();
            }
            if (level.getBlockEntity(watzPos)
                instanceof org.ffp.hbm1201machine.common.reactor.watz.WatzBlockEntity watz) {
                watzFormed = watz.formed();
                watz.setRunning(true);
                ItemStack watzPellet = new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.WATZ_PELLETS
                        .get("schrabidium").get());
                watz.inventory().setStackInSlot(0, watzPellet);
                for (int i = 0; i < 20; i++) {
                    watz.coolantTank().setAmount(watz.coolantTank().getCapacity());
                    watz.serverTick();
                }
                boolean watzOk = watzFormed && watz.heat() > 0.0D && watz.flux() > 0.0D
                    && watz.watzTank().getAmount() > 0
                    && org.ffp.hbm1201machine.common.reactor.watz.WatzPelletItem
                        .storedYield(watz.inventory().getStackInSlot(0))
                        < org.ffp.hbm1201machine.common.reactor.watz.WatzPelletType.YIELD;
                if (!watzOk) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL watz formed=" + watzFormed + " heat=" + watz.heat()
                            + " flux=" + watz.flux() + " mud="
                            + watz.watzTank().getAmount()));
                    fails++;
                }
                watz.deform();
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL watz did not form"));
                fails++;
            }
            for (int[] cell
                : org.ffp.hbm1201machine.common.reactor.watz.WatzStructBlockEntity
                    .layoutForTest()) {
                BlockPos pos = watzPos.offset(cell[0], cell[1], cell[2]);
                if (!level.getBlockState(pos).isAir()) level.removeBlock(pos, false);
            }
            level.removeBlock(watzPos, false);
            // 96p. ICF: the press turns an empty pellet + deuterium/tritium into a DT pellet, the
            // laser controller feeds the core, and a fusing pellet heats sodium and makes flux.
            checks++;
            BlockPos icfPos = new BlockPos(2220, 240, 2220);
            BlockPos icfControllerPos = icfPos.offset(-3, 0, 0);
            BlockPos icfPressPos = new BlockPos(2230, 240, 2220);
            level.setBlockAndUpdate(icfPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.ICF.get().defaultBlockState());
            level.setBlockAndUpdate(icfControllerPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.ICF_CONTROLLER.get()
                    .defaultBlockState().setValue(
                        org.ffp.hbm1201machine.common.reactor.icf.IcfControllerBlock.FACING,
                        net.minecraft.core.Direction.EAST));
            level.setBlockAndUpdate(icfPressPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.ICF_PRESS.get()
                    .defaultBlockState());
            boolean icfControllerOk = false;
            boolean icfCoreOk = false;
            boolean icfHighTierOk = false;
            boolean icfPressOk = false;
            boolean icfPressMuonOk = false;
            boolean icfPressSolidOk = false;
            boolean icfStructOk = false;
            boolean icfPortOk = false;
            boolean icfToolOk = false;
            if (level.getBlockEntity(icfPos)
                instanceof org.ffp.hbm1201machine.common.reactor.icf.IcfBlockEntity icf) {
                if (level.getBlockEntity(icfControllerPos)
                    instanceof org.ffp.hbm1201machine.common.reactor.icf
                        .IcfControllerBlockEntity controller) {
                    // Minimal valid array: 4 contiguous cells, each with an emitter, a capacitor
                    // and a turbocharger. sqrt(4)*2.5M + sqrt(4)*5M = 15M.
                    BlockPos portPos = icfControllerPos.west(2).south();
                    level.setBlockAndUpdate(portPos,
                        org.ffp.hbm1201machine.common.init.ModBlocks.ICF_LASER_PORT.get()
                            .defaultBlockState());
                    for (int i = 1; i <= 4; i++) {
                        BlockPos cell = icfControllerPos.west(i);
                        BlockPos emitter = cell.north();
                        BlockPos capacitor = emitter.north();
                        BlockPos turbo = capacitor.north();
                        level.setBlock(cell,
                            org.ffp.hbm1201machine.common.init.ModBlocks.ICF_LASER_CELL.get()
                                .defaultBlockState(), 2);
                        level.setBlock(emitter,
                            org.ffp.hbm1201machine.common.init.ModBlocks.ICF_LASER_EMITTER.get()
                                .defaultBlockState(), 2);
                        level.setBlock(capacitor,
                            org.ffp.hbm1201machine.common.init.ModBlocks.ICF_LASER_CAPACITOR.get()
                                .defaultBlockState(), 2);
                        level.setBlock(turbo,
                            org.ffp.hbm1201machine.common.init.ModBlocks.ICF_LASER_TURBO.get()
                                .defaultBlockState(), 2);
                    }
                    boolean arrayAssembled = controller.assemble();
                    controller.getCapability(
                        net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
                        .ifPresent(energy -> energy.receiveEnergy(1_000_000_000, false));
                    controller.serverTick();
                    icfControllerOk = arrayAssembled && controller.assembled()
                        && controller.cellCount() == 4 && controller.emitterCount() == 4
                        && controller.capacitorCount() == 4
                        && controller.turbochargerCount() == 4
                        && controller.maxPower() == 15_000_000L
                        && icf.laser() == 15_000_000L
                        && controller.energyStored() == 225_000_000L;
                    // Port proxy: after assembly the port is an icf_block proxy whose FE view
                    // still forwards to the controller.
                    if (level.getBlockEntity(portPos)
                        instanceof org.ffp.hbm1201machine.common.reactor.icf
                            .IcfProxyBlockEntity port) {
                        int accepted = port.getCapability(
                            net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
                            .map(storage -> storage.receiveEnergy(1_000_000, false)).orElse(0);
                        icfPortOk = accepted == 1_000_000
                            && controller.energyStored() == 226_000_000L
                            && level.getBlockState(icfControllerPos.west(1)).is(
                                org.ffp.hbm1201machine.common.init.ModBlocks.ICF_BLOCK.get());
                    }
                }
                ItemStack dtPellet = org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem
                    .setup(new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                        .ICF_PELLET.get()),
                        org.ffp.hbm1201machine.common.reactor.icf.IcfFuel.DEUTERIUM,
                        org.ffp.hbm1201machine.common.reactor.icf.IcfFuel.TRITIUM, false);
                icf.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.reactor.icf.IcfBlockEntity.SLOT_PELLET,
                    dtPellet);
                icf.sodiumTank().setAmount(10_000);
                icf.serverTick();
                icfCoreOk = icf.heat() > 0.0D && icf.sodiumHotTank().getAmount() > 0
                    && org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem
                        .depletion(icf.inventory().getStackInSlot(
                            org.ffp.hbm1201machine.common.reactor.icf.IcfBlockEntity
                                .SLOT_PELLET)) == 15_000_000L;
                // Li+O needs 150M J, above the old 1M shot; this proves the whole buffer fires.
                ItemStack highTier = org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem
                    .setup(new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                        .ICF_PELLET.get()),
                        org.ffp.hbm1201machine.common.reactor.icf.IcfFuel.LITHIUM,
                        org.ffp.hbm1201machine.common.reactor.icf.IcfFuel.OXYGEN, false);
                icf.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.reactor.icf.IcfBlockEntity.SLOT_PELLET,
                    highTier);
                icf.addLaser(240_000_000L);
                icf.serverTick();
                icfHighTierOk = org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem
                    .depletion(icf.inventory().getStackInSlot(
                        org.ffp.hbm1201machine.common.reactor.icf.IcfBlockEntity.SLOT_PELLET))
                    == 240_000_000L;
            }
            if (level.getBlockEntity(icfPressPos)
                instanceof org.ffp.hbm1201machine.common.reactor.icf
                    .IcfPressBlockEntity press) {
                press.inventory().setStackInSlot(0, new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.ICF_PELLET_EMPTY.get()));
                press.deuteriumTank().setFluid(
                    com.fireflytech.core.api.fluid.FluidIds
                        .byNameOrWaterWithNamespace("deuterium", "hbm1201resource"));
                press.deuteriumTank().setAmount(1_000);
                press.tritiumTank().setFluid(
                    com.fireflytech.core.api.fluid.FluidIds
                        .byNameOrWaterWithNamespace("tritium", "hbm1201resource"));
                press.tritiumTank().setAmount(1_000);
                press.serverTick();
                ItemStack out = press.inventory().getStackInSlot(1);
                icfPressOk = out.getItem() == org.ffp.hbm1201machine.common.init.ModItems
                    .ICF_PELLET.get()
                    && org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem.first(out)
                        == org.ffp.hbm1201machine.common.reactor.icf.IcfFuel.DEUTERIUM
                    && org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem.second(out)
                        == org.ffp.hbm1201machine.common.reactor.icf.IcfFuel.TRITIUM;

                // Muon capsule: 16 charges, the next pellet is marked muon, empty capsule out.
                press.inventory().setStackInSlot(1, ItemStack.EMPTY);
                press.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.reactor.icf.IcfPressBlockEntity.SLOT_MUON,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                        .PARTICLE_MUON.get()));
                press.serverTick();
                press.inventory().setStackInSlot(0, new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.ICF_PELLET_EMPTY.get()));
                press.deuteriumTank().setFluid(
                    com.fireflytech.core.api.fluid.FluidIds
                        .byNameOrWaterWithNamespace("deuterium", "hbm1201resource"));
                press.deuteriumTank().setAmount(1_000);
                press.tritiumTank().setFluid(
                    com.fireflytech.core.api.fluid.FluidIds
                        .byNameOrWaterWithNamespace("tritium", "hbm1201resource"));
                press.tritiumTank().setAmount(1_000);
                press.serverTick();
                ItemStack muonOut = press.inventory().getStackInSlot(1);
                icfPressMuonOk = press.muon() == 15
                    && org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem.muon(muonOut)
                    && press.inventory().getStackInSlot(
                        org.ffp.hbm1201machine.common.reactor.icf.IcfPressBlockEntity
                            .SLOT_MUON_EMPTY).getItem()
                        == org.ffp.hbm1201machine.common.init.ModItems.PARTICLE_EMPTY.get();

                // Solid fuel: lithium ingot + 1,000 mB oxygen.
                press.inventory().setStackInSlot(1, ItemStack.EMPTY);
                press.inventory().setStackInSlot(0, new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.ICF_PELLET_EMPTY.get()));
                press.deuteriumTank().setAmount(0);
                press.tritiumTank().setFluid(
                    com.fireflytech.core.api.fluid.FluidIds
                        .byNameOrWaterWithNamespace("oxygen", "hbm1201resource"));
                press.tritiumTank().setAmount(1_000);
                net.minecraft.world.item.Item lithium =
                    net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                        new net.minecraft.resources.ResourceLocation("hbm1201resource", "lithium"));
                press.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.reactor.icf.IcfPressBlockEntity.SLOT_FUEL_A,
                    new ItemStack(lithium));
                press.serverTick();
                ItemStack solidOut = press.inventory().getStackInSlot(1);
                icfPressSolidOk = solidOut.getItem() == org.ffp.hbm1201machine.common.init
                    .ModItems.ICF_PELLET.get()
                    && org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem.first(solidOut)
                        == org.ffp.hbm1201machine.common.reactor.icf.IcfFuel.LITHIUM
                    && org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem.second(solidOut)
                        == org.ffp.hbm1201machine.common.reactor.icf.IcfFuel.OXYGEN;
            }
            // ICF structure: the 17x7x5 chamber is rejected while incomplete and turns the
            // struct block into the core once the walls are complete and the interior is clear.
            BlockPos icfStructPos = new BlockPos(2260, 240, 2260);
            level.setBlockAndUpdate(icfStructPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.ICF_STRUCT.get()
                    .defaultBlockState().setValue(
                        org.ffp.hbm1201machine.common.reactor.icf.IcfStructBlock.FACING,
                        net.minecraft.core.Direction.EAST));
            if (level.getBlockEntity(icfStructPos)
                instanceof org.ffp.hbm1201machine.common.reactor.icf
                    .IcfStructBlockEntity struct) {
                boolean partialRejected = !struct.assemble();
                for (int depth = 0; depth < 17; depth++) {
                    for (int side = -2; side <= 2; side++) {
                        for (int height = -3; height <= 3; height++) {
                            BlockPos pos = icfStructPos.west(depth).south(side).above(height);
                            boolean wall = depth == 0 || depth == 16
                                || Math.abs(side) == 2 || Math.abs(height) == 3;
                            if (wall) {
                                if (depth == 0 && side == 0 && height == 0) continue;
                                level.setBlock(pos,
                                    org.ffp.hbm1201machine.common.init.ModBlocks.ICF_COMPONENT
                                        .get().defaultBlockState(), 2);
                            } else {
                                level.removeBlock(pos, false);
                            }
                        }
                    }
                }
                boolean assembled = struct.assemble();
                boolean filled = level.getBlockState(icfStructPos.west(1)).is(
                    org.ffp.hbm1201machine.common.init.ModBlocks.ICF_FILL.get())
                    && level.getBlockState(icfStructPos.south(2)).is(
                    org.ffp.hbm1201machine.common.init.ModBlocks.ICF_FILL.get())
                    && level.getBlockEntity(icfStructPos)
                    instanceof org.ffp.hbm1201machine.common.reactor.icf
                        .IcfBlockEntity chamberCore && chamberCore.hasChamber();
                icfStructOk = partialRejected && assembled && filled
                    && level.getBlockState(icfStructPos).is(
                        org.ffp.hbm1201machine.common.init.ModBlocks.ICF.get());
                // Removing the core restores the hollow shell; then clear the whole volume.
                level.removeBlock(icfStructPos, false);
                for (int depth = 0; depth < 17; depth++) {
                    for (int side = -2; side <= 2; side++) {
                        for (int height = -3; height <= 3; height++) {
                            level.removeBlock(
                                icfStructPos.west(depth).south(side).above(height), false);
                        }
                    }
                }
            }
            // Conversion tools: blowtorch welds a vessel, rivet gun bolts a structure element.
            BlockPos toolPos = new BlockPos(2262, 240, 2260);
            level.setBlockAndUpdate(toolPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.ICF_COMPONENT_VESSEL.get()
                    .defaultBlockState());
            if (org.ffp.hbm1201machine.common.init.ModItems.BLOWTORCH.get()
                instanceof org.ffp.hbm1201machine.common.item.IcfConversionToolItem torch) {
                torch.convert(level, toolPos);
            }
            BlockPos toolPos2 = toolPos.east();
            level.setBlockAndUpdate(toolPos2,
                org.ffp.hbm1201machine.common.init.ModBlocks.ICF_COMPONENT_STRUCTURE.get()
                    .defaultBlockState());
            if (org.ffp.hbm1201machine.common.init.ModItems.BOLTGUN.get()
                instanceof org.ffp.hbm1201machine.common.item.IcfConversionToolItem gun) {
                gun.convert(level, toolPos2);
            }
            icfToolOk = level.getBlockState(toolPos).is(
                org.ffp.hbm1201machine.common.init.ModBlocks.ICF_COMPONENT_VESSEL_WELDED.get())
                && level.getBlockState(toolPos2).is(
                org.ffp.hbm1201machine.common.init.ModBlocks.ICF_COMPONENT_STRUCTURE_BOLTED.get());
            level.removeBlock(toolPos, false);
            level.removeBlock(toolPos2, false);
            if (!icfControllerOk || !icfCoreOk || !icfHighTierOk || !icfPressOk
                || !icfPressMuonOk || !icfPressSolidOk || !icfStructOk || !icfPortOk
                || !icfToolOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL icf controller=" + icfControllerOk + " core="
                        + icfCoreOk + " highTier=" + icfHighTierOk + " press=" + icfPressOk
                        + " muon=" + icfPressMuonOk + " solid=" + icfPressSolidOk
                        + " struct=" + icfStructOk + " port=" + icfPortOk
                        + " tools=" + icfToolOk));
                fails++;
            }
            level.removeBlock(icfPos, false);
            level.removeBlock(icfControllerPos, false);
            for (int i = 1; i <= 4; i++) {
                BlockPos cell = icfControllerPos.west(i);
                level.removeBlock(cell, false);
                level.removeBlock(cell.north(), false);
                level.removeBlock(cell.north().north(), false);
                level.removeBlock(cell.north().north().north(), false);
            }
            level.removeBlock(icfControllerPos.west(2).south(), false);
            level.removeBlock(icfPressPos, false);
            // 96q. DFC: emitter laser heats the core, injector feeds D/T, stabilizer sets the
            // field and wears the lens, receiver turns laser joules into FE.
            checks++;
            BlockPos dfcCorePos = new BlockPos(2240, 240, 2240);
            BlockPos dfcEmitterPos = dfcCorePos.offset(-3, 0, 0);
            BlockPos dfcInjectorPos = dfcCorePos.offset(0, 0, -3);
            BlockPos dfcStabilizerPos = dfcCorePos.offset(0, 0, 3);
            BlockPos dfcReceiverPos = dfcCorePos.offset(3, 0, 0);
            level.setBlockAndUpdate(dfcCorePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.DFC_CORE.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(dfcEmitterPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.DFC_EMITTER.get()
                    .defaultBlockState().setValue(
                        org.ffp.hbm1201machine.common.reactor.dfc.DfcEmitterBlock.FACING,
                        net.minecraft.core.Direction.EAST));
            level.setBlockAndUpdate(dfcInjectorPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.DFC_INJECTOR.get()
                    .defaultBlockState().setValue(
                        org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock.FACING,
                        net.minecraft.core.Direction.SOUTH));
            level.setBlockAndUpdate(dfcStabilizerPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.DFC_STABILIZER.get()
                    .defaultBlockState().setValue(
                        org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock.FACING,
                        net.minecraft.core.Direction.NORTH));
            level.setBlockAndUpdate(dfcReceiverPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.DFC_RECEIVER.get()
                    .defaultBlockState().setValue(
                        org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock.FACING,
                        net.minecraft.core.Direction.WEST));
            boolean dfcEmitterOk = false;
            boolean dfcInjectorOk = false;
            boolean dfcStabilizerOk = false;
            boolean dfcReceiverOk = false;
            boolean dfcBurnOk = false;
            boolean dfcWrongSideOk = false;
            if (level.getBlockEntity(dfcCorePos)
                instanceof org.ffp.hbm1201machine.common.reactor.dfc
                    .DfcCoreBlockEntity dfcCore) {
                dfcCore.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.reactor.dfc.DfcCoreBlockEntity.SLOT_CORE,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems.AMS_CORES
                        .get("sing").get()));
                dfcCore.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.reactor.dfc.DfcCoreBlockEntity
                        .SLOT_CATALYST_LEFT,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems.AMS_CATALYSTS
                        .get("iron").get()));
                dfcCore.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.reactor.dfc.DfcCoreBlockEntity
                        .SLOT_CATALYST_RIGHT,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems.AMS_CATALYSTS
                        .get("beryllium").get()));
                if (level.getBlockEntity(dfcInjectorPos)
                    instanceof org.ffp.hbm1201machine.common.reactor.dfc
                        .DfcPartBlockEntity injector) {
                    injector.firstTank().setFluid(
                        com.fireflytech.core.api.fluid.FluidIds
                            .byNameOrWaterWithNamespace("deuterium", "hbm1201resource"));
                    injector.firstTank().setAmount(1_000);
                    injector.secondTank().setFluid(
                        com.fireflytech.core.api.fluid.FluidIds
                            .byNameOrWaterWithNamespace("tritium", "hbm1201resource"));
                    injector.secondTank().setAmount(1_000);
                    injector.serverTick();
                    dfcInjectorOk = dfcCore.deuteriumTank().getAmount() == 1_000
                        && dfcCore.tritiumTank().getAmount() == 1_000;
                }
                if (level.getBlockEntity(dfcEmitterPos)
                    instanceof org.ffp.hbm1201machine.common.reactor.dfc
                        .DfcEmitterBlockEntity emitter) {
                    emitter.getCapability(
                        net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
                        .ifPresent(energy -> energy.receiveEnergy(1_000_000_000, false));
                    emitter.cryogelTank().setAmount(64_000);
                    emitter.serverTick();
                    dfcEmitterOk = dfcCore.heat() == 1
                        && dfcCore.deuteriumTank().getAmount() == 990
                        && dfcCore.tritiumTank().getAmount() == 990;
                }
                if (level.getBlockEntity(dfcReceiverPos)
                    instanceof org.ffp.hbm1201machine.common.reactor.dfc
                        .DfcPartBlockEntity receiver) {
                    receiver.firstTank().setAmount(100);
                    receiver.serverTick();
                    // 9,500 J * 500 (sing) * 1.5 (D) * 1.7 (T) = 12,112,500 J, then *5,000 FE.
                    dfcReceiverOk = receiver.power() == 60_562_500_000L
                        && receiver.energyStored() == 60_562_500_000L
                        && receiver.firstTank().getAmount() == 80;
                }
                // Negative: without an AMS core the beam must pass through unchanged and the fuel
                // must not be consumed.
                dfcCore.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.reactor.dfc.DfcCoreBlockEntity.SLOT_CORE,
                    ItemStack.EMPTY);
                dfcBurnOk = dfcCore.burn(9_500L) == 9_500L
                    && dfcCore.deuteriumTank().getAmount() == 990
                    && dfcCore.tritiumTank().getAmount() == 990;
                // Wrong-side receiver: a beam entering any face except the front destroys it.
                level.removeBlock(dfcReceiverPos, false);
                BlockPos dfcWrongPos = dfcCorePos.offset(6, 0, 0);
                level.setBlockAndUpdate(dfcWrongPos,
                    org.ffp.hbm1201machine.common.init.ModBlocks.DFC_RECEIVER.get()
                        .defaultBlockState().setValue(
                            org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlock.FACING,
                            net.minecraft.core.Direction.EAST));
                if (level.getBlockEntity(dfcEmitterPos)
                    instanceof org.ffp.hbm1201machine.common.reactor.dfc
                        .DfcEmitterBlockEntity emitterAgain) {
                    emitterAgain.serverTick();
                    dfcWrongSideOk = level.getBlockState(dfcWrongPos).isAir();
                }
                level.removeBlock(dfcWrongPos, false);
                if (level.getBlockEntity(dfcStabilizerPos)
                    instanceof org.ffp.hbm1201machine.common.reactor.dfc
                        .DfcPartBlockEntity stabilizer) {
                    stabilizer.getCapability(
                        net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
                        .ifPresent(energy -> energy.receiveEnergy(1_000_000_000, false));
                    ItemStack lens = new ItemStack(
                        org.ffp.hbm1201machine.common.init.ModItems.AMS_LENS.get());
                    stabilizer.inventory().setStackInSlot(0, lens);
                    stabilizer.serverTick();
                    dfcStabilizerOk = dfcCore.field() == 50
                        && org.ffp.hbm1201machine.common.reactor.dfc.AmsLensItem
                            .damage(stabilizer.inventory().getStackInSlot(0)) == 50;
                }
            }
            if (!dfcEmitterOk || !dfcInjectorOk || !dfcStabilizerOk || !dfcReceiverOk
                || !dfcBurnOk || !dfcWrongSideOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL dfc emitter=" + dfcEmitterOk + " injector="
                        + dfcInjectorOk + " stabilizer=" + dfcStabilizerOk + " receiver="
                        + dfcReceiverOk + " burn=" + dfcBurnOk + " wrongSide="
                        + dfcWrongSideOk));
                fails++;
            }
            level.removeBlock(dfcCorePos, false);
            level.removeBlock(dfcEmitterPos, false);
            level.removeBlock(dfcInjectorPos, false);
            level.removeBlock(dfcStabilizerPos, false);
            level.removeBlock(dfcReceiverPos, false);
            // 96r. Legacy markers: the Chicago Pile blocks/rods and the PWR items are registered
            // and flagged as legacy content for the creative tab.
            checks++;
            boolean legacyGraphite = org.ffp.hbm1201machine.common.init.ModItems.GRAPHITE_BLOCKS
                .size() == 9
                && org.ffp.hbm1201machine.common.init.ModItems.PILE_RODS.size() == 7
                && org.ffp.hbm1201machine.common.init.ModItems.GRAPHITE_BLOCKS.values().stream()
                    .allMatch(item -> item.get() != null)
                && org.ffp.hbm1201machine.common.init.ModItems.PILE_RODS.values().stream()
                    .allMatch(item -> item.get() != null);
            boolean legacyPwr = org.ffp.hbm1201machine.common.init.ModItems.PWR_CONTROLLER.get()
                instanceof org.ffp.hbm1201machine.common.item.LegacyBlockItem
                && org.ffp.hbm1201machine.common.init.ModItems.PWR_FUELS.size() == 15;
            if (!legacyGraphite || !legacyPwr) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL legacy graphite=" + legacyGraphite + " pwr=" + legacyPwr));
                fails++;
            }
            // 97. Storage drum: a short-lived Pu-239 waste (class 3) decays into the depleted
            // variant and adds 250 mB waste fluid + 1,000 mB waste gas.
            checks++;
            BlockPos drumPos = new BlockPos(1960, 240, 1960);
            level.setBlockAndUpdate(drumPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("machine_storage_drum").get().defaultBlockState());
            if (level.getBlockEntity(drumPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity drumBe
                && drumBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.StorageDrumBehavior
                        drum) {
                ItemStack waste = new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                    .NUCLEAR_WASTE_SHORT.get());
                CompoundTag wasteTag = new CompoundTag();
                wasteTag.putInt("WasteClass", 3);
                waste.setTag(wasteTag);
                drum.inventory().setStackInSlot(0, waste);
                boolean decayed = drum.decayNow(level, 0);
                ItemStack result = drum.inventory().getStackInSlot(0);
                boolean depleted = result.getItem()
                    == org.ffp.hbm1201machine.common.init.ModItems
                        .NUCLEAR_WASTE_SHORT_DEPLETED.get();
                if (!decayed || !depleted || drum.liquidTank().getAmount() != 250
                    || drum.gasTank().getAmount() != 1_000) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL storage drum decayed=" + decayed
                            + " depleted=" + depleted
                            + " liquid=" + drum.liquidTank().getAmount()
                            + " gas=" + drum.gasTank().getAmount()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL storage drum has no behavior"));
                fails++;
            }
            // 98. Fluid topology (分析/536 P0): a pipe registers once in the dimension-wide
            // untyped graph instead of once per source fluid.
            checks++;
            BlockPos topoSource = new BlockPos(1970, 240, 1970);
            BlockPos topoPipe = topoSource.east();
            level.setBlockAndUpdate(topoSource,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("barrel_iron").get().defaultBlockState());
            level.setBlockAndUpdate(topoPipe,
                org.ffp.hbm1201machine.common.init.ModBlocks.FLUID_PIPE.get()
                    .defaultBlockState());
            if (level.getBlockEntity(topoPipe)
                instanceof org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity topoBe) {
                topoBe.onLoad();
            }
            com.fireflytech.core.common.network.nodes.NodeGraph topoGraph =
                com.fireflytech.core.common.network.nodes.NetworkRegistry.instance()
                    .fluidTopologyIfPresent(level.dimension());
            long topoKeys = com.fireflytech.core.common.network.nodes.NetworkRegistry.instance()
                .networks(level.dimension()).keySet().stream()
                .filter(key -> key.kind()
                    == com.fireflytech.core.api.network.NodeKind.FLUID_TOPOLOGY)
                .count();
            if (topoGraph == null || !topoGraph.isRegistered(topoPipe)
                || topoKeys != 1
                || topoGraph.nodes().get(topoPipe) == null
                || !topoGraph.nodes().get(topoPipe).conduit()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL fluid topology graph=" + (topoGraph != null)
                        + " pipe=" + (topoGraph != null && topoGraph.isRegistered(topoPipe))
                        + " keys=" + topoKeys));
                fails++;
            }
            // 99. The topology actually settles: an output barrel feeds an input barrel through
            // a single untyped pipe. This is the end-to-end replacement for the old per-fluid
            // registration path.
            checks++;
            BlockPos flowSource = new BlockPos(1974, 240, 1970);
            BlockPos flowPipe = flowSource.east();
            BlockPos flowSink = flowPipe.east();
            level.setBlockAndUpdate(flowSource,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("barrel_iron").get().defaultBlockState());
            level.setBlockAndUpdate(flowPipe,
                org.ffp.hbm1201machine.common.init.ModBlocks.FLUID_PIPE.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(flowSink,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("barrel_iron").get().defaultBlockState());
            if (level.getBlockEntity(flowSource)
                    instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity flowSrcBe
                && flowSrcBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.BarrelBehavior
                        flowSrc
                && level.getBlockEntity(flowPipe)
                    instanceof org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity flowPipeBe
                && level.getBlockEntity(flowSink)
                    instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity flowSinkBe
                && flowSinkBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.BarrelBehavior
                        flowSinkBarrel) {
                flowSrc.setMode(2); // output only
                flowSinkBarrel.setMode(0); // input only
                flowSrc.tank().setFluid(net.minecraft.world.level.material.Fluids.WATER);
                flowSrc.tank().setAmount(500);
                flowSinkBarrel.tank().setFluid(null);
                flowSinkBarrel.tank().setAmount(0);
                flowSrcBe.onLoad();
                flowPipeBe.onLoad();
                flowSinkBe.onLoad();
                for (int i = 0; i < 10 && flowSinkBarrel.tank().getAmount() < 500; i++) {
                    com.fireflytech.core.common.network.nodes.FluidNet.settle(level);
                }
                if (flowSinkBarrel.tank().getAmount() != 500
                    || flowSrc.tank().getAmount() != 0
                    || flowSinkBarrel.tank().getFluid()
                        != net.minecraft.world.level.material.Fluids.WATER) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL fluid topology flow source="
                            + flowSrc.tank().getAmount() + " sink="
                            + flowSinkBarrel.tank().getAmount() + " sinkFluid="
                            + flowSinkBarrel.tank().getFluid()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL fluid topology flow: barrels/pipe missing"));
                fails++;
            }
            // 100. Per-face configuration on a barrel (分析/536 P2): OFF exposes no capability,
            // IN rejects drain, OUT rejects fill. This is the single storage the configurator and
            // both panels write.
            checks++;
            BlockPos faceBarrelPos = new BlockPos(1980, 240, 1980);
            level.setBlockAndUpdate(faceBarrelPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("barrel_iron").get().defaultBlockState());
            if (level.getBlockEntity(faceBarrelPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity faceBe
                && faceBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.BarrelBehavior) {
                BlockPos zero = BlockPos.ZERO;
                net.minecraft.core.Direction faceNorth = net.minecraft.core.Direction.NORTH;
                net.minecraft.core.Direction faceSouth = net.minecraft.core.Direction.SOUTH;
                net.minecraft.core.Direction faceWest = net.minecraft.core.Direction.WEST;
                faceBe.setFaceMode(zero, faceNorth,
                    com.fireflytech.core.api.machine.MachineCapability.FLUID,
                    com.fireflytech.core.api.machine.MachineIoMode.NONE);
                faceBe.setFaceMode(zero, faceSouth,
                    com.fireflytech.core.api.machine.MachineCapability.FLUID,
                    com.fireflytech.core.api.machine.MachineIoMode.IN);
                faceBe.setFaceMode(zero, faceWest,
                    com.fireflytech.core.api.machine.MachineCapability.FLUID,
                    com.fireflytech.core.api.machine.MachineIoMode.OUT);
                boolean northClosed = !faceBe.getCapability(
                    net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,
                    faceNorth).isPresent();
                net.minecraftforge.fluids.capability.IFluidHandler southHandler =
                    faceBe.getCapability(
                        net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,
                        faceSouth).orElse(null);
                net.minecraftforge.fluids.capability.IFluidHandler westHandler =
                    faceBe.getCapability(
                        net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,
                        faceWest).orElse(null);
                net.minecraftforge.fluids.FluidStack water =
                    new net.minecraftforge.fluids.FluidStack(
                        net.minecraft.world.level.material.Fluids.WATER, 400);
                int southFill = southHandler == null ? -1
                    : southHandler.fill(water,
                        net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                int southDrain = southHandler == null ? -1
                    : southHandler.drain(1,
                        net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE)
                        .getAmount();
                int westFill = westHandler == null ? -1
                    : westHandler.fill(water,
                        net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE);
                int westDrain = westHandler == null ? -1
                    : westHandler.drain(400,
                        net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)
                        .getAmount();
                if (!northClosed || southFill != 400 || southDrain != 0
                    || westFill != 0 || westDrain != 400) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL face modes northClosed=" + northClosed
                            + " south=" + southFill + "/" + southDrain
                            + " west=" + westFill + "/" + westDrain));
                    fails++;
                }
                // 101. The pipe joint uses the same predicate: closing the face must drop it.
                checks++;
                BlockPos jointBarrelPos = new BlockPos(1984, 240, 1980);
                BlockPos jointPipePos = jointBarrelPos.north();
                level.setBlockAndUpdate(jointBarrelPos,
                    org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                        .get("barrel_iron").get().defaultBlockState());
                level.setBlockAndUpdate(jointPipePos,
                    org.ffp.hbm1201machine.common.init.ModBlocks.FLUID_PIPE.get()
                        .defaultBlockState());
                if (level.getBlockEntity(jointBarrelPos)
                    instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity
                        jointBe) {
                    BlockPos zeroJoint = BlockPos.ZERO;
                    jointBe.setFaceMode(zeroJoint, faceNorth,
                        com.fireflytech.core.api.machine.MachineCapability.FLUID,
                        com.fireflytech.core.api.machine.MachineIoMode.BOTH);
                    boolean jointOpen =
                        org.ffp.hbm1201machine.common.block.FluidPipeConnectivity.canConnect(
                            level, jointPipePos, faceSouth);
                    jointBe.setFaceMode(zeroJoint, faceNorth,
                        com.fireflytech.core.api.machine.MachineCapability.FLUID,
                        com.fireflytech.core.api.machine.MachineIoMode.NONE);
                    boolean jointClosed =
                        org.ffp.hbm1201machine.common.block.FluidPipeConnectivity.canConnect(
                            level, jointPipePos, faceSouth);
                    jointBe.setFaceMode(zeroJoint, faceNorth,
                        com.fireflytech.core.api.machine.MachineCapability.FLUID,
                        com.fireflytech.core.api.machine.MachineIoMode.BOTH);
                    boolean jointRestored =
                        org.ffp.hbm1201machine.common.block.FluidPipeConnectivity.canConnect(
                            level, jointPipePos, faceSouth);
                    if (!jointOpen || jointClosed || !jointRestored) {
                        source.sendFailure(Component.literal(
                            "[explosion] FAIL face joint open=" + jointOpen
                                + " closed=" + jointClosed + " restored=" + jointRestored));
                        fails++;
                    }
                } else {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL face joint: barrel missing"));
                    fails++;
                }
                // 102. Face config persistence + the unified panel's click path.
                checks++;
                com.fireflytech.core.api.machine.MachineFaceConfig savedConfig =
                    new com.fireflytech.core.api.machine.MachineFaceConfig();
                savedConfig.set(zero, faceNorth,
                    com.fireflytech.core.api.machine.MachineCapability.FLUID,
                    com.fireflytech.core.api.machine.MachineIoMode.NONE);
                savedConfig.set(zero, faceSouth,
                    com.fireflytech.core.api.machine.MachineCapability.FLUID,
                    com.fireflytech.core.api.machine.MachineIoMode.IN);
                CompoundTag faceTag = new CompoundTag();
                savedConfig.save(faceTag);
                com.fireflytech.core.api.machine.MachineFaceConfig loaded =
                    new com.fireflytech.core.api.machine.MachineFaceConfig();
                loaded.load(faceTag);
                boolean persisted = loaded.mode(zero, faceNorth,
                        com.fireflytech.core.api.machine.MachineCapability.FLUID)
                        == com.fireflytech.core.api.machine.MachineIoMode.NONE
                    && loaded.mode(zero, faceSouth,
                        com.fireflytech.core.api.machine.MachineCapability.FLUID)
                        == com.fireflytech.core.api.machine.MachineIoMode.IN;
                faceBe.clearFaceModes(zero, null);
                int modeBefore = faceBe.faceMode(zero, faceNorth,
                    com.fireflytech.core.api.machine.MachineCapability.FLUID).ordinal();
                boolean clicked =
                    org.ffp.hbm1201machine.common.menu.MachineFaceConfigMenu.applyClick(
                        faceBe, zero, 2 * org.ffp.hbm1201machine.common.menu
                            .MachineFaceConfigMenu.CAPS + 1);
                int modeAfter = faceBe.faceMode(zero, faceNorth,
                    com.fireflytech.core.api.machine.MachineCapability.FLUID).ordinal();
                boolean cycled = clicked && modeAfter == (modeBefore + 1) % 4;
                if (!persisted || !cycled) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL face config persisted=" + persisted
                            + " clicked=" + clicked + " before=" + modeBefore
                            + " after=" + modeAfter));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL face modes: barrel missing"));
                fails++;
            }
            // 103. Per-face fluid filter (分析/536 P2b): water-only on one face, lava rejected,
            // water accepted; draining is not restricted by the filter.
            checks++;
            BlockPos filterPos = new BlockPos(1988, 240, 1980);
            level.setBlockAndUpdate(filterPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("barrel_iron").get().defaultBlockState());
            if (level.getBlockEntity(filterPos)
                instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity filterBe) {
                com.fireflytech.core.api.machine.MachineFaceConfig faceCfg =
                    filterBe.faceConfig();
                net.minecraft.resources.ResourceLocation waterId =
                    net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(
                        net.minecraft.world.level.material.Fluids.WATER);
                // Open the face so the filter, not the barrel's default INPUT mode, is tested.
                faceCfg.set(BlockPos.ZERO, net.minecraft.core.Direction.SOUTH,
                    com.fireflytech.core.api.machine.MachineCapability.FLUID,
                    com.fireflytech.core.api.machine.MachineIoMode.BOTH);
                faceCfg.setFluidFilter(BlockPos.ZERO,
                    net.minecraft.core.Direction.SOUTH,
                    com.fireflytech.core.api.fluid.FluidFilter.ofFluid(waterId, false));
                filterBe.onPortConfigChanged();
                net.minecraftforge.fluids.capability.IFluidHandler filtered =
                    filterBe.getCapability(
                        net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,
                        net.minecraft.core.Direction.SOUTH).orElse(null);
                int lavaIn = filtered == null ? -1 : filtered.fill(
                    new net.minecraftforge.fluids.FluidStack(
                        net.minecraft.world.level.material.Fluids.LAVA, 100),
                    net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                int waterIn = filtered == null ? -1 : filtered.fill(
                    new net.minecraftforge.fluids.FluidStack(
                        net.minecraft.world.level.material.Fluids.WATER, 100),
                    net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                int drainable = filtered == null ? -1 : filtered.drain(50,
                    net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE)
                    .getAmount();
                if (lavaIn != 0 || waterIn != 100 || drainable != 50) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL face filter lava=" + lavaIn + " water=" + waterIn
                            + " drain=" + drainable));
                    fails++;
                }
                // 104. Per-face pressure window: 1..1 exposes no layer on a pressure-0 tank;
                // 0..0 exposes only layer 0.
                checks++;
                faceCfg.setPressureRange(BlockPos.ZERO, net.minecraft.core.Direction.WEST, 1, 1);
                filterBe.onPortConfigChanged();
                net.minecraftforge.fluids.capability.IFluidHandler pressureHandler =
                    filterBe.getCapability(
                        net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,
                        net.minecraft.core.Direction.WEST).orElse(null);
                boolean windowBlocked = pressureHandler
                    instanceof com.fireflytech.core.api.fluid.HbmFluidStorage storage
                    && storage.pressureMask() == 0
                    && storage.viewAtPressure(0) == null;
                faceCfg.setPressureRange(BlockPos.ZERO, net.minecraft.core.Direction.WEST, 0, 0);
                filterBe.onPortConfigChanged();
                net.minecraftforge.fluids.capability.IFluidHandler pressure0 =
                    filterBe.getCapability(
                        net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,
                        net.minecraft.core.Direction.WEST).orElse(null);
                boolean layer0 = pressure0
                    instanceof com.fireflytech.core.api.fluid.HbmFluidStorage storage
                    && storage.acceptsPressure(0) && !storage.acceptsPressure(1)
                    && storage.pressureMask() == 1;
                if (!windowBlocked || !layer0) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL face pressure blocked=" + windowBlocked
                            + " layer0=" + layer0));
                    fails++;
                }
                // 105. Filter + pressure survive the MachineFaceConfig NBT round-trip.
                checks++;
                int[] rangeBefore = faceCfg.pressureRange(BlockPos.ZERO,
                    net.minecraft.core.Direction.WEST);
                CompoundTag rulesTag = new CompoundTag();
                faceCfg.save(rulesTag);
                com.fireflytech.core.api.machine.MachineFaceConfig restoredCfg =
                    new com.fireflytech.core.api.machine.MachineFaceConfig();
                restoredCfg.load(rulesTag);
                net.minecraft.resources.ResourceLocation restoredId = restoredCfg.fluidFilter(
                    BlockPos.ZERO, net.minecraft.core.Direction.SOUTH) == null ? null
                    : restoredCfg.fluidFilter(BlockPos.ZERO,
                        net.minecraft.core.Direction.SOUTH).id();
                int[] rangeAfter = restoredCfg.pressureRange(BlockPos.ZERO,
                    net.minecraft.core.Direction.WEST);
                boolean rulesPersist = waterId.equals(restoredId)
                    && rangeBefore != null && rangeAfter != null
                    && rangeBefore[0] == rangeAfter[0] && rangeBefore[1] == rangeAfter[1];
                if (!rulesPersist) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL face rules persist filter=" + restoredId
                            + " range=" + java.util.Arrays.toString(rangeAfter)));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL face filter: barrel missing"));
                fails++;
            }
            // 106. Pipe per-face toggle (分析/536 P3): closing the east arm must split the
            // topology component and block the transfer; reopening restores it.
            checks++;
            BlockPos pipeSrcPos = new BlockPos(2000, 240, 2000);
            BlockPos pipePos = new BlockPos(2001, 240, 2000);
            BlockPos pipeSinkPos = new BlockPos(2002, 240, 2000);
            level.setBlockAndUpdate(pipeSrcPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("barrel_iron").get().defaultBlockState());
            level.setBlockAndUpdate(pipePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.FLUID_PIPE.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(pipeSinkPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES
                    .get("barrel_iron").get().defaultBlockState());
            if (level.getBlockEntity(pipeSrcPos)
                    instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity pipeSrcBe
                && level.getBlockEntity(pipePos)
                    instanceof org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity pipeBe
                && level.getBlockEntity(pipeSinkPos)
                    instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity pipeSinkBe
                && pipeSrcBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.BarrelBehavior
                        pipeSrcBarrel
                && pipeSinkBe.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.BarrelBehavior
                        pipeSinkBarrel) {
                pipeSrcBarrel.setMode(2);
                pipeSinkBarrel.setMode(0);
                pipeSrcBarrel.tank().setFluid(net.minecraft.world.level.material.Fluids.WATER);
                pipeSrcBarrel.tank().setAmount(500);
                pipeSinkBarrel.tank().setFluid(null);
                pipeSinkBarrel.tank().setAmount(0);
                pipeSrcBe.onLoad();
                pipeBe.onLoad();
                pipeSinkBe.onLoad();
                pipeBe.setSideOpen(net.minecraft.core.Direction.EAST, false);
                for (int i = 0; i < 4; i++) {
                    com.fireflytech.core.common.network.nodes.FluidNet.settle(level);
                }
                boolean blocked = pipeSinkBarrel.tank().getAmount() == 0
                    && !org.ffp.hbm1201machine.common.block.FluidPipeConnectivity.canConnect(
                        level, pipePos, net.minecraft.core.Direction.EAST)
                    && !level.getBlockState(pipePos).getValue(
                        org.ffp.hbm1201machine.common.block.FluidPipeBlock.EAST)
                    && com.fireflytech.core.common.network.nodes.NetworkRegistry.instance()
                        .fluidTopologyIfPresent(level.dimension()).nodes().get(pipePos)
                        .blocks(net.minecraft.core.Direction.EAST);
                pipeBe.setSideOpen(net.minecraft.core.Direction.EAST, true);
                for (int i = 0; i < 4 && pipeSinkBarrel.tank().getAmount() < 500; i++) {
                    com.fireflytech.core.common.network.nodes.FluidNet.settle(level);
                }
                boolean pipeRestored = pipeSinkBarrel.tank().getAmount() == 500
                    && pipeSrcBarrel.tank().getAmount() == 0
                    && org.ffp.hbm1201machine.common.block.FluidPipeConnectivity.canConnect(
                        level, pipePos, net.minecraft.core.Direction.EAST);
                if (!blocked || !pipeRestored) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL pipe side blocked=" + blocked
                            + " restored=" + pipeRestored + " sink="
                            + pipeSinkBarrel.tank().getAmount()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL pipe side: pipe/barrels missing"));
                fails++;
            }
            // 107. P4 cleanup: no first-party legacy per-fluid graphs remain; every fluid graph
            // in the dimension is the single untyped topology.
            checks++;
            // Legacy per-fluid graphs are the only keys that carry a non-null fluid; the untyped
            // topology and the other domains carry null.
            long legacyFluidGraphs = com.fireflytech.core.common.network.nodes.NetworkRegistry
                .instance().networks(level.dimension()).keySet().stream()
                .filter(key -> key.fluid() != null)
                .count();
            if (legacyFluidGraphs != 0) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL legacy per-fluid graphs=" + legacyFluidGraphs));
                fails++;
            }
            // 108. Legacy UF6/PUF6 tanks occupy one cell in the floor plan but the model is two
            // blocks tall, so the collision/selection shape must reach y=2.
            checks++;
            BlockPos tankPos = new BlockPos(1990, 240, 1990);
            level.setBlockAndUpdate(tankPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.UF6_TANK.get().defaultBlockState());
            double tankTop = level.getBlockState(tankPos)
                .getCollisionShape(level, tankPos)
                .max(net.minecraft.core.Direction.Axis.Y);
            if (Math.abs(tankTop - 2.0D) > 1.0E-6D) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL uf6 tank collision height=" + tankTop));
                fails++;
            }
            // 109. FEL real-placement path: SILEX master on the same floor as the FEL. The beam
            // (y+1) hits a shell part above the master, not the master itself; the part must
            // resolve to its master and the SILEX must keep the wavelength for the GUI.
            checks++;
            BlockPos fel2Pos = new BlockPos(1900, 300, 1900);
            BlockPos silex2Pos = new BlockPos(1900, 300, 1908);
            net.minecraft.core.Direction south2 = net.minecraft.core.Direction.SOUTH;
            level.setBlockAndUpdate(fel2Pos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_fel")
                    .get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties
                        .HORIZONTAL_FACING, south2));
            level.setBlockAndUpdate(silex2Pos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_silex")
                    .get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties
                        .HORIZONTAL_FACING, south2));
            BlockPos silexPartPos = silex2Pos.above();
            if (level.getBlockState(silexPartPos).getBlock()
                    instanceof org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock part2
                && "machine_silex".equals(part2.machine())
                && level.getBlockEntity(fel2Pos)
                    instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity
                        fel2Be
                && fel2Be.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.FelBehavior fel2
                && level.getBlockEntity(silex2Pos)
                    instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity
                        silex2Be
                && silex2Be.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.SilexBehavior
                        silex2) {
                fel2.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.FelBehavior.CRYSTAL,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                        .LASER_CRYSTAL_BISMUTH.get()));
                fel2Be.addEnergyLong(1_000_000L);
                if (!fel2.isOn()) fel2.toggle();
                fel2.serverTick(fel2Be);
                silex2.serverTick(silex2Be);
                if (fel2.missingValidSilex()
                    || silex2.displayMode()
                        != org.ffp.hbm1201machine.common.item.FelCrystalItem.Wavelength.VISIBLE) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL fel part-beam missing=" + fel2.missingValidSilex()
                            + " display=" + silex2.displayMode()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL fel part-beam setup missing at " + silexPartPos));
                fails++;
            }
            // 110. FEL diagnostic: a SILEX in the beam but rotated 90° must report misaligned,
            // not a generic "no valid SILEX".
            checks++;
            BlockPos fel3Pos = new BlockPos(1950, 300, 1950);
            BlockPos silex3Pos = new BlockPos(1950, 300, 1958);
            level.setBlockAndUpdate(fel3Pos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_fel")
                    .get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties
                        .HORIZONTAL_FACING, south2));
            level.setBlockAndUpdate(silex3Pos,
                org.ffp.hbm1201machine.common.init.ModBlocks.MACHINES.get("machine_silex")
                    .get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties
                        .HORIZONTAL_FACING, net.minecraft.core.Direction.EAST));
            if (level.getBlockEntity(fel3Pos)
                    instanceof org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity
                        fel3Be
                && fel3Be.behavior()
                    instanceof org.ffp.hbm1201machine.common.machine.behavior.FelBehavior fel3) {
                fel3.inventory().setStackInSlot(
                    org.ffp.hbm1201machine.common.machine.behavior.FelBehavior.CRYSTAL,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                        .LASER_CRYSTAL_BISMUTH.get()));
                fel3Be.addEnergyLong(1_000_000L);
                if (!fel3.isOn()) fel3.toggle();
                fel3.serverTick(fel3Be);
                if (!fel3.missingValidSilex() || !fel3.misalignedSilex()) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL fel misaligned diagnostic missing="
                            + fel3.missingValidSilex() + " misaligned="
                            + fel3.misalignedSilex()));
                    fails++;
                }
            } else {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL fel misaligned setup missing"));
                fails++;
            }
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL chain " + t));
            t.printStackTrace();
        }

        try {
            // 111. RBMK R0: fuel definitions register and are readable.
            checks++;
            ResourceLocation testFuelId = new ResourceLocation("hbm1201nuclear",
                "selftest_rbmk_fuel");
            RbmkFuelDefinition testFuel = RbmkFuelDefinition.basic(testFuelId,
                10_000.0D, 1.0D, 2.0D, 0x33CC33);
            RbmkFuels.register(testFuel);
            RbmkFuelDefinition loadedFuel = RbmkFuels.get(testFuelId);
            if (loadedFuel == null || !loadedFuel.equals(testFuel)
                || RbmkFuels.size() < 1) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk fuel registry size=" + RbmkFuels.size()));
                fails++;
            }

            // 112. RBMK R0: 4-connected X/Z discovery on one Y layer. A column directly above
            // another one is its own reactor (old getFF only walked the four horizontal
            // neighbours), so vertical stacks do not couple heat or flux.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkBase = new BlockPos(1700, 240, 1700);
            DummyRbmkColumn rbmkA = new DummyRbmkColumn(rbmkBase,
                RbmkColumnKind.MODERATOR);
            DummyRbmkColumn rbmkB = new DummyRbmkColumn(rbmkBase.east(),
                RbmkColumnKind.MODERATOR);
            DummyRbmkColumn rbmkC = new DummyRbmkColumn(rbmkBase.north(),
                RbmkColumnKind.REFLECTOR);
            DummyRbmkControlRod rbmkRod = new DummyRbmkControlRod(rbmkBase.east().above());
            DummyRbmkFuelRod rbmkFuelRod = new DummyRbmkFuelRod(rbmkBase.above(), testFuel);
            DummyRbmkColumn rbmkFar = new DummyRbmkColumn(rbmkBase.offset(5, 0, 0),
                RbmkColumnKind.BLANK);
            RbmkReactors.register(level, rbmkA);
            RbmkReactors.register(level, rbmkB);
            RbmkReactors.register(level, rbmkC);
            RbmkReactors.register(level, rbmkRod);
            RbmkReactors.register(level, rbmkFuelRod);
            RbmkReactors.register(level, rbmkFar);

            var rbmkReactors = RbmkReactors.reactors(level);
            RbmkReactor rbmkMain = RbmkReactors.find(level, rbmkA.pos());
            RbmkReactor rbmkUpper = RbmkReactors.find(level, rbmkRod.pos());
            if (rbmkReactors.size() != 3 || rbmkMain == null || rbmkUpper == null
                || rbmkMain.view().columnCount() != 3
                || rbmkMain.view().fuelRodCount() != 0
                || rbmkUpper.view().columnCount() != 2
                || RbmkReactors.find(level, rbmkB.pos()) != rbmkMain
                || RbmkReactors.find(level, rbmkC.pos()) != rbmkMain
                || rbmkUpper == rbmkMain
                || RbmkReactors.find(level, rbmkFuelRod.pos()) != rbmkUpper
                || RbmkReactors.find(level, rbmkFar.pos()) == rbmkMain
                || rbmkMain.view().columnsAt(rbmkBase.getX(), rbmkBase.getZ()).size() != 1) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk discovery reactors=" + rbmkReactors.size()
                        + " columns=" + (rbmkMain == null ? -1
                            : rbmkMain.view().columnCount())));
                fails++;
            }

            // 113. RBMK R0: snapshots total heat and round-trip through NBT.
            checks++;
            rbmkA.addHeat(100.0D);
            rbmkB.addHeat(50.0D);
            RbmkReactorSnapshot rbmkSnapshot = rbmkMain.snapshot();
            RbmkReactorSnapshot rbmkLoaded = RbmkReactorSnapshot.load(rbmkSnapshot.save());
            CompoundTag rbmkColumnState = new CompoundTag();
            rbmkA.saveState(rbmkColumnState);
            DummyRbmkColumn rbmkRestored = new DummyRbmkColumn(rbmkBase,
                RbmkColumnKind.MODERATOR);
            rbmkRestored.loadState(rbmkColumnState);
            if (rbmkSnapshot.columnCount() != 3
                || Math.abs(rbmkSnapshot.totalHeat() - 150.0D) > 1.0E-6D
                || Math.abs(rbmkSnapshot.maxHeat() - 100.0D) > 1.0E-6D
                || Math.abs(rbmkLoaded.totalHeat() - 150.0D) > 1.0E-6D
                || rbmkLoaded.columnCount() != 3
                || rbmkLoaded.status() != rbmkSnapshot.status()
                || Math.abs(rbmkRestored.heat() - 100.0D) > 1.0E-6D) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk snapshot heat=" + rbmkSnapshot.totalHeat()
                        + " loaded=" + rbmkLoaded.totalHeat()
                        + " restored=" + rbmkRestored.heat()));
                fails++;
            }

            // 114. RBMK R0: control-rod insertion is writable through the facade.
            checks++;
            int rbmkRodX = rbmkRod.pos().getX();
            int rbmkRodZ = rbmkRod.pos().getZ();
            boolean rbmkSet = RbmkReactors.setInsertion(level, rbmkRodX, rbmkRodZ, 0.75D);
            if (!rbmkSet
                || Math.abs(RbmkReactors.insertion(level, rbmkRodX, rbmkRodZ) - 0.75D)
                    > 1.0E-6D
                || Math.abs(rbmkUpper.insertion(rbmkRodX, rbmkRodZ) - 0.75D) > 1.0E-6D) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk insertion set=" + rbmkSet + " value="
                        + RbmkReactors.insertion(level, rbmkRodX, rbmkRodZ)));
                fails++;
            }

            // 115. RBMK R0: PRE_TICK before columns, POST_TICK after columns.
            checks++;
            int[] rbmkOrder = new int[2];
            java.util.List<String> rbmkSequence = new java.util.ArrayList<>();
            java.util.function.Consumer<RbmkEvents.PreTick> rbmkPreListener = event -> {
                rbmkOrder[0]++;
                rbmkSequence.add("pre");
            };
            java.util.function.Consumer<RbmkEvents.PostTick> rbmkPostListener = event -> {
                rbmkOrder[1]++;
                rbmkSequence.add("post");
            };
            RbmkEvents.BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL,
                false, RbmkEvents.PreTick.class, rbmkPreListener);
            RbmkEvents.BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL,
                false, RbmkEvents.PostTick.class, rbmkPostListener);
            int rbmkTicksBefore = rbmkA.reactorTicks;
            RbmkReactors.tick(level);
            RbmkEvents.BUS.unregister(rbmkPreListener);
            RbmkEvents.BUS.unregister(rbmkPostListener);
            // Three layered reactors exist (the main cluster, the upper rod/fuel pair and the
            // isolated column), so the tick drives three PRE/POST pairs.
            boolean rbmkPairs = rbmkSequence.size() == 6;
            for (int pair = 0; rbmkPairs && pair < 3; pair++) {
                rbmkPairs = "pre".equals(rbmkSequence.get(pair * 2))
                    && "post".equals(rbmkSequence.get(pair * 2 + 1));
            }
            if (rbmkOrder[0] != 3 || rbmkOrder[1] != 3 || !rbmkPairs
                || rbmkA.reactorTicks != rbmkTicksBefore + 1
                || rbmkFar.reactorTicks != 1) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk events pre=" + rbmkOrder[0] + " post="
                        + rbmkOrder[1] + " seq=" + rbmkSequence
                        + " ticks=" + rbmkA.reactorTicks));
                fails++;
            }

            // 116. RBMK R0: a cancelled meltdown does nothing; a real one marks the reactor.
            checks++;
            java.util.function.Consumer<RbmkEvents.Meltdown> rbmkCancel = event ->
                event.setCanceled(true);
            RbmkEvents.BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL,
                false, RbmkEvents.Meltdown.class, rbmkCancel);
            rbmkMain.meltdown(RbmkMeltdownCause.MANUAL);
            RbmkEvents.BUS.unregister(rbmkCancel);
            boolean rbmkCancelHeld = rbmkMain.view().status() != RbmkReactorStatus.MELTDOWN
                && rbmkA.meltdowns == 0;
            rbmkMain.meltdown(RbmkMeltdownCause.MANUAL);
            if (!rbmkCancelHeld
                || rbmkMain.view().status() != RbmkReactorStatus.MELTDOWN
                || rbmkA.meltdowns != 1 || rbmkB.meltdowns != 1) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk meltdown cancelHeld=" + rbmkCancelHeld
                        + " status=" + rbmkMain.view().status()
                        + " melts=" + rbmkA.meltdowns + "/" + rbmkB.meltdowns));
                fails++;
            }

            // 117. RBMK R0: rules are available and clamped.
            checks++;
            RbmkRules rbmkRules = RbmkRules.get(level);
            if (rbmkRules == null || rbmkRules.columnHeight() < 1
                || rbmkRules.fluxRange() < 1 || rbmkRules.moderatorEfficiency() < 0.0D) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk rules height=" + (rbmkRules == null ? -1
                        : rbmkRules.columnHeight())));
                fails++;
            }

            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk " + t));
            t.printStackTrace();
        }

        try {
            // 118. RBMK R1: a source rod + moderator + control + fuel channel chain burns and
            // propagates flux; the reflector returns a stream to its origin.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkR1Base = new BlockPos(1800, 240, 1800);
            BlockPos rbmkR1Mod = rbmkR1Base.east();
            BlockPos rbmkR1Ctrl = rbmkR1Base.east(2);
            BlockPos rbmkR1Fuel = rbmkR1Base.east(3);
            BlockPos rbmkR1Refl = rbmkR1Base.south();
            BlockPos rbmkR1Console = rbmkR1Base.north();
            level.setBlockAndUpdate(rbmkR1Base,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkR1Mod,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_MODERATOR.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkR1Ctrl,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONTROL.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkR1Fuel,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkR1Refl,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_REFLECTOR.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkR1Console,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONSOLE.get()
                    .defaultBlockState());

            var srcRod = (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                level.getBlockEntity(rbmkR1Base);
            var testControl = (org.ffp.hbm1201machine.common.rbmk.RbmkControlRodBlockEntity)
                level.getBlockEntity(rbmkR1Ctrl);
            var testFuel = (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                level.getBlockEntity(rbmkR1Fuel);
            var testConsole = (org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity)
                level.getBlockEntity(rbmkR1Console);
            srcRod.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_PO210BE.get()));
            testFuel.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            testControl.setInsertion(0.0D);
            testControl.setTarget(0.0D);
            for (BlockPos pos : new BlockPos[]{rbmkR1Base, rbmkR1Mod, rbmkR1Ctrl,
                rbmkR1Fuel, rbmkR1Refl, rbmkR1Console}) {
                if (level.getBlockEntity(pos)
                    instanceof com.fireflytech.core.api.rbmk.RbmkColumn column) {
                    RbmkReactors.register(level, column);
                }
            }
            for (int i = 0; i < 100; i++) RbmkReactors.tick(level);
            // The console now refreshes at half rate and only near players; force it here.
            testConsole.refreshNow();

            RbmkReactor rbmkR1Reactor = RbmkReactors.find(level, rbmkR1Base);
            if (rbmkR1Reactor == null
                || rbmkR1Reactor.view().columnCount() != 5
                || testFuel.receivedFlux().quantity() <= 0.0D
                || testFuel.remainingYield() >= 100_000_000.0D
                || testFuel.heat() <= 20.0D
                || srcRod.receivedFlux().quantity() <= 0.0D
                || testConsole.snapshot() == null
                || rbmkR1Reactor.view().status() != RbmkReactorStatus.CRITICAL) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r1 burn columns="
                        + (rbmkR1Reactor == null ? -1 : rbmkR1Reactor.view().columnCount())
                        + " fuelFlux=" + testFuel.receivedFlux().quantity()
                        + " yield=" + testFuel.remainingYield()
                        + " heat=" + testFuel.heat()
                        + " refl=" + srcRod.receivedFlux().quantity()
                        + " console=" + (testConsole.snapshot() != null)
                        + " status=" + (rbmkR1Reactor == null ? "null"
                            : rbmkR1Reactor.view().status())));
                fails++;
            }

            // 119. R1: the core moves a control rod towards its target at speed * controlSpeed.
            checks++;
            // Fresh rods default to fully inserted; start this movement test from withdrawn.
            testControl.setInsertion(0.0D);
            testControl.setTarget(1.0D);
            for (int i = 0; i < 10; i++) RbmkReactors.tick(level);
            double afterInsert = testControl.insertion();
            testControl.setTarget(0.0D);
            for (int i = 0; i < 10; i++) RbmkReactors.tick(level);
            if (afterInsert <= 0.02D || afterInsert >= 0.05D
                || testControl.insertion() >= afterInsert) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r1 control after=" + afterInsert
                        + " back=" + testControl.insertion()));
                fails++;
            }

            // 120. R1: the item burn path depletes yield, builds xenon and heats the core.
            checks++;
            ItemStack rbmkTestRod = new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_UEU.get());
            double rbmkYieldBefore =
                org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.getYield(rbmkTestRod);
            // At low flux xenon generation beats burn-up, so 10 is the meaningful test value.
            double rbmkOut = org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.burn(
                rbmkTestRod, 10.0D, RbmkRules.DEFAULTS);
            if (rbmkOut <= 0.0D
                || org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.getYield(rbmkTestRod)
                    >= rbmkYieldBefore
                || org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.getPoison(rbmkTestRod)
                    <= 0.0D
                || org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.getCoreHeat(rbmkTestRod)
                    <= 20.0D) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r1 item burn out=" + rbmkOut
                        + " yield=" + org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod
                            .getYield(rbmkTestRod)));
                fails++;
            }

            for (BlockPos pos : new BlockPos[]{rbmkR1Base, rbmkR1Mod, rbmkR1Ctrl,
                rbmkR1Fuel, rbmkR1Refl, rbmkR1Console}) {
                level.removeBlock(pos, false);
            }
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk r1 " + t));
            t.printStackTrace();
        }

        try {
            // 121. R2 boiler: water -> steam through the fluid capability and its own column heat.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkBoilerBase = new BlockPos(1820, 240, 1820);
            BlockPos rbmkBoilerPos = rbmkBoilerBase.east();
            level.setBlockAndUpdate(rbmkBoilerBase,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkBoilerPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BOILER.get()
                    .defaultBlockState());
            var rbmkBoilerSource =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkBoilerBase);
            var rbmkBoiler =
                (org.ffp.hbm1201machine.common.rbmk.RbmkBoilerBlockEntity)
                    level.getBlockEntity(rbmkBoilerPos);
            rbmkBoilerSource.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_PO210BE.get()));
            rbmkBoiler.feedTank().setAmount(5_000);
            rbmkBoiler.addHeat(500.0D);
            RbmkReactors.register(level, rbmkBoilerSource);
            RbmkReactors.register(level, rbmkBoiler);

            int rbmkBoilerFilled = 0;
            var rbmkBoilerHandler = rbmkBoiler.getCapability(
                net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER)
                .orElse(null);
            if (rbmkBoilerHandler != null) {
                rbmkBoilerFilled = rbmkBoilerHandler.fill(
                    new net.minecraftforge.fluids.FluidStack(
                        net.minecraft.world.level.material.Fluids.WATER, 1_000),
                    net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            }
            for (int i = 0; i < 200; i++) RbmkReactors.tick(level);
            if (rbmkBoilerFilled <= 0 || rbmkBoiler.productTank().getAmount() <= 0
                || rbmkBoiler.feedTank().getAmount() >= 6_000) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r2 boiler filled=" + rbmkBoilerFilled
                        + " steam=" + rbmkBoiler.productTank().getAmount()
                        + " water=" + rbmkBoiler.feedTank().getAmount()));
                fails++;
            }

            // 122. R2 cooler: 50 mB cold perfluoromethyl removes 200 heat from the 5x5 area.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkCoolBase = new BlockPos(1840, 240, 1840);
            BlockPos rbmkCoolPos = rbmkCoolBase.east();
            level.setBlockAndUpdate(rbmkCoolBase,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BLANK.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkCoolPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_COOLER.get()
                    .defaultBlockState());
            var rbmkCoolBlank =
                (com.fireflytech.core.api.rbmk.RbmkColumn) level.getBlockEntity(rbmkCoolBase);
            var rbmkCooler =
                (org.ffp.hbm1201machine.common.rbmk.RbmkCoolerBlockEntity)
                    level.getBlockEntity(rbmkCoolPos);
            rbmkCoolBlank.addHeat(500.0D);
            rbmkCooler.feedTank().setAmount(4_000);
            RbmkReactors.register(level, rbmkCoolBlank);
            RbmkReactors.register(level, rbmkCooler);
            for (int i = 0; i < 60; i++) RbmkReactors.tick(level);
            if (rbmkCooler.productTank().getAmount() <= 0
                || rbmkCoolBlank.heat() >= 500.0D) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r2 cooler hot="
                        + rbmkCooler.productTank().getAmount()
                        + " heat=" + rbmkCoolBlank.heat()));
                fails++;
            }

            // 123. R2 heat exchanger: own column heat heats coolant.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkHeatPos = new BlockPos(1860, 240, 1860);
            level.setBlockAndUpdate(rbmkHeatPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_HEATER.get()
                    .defaultBlockState());
            var rbmkHeater =
                (org.ffp.hbm1201machine.common.rbmk.RbmkHeaterBlockEntity)
                    level.getBlockEntity(rbmkHeatPos);
            rbmkHeater.addHeat(480.0D);
            rbmkHeater.feedTank().setFluid(
                net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(
                    new ResourceLocation("hbm1201resource", "coolant")));
            rbmkHeater.feedTank().setAmount(1_000);
            RbmkReactors.register(level, rbmkHeater);
            for (int i = 0; i < 5; i++) RbmkReactors.tick(level);
            if (rbmkHeater.productTank().getAmount() <= 0
                || rbmkHeater.heat() >= 500.0D) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r2 heater hot="
                        + rbmkHeater.productTank().getAmount()
                        + " heat=" + rbmkHeater.heat()));
                fails++;
            }

            // 124. R2 auto control + console history: the rod inserts itself towards 20 flux.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkAutoBase = new BlockPos(1880, 240, 1880);
            BlockPos rbmkAutoPos = rbmkAutoBase.east();
            BlockPos rbmkAutoFuelPos = rbmkAutoBase.east(2);
            BlockPos rbmkAutoConsolePos = rbmkAutoBase.north();
            level.setBlockAndUpdate(rbmkAutoBase,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkAutoPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONTROL_AUTO.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkAutoFuelPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkAutoConsolePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONSOLE.get()
                    .defaultBlockState());
            var rbmkAutoSource =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkAutoBase);
            var rbmkAuto =
                (org.ffp.hbm1201machine.common.rbmk.RbmkAutoControlRodBlockEntity)
                    level.getBlockEntity(rbmkAutoPos);
            var rbmkAutoFuel =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkAutoFuelPos);
            var rbmkAutoConsole =
                (org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity)
                    level.getBlockEntity(rbmkAutoConsolePos);
            rbmkAutoSource.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_PO210BE.get()));
            rbmkAutoFuel.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            // Old auto rod curve: linear, 25% extraction across the configured band. The rod
            // starts fully inserted (safe default), opens to 75% insertion and lets some source
            // flux reach the fuel.
            rbmkAuto.applyCurve(25.0D, 25.0D, 9_999.0D, 0.0D, 0);
            for (BlockPos pos : new BlockPos[]{rbmkAutoBase, rbmkAutoPos,
                rbmkAutoFuelPos, rbmkAutoConsolePos}) {
                if (level.getBlockEntity(pos)
                    instanceof com.fireflytech.core.api.rbmk.RbmkColumn column) {
                    RbmkReactors.register(level, column);
                }
            }
            for (int i = 0; i < 200; i++) RbmkReactors.tick(level);
            rbmkAutoConsole.refreshNow();
            boolean rbmkHistory = false;
            for (int i = 0; i < org.ffp.hbm1201machine.common.rbmk
                .RbmkConsoleBlockEntity.HISTORY_SIZE; i++) {
                if (rbmkAutoConsole.fluxHistoryAt(i) > 0.0D) rbmkHistory = true;
            }
            if (rbmkAuto.insertion() <= 0.1D
                || Math.abs(rbmkAuto.levelUpper() - 25.0D) > 1.0E-6D
                || Math.abs(rbmkAuto.heatUpper() - 9_999.0D) > 1.0E-6D
                || !rbmkHistory) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r2 auto insertion=" + rbmkAuto.insertion()
                        + " levelUpper=" + rbmkAuto.levelUpper()
                        + " heatUpper=" + rbmkAuto.heatUpper()
                        + " history=" + rbmkHistory));
                fails++;
            }

            for (BlockPos pos : new BlockPos[]{rbmkBoilerBase, rbmkBoilerPos,
                rbmkCoolBase, rbmkCoolPos, rbmkHeatPos, rbmkAutoBase, rbmkAutoPos,
                rbmkAutoFuelPos, rbmkAutoConsolePos}) {
                level.removeBlock(pos, false);
            }
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk r2 " + t));
            t.printStackTrace();
        }

        try {
            // 125. R3 lid: removing a lid leaks radiation; the lid item closes it again.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkLidPos = new BlockPos(1940, 240, 1940);
            level.setBlockAndUpdate(rbmkLidPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BLANK.get()
                    .defaultBlockState());
            var rbmkLidColumn =
                (org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity)
                    level.getBlockEntity(rbmkLidPos);
            // Columns are placed open (old LID_NONE default); fit one first for this test.
            rbmkLidColumn.setLid(true);
            boolean rbmkLidInitial = rbmkLidColumn.hasLid();
            rbmkLidColumn.setLid(false);
            net.minecraftforge.common.util.FakePlayer rbmkLidPlayer =
                net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
            ItemStack rbmkLidItem = new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_LID.get());
            rbmkLidPlayer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                rbmkLidItem);
            net.minecraft.world.InteractionResult rbmkLidUse = rbmkLidItem.useOn(
                new net.minecraft.world.item.context.UseOnContext(rbmkLidPlayer,
                    net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(
                        net.minecraft.world.phys.Vec3.atCenterOf(rbmkLidPos),
                        net.minecraft.core.Direction.UP, rbmkLidPos, false)));
            boolean rbmkLidRestored = rbmkLidColumn.hasLid();
            int rbmkLidRemaining = rbmkLidPlayer
                .getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND).getCount();

            rbmkLidColumn.setLid(false);
            rbmkLidColumn.receiveFlux(new RbmkFlux(100.0D, 0.0D));
            RbmkReactors.register(level, rbmkLidColumn);
            RbmkReactors.tick(level);
            double rbmkLeak = RadiationSystem.doseRate(level, rbmkLidPos);
            if (!rbmkLidInitial || !rbmkLidRestored || rbmkLidRemaining != 0
                || rbmkLidUse == net.minecraft.world.InteractionResult.PASS
                || rbmkLeak <= 0.0D) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r3 lid initial=" + rbmkLidInitial
                        + " restored=" + rbmkLidRestored + " left=" + rbmkLidRemaining
                        + " leak=" + rbmkLeak));
                fails++;
            }

            // 126. R3 manual meltdown: columns removed, radiation and pollution released.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkMeltPos = new BlockPos(1960, 240, 1960);
            level.setBlockAndUpdate(rbmkMeltPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BLANK.get()
                    .defaultBlockState());
            var rbmkMeltColumn =
                (org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity)
                    level.getBlockEntity(rbmkMeltPos);
            rbmkMeltColumn.addHeat(2_000.0D);
            RbmkReactors.register(level, rbmkMeltColumn);
            RbmkReactor rbmkMeltReactor = RbmkReactors.find(level, rbmkMeltPos);
            if (rbmkMeltReactor == null) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r3 meltdown reactor missing"));
                fails++;
            } else {
                rbmkMeltReactor.meltdown(RbmkMeltdownCause.MANUAL);
            }
            boolean rbmkMeltRemoved = !(level.getBlockState(rbmkMeltPos).getBlock()
                instanceof org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlock);
            double rbmkMeltRad = RadiationSystem.doseRate(level, rbmkMeltPos);
            float rbmkMeltSoot = com.fireflytech.core.api.pollution.PollutionSystem
                .get(level, rbmkMeltPos,
                    com.fireflytech.core.api.pollution.PollutionType.SOOT);
            if (!rbmkMeltRemoved || rbmkMeltRad <= 0.0D || rbmkMeltSoot <= 0.0F) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r3 meltdown removed=" + rbmkMeltRemoved
                        + " rad=" + rbmkMeltRad + " soot=" + rbmkMeltSoot));
                fails++;
            }

            // 127. R3 overheat: a column above maxHeat melts down within one reactor tick.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkOverheatPos = new BlockPos(1980, 240, 1980);
            level.setBlockAndUpdate(rbmkOverheatPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BLANK.get()
                    .defaultBlockState());
            var rbmkOverheat =
                (org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity)
                    level.getBlockEntity(rbmkOverheatPos);
            rbmkOverheat.addHeat(2_000.0D);
            RbmkReactors.register(level, rbmkOverheat);
            RbmkReactors.tick(level);
            boolean rbmkOverheatRemoved = !(level.getBlockState(rbmkOverheatPos).getBlock()
                instanceof org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlock);
            if (!rbmkOverheatRemoved) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r3 overheat did not melt down"));
                fails++;
            }

            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk r3 " + t));
            t.printStackTrace();
        }

        try {
            // 128. R4a: the full old fuel catalog is registered and the storage compacts rods.
            checks++;
            RbmkReactors.clear(level);
            boolean rbmkCatalog = RbmkFuels.size() >= 33
                && RbmkFuels.get(new ResourceLocation("hbm1201machine", "rbmk_fuel_uzh")) != null
                && RbmkFuels.get(new ResourceLocation("hbm1201machine",
                    "rbmk_fuel_balefire")) != null
                && RbmkFuels.get(new ResourceLocation("hbm1201machine", "rbmk_fuel_drx")) != null;
            var rbmkUzhItem = org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_RODS
                .get("rbmk_fuel_uzh");
            boolean rbmkStackLookup = rbmkUzhItem != null
                && RbmkFuels.fromStack(new ItemStack(rbmkUzhItem.get())) != null;

            BlockPos rbmkStoragePos = new BlockPos(2000, 240, 2000);
            level.setBlockAndUpdate(rbmkStoragePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_STORAGE.get()
                    .defaultBlockState());
            var rbmkStorage =
                (org.ffp.hbm1201machine.common.rbmk.RbmkStorageBlockEntity)
                    level.getBlockEntity(rbmkStoragePos);
            rbmkStorage.inventory().setStackInSlot(11, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            rbmkStorage.inventory().setStackInSlot(10, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_UEU.get()));
            RbmkReactors.register(level, rbmkStorage);
            for (int i = 0; i < 10; i++) RbmkReactors.tick(level);
            boolean rbmkCompacted = !rbmkStorage.inventory().getStackInSlot(0).isEmpty()
                && !rbmkStorage.inventory().getStackInSlot(1).isEmpty();
            if (!rbmkCatalog || !rbmkStackLookup || !rbmkCompacted) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r4a catalog=" + RbmkFuels.size()
                        + " lookup=" + rbmkStackLookup + " compacted=" + rbmkCompacted
                        + " slot0=" + rbmkStorage.inventory().getStackInSlot(0)
                        + " slot1=" + rbmkStorage.inventory().getStackInSlot(1)));
                fails++;
            }
            level.removeBlock(rbmkStoragePos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk r4a " + t));
            t.printStackTrace();
        }

        try {
            // 129. R4b outgasser: 10,000 flux irradiates lithium powder into tritium.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkOutPos = new BlockPos(2020, 240, 2020);
            level.setBlockAndUpdate(rbmkOutPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_OUTGASSER.get()
                    .defaultBlockState());
            var rbmkOut =
                (org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserBlockEntity)
                    level.getBlockEntity(rbmkOutPos);
            var lithium = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation("hbm1201resource", "powder_lithium"));
            rbmkOut.inventory().setStackInSlot(0, new ItemStack(lithium, 1));
            RbmkReactors.register(level, rbmkOut);
            rbmkOut.receiveFlux(new RbmkFlux(10_000.0D, 0.0D));
            RbmkReactors.tick(level);
            if (rbmkOut.gasTank().getAmount() <= 0
                || !rbmkOut.inventory().getStackInSlot(0).isEmpty()) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r4b outgasser gas="
                        + rbmkOut.gasTank().getAmount() + " input="
                        + rbmkOut.inventory().getStackInSlot(0)));
                fails++;
            }

            // 130. R4b gauge/indicator: heat above 500 powers the indicator and fills the gauge.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkGaugeBase = new BlockPos(2040, 240, 2040);
            level.setBlockAndUpdate(rbmkGaugeBase,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BLANK.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkGaugeBase.east(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_GAUGE.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkGaugeBase.east(2),
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_INDICATOR.get()
                    .defaultBlockState());
            var rbmkHotBlank = (com.fireflytech.core.api.rbmk.RbmkColumn)
                level.getBlockEntity(rbmkGaugeBase);
            var rbmkGauge =
                (org.ffp.hbm1201machine.common.rbmk.RbmkGaugeBlockEntity)
                    level.getBlockEntity(rbmkGaugeBase.east());
            var rbmkIndicator =
                (org.ffp.hbm1201machine.common.rbmk.RbmkIndicatorBlockEntity)
                    level.getBlockEntity(rbmkGaugeBase.east(2));
            String rbmkIndicatorChannel = "rbmk_indicator_selftest";
            rbmkIndicator.applyConfig(1, 0,
                new int[]{0xFF0000, 0, 0, 0, 0, 0},
                new String[]{"Test", "", "", "", "", ""},
                new String[]{rbmkIndicatorChannel, "", "", "", "", ""},
                new long[]{500, 0, 0, 0, 0, 0},
                new long[]{1_000, 100, 100, 100, 100, 100});
            org.ffp.hbm1201machine.common.radio.RttySystem.broadcast(
                level, rbmkIndicatorChannel, 600);
            org.ffp.hbm1201machine.common.radio.RttySystem.publish(source.getServer());
            rbmkHotBlank.addHeat(600.0D);
            for (BlockPos pos : new BlockPos[]{rbmkGaugeBase, rbmkGaugeBase.east(),
                rbmkGaugeBase.east(2)}) {
                if (level.getBlockEntity(pos)
                    instanceof com.fireflytech.core.api.rbmk.RbmkColumn column) {
                    RbmkReactors.register(level, column);
                }
            }
            for (int i = 0; i < 5; i++) RbmkReactors.tick(level);
            if (rbmkGauge.snapshot() == null
                || rbmkGauge.snapshot().totalHeat() <= 500.0D
                || rbmkIndicator.power() != 15) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r4b gauge="
                        + (rbmkGauge.snapshot() == null ? -1
                            : rbmkGauge.snapshot().totalHeat())
                        + " indicator=" + rbmkIndicator.power()));
                fails++;
            }
            for (BlockPos pos : new BlockPos[]{rbmkOutPos, rbmkGaugeBase,
                rbmkGaugeBase.east(), rbmkGaugeBase.east(2)}) {
                level.removeBlock(pos, false);
            }
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk r4b " + t));
            t.printStackTrace();
        }

        try {
            // 131. R4c autoloader: inserts a fresh rod, then pulls it back to the output half.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkLoadRod = new BlockPos(2060, 240, 2060);
            BlockPos rbmkLoadPos = rbmkLoadRod.above();
            level.setBlockAndUpdate(rbmkLoadRod,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkLoadPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_AUTOLOADER.get()
                    .defaultBlockState());
            var rbmkLoadChannel =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkLoadRod);
            var rbmkLoader =
                (org.ffp.hbm1201machine.common.rbmk.RbmkAutoloaderBlockEntity)
                    level.getBlockEntity(rbmkLoadPos);
            rbmkLoader.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            RbmkReactors.register(level, rbmkLoadChannel);
            RbmkReactors.register(level, rbmkLoader);
            for (int i = 0; i < 260; i++) RbmkReactors.tick(level);
            boolean rbmkInserted = rbmkLoadChannel.hasFuel()
                && rbmkLoader.inventory().getStackInSlot(0).isEmpty();
            // A fresh rod above the threshold must stay in the channel; only a depleted rod
            // is moved to the output half on the next cycle.
            for (int i = 0; i < 260; i++) RbmkReactors.tick(level);
            boolean rbmkHeldFresh = rbmkLoadChannel.hasFuel()
                && rbmkLoader.inventory().getStackInSlot(9).isEmpty();
            ItemStack rbmkLoadedRod = rbmkLoadChannel.rodStack();
            if (!rbmkLoadedRod.isEmpty()) {
                rbmkLoadedRod.getOrCreateTag().putDouble(
                    org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.TAG_YIELD, 0.0D);
            }
            for (int i = 0; i < 320; i++) RbmkReactors.tick(level);
            boolean rbmkExtracted = !rbmkLoadChannel.hasFuel()
                && !rbmkLoader.inventory().getStackInSlot(9).isEmpty();
            if (!rbmkInserted || !rbmkHeldFresh || !rbmkExtracted) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk r4c autoloader inserted=" + rbmkInserted
                        + " heldFresh=" + rbmkHeldFresh
                        + " extracted=" + rbmkExtracted
                        + " channel=" + rbmkLoadChannel.rodStack()
                        + " out=" + rbmkLoader.inventory().getStackInSlot(9)));
                fails++;
            }
            level.removeBlock(rbmkLoadPos, false);
            level.removeBlock(rbmkLoadRod, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk r4c " + t));
            t.printStackTrace();
        }

        try {
            // 132. Autoloader real placement: the 9-cell rack is generated and the piston moves.
            checks++;
            RbmkReactors.clear(level);
            BlockPos loadRodPos = new BlockPos(2066, 240, 2066);
            BlockPos loadMaster = loadRodPos.above();
            level.setBlockAndUpdate(loadRodPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            for (int i = 1; i < 9; i++) {
                level.setBlockAndUpdate(loadMaster.above(i),
                    net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            var loaderBlock =
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_AUTOLOADER.get();
            BlockHitResult loadHit = new BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(loadMaster).add(0.0D, 0.5D, 0.0D),
                Direction.UP, loadMaster, false);
            BlockPlaceContext loadContext = new BlockPlaceContext(level, null,
                net.minecraft.world.InteractionHand.MAIN_HAND,
                new ItemStack(org.ffp.hbm1201machine.common.init.ModItems.RBMK_AUTOLOADER
                    .get()), loadHit);
            BlockState loadState = loaderBlock.getStateForPlacement(loadContext);
            boolean loadPlaced = loadState != null;
            if (loadPlaced) {
                level.setBlockAndUpdate(loadMaster, loadState);
                loaderBlock.setPlacedBy(level, loadMaster, loadState, null,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems.RBMK_AUTOLOADER
                        .get()));
            }
            int loadParts = 0;
            for (int i = 1; i < 9; i++) {
                if (level.getBlockState(loadMaster.above(i)).is(
                    org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_STRUCTURE_PART.get())) {
                    loadParts++;
                }
            }
            var loadChannel = (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                level.getBlockEntity(loadRodPos);
            var loadRack = (org.ffp.hbm1201machine.common.rbmk.RbmkAutoloaderBlockEntity)
                level.getBlockEntity(loadMaster);
            boolean loadUsable = loadPlaced && loadParts == 8
                && loadChannel != null && loadRack != null;
            if (loadUsable) {
                loadRack.inventory().setStackInSlot(0, new ItemStack(
                    org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
                RbmkReactors.register(level, loadChannel);
                RbmkReactors.register(level, loadRack);
                for (int i = 0; i < 60; i++) RbmkReactors.tick(level);
                loadUsable = loadRack.piston() > 0.0D;
            }
            if (!loadUsable) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk autoloader placement placed=" + loadPlaced
                        + " parts=" + loadParts + " piston="
                        + (loadRack == null ? -1.0D : loadRack.piston())));
                fails++;
            }
            for (int i = 8; i >= 0; i--) level.removeBlock(loadMaster.above(i), false);
            level.removeBlock(loadMaster, false);
            level.removeBlock(loadRodPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk autoloader placement " + t));
            t.printStackTrace();
        }

        try {
            // 170. RBMK meltdown throws debris from the top of a fuel column.
            checks++;
            RbmkReactors.clear(level);
            BlockPos debrisRod = new BlockPos(2070, 240, 2070);
            level.setBlockAndUpdate(debrisRod,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            var debrisChannel = (org.ffp.hbm1201machine.common.rbmk
                .RbmkFuelRodBlockEntity) level.getBlockEntity(debrisRod);
            debrisChannel.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            debrisChannel.setLid(false);
            RbmkReactors.register(level, debrisChannel);
            RbmkReactors.meltdown(level, debrisRod,
                com.fireflytech.core.api.rbmk.RbmkMeltdownCause.MANUAL);
            var debrisEntities = level.getEntitiesOfClass(
                org.ffp.hbm1201machine.common.entity.EntityRbmkDebris.class,
                new net.minecraft.world.phys.AABB(debrisRod).inflate(8.0D));
            boolean debrisOk = !debrisEntities.isEmpty();
            if (!debrisOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk meltdown debris count=" + debrisEntities.size()));
                fails++;
            }
            for (var debris : debrisEntities) debris.discard();
            level.removeBlock(debrisRod, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk meltdown debris " + t));
            t.printStackTrace();
        }

        try {
            // 171. One placed column item stacks the configured column height.
            checks++;
            RbmkReactors.clear(level);
            BlockPos stackPos = new BlockPos(2090, 240, 2090);
            BlockState stackState =
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState();
            level.setBlockAndUpdate(stackPos, stackState);
            stackState.getBlock().setPlacedBy(level, stackPos, stackState, null,
                ItemStack.EMPTY);
            int expected = Math.max(1, Math.min(16,
                com.fireflytech.core.api.rbmk.RbmkRules.get(level).columnHeight()));
            boolean stacked = true;
            for (int i = 0; i < expected; i++) {
                stacked &= level.getBlockState(stackPos.above(i)).is(stackState.getBlock());
            }
            if (!stacked) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk stack height=" + expected));
                fails++;
            }
            for (int i = 0; i < expected; i++) level.removeBlock(stackPos.above(i), false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk stack " + t));
            t.printStackTrace();
        }

        try {
            // 132. The shared rbmk_column type must recreate the specialised BE class by block
            // state on chunk load, otherwise fuel/control/tank state is lost after save/reload.
            checks++;
            BlockPos rbmkFactoryPos = BlockPos.ZERO;
            boolean rbmkFactory =
                org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity.create(
                    rbmkFactoryPos, org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                        .defaultBlockState())
                    instanceof org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity
                && org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity.create(
                    rbmkFactoryPos, org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONTROL_AUTO
                        .get().defaultBlockState())
                    instanceof org.ffp.hbm1201machine.common.rbmk.RbmkAutoControlRodBlockEntity
                && org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity.create(
                    rbmkFactoryPos, org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BOILER.get()
                        .defaultBlockState())
                    instanceof org.ffp.hbm1201machine.common.rbmk.RbmkBoilerBlockEntity
                && org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity.create(
                    rbmkFactoryPos, org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_STORAGE.get()
                        .defaultBlockState())
                    instanceof org.ffp.hbm1201machine.common.rbmk.RbmkStorageBlockEntity
                && org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity.create(
                    rbmkFactoryPos, org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_OUTGASSER
                        .get().defaultBlockState())
                    instanceof org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserBlockEntity
                && org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity.create(
                    rbmkFactoryPos, org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_AUTOLOADER
                        .get().defaultBlockState())
                    instanceof org.ffp.hbm1201machine.common.rbmk.RbmkAutoloaderBlockEntity
                && org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity.create(
                    rbmkFactoryPos, org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONSOLE.get()
                        .defaultBlockState())
                    instanceof org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity
                && org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity.create(
                    rbmkFactoryPos, org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_GAUGE.get()
                        .defaultBlockState())
                    instanceof org.ffp.hbm1201machine.common.rbmk.RbmkGaugeBlockEntity
                && org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity.create(
                    rbmkFactoryPos, org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_INDICATOR
                        .get().defaultBlockState())
                    instanceof org.ffp.hbm1201machine.common.rbmk.RbmkIndicatorBlockEntity;
            if (!rbmkFactory) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk factory dispatch (specialised BE lost on reload)"));
                fails++;
            }
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk factory " + t));
            t.printStackTrace();
        }

        try {
            // 133. Old streams cross empty gaps (range 5) but opaque blocks inside the
            // four-block column height attenuate/stop them. Two non-adjacent rod channels make
            // the test independent of 4-connectivity.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkBlockSource = new BlockPos(2080, 240, 2080);
            BlockPos rbmkBlockFuel = rbmkBlockSource.east(3);
            level.setBlockAndUpdate(rbmkBlockSource,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkBlockFuel,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            var rbmkBlockSrc =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkBlockSource);
            var rbmkBlockTarget =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkBlockFuel);
            rbmkBlockSrc.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_PO210BE.get()));
            rbmkBlockTarget.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            RbmkReactors.register(level, rbmkBlockSrc);
            RbmkReactors.register(level, rbmkBlockTarget);

            double rbmkFreeStart = rbmkBlockTarget.remainingYield();
            for (int i = 0; i < 20; i++) RbmkReactors.tick(level);
            boolean rbmkBurnedThroughGap = rbmkBlockTarget.remainingYield() < rbmkFreeStart;

            for (int h = 0; h < 4; h++) {
                level.setBlockAndUpdate(rbmkBlockSource.east().above(h),
                    Blocks.STONE.defaultBlockState());
            }
            for (int i = 0; i < 5; i++) RbmkReactors.tick(level);
            double rbmkBlockedStart = rbmkBlockTarget.remainingYield();
            for (int i = 0; i < 20; i++) RbmkReactors.tick(level);
            boolean rbmkBlocked = rbmkBlockTarget.remainingYield()
                >= rbmkBlockedStart - 1.0E-9D;
            if (!rbmkBurnedThroughGap || !rbmkBlocked) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk stream gapBurned=" + rbmkBurnedThroughGap
                        + " blocked=" + rbmkBlocked + " free=" + rbmkFreeStart
                        + " after=" + rbmkBlockTarget.remainingYield()));
                fails++;
            }

            level.removeBlock(rbmkBlockSource, false);
            level.removeBlock(rbmkBlockFuel, false);
            for (int h = 0; h < 4; h++) {
                level.removeBlock(rbmkBlockSource.east().above(h), false);
            }
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk stream " + t));
            t.printStackTrace();
        }

        try {
            // 134. Console grid payload and actions: 15x15 cell data, status-screen assignment,
            // extraction/insertion inversion, colour groups, SCRAM and the boiler compressor.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkConsolePos = new BlockPos(2100, 240, 2100);
            BlockPos rbmkConsoleCtrl = rbmkConsolePos.west().south();
            BlockPos rbmkConsoleFuel = rbmkConsolePos.south();
            BlockPos rbmkConsoleBoiler = rbmkConsolePos.east().south();
            level.setBlockAndUpdate(rbmkConsolePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONSOLE.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkConsoleCtrl,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONTROL.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkConsoleFuel,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkConsoleBoiler,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BOILER.get()
                    .defaultBlockState());
            var rbmkConsole =
                (org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity)
                    level.getBlockEntity(rbmkConsolePos);
            var rbmkConsoleControl =
                (org.ffp.hbm1201machine.common.rbmk.RbmkControlRodBlockEntity)
                    level.getBlockEntity(rbmkConsoleCtrl);
            var rbmkConsoleFuelRod =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkConsoleFuel);
            var rbmkConsoleBoilerBe =
                (org.ffp.hbm1201machine.common.rbmk.RbmkBoilerBlockEntity)
                    level.getBlockEntity(rbmkConsoleBoiler);
            rbmkConsoleFuelRod.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_PO210BE.get()));
            rbmkConsoleControl.setInsertion(0.0D);
            rbmkConsoleControl.setTarget(0.0D);
            rbmkConsoleControl.setColor(2);
            for (BlockPos pos : new BlockPos[]{rbmkConsolePos, rbmkConsoleCtrl,
                rbmkConsoleFuel, rbmkConsoleBoiler}) {
                if (level.getBlockEntity(pos) instanceof RbmkColumn column) {
                    RbmkReactors.register(level, column);
                }
            }
            for (int i = 0; i < 20; i++) RbmkReactors.tick(level);
            // Keep the boiler cell deterministic: no heat, exactly 1,000 mB feedwater.
            rbmkConsoleBoilerBe.removeHeat(rbmkConsoleBoilerBe.heat() - 20.0D);
            rbmkConsoleBoilerBe.feedTank().setAmount(1_000);

            RbmkConsolePacket rbmkConsolePacket = rbmkConsole.buildPacket(0);
            int rbmkFuelIndex = -1;
            int rbmkControlIndex = -1;
            int rbmkBoilerIndex = -1;
            boolean rbmkControlCell = false;
            boolean rbmkBoilerCell = false;
            for (RbmkConsoleCell cell : rbmkConsolePacket.cells()) {
                if (cell.columnType() == RbmkConsoleColumnType.FUEL) {
                    rbmkFuelIndex = cell.index();
                } else if (cell.columnType() == RbmkConsoleColumnType.CONTROL) {
                    rbmkControlIndex = cell.index();
                    rbmkControlCell = Math.abs(cell.level() - 1.0F) < 1.0E-4F
                        && cell.color() == 2;
                } else if (cell.columnType() == RbmkConsoleColumnType.BOILER) {
                    rbmkBoilerIndex = cell.index();
                    rbmkBoilerCell = cell.water() == 1_000 && cell.maxWater() == 10_000;
                }
            }
            boolean rbmkGrid = rbmkConsolePacket.cells().size() == 3
                && rbmkFuelIndex >= 0 && rbmkControlIndex >= 0 && rbmkBoilerIndex >= 0
                && rbmkControlCell && rbmkBoilerCell;

            long[] rbmkFuelBits = new long[org.ffp.hbm1201machine.common.rbmk
                .RbmkConsoleBlockEntity.WORDS];
            rbmkFuelBits[rbmkFuelIndex >> 6] |= 1L << (rbmkFuelIndex & 63);
            rbmkConsole.applyControl(org.ffp.hbm1201machine.common.rbmk
                .RbmkConsoleBlockEntity.ACTION_TOGGLE_SCREEN, 0.0D, 0, 0, null);
            rbmkConsole.applyControl(org.ffp.hbm1201machine.common.rbmk
                .RbmkConsoleBlockEntity.ACTION_ASSIGN_SCREEN, 0.0D, 0, 0, rbmkFuelBits);
            RbmkConsolePacket rbmkScreenPacket = rbmkConsole.buildPacket(0);
            boolean rbmkScreen = rbmkScreenPacket.screenTypes().length > 0
                && rbmkScreenPacket.screenTypes()[0] == 1
                && rbmkScreenPacket.screenCounts()[0] == 1;

            long[] rbmkControlBits = new long[org.ffp.hbm1201machine.common.rbmk
                .RbmkConsoleBlockEntity.WORDS];
            rbmkControlBits[rbmkControlIndex >> 6] |= 1L << (rbmkControlIndex & 63);
            rbmkConsole.applyControl(org.ffp.hbm1201machine.common.rbmk
                .RbmkConsoleBlockEntity.ACTION_SET_LEVEL, 0.25D, 0, 0, rbmkControlBits);
            boolean rbmkLevel = Math.abs(rbmkConsoleControl.target() - 0.75D) < 1.0E-6D;
            rbmkConsole.applyControl(org.ffp.hbm1201machine.common.rbmk
                .RbmkConsoleBlockEntity.ACTION_ASSIGN_COLOR, 0.0D, 3, 0, rbmkControlBits);
            boolean rbmkColor = rbmkConsoleControl.color() == 3;
            rbmkConsole.applyControl(org.ffp.hbm1201machine.common.rbmk
                .RbmkConsoleBlockEntity.ACTION_SCRAM, 0.0D, 0, 0, null);
            boolean rbmkScram = Math.abs(rbmkConsoleControl.target() - 1.0D) < 1.0E-6D;

            rbmkConsoleBoilerBe.removeHeat(rbmkConsoleBoilerBe.heat());
            rbmkConsoleBoilerBe.feedTank().setAmount(0);
            long[] rbmkBoilerBits = new long[org.ffp.hbm1201machine.common.rbmk
                .RbmkConsoleBlockEntity.WORDS];
            rbmkBoilerBits[rbmkBoilerIndex >> 6] |= 1L << (rbmkBoilerIndex & 63);
            rbmkConsole.applyControl(org.ffp.hbm1201machine.common.rbmk
                .RbmkConsoleBlockEntity.ACTION_COMPRESSOR, 0.0D, 0, 0, rbmkBoilerBits);
            boolean rbmkCompressor = rbmkConsoleBoilerBe.compression() == 1;

            if (!rbmkGrid || !rbmkScreen || !rbmkLevel || !rbmkColor || !rbmkScram
                || !rbmkCompressor) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk console grid=" + rbmkGrid + " cells="
                        + rbmkConsolePacket.cells().size() + " screen=" + rbmkScreen
                        + " level=" + rbmkLevel + " color=" + rbmkColor
                        + " scram=" + rbmkScram + " compressor=" + rbmkCompressor
                        + " target=" + rbmkConsoleControl.target()));
                fails++;
            }

            for (BlockPos pos : new BlockPos[]{rbmkConsolePos, rbmkConsoleCtrl,
                rbmkConsoleFuel, rbmkConsoleBoiler}) {
                level.removeBlock(pos, false);
            }
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk console " + t));
            t.printStackTrace();
        }

        try {
            // 135. An idle outgasser must not swallow the stream; once it has a valid input it
            // stops the stream and accumulates progress instead of letting the target burn.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkGateSource = new BlockPos(2120, 240, 2120);
            BlockPos rbmkGateOut = rbmkGateSource.east();
            BlockPos rbmkGateTarget = rbmkGateOut.east();
            level.setBlockAndUpdate(rbmkGateSource,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkGateOut,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_OUTGASSER.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkGateTarget,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            var rbmkGateSourceBe =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkGateSource);
            var rbmkGateOutBe =
                (org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserBlockEntity)
                    level.getBlockEntity(rbmkGateOut);
            var rbmkGateTargetBe =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkGateTarget);
            rbmkGateSourceBe.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_PO210BE.get()));
            rbmkGateTargetBe.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            for (BlockPos pos : new BlockPos[]{rbmkGateSource, rbmkGateOut, rbmkGateTarget}) {
                if (level.getBlockEntity(pos) instanceof RbmkColumn column) {
                    RbmkReactors.register(level, column);
                }
            }
            double rbmkGateStart = rbmkGateTargetBe.remainingYield();
            for (int i = 0; i < 20; i++) RbmkReactors.tick(level);
            boolean rbmkGatePassed = rbmkGateTargetBe.remainingYield() < rbmkGateStart;

            var rbmkGateLithium = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation("hbm1201resource", "powder_lithium"));
            rbmkGateOutBe.inventory().setStackInSlot(0,
                new ItemStack(rbmkGateLithium, 1));
            for (int i = 0; i < 3; i++) RbmkReactors.tick(level);
            double rbmkGateHeld = rbmkGateTargetBe.remainingYield();
            double rbmkGateProgress = rbmkGateOutBe.progress();
            for (int i = 0; i < 20; i++) RbmkReactors.tick(level);
            boolean rbmkGateBlocked = Math.abs(
                rbmkGateTargetBe.remainingYield() - rbmkGateHeld) < 1.0E-9D;
            boolean rbmkGateWorking = rbmkGateOutBe.progress() > rbmkGateProgress;
            if (!rbmkGatePassed || !rbmkGateBlocked || !rbmkGateWorking) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk outgasser gate passed=" + rbmkGatePassed
                        + " blocked=" + rbmkGateBlocked + " progress=" + rbmkGateWorking
                        + " target=" + rbmkGateTargetBe.remainingYield()));
                fails++;
            }

            for (BlockPos pos : new BlockPos[]{rbmkGateSource, rbmkGateOut, rbmkGateTarget}) {
                level.removeBlock(pos, false);
            }
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk outgasser gate " + t));
            t.printStackTrace();
        }

        try {
            // 136. Old outgasser efficiency: fast neutrons contribute only 20%
            // (1 - fastRatio * 0.8), thermal neutrons contribute 100%.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkOutEffPos = new BlockPos(2140, 240, 2140);
            level.setBlockAndUpdate(rbmkOutEffPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_OUTGASSER.get()
                    .defaultBlockState());
            var rbmkOutEff =
                (org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserBlockEntity)
                    level.getBlockEntity(rbmkOutEffPos);
            var rbmkOutEffLithium =
                net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation("hbm1201resource", "powder_lithium"));
            rbmkOutEff.inventory().setStackInSlot(0,
                new ItemStack(rbmkOutEffLithium, 1));
            RbmkReactors.register(level, rbmkOutEff);

            rbmkOutEff.receiveFlux(new RbmkFlux(1_000.0D, 1.0D));
            RbmkReactors.tick(level);
            double rbmkOutFast = rbmkOutEff.progress();
            rbmkOutEff.receiveFlux(new RbmkFlux(1_000.0D, 0.0D));
            RbmkReactors.tick(level);
            double rbmkOutSlow = rbmkOutEff.progress() - rbmkOutFast;
            boolean rbmkOutFastOk = Math.abs(rbmkOutFast - 200.0D) < 1.0E-6D;
            boolean rbmkOutSlowOk = Math.abs(rbmkOutSlow - 1_000.0D) < 1.0E-6D;
            if (!rbmkOutFastOk || !rbmkOutSlowOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk outgasser efficiency fast=" + rbmkOutFast
                        + " slow=" + rbmkOutSlow));
                fails++;
            }

            level.removeBlock(rbmkOutEffPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal(
                "[explosion] FAIL rbmk outgasser efficiency " + t));
            t.printStackTrace();
        }

        try {
            // 137. Old coldEnoughForManual: a rod above 200°C cannot be pulled by hand.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkManualPos = new BlockPos(2160, 240, 2160);
            level.setBlockAndUpdate(rbmkManualPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            var rbmkManual =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkManualPos);
            rbmkManual.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            RbmkReactors.register(level, rbmkManual);
            rbmkManual.rodStack().getOrCreateTag().putDouble(
                org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.TAG_HULL, 500.0D);
            boolean rbmkManualBlocked = !rbmkManual.canManuallyExtract();
            rbmkManual.rodStack().getOrCreateTag().putDouble(
                org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.TAG_HULL, 100.0D);
            boolean rbmkManualAllowed = rbmkManual.canManuallyExtract();
            if (!rbmkManualBlocked || !rbmkManualAllowed) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk manual extraction blocked="
                        + rbmkManualBlocked + " allowed=" + rbmkManualAllowed));
                fails++;
            }
            level.removeBlock(rbmkManualPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal(
                "[explosion] FAIL rbmk manual extraction " + t));
            t.printStackTrace();
        }

        try {
            // 138. RBMK rod item hazards: radiation rises with depletion; HOT follows hull heat.
            checks++;
            ItemStack rbmkHotStack = new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get());
            rbmkHotStack.getOrCreateTag().putDouble(
                org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.TAG_HULL, 500.0D);
            float rbmkRad = 0.0F;
            float rbmkHot = 0.0F;
            for (HazardEntry entry : HazardRegistry.of(rbmkHotStack)) {
                if (entry.type() == HazardType.RADIATION) {
                    rbmkRad = entry.level(rbmkHotStack, null);
                } else if (entry.type() == HazardType.HOT) {
                    rbmkHot = entry.level(rbmkHotStack, null);
                }
            }
            ItemStack rbmkColdStack = new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get());
            float rbmkColdHot = 0.0F;
            for (HazardEntry entry : HazardRegistry.of(rbmkColdStack)) {
                if (entry.type() == HazardType.HOT) {
                    rbmkColdHot = entry.level(rbmkColdStack, null);
                }
            }
            if (rbmkRad <= 0.0F || rbmkHot <= 0.0F || rbmkColdHot != 0.0F) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk rod hazard rad=" + rbmkRad
                        + " hot=" + rbmkHot + " coldHot=" + rbmkColdHot));
                fails++;
            }
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk rod hazard " + t));
            t.printStackTrace();
        }

        try {
            // 139. Breaking a channel with a 1,500°C hull triggers the old meltdown path.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkBreakPos = new BlockPos(2180, 240, 2180);
            level.setBlockAndUpdate(rbmkBreakPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            var rbmkBreak =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkBreakPos);
            rbmkBreak.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            RbmkReactors.register(level, rbmkBreak);
            rbmkBreak.rodStack().getOrCreateTag().putDouble(
                org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.TAG_HULL, 1_500.0D);
            boolean rbmkBreakMelted = org.ffp.hbm1201machine.common.rbmk.RbmkRodBlock
                .tryMeltdownOnBreak(level, rbmkBreakPos, rbmkBreak);
            boolean rbmkBreakGone = !(level.getBlockState(rbmkBreakPos).getBlock()
                instanceof org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlock);
            if (!rbmkBreakMelted || !rbmkBreakGone) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk hot break melted=" + rbmkBreakMelted
                        + " gone=" + rbmkBreakGone));
                fails++;
            }
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk hot break " + t));
            t.printStackTrace();
        }

        try {
            // 140. Old control-rod surge: inserting from 90% toward 100% adds a positive
            // reactivity term; withdrawing has no surge.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkSurgePos = new BlockPos(2200, 240, 2200);
            level.setBlockAndUpdate(rbmkSurgePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONTROL.get()
                    .defaultBlockState());
            var rbmkSurge =
                (org.ffp.hbm1201machine.common.rbmk.RbmkControlRodBlockEntity)
                    level.getBlockEntity(rbmkSurgePos);
            RbmkReactors.register(level, rbmkSurge);
            rbmkSurge.setInsertion(0.9D);
            rbmkSurge.setTarget(0.95D);
            double rbmkSurgeIn = rbmkSurge.surge();
            rbmkSurge.setTarget(0.5D);
            double rbmkSurgeOut = rbmkSurge.surge();
            if (rbmkSurgeIn <= 0.0D || rbmkSurgeOut != 0.0D) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk control surge in=" + rbmkSurgeIn
                        + " out=" + rbmkSurgeOut));
                fails++;
            }
            level.removeBlock(rbmkSurgePos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk control surge " + t));
            t.printStackTrace();
        }

        try {
            // 141. Large turbine steam tiers: hotsteam 1 -> 10 steam + 2 FE; ultrahotsteam
            // 1 -> 10 superhotsteam + 120 FE (old FT_Coolable table).
            checks++;
            var hotSteam = net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(
                new ResourceLocation("hbm1201resource", "hotsteam"));
            var ultraHotSteam = net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(
                new ResourceLocation("hbm1201resource", "ultrahotsteam"));
            var hotTier = org.ffp.hbm1201machine.common.machine.behavior
                .LargeTurbineBehavior.tierFor(hotSteam);
            var ultraTier = org.ffp.hbm1201machine.common.machine.behavior
                .LargeTurbineBehavior.tierFor(ultraHotSteam);
            boolean rbmkTurbineTiers = hotTier != null && hotTier.inputMb() == 1
                && hotTier.outputMb() == 10 && hotTier.fe() == 2
                && ultraTier != null && ultraTier.inputMb() == 1
                && ultraTier.outputMb() == 10 && ultraTier.fe() == 120;
            if (!rbmkTurbineTiers) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL turbine steam tiers hot=" + hotTier
                        + " ultra=" + ultraTier));
                fails++;
            }
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL turbine steam tiers " + t));
            t.printStackTrace();
        }

        try {
            // 142. RBMK tool target: a console more than 16 blocks from the reactor still
            // builds its 15x15 grid when bound with setTarget().
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkToolFuelPos = new BlockPos(2220, 240, 2220);
            BlockPos rbmkToolConsolePos = new BlockPos(2245, 240, 2220);
            level.setBlockAndUpdate(rbmkToolFuelPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkToolConsolePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONSOLE.get()
                    .defaultBlockState());
            var rbmkToolFuel =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkToolFuelPos);
            var rbmkToolConsole =
                (org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity)
                    level.getBlockEntity(rbmkToolConsolePos);
            rbmkToolFuel.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_PO210BE.get()));
            RbmkReactors.register(level, rbmkToolFuel);
            RbmkReactors.register(level, rbmkToolConsole);
            rbmkToolConsole.setTarget(rbmkToolFuelPos);
            boolean rbmkToolBound = rbmkToolConsole.buildPacket(0).cells().size() == 1
                && rbmkToolFuelPos.equals(rbmkToolConsole.target());
            if (!rbmkToolBound) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk tool target cells="
                        + rbmkToolConsole.buildPacket(0).cells().size()
                        + " target=" + rbmkToolConsole.target()));
                fails++;
            }
            level.removeBlock(rbmkToolFuelPos, false);
            level.removeBlock(rbmkToolConsolePos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk tool target " + t));
            t.printStackTrace();
        }

        try {
            // 143. RTTY gauge: the first channel listens on its channel and stores the signal.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkGaugePos = new BlockPos(2260, 240, 2260);
            level.setBlockAndUpdate(rbmkGaugePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_GAUGE.get()
                    .defaultBlockState());
            var rbmkGauge =
                (org.ffp.hbm1201machine.common.rbmk.RbmkGaugeBlockEntity)
                    level.getBlockEntity(rbmkGaugePos);
            String rbmkGaugeChannel = "rbmk_gauge_selftest";
            rbmkGauge.applyConfig(1, 0, new int[]{0x00FF00, 0, 0, 0},
                new String[]{"Test", "", "", ""},
                new String[]{rbmkGaugeChannel, "", "", ""},
                new long[]{0, 0, 0, 0}, new long[]{100, 100, 100, 100});
            org.ffp.hbm1201machine.common.radio.RttySystem.broadcast(
                level, rbmkGaugeChannel, 123);
            org.ffp.hbm1201machine.common.radio.RttySystem.publish(source.getServer());
            rbmkGauge.update(null);
            boolean rbmkGaugeRead = rbmkGauge.gauges()[0].active()
                && rbmkGauge.gauges()[0].value() == 123L
                && rbmkGauge.gauges()[0].color() == 0x00FF00
                && "Test".equals(rbmkGauge.gauges()[0].label());
            if (!rbmkGaugeRead) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk gauge value="
                        + rbmkGauge.gauges()[0].value() + " active="
                        + rbmkGauge.gauges()[0].active() + " color="
                        + Integer.toHexString(rbmkGauge.gauges()[0].color())));
                fails++;
            }
            level.removeBlock(rbmkGaugePos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk gauge " + t));
            t.printStackTrace();
        }

        try {
            // 162. Gauge config packet: multibyte labels/channels survive the wire format.
            checks++;
            String label = "反应堆平均温度";
            String channel = "温度通道";
            var buffer = new net.minecraft.network.FriendlyByteBuf(
                io.netty.buffer.Unpooled.buffer());
            var packet = new org.ffp.hbm1201machine.common.network.RbmkGaugeConfigPacket(
                new BlockPos(0, 0, 0), 1, 0, new int[]{0xFFFFFF, 0, 0, 0},
                new String[]{label, "", "", ""}, new String[]{channel, "", "", ""},
                new long[]{0, 0, 0, 0}, new long[]{1, 1, 1, 1});
            org.ffp.hbm1201machine.common.network.RbmkGaugeConfigPacket.encode(packet, buffer);
            var decoded =
                org.ffp.hbm1201machine.common.network.RbmkGaugeConfigPacket.decode(buffer);
            if (!label.equals(decoded.labels()[0]) || !channel.equals(decoded.channels()[0])) {
                fails++;
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk gauge packet label=" + decoded.labels()[0]
                        + " channel=" + decoded.channels()[0]));
            }
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk gauge packet " + t));
            t.printStackTrace();
        }

        try {
            // 144. Numitron: one RTTY channel drives its seven-segment value.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkNumitronPos = new BlockPos(2280, 240, 2280);
            level.setBlockAndUpdate(rbmkNumitronPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_NUMITRON.get()
                    .defaultBlockState());
            var rbmkNumitron =
                (org.ffp.hbm1201machine.common.rbmk.RbmkNumitronBlockEntity)
                    level.getBlockEntity(rbmkNumitronPos);
            String rbmkNumitronChannel = "rbmk_numitron_selftest";
            rbmkNumitron.applyConfig(1, 0, 1, 1,
                new String[]{"Test", ""},
                new String[]{rbmkNumitronChannel, ""});
            org.ffp.hbm1201machine.common.radio.RttySystem.broadcast(
                level, rbmkNumitronChannel, 456);
            org.ffp.hbm1201machine.common.radio.RttySystem.publish(source.getServer());
            rbmkNumitron.update(null);
            boolean rbmkNumitronRead = rbmkNumitron.displays()[0].active()
                && rbmkNumitron.displays()[0].value() == 456L
                && rbmkNumitron.displays()[0].shortenNumber()
                && rbmkNumitron.displays()[0].leadingZeroes();
            if (!rbmkNumitronRead) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk numitron value="
                        + rbmkNumitron.displays()[0].value()));
                fails++;
            }
            level.removeBlock(rbmkNumitronPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk numitron " + t));
            t.printStackTrace();
        }

        try {
            // 145. Graph: pushValue shifts the 30-sample ring; min/max bounds are sorted.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkGraphPos = new BlockPos(2300, 240, 2300);
            level.setBlockAndUpdate(rbmkGraphPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_GRAPH.get()
                    .defaultBlockState());
            var rbmkGraph =
                (org.ffp.hbm1201machine.common.rbmk.RbmkGraphBlockEntity)
                    level.getBlockEntity(rbmkGraphPos);
            rbmkGraph.applyConfig(1, 0, new String[]{"Test", ""},
                new String[]{"rbmk_graph_selftest", ""}, 1,
                new long[]{1_000, 0}, 1, new long[]{500, 100});
            rbmkGraph.graphs()[0].pushValue(123);
            boolean rbmkGraphRead = rbmkGraph.graphs()[0].active()
                && rbmkGraph.graphs()[0].values()[29] == 123L
                && rbmkGraph.graphs()[0].min() == 500L
                && rbmkGraph.graphs()[0].max() == 1_000L
                && rbmkGraph.graphs()[0].minBound()
                && rbmkGraph.graphs()[0].maxBound();
            if (!rbmkGraphRead) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk graph last="
                        + rbmkGraph.graphs()[0].values()[29] + " min="
                        + rbmkGraph.graphs()[0].min() + " max="
                        + rbmkGraph.graphs()[0].max()));
                fails++;
            }
            level.removeBlock(rbmkGraphPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk graph " + t));
            t.printStackTrace();
        }

        try {
            // 146. Keypad: a non-polling key broadcasts its command once on click.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkKeypadPos = new BlockPos(2320, 240, 2320);
            level.setBlockAndUpdate(rbmkKeypadPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_KEYPAD.get()
                    .defaultBlockState());
            var rbmkKeypad =
                (org.ffp.hbm1201machine.common.rbmk.RbmkKeypadBlockEntity)
                    level.getBlockEntity(rbmkKeypadPos);
            String rbmkKeypadChannel = "rbmk_keypad_selftest";
            rbmkKeypad.applyConfig(1, 0, new int[]{0x00FF00, 0, 0, 0},
                new String[]{"Test", "", "", ""},
                new String[]{rbmkKeypadChannel, "", "", ""},
                new String[]{"go", "", "", ""});
            rbmkKeypad.press(0);
            org.ffp.hbm1201machine.common.radio.RttySystem.publish(source.getServer());
            var rbmkKeypadSignal = org.ffp.hbm1201machine.common.radio.RttySystem
                .listen(level, rbmkKeypadChannel);
            boolean rbmkKeypadSent = rbmkKeypadSignal != null
                && "go".equals(String.valueOf(rbmkKeypadSignal.signal()));
            if (!rbmkKeypadSent) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk keypad signal="
                        + (rbmkKeypadSignal == null ? "null" : rbmkKeypadSignal.signal())));
                fails++;
            }
            level.removeBlock(rbmkKeypadPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk keypad " + t));
            t.printStackTrace();
        }

        try {
            // 147. Lever: flipping to ON sends commandOn after the 10-step animation.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkLeverPos = new BlockPos(2340, 240, 2340);
            level.setBlockAndUpdate(rbmkLeverPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_LEVER.get()
                    .defaultBlockState());
            var rbmkLever =
                (org.ffp.hbm1201machine.common.rbmk.RbmkLeverBlockEntity)
                    level.getBlockEntity(rbmkLeverPos);
            String rbmkLeverChannel = "rbmk_lever_selftest";
            rbmkLever.applyConfig(1, 0, new String[]{"Test", ""},
                new String[]{rbmkLeverChannel, ""},
                new String[]{"on", ""}, new String[]{"off", ""});
            rbmkLever.flip(0);
            for (int i = 0; i < 10; i++) rbmkLever.levers()[0].update(level, rbmkLeverPos);
            org.ffp.hbm1201machine.common.radio.RttySystem.publish(source.getServer());
            var rbmkLeverSignal = org.ffp.hbm1201machine.common.radio.RttySystem
                .listen(level, rbmkLeverChannel);
            boolean rbmkLeverSent = rbmkLever.levers()[0].state()
                && rbmkLeverSignal != null
                && "on".equals(String.valueOf(rbmkLeverSignal.signal()));
            if (!rbmkLeverSent) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk lever state="
                        + rbmkLever.levers()[0].state() + " signal="
                        + (rbmkLeverSignal == null ? "null" : rbmkLeverSignal.signal())));
                fails++;
            }
            level.removeBlock(rbmkLeverPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk lever " + t));
            t.printStackTrace();
        }

        try {
            // 148. Display: target-centred 7x7 grid picks up the fuel column at its centre.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkDisplayFuelPos = new BlockPos(2360, 240, 2360);
            BlockPos rbmkDisplayPos = new BlockPos(2365, 240, 2360);
            level.setBlockAndUpdate(rbmkDisplayFuelPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkDisplayPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_DISPLAY.get()
                    .defaultBlockState());
            var rbmkDisplayFuel =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkDisplayFuelPos);
            var rbmkDisplay =
                (org.ffp.hbm1201machine.common.rbmk.RbmkDisplayBlockEntity)
                    level.getBlockEntity(rbmkDisplayPos);
            rbmkDisplayFuel.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_PO210BE.get()));
            RbmkReactors.register(level, rbmkDisplayFuel);
            RbmkReactors.register(level, rbmkDisplay);
            rbmkDisplay.setTarget(rbmkDisplayFuelPos);
            rbmkDisplay.rotate();
            var rbmkDisplayCell = rbmkDisplay.cell(24);
            boolean rbmkDisplayOk = rbmkDisplayCell != null
                && rbmkDisplayCell.columnType()
                    == org.ffp.hbm1201machine.common.rbmk.RbmkConsoleColumnType.FUEL;
            if (!rbmkDisplayOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk display cell=" + rbmkDisplayCell));
                fails++;
            }
            level.removeBlock(rbmkDisplayFuelPos, false);
            level.removeBlock(rbmkDisplayPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk display " + t));
            t.printStackTrace();
        }

        try {
            // 149. Terminal: chan/send commands push history and broadcast the payload.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkTerminalPos = new BlockPos(2380, 240, 2380);
            level.setBlockAndUpdate(rbmkTerminalPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_TERMINAL.get()
                    .defaultBlockState());
            var rbmkTerminal =
                (org.ffp.hbm1201machine.common.rbmk.RbmkTerminalBlockEntity)
                    level.getBlockEntity(rbmkTerminalPos);
            rbmkTerminal.eval(level, "chan rbmk_terminal_selftest");
            rbmkTerminal.eval(level, "send go");
            org.ffp.hbm1201machine.common.radio.RttySystem.publish(source.getServer());
            var rbmkTerminalSignal = org.ffp.hbm1201machine.common.radio.RttySystem
                .listen(level, "rbmk_terminal_selftest");
            boolean rbmkTerminalOk = rbmkTerminalSignal != null
                && "go".equals(String.valueOf(rbmkTerminalSignal.signal()))
                && rbmkTerminal.channel().equals("rbmk_terminal_selftest")
                && rbmkTerminal.history()[0] != null
                && !rbmkTerminal.history()[0].isEmpty();
            if (!rbmkTerminalOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk terminal signal="
                        + (rbmkTerminalSignal == null ? "null" : rbmkTerminalSignal.signal())
                        + " channel=" + rbmkTerminal.channel()));
                fails++;
            }
            level.removeBlock(rbmkTerminalPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk terminal " + t));
            t.printStackTrace();
        }

        try {
            // 150. Self-moderated rods: rbmk_rod_mod turns the source's fast flux thermal
            // before receiving it; a plain rbmk_rod receives the same stream unchanged.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rbmkModSourcePos = new BlockPos(2400, 240, 2400);
            BlockPos rbmkModRodPos = rbmkModSourcePos.east();
            BlockPos rbmkPlainRodPos = rbmkModSourcePos.north();
            BlockPos rbmkControlModPos = rbmkModSourcePos.south();
            level.setBlockAndUpdate(rbmkModRodPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD_MOD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkPlainRodPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(rbmkControlModPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONTROL_MOD.get()
                    .defaultBlockState());
            var rbmkModRod =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkModRodPos);
            var rbmkPlainRod =
                (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                    level.getBlockEntity(rbmkPlainRodPos);
            var rbmkControlMod =
                (org.ffp.hbm1201machine.common.rbmk.RbmkControlRodBlockEntity)
                    level.getBlockEntity(rbmkControlModPos);
            rbmkModRod.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            rbmkPlainRod.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            RbmkFuelDefinition rbmkFastFuel = RbmkFuelDefinition.basic(
                new ResourceLocation("hbm1201nuclear", "selftest_rbmk_fast"),
                10_000.0D, 0.0D, 0.0D, 0xFFFFFF);
            DummyRbmkFuelRod rbmkModSource =
                new DummyRbmkFuelRod(rbmkModSourcePos, rbmkFastFuel, 100.0D);
            RbmkReactors.register(level, rbmkModSource);
            RbmkReactors.register(level, rbmkModRod);
            RbmkReactors.register(level, rbmkPlainRod);
            RbmkReactors.register(level, rbmkControlMod);
            RbmkReactors.tick(level);

            double rbmkModExpectedRatio = 1.0D - Math.max(0.0D, Math.min(1.0D,
                RbmkRules.get(level).moderatorEfficiency()));
            boolean rbmkModOk = rbmkModRod.selfModerated()
                && Math.abs(rbmkModRod.moderatorEfficiency() - 1.0D) < 1.0E-6D
                && rbmkControlMod.selfModerated()
                && Math.abs(rbmkControlMod.moderatorEfficiency() - 1.0D) < 1.0E-6D
                && rbmkModRod.receivedFlux().quantity() > 0.0D
                && rbmkPlainRod.receivedFlux().quantity() > 0.0D
                && Math.abs(rbmkModRod.receivedFlux().fastRatio()
                    - rbmkModExpectedRatio) < 1.0E-6D
                && Math.abs(rbmkPlainRod.receivedFlux().fastRatio() - 1.0D) < 1.0E-6D;
            if (!rbmkModOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk moderated rod ratio="
                        + rbmkModRod.receivedFlux().fastRatio() + " expected="
                        + rbmkModExpectedRatio + " plain="
                        + rbmkPlainRod.receivedFlux().fastRatio() + " self="
                        + rbmkModRod.selfModerated()));
                fails++;
            }
            level.removeBlock(rbmkModRodPos, false);
            level.removeBlock(rbmkPlainRodPos, false);
            level.removeBlock(rbmkControlModPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk rod mod " + t));
            t.printStackTrace();
        }

        try {
            // 151. ReaSim fuel: a diagonal target receives the 0.75x eight-way stream that a
            // normal four-direction fuel channel would never reach.
            checks++;
            RbmkReactors.clear(level);
            BlockPos reaSimSourcePos = new BlockPos(2420, 240, 2420);
            BlockPos reaSimEastPos = reaSimSourcePos.east();
            BlockPos reaSimNorthPos = reaSimSourcePos.north();
            BlockPos reaSimTargetPos = reaSimSourcePos.offset(1, 0, 1);
            RbmkFuelDefinition reaSimFuel = RbmkFuelDefinition.basic(
                new ResourceLocation("hbm1201nuclear", "selftest_reasim_fast"),
                10_000.0D, 0.0D, 0.0D, 0xFFFFFF);
            DummyRbmkFuelRod reaSimSource =
                new DummyRbmkFuelRod(reaSimSourcePos, reaSimFuel, 100.0D, true);
            DummyRbmkFuelRod reaSimTarget =
                new DummyRbmkFuelRod(reaSimTargetPos, reaSimFuel);
            DummyRbmkColumn reaSimEast =
                new DummyRbmkColumn(reaSimEastPos, RbmkColumnKind.BLANK);
            DummyRbmkColumn reaSimNorth =
                new DummyRbmkColumn(reaSimNorthPos, RbmkColumnKind.BLANK);
            RbmkReactors.register(level, reaSimSource);
            RbmkReactors.register(level, reaSimTarget);
            RbmkReactors.register(level, reaSimEast);
            RbmkReactors.register(level, reaSimNorth);
            RbmkReactors.tick(level);

            boolean reaSimOk = reaSimSource.reaSim()
                && reaSimTarget.receivedFlux().quantity() > 0.0D
                && Math.abs(reaSimTarget.receivedFlux().quantity() - 75.0D) < 1.0E-6D;
            if (!reaSimOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk reasim flux="
                        + reaSimTarget.receivedFlux().quantity()));
                fails++;
            }
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk reasim flux " + t));
            t.printStackTrace();
        }

        try {
            // 152. ReaSim boilers: every column equalises water/steam with its neighbours and
            // converts heat into steam; the inlet/outlet side blocks move those buffers.
            checks++;
            RbmkRules reaSimBefore = RbmkRules.get(level);
            RbmkRules reaSimBoilerRules = reaSimBefore.withReaSimBoilers(true, 0.5D);
            RbmkRules.installSource(() -> reaSimBoilerRules);
            BlockPos boilerAPos = new BlockPos(2440, 240, 2440);
            BlockPos boilerBPos = boilerAPos.east();
            BlockPos inletPos = boilerBPos.south();
            BlockPos outletPos = boilerAPos.north();
            try {
                RbmkReactors.clear(level);
                level.setBlockAndUpdate(boilerAPos,
                    org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BLANK.get()
                        .defaultBlockState());
                level.setBlockAndUpdate(boilerBPos,
                    org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BLANK.get()
                        .defaultBlockState());
                level.setBlockAndUpdate(inletPos,
                    org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_STEAM_INLET.get()
                        .defaultBlockState());
                level.setBlockAndUpdate(outletPos,
                    org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_STEAM_OUTLET.get()
                        .defaultBlockState());
                var boilerA = (org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity)
                    level.getBlockEntity(boilerAPos);
                var boilerB = (org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity)
                    level.getBlockEntity(boilerBPos);
                var inlet = (org.ffp.hbm1201machine.common.rbmk.RbmkSteamPortBlockEntity)
                    level.getBlockEntity(inletPos);
                var outlet = (org.ffp.hbm1201machine.common.rbmk.RbmkSteamPortBlockEntity)
                    level.getBlockEntity(outletPos);
                boilerA.setReasimWater(2_000);
                boilerA.setReasimSteam(500);
                boilerA.addHeat(480.0D);
                boilerB.addHeat(480.0D);
                inlet.tank().setAmount(1_000);
                RbmkReactors.register(level, boilerA);
                RbmkReactors.register(level, boilerB);
                RbmkReactors.tick(level);

                boolean boiled = boilerA.reasimWater() + boilerB.reasimWater() < 2_000
                    && boilerA.reasimSteam() + boilerB.reasimSteam() > 500
                    && boilerA.heat() < 500.0D && boilerB.heat() < 500.0D;
                org.ffp.hbm1201machine.common.rbmk.RbmkSteamPortBlockEntity.tick(inlet);
                boolean inletOk = inlet.tank().getAmount() == 0
                    && boilerA.reasimWater() + boilerB.reasimWater() >= 1_500;
                int steamBefore = boilerA.reasimSteam() + boilerB.reasimSteam();
                org.ffp.hbm1201machine.common.rbmk.RbmkSteamPortBlockEntity.tick(outlet);
                boolean outletOk = outlet.tank().getAmount() > 0
                    && boilerA.reasimSteam() + boilerB.reasimSteam() < steamBefore;
                if (!boiled || !inletOk || !outletOk) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL rbmk reasim boiler boiled=" + boiled
                            + " inlet=" + inletOk + " outlet=" + outletOk
                            + " water=" + (boilerA.reasimWater() + boilerB.reasimWater())
                            + " steam=" + (boilerA.reasimSteam() + boilerB.reasimSteam())));
                    fails++;
                }
            } finally {
                RbmkRules.installSource(() -> reaSimBefore);
            }
            level.removeBlock(boilerAPos, false);
            level.removeBlock(boilerBPos, false);
            level.removeBlock(inletPos, false);
            level.removeBlock(outletPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk reasim boiler " + t));
            t.printStackTrace();
        }

        try {
            // 153. ReaSim control rod: refuses to move without 5,000 HE, then consumes one
            // charge for the first movement tick.
            checks++;
            RbmkReactors.clear(level);
            BlockPos reaSimControlPos = new BlockPos(2460, 240, 2460);
            level.setBlockAndUpdate(reaSimControlPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONTROL_REASIM.get()
                    .defaultBlockState());
            var reaSimControl =
                (org.ffp.hbm1201machine.common.rbmk.RbmkControlRodBlockEntity)
                    level.getBlockEntity(reaSimControlPos);
            boolean unpowered = reaSimControl.reaSim()
                && reaSimControl.requiresPower() && !reaSimControl.hasPower();
            var controlEnergy = reaSimControl.getCapability(
                net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY,
                net.minecraft.core.Direction.DOWN).orElse(null);
            int accepted = controlEnergy == null ? 0
                : controlEnergy.receiveEnergy(
                    org.ffp.hbm1201machine.common.rbmk.RbmkControlRodBlockEntity
                        .POWER_PER_MOVE, false);
            boolean charged = accepted ==
                org.ffp.hbm1201machine.common.rbmk.RbmkControlRodBlockEntity.POWER_PER_MOVE
                && reaSimControl.hasPower();
            RbmkReactors.register(level, reaSimControl);
            reaSimControl.setTarget(0.0D);
            RbmkReactors.tick(level);
            boolean moved = reaSimControl.insertion() < 1.0D
                && !reaSimControl.hasPower();
            if (!unpowered || !charged || !moved) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk reasim control unpowered=" + unpowered
                        + " charged=" + charged + " moved=" + moved + " insertion="
                        + reaSimControl.insertion()));
                fails++;
            }
            level.removeBlock(reaSimControlPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk reasim control " + t));
            t.printStackTrace();
        }

        try {
            // 154. Crane console: bind, pick a rod out of one channel, then drop it into another.
            checks++;
            RbmkReactors.clear(level);
            BlockPos cranePos = new BlockPos(2480, 240, 2480);
            BlockPos craneRodA = new BlockPos(2480, 240, 2481);
            BlockPos craneRodB = new BlockPos(2480, 240, 2482);
            level.setBlockAndUpdate(cranePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CRANE_CONSOLE.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(craneRodA,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(craneRodB,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            var crane = (org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlockEntity)
                level.getBlockEntity(cranePos);
            var craneRodAE = (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                level.getBlockEntity(craneRodA);
            var craneRodBE = (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                level.getBlockEntity(craneRodB);
            craneRodAE.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            crane.setTarget(craneRodA);
            boolean craneSetup = crane.isSetUp() && crane.targetPos().equals(craneRodA);
            crane.load();
            for (int i = 0; i < 30; i++) {
                org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlockEntity.tick(crane);
            }
            boolean cranePicked = crane.hasItemLoaded() && !craneRodAE.hasFuel();
            crane.setTarget(craneRodB);
            crane.load();
            for (int i = 0; i < 30; i++) {
                org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlockEntity.tick(crane);
            }
            boolean cranePlaced = !crane.hasItemLoaded() && craneRodBE.hasFuel();
            if (!craneSetup || !cranePicked || !cranePlaced) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk crane setup=" + craneSetup + " picked="
                        + cranePicked + " placed=" + cranePlaced));
                fails++;
            }
            level.removeBlock(cranePos, false);
            level.removeBlock(craneRodA, false);
            level.removeBlock(craneRodB, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk crane " + t));
            t.printStackTrace();
        }

        try {
            // 155. Fluid loader: its capability relays water into an adjacent boiler feed tank.
            checks++;
            RbmkReactors.clear(level);
            BlockPos loaderBoilerPos = new BlockPos(2500, 240, 2500);
            BlockPos loaderPos = loaderBoilerPos.north();
            level.setBlockAndUpdate(loaderBoilerPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BOILER.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(loaderPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_LOADER.get()
                    .defaultBlockState());
            var loader = (org.ffp.hbm1201machine.common.rbmk.RbmkLoaderBlockEntity)
                level.getBlockEntity(loaderPos);
            var loaderBoiler = (org.ffp.hbm1201machine.common.rbmk.RbmkBoilerBlockEntity)
                level.getBlockEntity(loaderBoilerPos);
            var loaderHandler = loader.getCapability(
                net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,
                net.minecraft.core.Direction.UP).orElse(null);
            int loaderFilled = loaderHandler == null ? 0 : loaderHandler.fill(
                new net.minecraftforge.fluids.FluidStack(
                    net.minecraft.world.level.material.Fluids.WATER, 1_000),
                net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            boolean loaderOk = loader.target() == loaderBoiler
                && loaderFilled == 1_000 && loaderBoiler.feedTank().getAmount() == 1_000;
            if (!loaderOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk loader filled=" + loaderFilled + " feed="
                        + loaderBoiler.feedTank().getAmount() + " target="
                        + (loader.target() == loaderBoiler)));
                fails++;
            }
            level.removeBlock(loaderPos, false);
            level.removeBlock(loaderBoilerPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk loader " + t));
            t.printStackTrace();
        }

        try {
            // 156. RTTY instrument blocks expose a horizontal facing for the 3D panel renderer.
            checks++;
            var instrumentBlocks = new net.minecraft.world.level.block.Block[]{
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_GAUGE.get(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_INDICATOR.get(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_NUMITRON.get(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_GRAPH.get(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_KEYPAD.get(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_LEVER.get(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_TERMINAL.get()
            };
            for (net.minecraft.world.level.block.Block block : instrumentBlocks) {
                if (!block.defaultBlockState().hasProperty(
                    org.ffp.hbm1201machine.common.rbmk.RbmkInstrumentBlock.FACING)) {
                    source.sendFailure(Component.literal(
                        "[explosion] FAIL rbmk instrument facing " + block));
                    fails++;
                    break;
                }
            }
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk instrument facing "
                + t));
            t.printStackTrace();
        }

        try {
            // 157. Console/display expose facing; the console syncs its 15x15 grid to the client
            // for the 3D panel.
            checks++;
            RbmkReactors.clear(level);
            BlockPos consolePos = new BlockPos(2520, 240, 2520);
            BlockPos consoleRodPos = consolePos.east();
            level.setBlockAndUpdate(consolePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONSOLE.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(consoleRodPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            var console = (org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity)
                level.getBlockEntity(consolePos);
            var consoleRod = (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                level.getBlockEntity(consoleRodPos);
            consoleRod.inventory().setStackInSlot(0, new ItemStack(
                org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_HEU235.get()));
            RbmkReactors.register(level, console);
            RbmkReactors.register(level, consoleRod);
            for (int i = 0; i < 10; i++) RbmkReactors.tick(level);
            console.refreshNow();

            boolean consoleGrid = false;
            int[] consoleCells = console.syncedCells();
            for (int i = 0; i < org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity
                .GRID_SIZE; i++) {
                if (consoleCells[i * 4] >= 0) {
                    consoleGrid = true;
                    break;
                }
            }
            boolean consoleFacing = console.getBlockState().hasProperty(
                org.ffp.hbm1201machine.common.rbmk.RbmkInstrumentBlock.FACING);
            boolean displayFacing = org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_DISPLAY
                .get().defaultBlockState().hasProperty(
                    org.ffp.hbm1201machine.common.rbmk.RbmkInstrumentBlock.FACING);
            if (!consoleGrid || !consoleFacing || !displayFacing) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk console panel grid=" + consoleGrid
                        + " consoleFacing=" + consoleFacing
                        + " displayFacing=" + displayFacing));
                fails++;
            }
            level.removeBlock(consolePos, false);
            level.removeBlock(consoleRodPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk console panel " + t));
            t.printStackTrace();
        }

        try {
            // 158. Instruments do not join the reactor graph: a console beside a fuel channel
            // must not change column count, total heat or the process group.
            checks++;
            RbmkReactors.clear(level);
            BlockPos graphFuelPos = new BlockPos(2540, 240, 2540);
            BlockPos graphConsolePos = graphFuelPos.west();
            level.setBlockAndUpdate(graphFuelPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            level.setBlockAndUpdate(graphConsolePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONSOLE.get()
                    .defaultBlockState());
            var graphFuel = (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                level.getBlockEntity(graphFuelPos);
            var graphConsole = (org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity)
                level.getBlockEntity(graphConsolePos);
            graphConsole.addHeat(1_000.0D);
            RbmkReactors.register(level, graphFuel);
            RbmkReactors.register(level, graphConsole);
            for (int i = 0; i < 10; i++) RbmkReactors.tick(level);
            graphConsole.refreshNow();
            var graphReactor = RbmkReactors.find(level, graphFuelPos);
            boolean graphOk = graphReactor != null
                && graphReactor.view().columnCount() == 1
                && graphReactor.view().totalHeat() < 500.0D
                && graphConsole.snapshot() != null;
            if (!graphOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk graph columns="
                        + (graphReactor == null ? -1 : graphReactor.view().columnCount())
                        + " heat=" + (graphReactor == null ? -1
                            : graphReactor.view().totalHeat())
                        + " snapshot=" + (graphConsole.snapshot() != null)));
                fails++;
            }
            level.removeBlock(graphFuelPos, false);
            level.removeBlock(graphConsolePos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk graph " + t));
            t.printStackTrace();
        }

        try {
            // 159. Glass lids round-trip through NBT and clear both flags when removed.
            checks++;
            BlockPos lidPos = new BlockPos(2550, 240, 2550);
            level.setBlockAndUpdate(lidPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_BLANK.get()
                    .defaultBlockState());
            var lidColumn = (org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity)
                level.getBlockEntity(lidPos);
            lidColumn.setLid(true, true);
            CompoundTag lidTag = lidColumn.saveWithoutMetadata();
            lidColumn.load(lidTag);
            boolean glassLid = lidColumn.hasLid() && lidColumn.hasGlassLid();
            lidColumn.setLid(false);
            boolean lidCleared = !lidColumn.hasLid() && !lidColumn.hasGlassLid();
            if (!glassLid || !lidCleared) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk glass lid saved=" + glassLid
                        + " cleared=" + lidCleared));
                fails++;
            }
            level.removeBlock(lidPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk glass lid " + t));
            t.printStackTrace();
        }

        try {
            // 160. Outgasser table: the expanded lithium/gold/thorium/coal/PVC/potato entries.
            checks++;
            boolean outgasserTable = org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserRecipes
                .all().size() >= 12;
            var coalRecipe = org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserRecipes
                .find(new ItemStack(net.minecraft.world.item.Items.COAL));
            var potatoRecipe = org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserRecipes
                .find(new ItemStack(net.minecraft.world.item.Items.POTATO));
            var lithiumRecipe = org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserRecipes
                .find(new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS
                    .getValue(new ResourceLocation("hbm1201resource",
                        "powder_lithium_tiny"))));
            boolean outgasserMappings = coalRecipe != null
                && coalRecipe.output() != null && coalRecipe.output().getItem()
                    == net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                        new ResourceLocation("hbm1201resource", "oil_tar"))
                && potatoRecipe != null && potatoRecipe.output() != null
                && potatoRecipe.output().getItem()
                    == net.minecraft.world.item.Items.POISONOUS_POTATO
                && lithiumRecipe != null && lithiumRecipe.tritium() == 100;
            if (!outgasserTable || !outgasserMappings) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk outgasser table=" + outgasserTable
                        + " coal=" + (coalRecipe != null)
                        + " potato=" + (potatoRecipe != null)
                        + " lithium=" + (lithiumRecipe != null)));
                fails++;
            }
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk outgasser " + t));
            t.printStackTrace();
        }

        try {
            // 161. Heat exchanger: generic feed tank selects water -> steam and consumes heat.
            checks++;
            RbmkReactors.clear(level);
            BlockPos heaterPos = new BlockPos(2560, 240, 2560);
            level.setBlockAndUpdate(heaterPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_HEATER.get()
                    .defaultBlockState());
            var heater = (org.ffp.hbm1201machine.common.rbmk.RbmkHeaterBlockEntity)
                level.getBlockEntity(heaterPos);
            heater.feedTank().setFluid(net.minecraft.world.level.material.Fluids.WATER);
            heater.feedTank().setAmount(1_000);
            heater.addHeat(480.0D);
            RbmkReactors.register(level, heater);
            RbmkReactors.tick(level);
            var steamFluid = net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(
                new ResourceLocation("hbm1201resource", "steam"));
            boolean heaterOk = steamFluid != null
                && heater.productTank().getAmount() > 0
                && heater.productTank().getFluidStack().getFluid() == steamFluid
                && heater.feedTank().getAmount() < 1_000
                && heater.heat() < 500.0D;
            if (!heaterOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk heater product="
                        + heater.productTank().getFluidStack() + " feed="
                        + heater.feedTank().getAmount() + " heat=" + heater.heat()));
                fails++;
            }
            level.removeBlock(heaterPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk heater " + t));
            t.printStackTrace();
        }

        try {
            // 163. ROR reader: an adjacent fuel column's columnheat reaches an RTTY channel.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rorRodPos = new BlockPos(2600, 240, 2600);
            level.setBlockAndUpdate(rorRodPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            var rorFuel = (org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity)
                level.getBlockEntity(rorRodPos);
            rorFuel.addHeat(103.0D); // starts at 20, so the reported value is 123

            BlockPos rorReaderPos = rorRodPos.above();
            level.setBlockAndUpdate(rorReaderPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_READER.get()
                    .defaultBlockState()
                    .setValue(RadioTorchReaderBlock.FACING, Direction.UP));
            var rorReader = (RadioTorchReaderBlockEntity)
                level.getBlockEntity(rorReaderPos);
            rorReader.applyConfig(true, new String[] {"ror.test"}, new String[] {"columnheat"});
            rorReader.serverTick();
            RttySystem.publish(level.getServer());
            RttySystem.Channel rorSignal = RttySystem.listen(level, "ror.test");
            boolean rorReaderOk = rorSignal != null
                && "123".equals(String.valueOf(rorSignal.signal()))
                && "123".equals(rorFuel.provideRORValue("VAL:columnheat"))
                && rorFuel.provideRORValue("VAL:unknown") == null;
            if (!rorReaderOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL ror reader signal="
                        + (rorSignal == null ? "null" : rorSignal.signal())
                        + " columnheat=" + rorFuel.provideRORValue("VAL:columnheat")));
                fails++;
            }
            level.removeBlock(rorReaderPos, false);
            level.removeBlock(rorRodPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL ror reader " + t));
            t.printStackTrace();
        }

        try {
            // 164. ROR controller: setrods/extendrods move a manual rod's target; parsing works.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rorControlPos = new BlockPos(2604, 240, 2600);
            level.setBlockAndUpdate(rorControlPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONTROL.get()
                    .defaultBlockState());
            var rorControl = (org.ffp.hbm1201machine.common.rbmk.RbmkControlRodBlockEntity)
                level.getBlockEntity(rorControlPos);
            BlockPos rorControllerPos = rorControlPos.above();
            level.setBlockAndUpdate(rorControllerPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_CONTROLLER.get()
                    .defaultBlockState()
                    .setValue(RadioTorchControllerBlock.FACING, Direction.UP));
            var rorController = (RadioTorchControllerBlockEntity)
                level.getBlockEntity(rorControllerPos);
            rorController.applyConfig(false, "ror.cmd");

            RttySystem.broadcast(level, "ror.cmd", "setrods!25");
            RttySystem.publish(level.getServer());
            rorController.serverTick();
            boolean rorSet = Math.abs(rorControl.target() - 0.75D) < 1.0E-9D;

            RttySystem.broadcast(level, "ror.cmd", "extendrods!10");
            RttySystem.publish(level.getServer());
            rorController.serverTick();
            boolean rorExtend = Math.abs(rorControl.target() - 0.65D) < 1.0E-9D;

            rorControl.setInsertion(0.25D);
            boolean rorValue = "75".equals(rorControl.provideRORValue("VAL:extraction"));
            boolean rorParse = "setrods".equals(IRORInteractive.getCommand("setrods!25"))
                && IRORInteractive.getParams("setrods!25").length == 1
                && "25".equals(IRORInteractive.getParams("setrods!25")[0])
                && IRORInteractive.parseInt("25", 0, 100) == 25;
            if (!rorSet || !rorExtend || !rorValue || !rorParse) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL ror controller set=" + rorSet + " extend=" + rorExtend
                        + " value=" + rorValue + " parse=" + rorParse
                        + " target=" + rorControl.target()));
                fails++;
            }
            level.removeBlock(rorControllerPos, false);
            level.removeBlock(rorControlPos, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL ror controller " + t));
            t.printStackTrace();
        }

        try {
            // 165. Sender/receiver torches: redstone -> RTTY and RTTY -> redstone.
            checks++;
            RbmkReactors.clear(level);
            BlockPos rwSupport = new BlockPos(2650, 240, 2650);
            level.setBlockAndUpdate(rwSupport, Blocks.REDSTONE_BLOCK.defaultBlockState());
            BlockPos rwSenderPos = rwSupport.above();
            level.setBlockAndUpdate(rwSenderPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_SENDER.get()
                    .defaultBlockState()
                    .setValue(org.ffp.hbm1201machine.common.ror.RadioTorchBlock.FACING,
                        Direction.UP));
            var rwSender = (org.ffp.hbm1201machine.common.ror.RadioTorchSenderBlockEntity)
                level.getBlockEntity(rwSenderPos);
            rwSender.applyConfig("ror.send", false, false, null);
            rwSender.serverTick();
            RttySystem.publish(level.getServer());
            RttySystem.Channel senderSignal = RttySystem.listen(level, "ror.send");
            boolean senderOk = senderSignal != null
                && "15".equals(String.valueOf(senderSignal.signal()));

            BlockPos rwReceiverPos = new BlockPos(2654, 240, 2650);
            level.setBlockAndUpdate(rwReceiverPos.below(),
                Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(rwReceiverPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_RECEIVER.get()
                    .defaultBlockState()
                    .setValue(org.ffp.hbm1201machine.common.ror.RadioTorchBlock.FACING,
                        Direction.UP));
            var rwReceiver =
                (org.ffp.hbm1201machine.common.ror.RadioTorchReceiverBlockEntity)
                    level.getBlockEntity(rwReceiverPos);
            rwReceiver.applyConfig("ror.recv", false, false, null);
            RttySystem.broadcast(level, "ror.recv", "7");
            RttySystem.publish(level.getServer());
            rwReceiver.serverTick();
            boolean receiverOk = rwReceiver.lastState() == 7
                && level.getSignal(rwReceiverPos, Direction.UP) == 7;
            if (!senderOk || !receiverOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rtty sender/receiver send=" + senderOk
                        + " recv=" + receiverOk + " state=" + rwReceiver.lastState()));
                fails++;
            }
            level.removeBlock(rwSenderPos, false);
            level.removeBlock(rwSupport, false);
            level.removeBlock(rwReceiverPos, false);
            level.removeBlock(rwReceiverPos.below(), false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rtty sender/receiver " + t));
            t.printStackTrace();
        }

        try {
            // 166. Logic torch: the first matching comparison row becomes the redstone value.
            checks++;
            RbmkReactors.clear(level);
            BlockPos logicSupport = new BlockPos(2658, 240, 2650);
            level.setBlockAndUpdate(logicSupport, Blocks.STONE.defaultBlockState());
            BlockPos logicPos = logicSupport.above();
            level.setBlockAndUpdate(logicPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_LOGIC.get()
                    .defaultBlockState()
                    .setValue(org.ffp.hbm1201machine.common.ror.RadioTorchBlock.FACING,
                        Direction.UP));
            var logic =
                (org.ffp.hbm1201machine.common.ror.RadioTorchLogicBlockEntity)
                    level.getBlockEntity(logicPos);
            String[] mappings = new String[16];
            int[] conditions = new int[16];
            mappings[0] = "3";
            conditions[0] = 4; // 3 == 5 -> false
            mappings[1] = "6";
            conditions[1] = 3; // 5 > 6 -> false
            mappings[2] = "10";
            conditions[2] = 0; // 5 < 10 -> true, output 2
            logic.applyConfig("ror.logic", false, false, mappings, conditions);
            RttySystem.broadcast(level, "ror.logic", "5");
            RttySystem.publish(level.getServer());
            logic.serverTick();
            boolean logicOk = logic.lastState() == 2
                && level.getSignal(logicPos, Direction.UP) == 2;
            if (!logicOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rtty logic state=" + logic.lastState()));
                fails++;
            }
            level.removeBlock(logicPos, false);
            level.removeBlock(logicSupport, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rtty logic " + t));
            t.printStackTrace();
        }

        try {
            // 167. Counter torch counts matching items; telex sends one character per tick.
            checks++;
            RbmkReactors.clear(level);
            BlockPos counterSupport = new BlockPos(2662, 240, 2650);
            level.setBlockAndUpdate(counterSupport, Blocks.CHEST.defaultBlockState());
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity)
                level.getBlockEntity(counterSupport);
            chest.setItem(0, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 5));
            BlockPos counterPos = counterSupport.above();
            level.setBlockAndUpdate(counterPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_COUNTER.get()
                    .defaultBlockState()
                    .setValue(org.ffp.hbm1201machine.common.ror.RadioTorchBlock.FACING,
                        Direction.UP));
            var counter =
                (org.ffp.hbm1201machine.common.ror.RadioTorchCounterBlockEntity)
                    level.getBlockEntity(counterPos);
            counter.inventory().setStackInSlot(0,
                new ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
            counter.applyConfig(new String[] {"ror.count"}, false);
            counter.serverTick();
            RttySystem.publish(level.getServer());
            RttySystem.Channel countSignal = RttySystem.listen(level, "ror.count");
            boolean counterOk = countSignal != null
                && "5".equals(String.valueOf(countSignal.signal()));

            BlockPos telexPos = new BlockPos(2666, 240, 2650);
            level.setBlockAndUpdate(telexPos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TELEX.get()
                    .defaultBlockState());
            var telex = (org.ffp.hbm1201machine.common.ror.RadioTelexBlockEntity)
                level.getBlockEntity(telexPos);
            telex.applyConfig("ror.telex", "ror.rx", new String[] {"A", "", "", "", ""});
            telex.command("snd");
            telex.serverTick();
            RttySystem.publish(level.getServer());
            RttySystem.Channel charSignal = RttySystem.listen(level, "ror.telex");
            boolean telexOk = charSignal != null
                && charSignal.signal() instanceof Character c && c == 'A';
            if (!counterOk || !telexOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rtty counter/telex count=" + counterOk
                        + " telex=" + telexOk + " signal="
                        + (charSignal == null ? "null" : charSignal.signal())));
                fails++;
            }
            level.removeBlock(telexPos, false);
            level.removeBlock(counterPos, false);
            level.removeBlock(counterSupport, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rtty counter/telex " + t));
            t.printStackTrace();
        }

        try {
            // 168. Every RTTY torch survives the real BlockItem placement path (the support is
            // behind the clicked face, not the position the torch will occupy).
            checks++;
            RbmkReactors.clear(level);
            BlockPos torchSupport = new BlockPos(2670, 240, 2670);
            level.setBlockAndUpdate(torchSupport, Blocks.STONE.defaultBlockState());
            BlockHitResult stoneHit = new BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(torchSupport).add(0.0D, 0.5D, 0.0D),
                Direction.UP, torchSupport, false);
            boolean torchPlacement = true;

            for (var block : new net.minecraft.world.level.block.Block[] {
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_SENDER.get(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_RECEIVER.get(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_COUNTER.get(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_LOGIC.get(),
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TELEX.get()}) {
                BlockPlaceContext placeContext = new BlockPlaceContext(level, null,
                    net.minecraft.world.InteractionHand.MAIN_HAND,
                    new ItemStack(block.asItem()), stoneHit);
                BlockState placed = block.getStateForPlacement(placeContext);
                torchPlacement &= placed != null;
            }

            BlockPos readerSupport = new BlockPos(2674, 240, 2670);
            level.setBlockAndUpdate(readerSupport,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_ROD.get()
                    .defaultBlockState());
            BlockHitResult readerHit = new BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(readerSupport).add(0.0D, 0.5D, 0.0D),
                Direction.UP, readerSupport, false);
            BlockState readerPlaced = org.ffp.hbm1201machine.common.init.ModBlocks
                .RADIO_TORCH_READER.get().getStateForPlacement(new BlockPlaceContext(level,
                    null, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                        .RADIO_TORCH_READER.get()), readerHit));
            torchPlacement &= readerPlaced != null
                && readerPlaced.getValue(
                    org.ffp.hbm1201machine.common.ror.RadioTorchBlock.FACING) == Direction.UP;

            BlockPos controllerSupport = new BlockPos(2678, 240, 2670);
            level.setBlockAndUpdate(controllerSupport,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONTROL.get()
                    .defaultBlockState());
            BlockHitResult controllerHit = new BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(controllerSupport)
                    .add(0.0D, 0.5D, 0.0D),
                Direction.UP, controllerSupport, false);
            BlockState controllerPlaced = org.ffp.hbm1201machine.common.init.ModBlocks
                .RADIO_TORCH_CONTROLLER.get().getStateForPlacement(new BlockPlaceContext(level,
                    null, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                        .RADIO_TORCH_CONTROLLER.get()), controllerHit));
            torchPlacement &= controllerPlaced != null;

            // Full BlockItem path: onItemUseFirst must place before a support GUI can consume
            // the click. The command runs on the server thread, so support BEs are available.
            BlockPos stonePlace = torchSupport.above();
            level.setBlockAndUpdate(stonePlace, Blocks.AIR.defaultBlockState());
            ItemStack senderStack = new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                .RADIO_TORCH_SENDER.get());
            senderStack.onItemUseFirst(new net.minecraft.world.item.context.UseOnContext(level,
                null, net.minecraft.world.InteractionHand.MAIN_HAND, senderStack, stoneHit));
            torchPlacement &= level.getBlockState(stonePlace).is(
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_SENDER.get());

            BlockPos readerPlace = readerSupport.above();
            level.setBlockAndUpdate(readerPlace, Blocks.AIR.defaultBlockState());
            ItemStack readerStack = new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                .RADIO_TORCH_READER.get());
            readerStack.onItemUseFirst(new net.minecraft.world.item.context.UseOnContext(level,
                null, net.minecraft.world.InteractionHand.MAIN_HAND, readerStack, readerHit));
            torchPlacement &= level.getBlockState(readerPlace).is(
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_READER.get());

            BlockPos controllerPlace = controllerSupport.above();
            level.setBlockAndUpdate(controllerPlace, Blocks.AIR.defaultBlockState());
            ItemStack controllerStack = new ItemStack(org.ffp.hbm1201machine.common.init.ModItems
                .RADIO_TORCH_CONTROLLER.get());
            controllerStack.onItemUseFirst(new net.minecraft.world.item.context.UseOnContext(
                level, null, net.minecraft.world.InteractionHand.MAIN_HAND, controllerStack,
                controllerHit));
            torchPlacement &= level.getBlockState(controllerPlace).is(
                org.ffp.hbm1201machine.common.init.ModBlocks.RADIO_TORCH_CONTROLLER.get());

            if (!torchPlacement) {
                source.sendFailure(Component.literal("[explosion] FAIL rtty torch placement"));
                fails++;
            }
            level.removeBlock(stonePlace, false);
            level.removeBlock(readerPlace, false);
            level.removeBlock(controllerPlace, false);
            level.removeBlock(torchSupport, false);
            level.removeBlock(readerSupport, false);
            level.removeBlock(controllerSupport, false);
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rtty torch placement " + t));
            t.printStackTrace();
        }

        try {
            // 169. Old console / crane-console dummyable volumes: the master block plus invisible
            // structure cells, linked to the master, and breaking one cell removes the whole
            // structure.
            checks += 3;
            RbmkReactors.clear(level);
            Direction structFacing = Direction.SOUTH;

            BlockPos consolePos = new BlockPos(2700, 240, 2700);
            level.setBlockAndUpdate(consolePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONSOLE.get()
                    .defaultBlockState().setValue(
                        org.ffp.hbm1201machine.common.rbmk.RbmkInstrumentBlock.FACING,
                        structFacing));
            var consoleCells = org.ffp.hbm1201machine.common.rbmk.RbmkConsoleStructure
                .worldCells(consolePos, structFacing,
                    org.ffp.hbm1201machine.common.rbmk.RbmkConsoleStructure.CONSOLE_CELLS);
            org.ffp.hbm1201machine.common.rbmk.RbmkConsoleStructure.place(level, consolePos,
                structFacing,
                org.ffp.hbm1201machine.common.rbmk.RbmkConsoleStructure.CONSOLE_CELLS,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_STRUCTURE_PART.get()
                    .defaultBlockState());

            boolean consoleOk = consoleCells.size() == 39;
            for (BlockPos part : consoleCells) {
                consoleOk &= level.getBlockState(part).is(
                    org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_STRUCTURE_PART.get());
                consoleOk &= level.getBlockEntity(part)
                    instanceof com.fireflytech.core.common.blockentity.MachinePartBlockEntity mp
                    && consolePos.equals(mp.getMasterPos());
            }
            level.removeBlock(consoleCells.get(0), false);
            for (BlockPos part : consoleCells) {
                consoleOk &= level.getBlockState(part).isAir();
            }
            consoleOk &= level.getBlockState(consolePos).isAir();
            if (!consoleOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk console structure"));
                fails++;
            }

            BlockPos cranePos = new BlockPos(2720, 240, 2700);
            level.setBlockAndUpdate(cranePos,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CRANE_CONSOLE.get()
                    .defaultBlockState().setValue(
                        org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlock.FACING,
                        structFacing));
            var craneCells = org.ffp.hbm1201machine.common.rbmk.RbmkConsoleStructure
                .worldCells(cranePos, structFacing,
                    org.ffp.hbm1201machine.common.rbmk.RbmkConsoleStructure.CRANE_CELLS);
            org.ffp.hbm1201machine.common.rbmk.RbmkConsoleStructure.place(level, cranePos,
                structFacing,
                org.ffp.hbm1201machine.common.rbmk.RbmkConsoleStructure.CRANE_CELLS,
                org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_STRUCTURE_PART.get()
                    .defaultBlockState());
            boolean craneOk = craneCells.size() == 11;
            for (BlockPos part : craneCells) {
                craneOk &= level.getBlockState(part).is(
                    org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_STRUCTURE_PART.get());
            }
            level.removeBlock(craneCells.get(0), false);
            for (BlockPos part : craneCells) {
                craneOk &= level.getBlockState(part).isAir();
            }
            craneOk &= level.getBlockState(cranePos).isAir();
            if (!craneOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk crane console structure"));
                fails++;
            }

            // Real placement path: the console item must validate the whole 2x4x5 volume and
            // refuse to place when any cell is obstructed.
            BlockPos placeTarget = new BlockPos(2680, 240, 2690);
            level.setBlockAndUpdate(placeTarget, Blocks.STONE.defaultBlockState());
            BlockHitResult placeHit = new BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(placeTarget).add(0.0D, 0.5D, 0.0D),
                Direction.UP, placeTarget, false);
            BlockPlaceContext placeContext = new BlockPlaceContext(level, null,
                net.minecraft.world.InteractionHand.MAIN_HAND,
                new ItemStack(org.ffp.hbm1201machine.common.init.ModItems.RBMK_CONSOLE.get()),
                placeHit);
            boolean placeOk = org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONSOLE.get()
                .getStateForPlacement(placeContext) != null;
            var blockedCells = org.ffp.hbm1201machine.common.rbmk.RbmkConsoleStructure
                .worldCells(placeTarget.above(), Direction.SOUTH,
                    org.ffp.hbm1201machine.common.rbmk.RbmkConsoleStructure.CONSOLE_CELLS);
            level.setBlockAndUpdate(blockedCells.get(0), Blocks.STONE.defaultBlockState());
            placeOk &= org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_CONSOLE.get()
                .getStateForPlacement(placeContext) == null;
            level.removeBlock(blockedCells.get(0), false);
            level.removeBlock(placeTarget, false);
            if (!placeOk) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk console placement volume"));
                fails++;
            }
            RbmkReactors.clear(level);
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal(
                "[explosion] FAIL rbmk console structure " + t));
            t.printStackTrace();
        }

        // RBMK-A fuel chain: the empty shells, the empty RBMK rod and all 32 fuel recipes
        // (31 billet-filled rods + DRX) must load from JSON.
        checks++;
        try {
            var registry = net.minecraftforge.registries.ForgeRegistries.ITEMS;
            boolean shells = true;
            for (String id : new String[]{"rod_empty", "rod_dual_empty", "rod_quad_empty"}) {
                shells &= registry.containsKey(
                    new ResourceLocation("hbm1201nuclear", id));
            }
            var recipes = level.getRecipeManager();
            boolean emptyRod = recipes
                .byKey(new ResourceLocation("hbm1201machine", "rbmk_fuel_empty"))
                .isPresent();
            long fuelRecipes = recipes.getRecipes().stream()
                .filter(r -> r.getId().getNamespace().equals("hbm1201machine"))
                .filter(r -> r.getId().getPath().startsWith("rbmk_fuel_"))
                .filter(r -> !r.getId().getPath().equals("rbmk_fuel_empty"))
                .count();
            // The old chain is a 9-ingredient shapeless craft: one empty rod + eight billets.
            var ueu = recipes.byKey(
                new ResourceLocation("hbm1201machine", "rbmk_fuel_ueu"));
            boolean ueuShapeless = ueu.isPresent()
                && ueu.get() instanceof net.minecraft.world.item.crafting.ShapelessRecipe sr
                && sr.getIngredients().size() == 9;
            if (!shells || !emptyRod || fuelRecipes < 32L || !ueuShapeless) {
                source.sendFailure(Component.literal(
                    "[explosion] FAIL rbmk fuel chain shells=" + shells
                        + " emptyRod=" + emptyRod + " fuelRecipes=" + fuelRecipes
                        + " ueuShapeless=" + ueuShapeless));
                fails++;
            }
        } catch (Throwable t) {
            fails++;
            source.sendFailure(Component.literal("[explosion] FAIL rbmk fuel chain " + t));
            t.printStackTrace();
        }

        if (fails == 0) {
            final int passed = checks;
            source.sendSuccess(() -> Component.literal(
                "[explosion] PASS checks=" + passed + " fallout="
                    + String.format("%.1f", dose)), false);
        } else {
            source.sendFailure(Component.literal("[explosion] FAIL fails=" + fails));
        }
        return fails;
    }

    // --- RBMK R0 selftest helpers --------------------------------------------

    private static class DummyRbmkColumn implements RbmkColumn {

        final BlockPos pos;
        final RbmkColumnKind kind;
        final boolean moderated;
        final boolean reaSim;
        double heat;
        double flux;
        double fluxFastRatio;
        int meltdowns;
        int reactorTicks;

        DummyRbmkColumn(BlockPos pos, RbmkColumnKind kind) {
            this(pos, kind, false, false);
        }

        DummyRbmkColumn(BlockPos pos, RbmkColumnKind kind, boolean moderated) {
            this(pos, kind, moderated, false);
        }

        DummyRbmkColumn(BlockPos pos, RbmkColumnKind kind, boolean moderated, boolean reaSim) {
            this.pos = pos;
            this.kind = kind;
            this.moderated = moderated;
            this.reaSim = reaSim;
        }

        @Override public BlockPos pos() { return pos; }
        @Override public RbmkColumnKind kind() { return kind; }

        @Override public boolean selfModerated() { return moderated; }

        @Override public boolean reaSim() { return reaSim; }

        @Override public double moderatorEfficiency() {
            return moderated ? 1.0D : 0.0D;
        }

        @Override public void addHeat(double value) {
            heat = Math.max(0.0D, heat + value);
        }

        @Override public double heat() { return heat; }

        @Override public double removeHeat(double value) {
            double removed = Math.min(heat, Math.max(0.0D, value));
            heat -= removed;
            return removed;
        }

        @Override public void receiveFlux(RbmkFlux value) {
            if (value == null || value.isEmpty()) return;
            double fast = flux * fluxFastRatio + value.fast();
            flux += value.quantity();
            fluxFastRatio = flux <= 0.0D ? 0.0D : fast / flux;
        }

        @Override public RbmkFlux receivedFlux() {
            return new RbmkFlux(flux, fluxFastRatio);
        }

        @Override public void onMeltdown(RbmkMeltdownContext context) { meltdowns++; }

        @Override public void onReactorTick(RbmkReactorView view, RbmkTickContext context) {
            reactorTicks++;
        }

        @Override public void saveState(CompoundTag tag) { tag.putDouble("heat", heat); }

        @Override public void loadState(CompoundTag tag) { heat = tag.getDouble("heat"); }
    }

    private static final class DummyRbmkControlRod extends DummyRbmkColumn
        implements RbmkControlRod {

        double insertion;

        DummyRbmkControlRod(BlockPos pos) {
            super(pos, RbmkColumnKind.CONTROL);
        }

        @Override public double insertion() { return insertion; }

        @Override public void setInsertion(double value) {
            insertion = Math.max(0.0D, Math.min(1.0D, value));
        }
    }

    private static final class DummyRbmkFuelRod extends DummyRbmkColumn
        implements RbmkFuelRod {

        private final RbmkFuelDefinition fuel;
        private double remaining;
        private final double outFlux;

        DummyRbmkFuelRod(BlockPos pos, RbmkFuelDefinition fuel) {
            this(pos, fuel, 0.0D, false);
        }

        DummyRbmkFuelRod(BlockPos pos, RbmkFuelDefinition fuel, double outFlux) {
            this(pos, fuel, outFlux, false);
        }

        DummyRbmkFuelRod(BlockPos pos, RbmkFuelDefinition fuel, double outFlux,
                         boolean reaSim) {
            super(pos, RbmkColumnKind.FUEL, false, reaSim);
            this.fuel = fuel;
            this.remaining = fuel.totalYield();
            this.outFlux = outFlux;
        }

        @Override public RbmkFuelDefinition fuel() { return fuel; }

        @Override public double remainingYield() { return remaining; }

        @Override public double burn(double inFlux) { return outFlux; }
    }

    // --- shape-registry selftest helpers -------------------------------------

    private static final ResourceLocation TEST_SHAPE =
        new ResourceLocation("hbm1201nuclear", "selftest");

    private static boolean testShapeRegistered;
    private static int testStarts;
    private static int testTicks;
    private static int testFinishes;
    private static boolean testLoaded;

    private static void registerTestShape() {
        if (testShapeRegistered) return;
        testShapeRegistered = true;
        ExplosionEngine.registerShape(new BlastShape() {
            @Override
            public ResourceLocation id() {
                return TEST_SHAPE;
            }

            @Override
            public BlastJob create(ServerLevel level, BlockPos center, ExplosionSpec spec) {
                testStarts++;
                return new TestBlastJob();
            }
        });
    }

    private static final class TestBlastJob implements BlastJob {

        @Override
        public void start(ServerLevel level) {
        }

        @Override
        public boolean tick(ServerLevel level) {
            testTicks++;
            return true;
        }

        @Override
        public void finish(ServerLevel level) {
            testFinishes++;
        }

        @Override
        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("test", true);
            return tag;
        }

        @Override
        public void load(CompoundTag tag) {
            testLoaded = tag.getBoolean("test");
        }
    }

    /** {@code /hbm explosion debug nuke <pos> <radius>} — queues a full nuke through the engine. */
    private static int nuke(CommandContext<CommandSourceStack> context)
        throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        int radius = IntegerArgumentType.getInteger(context, "radius");

        ExplosionEngine.detonateScheduled(level, pos, ExplosionSpec.builder(ExplosionType.NUKE)
            .radius(radius)
            .radiation(radius * 10.0F)
            .entityDamage(12.5D)
            .build());

        int pending = NukeExplosionScheduler.pending(level);
        source.sendSuccess(() -> Component.literal(
            "[explosion] nuke radius=" + radius + " pending=" + pending), false);
        return pending;
    }

    /**
     * {@code /hbm explosion debug balefire <radius>} — detonates the Balefire Mk5 ray engine
     * (with its green tips) at the command position without building the bomb.
     */
    private static int balefire(CommandContext<CommandSourceStack> context)
        throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        int radius = IntegerArgumentType.getInteger(context, "radius");

        NukeExplosionScheduler.scheduleBalefire(level, pos, ExplosionSpec
            .builder(ExplosionType.BALEFIRE)
            .radius(radius)
            .crater(false)
            .fire(false)
            .radiation(0.0F)
            .entityDamage(12.5D)
            .spawnCloud(false)
            .build());

        int pending = NukeExplosionScheduler.pending(level);
        source.sendSuccess(() -> Component.literal(
            "[explosion] balefire radius=" + radius + " pending=" + pending), false);
        return pending;
    }

    /**
     * {@code /hbm explosion debug sellafield <pos> <radius>} — the community edition's
     * {@code /hbm gen sellafield}: a sellafite crater at the terrain surface, depth = radius*0.35.
     */
    private static int sellafield(CommandContext<CommandSourceStack> context)
        throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        int radius = IntegerArgumentType.getInteger(context, "radius");
        int depth = Math.max(1, (int) (radius * 0.35D));
        org.ffp.hbm1201nuclear.common.world.SellafieldCrater
            .generate(level, pos, radius, depth);
        source.sendSuccess(() -> Component.literal(
            "[explosion] sellafield radius=" + radius + " depth=" + depth), false);
        return radius;
    }

    private static int pending(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        int pending = NukeExplosionScheduler.pending(source.getLevel());
        source.sendSuccess(() -> Component.literal("[explosion] pending=" + pending), false);
        return pending;
    }

    /**
     * {@code /hbm explosion debug bench <radius>} — builds a stone platform and runs BATCHED,
     * PARALLEL and COLUMN on it in sequence. Blocking: keep the radius small.
     */
    private static int bench(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        int radius = IntegerArgumentType.getInteger(context, "radius");
        String summary = org.ffp.hbm1201nuclear.common.explosion.NukeBenchmark
            .run(source.getLevel(), radius);
        source.sendSuccess(() -> Component.literal(summary), false);
        return 1;
    }

    private static int clear(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        int before = NukeExplosionScheduler.pending(source.getLevel());
        NukeExplosionScheduler.clear(source.getLevel());
        source.sendSuccess(() -> Component.literal("[explosion] cleared=" + before), false);
        return before;
    }
}
