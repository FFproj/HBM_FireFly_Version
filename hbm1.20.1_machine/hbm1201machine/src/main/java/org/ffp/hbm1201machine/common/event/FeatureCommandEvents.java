package org.ffp.hbm1201machine.common.event;

import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.config.FeatureConfig;
import org.ffp.hbm1201machine.common.config.WorldgenConfig;

/**
 * {@code /hbm features} — prints the effective feature gates (分析/1030). Intended for modpack
 * authors: the command shows both the raw flag and the effective value, because child switches
 * ({@code space.mining} etc.) are ANDed with their parent.
 *
 * <p>The radiation/pollution/explosion master switches live in the core mod's COMMON config and
 * are printed for reference only; this config does not duplicate them.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FeatureCommandEvents {

    private FeatureCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("features")
                .requires(source -> source.hasPermission(2))
                .executes(FeatureCommandEvents::features)
                .then(Commands.literal("item")
                    .then(Commands.argument("id", ResourceLocationArgument.id())
                        .executes(FeatureCommandEvents::item)))
                .then(Commands.literal("recipe")
                    .then(Commands.argument("id", ResourceLocationArgument.id())
                        .executes(FeatureCommandEvents::recipe)))
                .then(Commands.literal("machine")
                    .then(Commands.argument("id", ResourceLocationArgument.id())
                        .executes(FeatureCommandEvents::machine)))));
    }

    private static int features(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.literal(
            "[hbm] features (config/hbm1201machine-features.toml)"), false);
        source.sendSuccess(() -> Component.literal(
            "  space.enabled=" + FeatureConfig.spaceEnabled
                + " soyuz=" + FeatureConfig.spaceSoyuz
                + " satellites=" + FeatureConfig.spaceSatellites
                + " mining=" + FeatureConfig.spaceMining
                + " science=" + FeatureConfig.spaceScience
                + " strikes=" + FeatureConfig.spaceStrikes), false);
        source.sendSuccess(() -> Component.literal(
            "  effective: soyuz=" + FeatureConfig.soyuzEnabled()
                + " satellites=" + FeatureConfig.satellitesEnabled()
                + " mining=" + FeatureConfig.miningEnabled()
                + " science=" + FeatureConfig.scienceEnabled()
                + " strikes=" + FeatureConfig.strikesEnabled()), false);
        source.sendSuccess(() -> Component.literal(
            "  systems.gasHazards=" + FeatureConfig.gasHazardsEnabled()
                + " meteors=" + FeatureConfig.meteorsEnabled()), false);
        source.sendSuccess(() -> Component.literal(
            "  worldgen (config/hbm1201machine-worldgen.toml): ores=" + WorldgenConfig.ores
                + " meteorImpacts=" + WorldgenConfig.meteorImpacts
                + " nmlBiome=" + WorldgenConfig.nmlBiome), false);
        source.sendSuccess(() -> Component.literal(
            "  modules: resource=" + FeatureConfig.moduleResource
                + " nuclear=" + FeatureConfig.moduleNuclear
                + " industry=" + FeatureConfig.moduleIndustry
                + " decoration=" + FeatureConfig.moduleDecoration
                + " world=" + FeatureConfig.moduleWorld
                + " disabledMachines=" + FeatureConfig.disabledMachineCount()
                + " disabledItems=" + FeatureConfig.disabledItemCount()), false);
        source.sendSuccess(() -> Component.literal(
            "  core masters (config/fireflytechcore-common.toml): radiation="
                + com.fireflytech.core.common.config.Config.radiationEnabled
                + " pollution=" + com.fireflytech.core.common.config.Config.pollutionEnabled
                + " explosion=" + com.fireflytech.core.common.config.Config.explosionEnabled),
            false);
        return 1;
    }

    private static int item(CommandContext<CommandSourceStack> context) {
        ResourceLocation id = ResourceLocationArgument.getId(context, "id");
        boolean visible = FeatureConfig.isIdVisible(id.getNamespace(), id.getPath());
        context.getSource().sendSuccess(() -> Component.literal(
            "[hbm] " + id + " visible=" + visible), false);
        return 1;
    }

    private static int recipe(CommandContext<CommandSourceStack> context) {
        ResourceLocation id = ResourceLocationArgument.getId(context, "id");
        boolean present = context.getSource().getServer().getRecipeManager()
            .byKey(id).isPresent();
        context.getSource().sendSuccess(() -> Component.literal(
            "[hbm] recipe " + id + " present=" + present), false);
        return 1;
    }

    private static int machine(CommandContext<CommandSourceStack> context) {
        ResourceLocation id = ResourceLocationArgument.getId(context, "id");
        boolean active = FeatureConfig.isMachineActive(id.getPath());
        context.getSource().sendSuccess(() -> Component.literal(
            "[hbm] machine " + id + " active=" + active), false);
        return 1;
    }
}
