package org.ffp.hbm1201machine.common.event;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.datafixers.util.Pair;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.world.NmlBiomes;

/**
 * {@code /hbm worldgen nml [radius]} — dev/acceptance probe for the TerraBlender wasteland
 * biome: finds the nearest column of the biome, forces its chunk and reports the surface block
 * (which the biome's surface rules replace with waste earth / impact dirt / trinitite).
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NmlCommandEvents {

    private static final int DEFAULT_RADIUS = 2048;

    private NmlCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("hbm")
            .then(Commands.literal("worldgen")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("nml")
                    .executes(context -> locate(context, DEFAULT_RADIUS))
                    .then(Commands.argument("radius", IntegerArgumentType.integer(16, 8192))
                        .executes(context -> locate(context,
                            IntegerArgumentType.getInteger(context, "radius")))))
                .then(Commands.literal("has")
                    .then(Commands.argument("biome", ResourceLocationArgument.id())
                        .then(Commands.argument("feature", ResourceLocationArgument.id())
                            .executes(NmlCommandEvents::hasFeature))))));
    }

    /**
     * {@code /hbm worldgen has <biome> <feature>} — checks the biome generation settings after
     * biome modifiers ran. Used by the worldgen feature-gate smoke (分析/1032).
     */
    private static int hasFeature(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ResourceLocation biomeId = ResourceLocationArgument.getId(context, "biome");
        ResourceLocation featureId = ResourceLocationArgument.getId(context, "feature");
        var biomes = source.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        Holder<Biome> biome = biomes.getHolder(
            ResourceKey.create(Registries.BIOME, biomeId)).orElse(null);
        if (biome == null) {
            source.sendFailure(Component.literal("unknown biome " + biomeId));
            return 0;
        }
        boolean found = biome.value().modifiableBiomeInfo().get()
            .generationSettings().features().stream()
            .flatMap(HolderSet::stream)
            .anyMatch(holder -> holder.unwrapKey()
                .map(key -> key.location().equals(featureId)).orElse(false));
        source.sendSuccess(() -> Component.literal(
            "feature " + featureId + " in " + biomeId + ": " + found), true);
        return found ? 1 : 0;
    }

    private static int locate(CommandContext<CommandSourceStack> context, int radius) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        BlockPos origin = BlockPos.containing(source.getPosition());

        Pair<BlockPos, Holder<Biome>> found = generator.getBiomeSource().findBiomeHorizontal(
            origin.getX(), origin.getY(), origin.getZ(), radius, 8,
            holder -> holder.is(NmlBiomes.NUCLEAR_WASTELAND),
            level.getRandom(), false, level.getChunkSource().randomState().sampler());

        if (found == null) {
            source.sendFailure(Component.literal("nml not found within " + radius + " blocks"));
            return 0;
        }

        BlockPos pos = found.getFirst();
        // Force the chunk so the report is about generated terrain, not the biome source alone.
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        int surfaceY = level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ());
        BlockState surface = level.getBlockState(new BlockPos(pos.getX(), surfaceY - 1, pos.getZ()));
        boolean biome = level.getBiome(pos).is(NmlBiomes.NUCLEAR_WASTELAND);
        String surfaceId = BuiltInRegistries.BLOCK.getKey(surface.getBlock()).toString();

        source.sendSuccess(() -> Component.literal(
            "nml at " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                + " biome=" + biome + " surface=" + surfaceId), true);
        return biome ? 1 : 0;
    }
}
