package org.ffp.hbm1201machine.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;

/**
 * {@code /rbmkconsole <all|none|body|grid|screens>} — switch the console BER parts live so a
 * frame-rate report can be split into "model", "3D grid" and "screens" without a restart.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class RbmkClientCommands {

    private RbmkClientCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("rbmkconsole")
            .executes(RbmkClientCommands::report)
            .then(Commands.literal("all").executes(ctx -> set(ctx, RbmkConsoleDebug.ALL)))
            .then(Commands.literal("none").executes(ctx -> set(ctx, 0)))
            .then(Commands.literal("body")
                .executes(ctx -> set(ctx, RbmkConsoleDebug.BODY)))
            .then(Commands.literal("grid")
                .executes(ctx -> set(ctx, RbmkConsoleDebug.GRID)))
            .then(Commands.literal("screens")
                .executes(ctx -> set(ctx, RbmkConsoleDebug.SCREENS))));
    }

    private static int set(CommandContext<CommandSourceStack> ctx, int mask) {
        RbmkConsoleDebug.mask(mask);
        ctx.getSource().sendSuccess(() -> Component.literal(
            "RBMK console parts: " + describe(RbmkConsoleDebug.mask())), false);
        return 1;
    }

    private static int report(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
            "RBMK console parts: " + describe(RbmkConsoleDebug.mask())), false);
        return 1;
    }

    private static String describe(int mask) {
        StringBuilder out = new StringBuilder("0x").append(Integer.toHexString(mask)).append(" [");
        boolean first = true;
        if ((mask & RbmkConsoleDebug.BODY) != 0) {
            out.append("body");
            first = false;
        }
        if ((mask & RbmkConsoleDebug.GRID) != 0) {
            if (!first) out.append(' ');
            out.append("grid");
            first = false;
        }
        if ((mask & RbmkConsoleDebug.SCREENS) != 0) {
            if (!first) out.append(' ');
            out.append("screens");
        }
        return out.append(']').toString();
    }
}
