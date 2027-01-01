package com.fireflytech.core.common.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.CoreMachineMenu;

/**
 * Dev-only commands that build a machine's menu without a GUI, so the kit smoke tests can verify
 * slot/tank/data/button/shift-click wiring server-side.
 *
 * <pre>
 * /hbm gui probe &lt;pos&gt;
 * /hbm gui button &lt;pos&gt; &lt;id&gt;
 * /hbm gui quickmove &lt;pos&gt;
 * </pre>
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GuiCommandEvents {

    private GuiCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (FMLEnvironment.production) return; // dev-only harness
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("gui")
                .then(Commands.literal("probe")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(GuiCommandEvents::probe)))
                .then(Commands.literal("button")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("id", IntegerArgumentType.integer())
                            .executes(GuiCommandEvents::pressButton))))
                .then(Commands.literal("quickmove")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(GuiCommandEvents::quickMove)))
                .then(Commands.literal("slots")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(GuiCommandEvents::slots)))));
    }

    private static int probe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof MenuProvider provider)) {
            source.sendFailure(Component.literal("[gui] not a menu provider at "
                + pos.toShortString()));
            return 0;
        }
        @SuppressWarnings("deprecation")
        Inventory inventory = new Inventory(null);
        AbstractContainerMenu menu = provider.createMenu(0, inventory, null);
        if (menu == null) {
            source.sendSuccess(() -> Component.literal("[gui] no menu"), false);
            return 1;
        }
        if (!(menu instanceof CoreMachineMenu core)) {
            StringBuilder detail = new StringBuilder("[gui] custom menu ")
                .append(menu.getClass().getSimpleName());
            if (menu instanceof BaseMenu base) {
                detail.append(" data=").append(base.dataCount()).append(':');
                for (int i = 0; i < base.dataCount(); i++) {
                    if (i > 0) detail.append(',');
                    detail.append(base.dataValue(i));
                }
            }
            String line = detail.toString();
            source.sendSuccess(() -> Component.literal(line), false);
            return 1;
        }
        StringBuilder tanks = new StringBuilder();
        for (int i = 0; i < core.tankCount(); i++) {
            tanks.append(" tank").append(i).append('=').append(core.tankAmount(i)).append('/')
                .append(core.tankCapacity(i));
            net.minecraft.world.level.material.Fluid fluid = core.tankFluid(i);
            if (fluid != null) {
                tanks.append(':').append(
                    net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(fluid));
            }
        }
        StringBuilder buttons = new StringBuilder();
        for (int i = 0; i < core.buttonCount(); i++) {
            buttons.append(" button").append(i).append('=').append(core.buttonState(i));
        }
        String line = "[gui] slots=" + (menu.slots.size() - 36)
            + " tanks=" + core.tankCount() + tanks
            + " energy=" + core.energyStored() + "/" + core.energyCapacity()
            + " progress=" + core.progress() + " duration=" + core.duration()
            + " status=" + (core.status() == null ? "NONE" : core.status().name())
            + " buttons=" + core.buttonCount() + buttons
            + " spec=" + core.spec().width() + "x" + core.spec().height();
        source.sendSuccess(() -> Component.literal(line), false);
        return 1;
    }


    /** Prints every slot coordinate ({@code x,y}) of the machine menu, in slot-index order. */
    private static int slots(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof MenuProvider provider)) {
            source.sendFailure(Component.literal("[gui] not a menu provider at "
                + pos.toShortString()));
            return 0;
        }
        @SuppressWarnings("deprecation")
        Inventory inventory = new Inventory(null);
        AbstractContainerMenu menu = provider.createMenu(0, inventory, null);
        if (menu == null) {
            source.sendSuccess(() -> Component.literal("[gui] no menu"), false);
            return 1;
        }
        StringBuilder out = new StringBuilder("[gui] slots=").append(menu.slots.size()).append(' ');
        for (int i = 0; i < menu.slots.size(); i++) {
            if (i > 0) out.append(' ');
            out.append(menu.slots.get(i).x).append(',').append(menu.slots.get(i).y);
        }
        String line = out.toString();
        source.sendSuccess(() -> Component.literal(line), false);
        return 1;
    }

    /**
     * Presses a menu button by id and reports the mirrored data slots. Works for the declarative
     * kit menu and for custom {@link BaseMenu} screens (radar etc.).
     */
    private static int pressButton(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof MenuProvider provider)) {
            source.sendFailure(Component.literal("[gui] not a menu provider at "
                + pos.toShortString()));
            return 0;
        }
        @SuppressWarnings("deprecation")
        Inventory inventory = new Inventory(null);
        AbstractContainerMenu menu = provider.createMenu(0, inventory, null);
        if (!(menu instanceof BaseMenu base)) {
            source.sendFailure(Component.literal("[gui] no BaseMenu at " + pos.toShortString()));
            return 0;
        }
        int id = IntegerArgumentType.getInteger(ctx, "id");
        boolean handled = menu.clickMenuButton(null, id);
        StringBuilder states = new StringBuilder();
        for (int i = 0; i < base.dataCount(); i++) {
            states.append(" data").append(i).append('=').append(base.dataValue(i));
        }
        source.sendSuccess(() -> Component.literal("[gui] button id=" + id + " handled=" + handled
            + " data=" + base.dataCount() + states), false);
        return handled ? 1 : 0;
    }

    /**
     * Runs both shift-click directions on the first machine slot with a fake player:
     * player inventory → machine slot, then machine slot → player inventory.
     */
    private static int quickMove(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof MenuProvider provider)) {
            source.sendFailure(Component.literal("[gui] not a menu provider at "
                + pos.toShortString()));
            return 0;
        }
        ServerLevel level = source.getLevel();
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.getInventory().clearContent();
        AbstractContainerMenu menu = provider.createMenu(0, player.getInventory(), player);
        if (!(menu instanceof CoreMachineMenu core)) {
            source.sendFailure(Component.literal("[gui] no declarative menu at "
                + pos.toShortString()));
            return 0;
        }
        int machineSlots = core.machineSlotCount();
        if (machineSlots <= 0) {
            source.sendFailure(Component.literal("[gui] menu has no machine slots"));
            return 0;
        }

        for (int i = 0; i < machineSlots; i++) core.getSlot(i).set(ItemStack.EMPTY);
        player.getInventory().clearContent();
        int playerSlot = machineSlots;
        core.getSlot(playerSlot).set(new ItemStack(Items.STONE, 2));
        core.quickMoveStack(player, playerSlot);
        ItemStack inMachine = core.getSlot(0).getItem();
        boolean playerToMachine = inMachine.is(Items.STONE) && inMachine.getCount() == 2;

        for (int i = 0; i < machineSlots; i++) core.getSlot(i).set(ItemStack.EMPTY);
        player.getInventory().clearContent();
        core.getSlot(0).set(new ItemStack(Items.STONE, 3));
        core.quickMoveStack(player, 0);
        int inPlayer = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Items.STONE)) inPlayer += stack.getCount();
        }
        boolean machineToPlayer = inPlayer == 3;

        source.sendSuccess(() -> Component.literal("[gui] quickmove player_to_machine="
            + playerToMachine + " machine_to_player=" + machineToPlayer), false);
        return playerToMachine && machineToPlayer ? 1 : 0;
    }

    /** Builds the declarative menu at the command's position; sends the failure itself. */
    private static CoreMachineMenu coreMenuAt(CommandContext<CommandSourceStack> ctx)
        throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof MenuProvider provider)) {
            source.sendFailure(Component.literal("[gui] not a menu provider at "
                + pos.toShortString()));
            return null;
        }
        @SuppressWarnings("deprecation")
        Inventory inventory = new Inventory(null);
        AbstractContainerMenu menu = provider.createMenu(0, inventory, null);
        if (menu instanceof CoreMachineMenu core) return core;
        source.sendFailure(Component.literal("[gui] no declarative menu at "
            + pos.toShortString()));
        return null;
    }
}
