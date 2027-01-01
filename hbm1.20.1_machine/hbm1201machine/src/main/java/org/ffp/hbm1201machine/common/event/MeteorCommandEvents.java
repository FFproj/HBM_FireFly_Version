package org.ffp.hbm1201machine.common.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.entity.MeteorEntity;

/**
 * Meteor test/spawn command. The old natural-strike scheduler is not ported yet; the command
 * spawns a meteor 80 blocks above the surface at the given column.
 *
 * <pre>/hbm meteor &lt;x&gt; &lt;z&gt;</pre>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MeteorCommandEvents {

    private MeteorCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("meteor")
                .then(Commands.argument("x", IntegerArgumentType.integer())
                    .then(Commands.argument("z", IntegerArgumentType.integer())
                        .executes(context -> {
                            // Feature gate (分析/1030).
                            if (!org.ffp.hbm1201machine.common.config.FeatureConfig.meteorsEnabled()) {
                                context.getSource().sendFailure(
                                    Component.literal("Meteors are disabled in the feature config"));
                                return 0;
                            }
                            ServerLevel level = context.getSource().getLevel();
                            int x = IntegerArgumentType.getInteger(context, "x");
                            int z = IntegerArgumentType.getInteger(context, "z");
                            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 80;
                            MeteorEntity.spawn(level, x + 0.5D, y, z + 0.5D);
                            context.getSource().sendSuccess(
                                () -> Component.literal("Meteor inbound at " + x + ", " + z),
                                true);
                            return 1;
                        })))));
    }
}
