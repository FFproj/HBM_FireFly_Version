package org.ffp.hbm1201machine.common.event;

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
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.machine.behavior.BlastFurnaceBehavior;
import org.ffp.hbm1201machine.common.recipe.BlastFurnaceRecipe;

import java.util.List;

/**
 * {@code /hbm blastfurnace selftest <pos>} — inserts a matching recipe plus coal, ticks the
 * machine for 3,000 ticks and checks that an output and flue gas were produced.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BlastFurnaceCommandEvents {

    private BlastFurnaceCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("blastfurnace")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("selftest")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(BlastFurnaceCommandEvents::selftest)))));
    }

    private static int selftest(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)
            || !(machine.behavior() instanceof BlastFurnaceBehavior furnace)) {
            source.sendFailure(Component.literal("[blastfurnace] FAIL no machine at " + pos));
            return 0;
        }

        List<BlastFurnaceRecipe> recipes =
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.BLAST_FURNACE.get());
        BlastFurnaceRecipe recipe = null;
        for (BlastFurnaceRecipe candidate : recipes) {
            if (candidate.inputs().size() == 2) {
                recipe = candidate;
                break;
            }
        }
        if (recipe == null) {
            source.sendFailure(Component.literal("[blastfurnace] FAIL no 2-input recipe"));
            return 0;
        }

        Ingredient first = recipe.inputs().get(0);
        Ingredient second = recipe.inputs().get(1);
        if (first.getItems().length == 0 || second.getItems().length == 0) {
            source.sendFailure(Component.literal("[blastfurnace] FAIL empty ingredient"));
            return 0;
        }
        furnace.inventory().setStackInSlot(BlastFurnaceBehavior.INPUT_UPPER,
            first.getItems()[0].copyWithCount(recipe.counts().get(0)));
        furnace.inventory().setStackInSlot(BlastFurnaceBehavior.INPUT_LOWER,
            second.getItems()[0].copyWithCount(recipe.counts().get(1)));
        furnace.inventory().setStackInSlot(BlastFurnaceBehavior.FUEL,
            new ItemStack(Items.COAL, 2));
        furnace.inventory().setStackInSlot(BlastFurnaceBehavior.OUTPUT, ItemStack.EMPTY);

        for (int tick = 0; tick < 3000; tick++) {
            furnace.serverTick(machine);
        }

        ItemStack output = furnace.inventory().getStackInSlot(BlastFurnaceBehavior.OUTPUT);
        int flue = furnace.flueTank().getAmount();
        if (!output.isEmpty() && flue > 0) {
            source.sendSuccess(() -> Component.literal(
                "[blastfurnace] PASS output=" + output.getCount() + "x"
                    + output.getItem() + " flue=" + flue + "mB"), false);
            return 1;
        }
        source.sendFailure(Component.literal(
            "[blastfurnace] FAIL output=" + output + " flue=" + flue
                + " fuel=" + furnace.fuel() + " progress=" + furnace.progress()));
        return 0;
    }
}
