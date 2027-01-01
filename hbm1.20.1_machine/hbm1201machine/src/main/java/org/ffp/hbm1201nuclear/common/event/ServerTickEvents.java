package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import com.fireflytech.core.api.hazard.HazmatRegistry;
import com.fireflytech.core.api.radiation.RadiationSystem;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.network.Network;
import com.fireflytech.core.common.radiation.RadiationBuffer;
import com.fireflytech.core.common.radiation.RadiationImmunity;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.network.RadiationFxPacket;
import org.ffp.hbm1201nuclear.common.network.RadiationSyncPacket;

import java.util.ArrayList;
import java.util.List;

/**
 * Nuclear-side radiation visuals and world effects. The dose/field pass itself now lives in core
 * ({@code RadiationDefaults}); this class runs after it ({@link EventPriority#LOWEST}) and only
 * does content work:
 *
 * <ul>
 *   <li>vomit/sweat particle packets and the HUD sync packet;</li>
 *   <li>old {@code handleWorldDestruction}: grass → waste earth, plants → air, leaves → waste
 *       leaves (needs the nuclear waste blocks);</li>
 *   <li>old chunk fog (needs the nuclear radiation-fog particle).</li>
 * </ul>
 *
 * <p>Hazard application, field exposure, sickness effects and the environmental-buffer rotation
 * are core responsibilities; running them here as well would double the dose.</p>
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerTickEvents {

    /** Ticks between the visual pass and the field effects (~1s at 20 TPS). */
    public static final int DECAY_INTERVAL = 20;

    /** Old {@code handleWorldDestruction} constants: chunks sampled, ops per chunk, RAD threshold. */
    private static final int WORLD_DESTRUCTION_CHUNKS = 5;
    private static final int WORLD_DESTRUCTION_OPS = 10;
    private static final double WORLD_DESTRUCTION_THRESHOLD = 10.0D;

    /** Old fog packet range; the fog itself is driven by {@code NuclearConfig}. */
    private static final double FOG_RANGE = 250.0D;

    private ServerTickEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % DECAY_INTERVAL != 0) return;

        for (ServerLevel level : server.getAllLevels()) {
            applyVisuals(level);
            if (Config.radiationChunkField) {
                if (NuclearConfig.worldDestruction) worldDestruction(level);
                chunkFog(level);
            }
        }
    }

    /** Particle packets and the player HUD sync; reads the dose the core pass just wrote. */
    private static void applyVisuals(ServerLevel level) {
        for (ServerPlayer player : List.copyOf(level.players())) {
            radiationFx(level, player, level.getGameTime());
            syncRadiation(level, player);
        }

        List<Entity> entities = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            entities.add(entity);
        }
        for (Entity entity : entities) {
            if (entity.isRemoved() || entity instanceof Player) continue;
            if (!(entity instanceof LivingEntity living) || living.isDeadOrDying()) continue;
            if (RadiationImmunity.isImmune(living)) continue;
            radiationFx(level, living, level.getGameTime());
        }
    }

    /**
     * Old {@code ChunkRadiationHandlerSimple#handleWorldDestruction}: pick up to five hot chunks
     * (≥10 RAD/s), scan their surface columns and convert grass to waste earth, plants to air and
     * leaves to waste leaves. Old ran this every tick; the port runs one scaled pass per second.
     */
    private static void worldDestruction(ServerLevel level) {
        List<ChunkPos> hot = RadiationSystem.hotChunks(level, WORLD_DESTRUCTION_THRESHOLD);
        if (hot.isEmpty()) return;
        RandomSource random = level.random;

        for (int c = 0; c < WORLD_DESTRUCTION_CHUNKS; c++) {
            ChunkPos chunk = hot.get(random.nextInt(hot.size()));
            if (!isLoaded(level, chunk)) continue;
            for (int i = 0; i < WORLD_DESTRUCTION_OPS; i++) {
                for (int a = 0; a < 16; a++) {
                    for (int b = 0; b < 16; b++) {
                        if (random.nextInt(3) != 0) continue;
                        int x = chunk.getMinBlockX() + a;
                        int z = chunk.getMinBlockZ() + b;
                        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)
                            - random.nextInt(2);
                        BlockPos pos = new BlockPos(x, y, z);
                        BlockState state = level.getBlockState(pos);

                        if (state.is(Blocks.GRASS_BLOCK)) {
                            level.setBlockAndUpdate(pos,
                                ModBlocks.WASTE_EARTH.get().defaultBlockState());
                        } else if (state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS)) {
                            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                        } else if (state.is(BlockTags.LEAVES)) {
                            if (random.nextInt(7) <= 5) {
                                level.setBlockAndUpdate(pos,
                                    ModBlocks.WASTE_LEAVES.get().defaultBlockState());
                            } else {
                                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Old {@code ChunkRadiationHandlerSimple} fog: a chunk above {@code fogRad} (default 100 RAD/s)
     * rolls a 1/{@code fogCh} (default 20) chance per pass to spawn one {@code radFog} haze near
     * its surface, sent to players within 250 blocks.
     */
    private static void chunkFog(ServerLevel level) {
        List<ChunkPos> hot = RadiationSystem.hotChunks(level, NuclearConfig.fogThreshold);
        if (hot.isEmpty()) return;
        RandomSource random = level.random;

        for (ChunkPos chunk : hot) {
            if (!isLoaded(level, chunk)) continue;
            if (random.nextInt(NuclearConfig.fogChance) != 0) continue;
            int x = chunk.getMinBlockX() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + random.nextInt(16);
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + random.nextInt(5);
            double px = x + 0.5D;
            double py = y + 0.5D;
            double pz = z + 0.5D;
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(px, py, pz) > FOG_RANGE * FOG_RANGE) continue;
                level.sendParticles(player, ModParticles.RADIATION_FOG.get(), true, px, py, pz,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    /** Cached chunk-exists check; never force-loads just to look at a surface. */
    private static boolean isLoaded(ServerLevel level, ChunkPos chunk) {
        return level.isLoaded(new BlockPos(chunk.getMinBlockX(), 0, chunk.getMinBlockZ()));
    }

    /**
     * Old {@code EntityEffectHandler.handleRadiationFX} particle side: blood vomit above 600 rads
     * once per 600 ticks, normal vomit above 200 rads once per 1200 ticks, sweat above 900 rads.
     * The old rolls are seeded with the entity id, so they are reproduced here from the id.
     *
     * <p>One pass covers 20 old ticks: the vomit window ({@code < 20}) therefore hits exactly one
     * pass, and the old one-particle-per-10-ticks sweat becomes two particles per pass.</p>
     *
     * <p>The green (normal) vomit particles are intentionally disabled on request
     * (2026-11-14); the hunger effect of that event is kept so the sickness cadence is unchanged.
     * Blood vomit above 600 rads is still sent.</p>
     */
    private static void radiationFx(ServerLevel level, LivingEntity entity, long time) {
        double dose = RadiationSystem.dose(entity);
        if (dose <= 200.0D) return;
        if (entity instanceof WaterAnimal) return; // old canVomit

        RandomSource roll = RandomSource.create(entity.getId());
        int r600 = roll.nextInt(600);
        int r1200 = roll.nextInt(1200);

        if (dose > 600.0D) {
            if ((time + r600) % 600 < 20) {
                sendFx(level, entity, RadiationFxPacket.VOMIT_BLOOD, 25);
                entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 19));
            }
        } else if ((time + r1200) % 1200 < 20) {
            // Green vomit removed; keep the old hunger tick from the normal-vomit event.
            entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 19));
        }

        if (dose > 900.0D) {
            sendFx(level, entity, RadiationFxPacket.SWEAT, 2);
        }
    }

    /** Old packet target point: everyone within 25 blocks of the entity. */
    private static void sendFx(ServerLevel level, LivingEntity entity, int mode, int count) {
        RadiationFxPacket packet = new RadiationFxPacket(entity.getId(), mode, count);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(entity) > 25.0D * 25.0D) continue;
            Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }

    /**
     * Pushes the player's dose/environment/protection to the client HUD once per pass. The
     * environment value is the {@link RadiationBuffer} (last second's raw exposure), the same
     * number the geiger counter and dosimeter print — not the live chunk field, which would make
     * the HUD lag one second behind a decaying field.
     */
    private static void syncRadiation(ServerLevel level, ServerPlayer player) {
        Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new RadiationSyncPacket(
                (float) RadiationSystem.dose(player),
                RadiationBuffer.get(player),
                (float) HazmatRegistry.protectionPercent(player)));
    }
}
