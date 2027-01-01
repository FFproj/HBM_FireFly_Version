package org.ffp.hbm1201nuclear.common.event;

import com.fireflytech.core.api.fluid.FluidIds;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.blockentity.RefuelerBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.item.JetpackItem;

/** {@code /hbm refueler selftest <pos>} — kerosene fills a jetpack at its fill rate. */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RefuelerCommandEvents {

    private RefuelerCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("refueler")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("selftest")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(RefuelerCommandEvents::selftest)))));
    }

    private static int selftest(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof RefuelerBlockEntity refueler)) {
            source.sendFailure(Component.literal("[refueler] FAIL no refueler at " + pos));
            return 0;
        }

        Fluid kerosene = FluidIds.byNameOrWaterWithNamespace("kerosene", "hbm1201resource");
        refueler.tank().setFluid(kerosene);
        refueler.tank().setAmount(1_000);

        ItemStack jetpackStack = new ItemStack(ModItems.JETPACK_FLY.get());
        int filled = refueler.refuelItem(jetpackStack);
        int fuel = ((JetpackItem) jetpackStack.getItem()).getFuel(jetpackStack);
        int tankLeft = refueler.tank().getAmount();

        int wrong = refueler.refuelItem(new ItemStack(Items.IRON_INGOT));
        if (filled == 10 && fuel == 10 && tankLeft == 990 && wrong == 0) {
            source.sendSuccess(() -> Component.literal(
                "[refueler] PASS filled 10 fuel, tank 990 mB"), false);
            return 1;
        }
        source.sendFailure(Component.literal(
            "[refueler] FAIL filled=" + filled + " fuel=" + fuel
                + " tank=" + tankLeft + " wrong=" + wrong));
        return 0;
    }
}
