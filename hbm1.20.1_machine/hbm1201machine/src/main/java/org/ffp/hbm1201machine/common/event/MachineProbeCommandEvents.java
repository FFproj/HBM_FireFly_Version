package org.ffp.hbm1201machine.common.event;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import com.fireflytech.core.api.fluid.FluidFilter;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.foundry.FoundrySelfTest;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.machine.behavior.CrucibleBehavior;

/**
 * Dev-only generic machine probe, so RCON smokes can read any machine's behaviour/status without a
 * player. Complements {@code /hbm gui probe} (menus) and {@code /hbm radar probe}.
 *
 * <pre>/hbm machine probe &lt;pos&gt;</pre>
 * <pre>/hbm machine shape &lt;pos&gt;</pre> — prints the block's shape and collision AABBs, so a
 * smoke can assert hitboxes (crucible footprint, foundry outlet chute) without a player.
 * <pre>/hbm machine catalog &lt;pos&gt;</pre> — prints a crucible's recipe catalog/selection.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MachineProbeCommandEvents {

    private MachineProbeCommandEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (FMLEnvironment.production) return;
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("machine")
                .then(Commands.literal("probe")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::probe)))
                .then(Commands.literal("shape")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::shape)))
                .then(Commands.literal("catalog")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::catalog)))
                .then(Commands.literal("select")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("id", ResourceLocationArgument.id())
                            .executes(MachineProbeCommandEvents::select))))
                .then(Commands.literal("selectauto")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::selectAuto)))
                .then(Commands.literal("use")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("item", ItemArgument.item(event.getBuildContext()))
                            .executes(MachineProbeCommandEvents::use))))
                .then(Commands.literal("buildsoyuz")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::buildSoyuz)))
                .then(Commands.literal("placelauncher")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::placeLauncher)))
                .then(Commands.literal("placeturret")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::placeLargeTurret)))
                .then(Commands.literal("caps")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::caps))))
            .then(Commands.literal("foundrycore")
                .then(Commands.literal("selftest")
                    .executes(MachineProbeCommandEvents::foundryCoreSelfTest)))
            .then(Commands.literal("pipe")
                .then(Commands.literal("filter")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("fluid", ResourceLocationArgument.id())
                            .executes(MachineProbeCommandEvents::pipeFilter))))
                .then(Commands.literal("clear")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::pipeClear)))
                .then(Commands.literal("info")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::pipeInfo))))
            .then(Commands.literal("cable")
                .then(Commands.literal("info")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::cableInfo))))
            .then(Commands.literal("paint")
                .then(Commands.literal("set")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("block", ResourceLocationArgument.id())
                            .executes(MachineProbeCommandEvents::paintSet))))
                .then(Commands.literal("clear")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MachineProbeCommandEvents::paintClear))))
            .then(Commands.literal("fuel")
                .then(Commands.argument("item", ItemArgument.item(event.getBuildContext()))
                    .executes(MachineProbeCommandEvents::fuel))));
    }

    private static FluidPipeBlockEntity pipeAt(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        BlockEntity be = ctx.getSource().getLevel().getBlockEntity(pos);
        return be instanceof FluidPipeBlockEntity pipe ? pipe : null;
    }

    private static int pipeFilter(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        FluidPipeBlockEntity pipe = pipeAt(ctx);
        if (pipe == null) {
            ctx.getSource().sendFailure(Component.literal("[pipe] no fluid pipe at pos"));
            return 0;
        }
        var id = ResourceLocationArgument.getId(ctx, "fluid");
        pipe.setFilter(FluidFilter.ofFluid(id, false));
        ctx.getSource().sendSuccess(() -> Component.literal(
            "[pipe] filter=" + id + " skin=" + FluidPipeBlockEntity.skinFor(pipe.filter())), false);
        return 1;
    }

    private static int pipeClear(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        FluidPipeBlockEntity pipe = pipeAt(ctx);
        if (pipe == null) {
            ctx.getSource().sendFailure(Component.literal("[pipe] no fluid pipe at pos"));
            return 0;
        }
        pipe.setFilter(FluidFilter.none());
        ctx.getSource().sendSuccess(() -> Component.literal("[pipe] filter cleared"), false);
        return 1;
    }

    private static int paintSet(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        var id = ResourceLocationArgument.getId(ctx, "block");
        var block = BuiltInRegistries.BLOCK.get(id);
        BlockEntity be = ctx.getSource().getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.blockentity.PaintHolder holder)) {
            ctx.getSource().sendFailure(Component.literal("[paint] no paintable block at pos"));
            return 0;
        }
        var paint = block.defaultBlockState();
        holder.setPaint(paint);
        ctx.getSource().sendSuccess(() -> Component.literal("[paint] " + id), false);
        return 1;
    }

    private static int paintClear(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        BlockEntity be = ctx.getSource().getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.blockentity.PaintHolder holder)) {
            ctx.getSource().sendFailure(Component.literal("[paint] no paintable block at pos"));
            return 0;
        }
        holder.setPaint(null);
        ctx.getSource().sendSuccess(() -> Component.literal("[paint] cleared"), false);
        return 1;
    }

    private static int cableInfo(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        BlockEntity be = ctx.getSource().getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.blockentity.CableBlockEntity cable)) {
            ctx.getSource().sendFailure(Component.literal("[cable] no cable at pos"));
            return 0;
        }
        var state = cable.getBlockState();
        String links = (state.getValue(org.ffp.hbm1201machine.common.block.CableBlock.NORTH) ? "N" : "")
            + (state.getValue(org.ffp.hbm1201machine.common.block.CableBlock.EAST) ? "E" : "")
            + (state.getValue(org.ffp.hbm1201machine.common.block.CableBlock.SOUTH) ? "S" : "")
            + (state.getValue(org.ffp.hbm1201machine.common.block.CableBlock.WEST) ? "W" : "")
            + (state.getValue(org.ffp.hbm1201machine.common.block.CableBlock.UP) ? "U" : "")
            + (state.getValue(org.ffp.hbm1201machine.common.block.CableBlock.DOWN) ? "D" : "");
        String text = "[cable] tier=" + cable.tier() + " links=" + links;
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int pipeInfo(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        FluidPipeBlockEntity pipe = pipeAt(ctx);
        if (pipe == null) {
            ctx.getSource().sendFailure(Component.literal("[pipe] no fluid pipe at pos"));
            return 0;
        }
        FluidFilter filter = pipe.filter();
        var state = pipe.getBlockState();
        String text = "[pipe] filter=" + (filter.isEmpty() ? "none"
            : filter.kind() + ":" + filter.id())
            + " skin=" + state.getValue(org.ffp.hbm1201machine.common.block.FluidPipeBlock.SKIN)
            + " links=" + (state.getValue(org.ffp.hbm1201machine.common.block.FluidPipeBlock.NORTH) ? "N" : "")
            + (state.getValue(org.ffp.hbm1201machine.common.block.FluidPipeBlock.EAST) ? "E" : "")
            + (state.getValue(org.ffp.hbm1201machine.common.block.FluidPipeBlock.SOUTH) ? "S" : "")
            + (state.getValue(org.ffp.hbm1201machine.common.block.FluidPipeBlock.WEST) ? "W" : "")
            + (state.getValue(org.ffp.hbm1201machine.common.block.FluidPipeBlock.UP) ? "U" : "")
            + (state.getValue(org.ffp.hbm1201machine.common.block.FluidPipeBlock.DOWN) ? "D" : "");
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    /** Dev helper: invalidate a BE's caps, then re-query, proving providers rebuild lazily. */
    private static int caps(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        BlockEntity be = ctx.getSource().getLevel().getBlockEntity(pos);
        if (be == null) {
            ctx.getSource().sendFailure(Component.literal("[caps] no block entity at " + pos));
            return 0;
        }
        LazyOptional<IEnergyStorage> before =
            be.getCapability(ForgeCapabilities.ENERGY, null);
        boolean hadEnergy = before.isPresent();
        be.invalidateCaps();
        LazyOptional<IEnergyStorage> after =
            be.getCapability(ForgeCapabilities.ENERGY, null);
        boolean hasEnergy = after.isPresent();
        ctx.getSource().sendSuccess(() -> Component.literal(
            "[caps] energy before=" + hadEnergy + " after=" + hasEnergy), false);
        return hasEnergy ? 1 : 0;
    }

    /** Dev helper: prints the effective 1.20.1 burn time for an item (old IFuelHandler probe). */
    private static int fuel(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        ItemInput input = ctx.getArgument("item", ItemInput.class);
        ItemStack stack = input.createItemStack(1, false);
        int burn = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        ctx.getSource().sendSuccess(() -> Component.literal("[fuel] " + id + " burn=" + burn), false);
        return burn;
    }

    /** Dev helper: builds the full soyuz launch-pad structure around {@code pos} and places the core. */
    private static int buildSoyuz(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        net.minecraft.server.level.ServerLevel level = ctx.getSource().getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        org.ffp.hbm1201machine.common.machine.SoyuzLauncherStructure.build(level, pos);
        ctx.getSource().sendSuccess(() -> Component.literal("[soyuz] structure built at " + pos), false);
        return 1;
    }

    /** Dev helper: simulates the player placing the soyuz_launcher item on the block below pos. */
    private static int placeLauncher(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        ItemStack stack = new ItemStack(ModBlocks.MACHINES.get("soyuz_launcher").get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos ground = pos.below();
        UseOnContext use = new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false));
        InteractionResult result = stack.getItem().useOn(use);
        ctx.getSource().sendSuccess(
            () -> Component.literal("[placelauncher] result=" + result), false);
        return result.consumesAction() ? 1 : 0;
    }

    /**
     * Dev helper: simulates placing the 4x4 turret core. Regression for the 2026-12-05 crash
     * where {@code TurretLargeCoreBlock.setPlacedBy} wrote dx/dz=0 into a 1..3 property.
     */
    private static int placeLargeTurret(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        ItemStack stack = new ItemStack(ModBlocks.TURRET_ARTY.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos ground = pos.below();
        UseOnContext use = new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false));
        InteractionResult result = stack.getItem().useOn(use);
        ctx.getSource().sendSuccess(
            () -> Component.literal("[placeturret] result=" + result), false);
        return result.consumesAction() ? 1 : 0;
    }

    /** F1 core foundry contract checks (network type lock, flow, cool-off). */
    private static int foundryCoreSelfTest(CommandContext<CommandSourceStack> ctx) {
        java.util.List<String> results = FoundrySelfTest.run();
        boolean passed = FoundrySelfTest.allPassed(results);
        for (String line : results) {
            ctx.getSource().sendSuccess(() -> Component.literal("[foundrycore] " + line), false);
        }
        String summary = "[foundrycore] " + (passed ? "PASS" : "FAIL") + " tests=" + results.size();
        ctx.getSource().sendSuccess(() -> Component.literal(summary), false);
        return passed ? 1 : 0;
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
        if (!(be instanceof MachineBlockEntity machine)) {
            source.sendFailure(Component.literal("[machine] no machine block entity at "
                + pos.toShortString()));
            return 0;
        }
        MachineBehavior behavior = machine.behavior();
        String status = behavior instanceof StatusLineProvider provider
            ? String.join(" | ", provider.statusLines(machine)) : "";
        int signal = source.getLevel().getSignal(pos, Direction.NORTH);
        source.sendSuccess(() -> Component.literal("[machine] " + machine.def().name()
            + " behavior=" + (behavior == null ? "none" : behavior.getClass().getSimpleName())
            + " energy=" + machine.getEnergyStoredLong() + "/" + machine.getMaxEnergyStoredLong()
            + " signal=" + signal + " status=" + status), false);
        if (behavior instanceof CrucibleBehavior crucible) {
            // F9 gauges/preview data source: the same snapshot the menu packet sends.
            source.sendSuccess(() -> Component.literal("[contents] recipe="
                + crucible.contentsRecipe() + " waste=" + crucible.contentsWaste()
                + " craftable=" + crucible.craftable(source.getLevel())), false);
            source.sendSuccess(() -> Component.literal("[pour] "
                + crucible.pourReport(source.getLevel(), pos)), false);
        }
        return 1;
    }

    private static int shape(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        var state = source.getLevel().getBlockState(pos);
        CollisionContext context = CollisionContext.empty();
        VoxelShape blockShape = state.getShape(source.getLevel(), pos, context);
        VoxelShape collision = state.getCollisionShape(source.getLevel(), pos, context);
        source.sendSuccess(() -> Component.literal("[shape] " + pos.toShortString() + " "
            + state.getBlock().getName().getString()
            + " shape=" + boxes(blockShape) + " collision=" + boxes(collision)), false);
        return 1;
    }

    private static int catalog(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)
            || !(machine.behavior() instanceof CrucibleBehavior crucible)) {
            source.sendFailure(Component.literal("[catalog] not a crucible at "
                + pos.toShortString()));
            return 0;
        }
        var catalog = crucible.catalog(source.getLevel());
        var selection = crucible.selection();
        String first = catalog.choices().isEmpty() ? "-"
            : catalog.choices().get(0).id() + "|" + catalog.choices().get(0).label();
        source.sendSuccess(() -> Component.literal("[catalog] choices=" + catalog.choices().size()
            + " mode=" + selection.mode() + " selected=" + selection.recipeId()
            + " first=" + first), false);
        return 1;
    }

    private static int select(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        var id = ResourceLocationArgument.getId(ctx, "id");
        if (!(source.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity machine)
            || !(machine.behavior() instanceof CrucibleBehavior crucible)) {
            source.sendFailure(Component.literal("[select] not a crucible"));
            return 0;
        }
        boolean accepted = crucible.selectRecipe(source.getLevel(), id);
        var selection = crucible.selection();
        source.sendSuccess(() -> Component.literal("[select] accepted=" + accepted
            + " mode=" + selection.mode() + " selected=" + selection.recipeId()), false);
        return accepted ? 1 : 0;
    }

    private static int selectAuto(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        if (!(source.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity machine)
            || !(machine.behavior() instanceof CrucibleBehavior crucible)) {
            source.sendFailure(Component.literal("[select] not a crucible"));
            return 0;
        }
        boolean accepted = crucible.selectAuto();
        var selection = crucible.selection();
        source.sendSuccess(() -> Component.literal("[select] auto accepted=" + accepted
            + " mode=" + selection.mode() + " selected=" + selection.recipeId()), false);
        return 1;
    }

    /** Simulates the block's right-click with a held item (dev-only), e.g. mold insertion. */
    private static int use(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        ServerLevel level = source.getLevel();
        ItemStack stack;
        try {
            stack = ItemArgument.getItem(ctx, "item").createItemStack(1, false);
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        InteractionResult result = level.getBlockState(pos)
            .use(level, player, InteractionHand.MAIN_HAND, hit);
        BlockEntity be = level.getBlockEntity(pos);
        String inv = "none";
        if (be instanceof MachineBlockEntity machine && machine.behavior() != null
            && machine.behavior().itemHandler() != null) {
            var handler = machine.behavior().itemHandler();
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < Math.min(6, handler.getSlots()); i++) {
                ItemStack slot = handler.getStackInSlot(i);
                if (slot.isEmpty()) continue;
                if (out.length() > 0) out.append(',');
                out.append(i).append('=').append(slot.getCount()).append('x')
                    .append(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(slot.getItem()));
            }
            inv = out.length() == 0 ? "empty" : out.toString();
        }
        String finalInv = inv;
        source.sendSuccess(() -> Component.literal("[use] result=" + result + " inv=" + finalInv),
            false);
        return result.consumesAction() ? 1 : 0;
    }

    private static String boxes(VoxelShape shape) {
        if (shape == null || shape.isEmpty()) return "[]";
        StringBuilder out = new StringBuilder();
        for (AABB box : shape.toAabbs()) {
            if (out.length() > 0) out.append(' ');
            out.append(String.format(java.util.Locale.ROOT, "%.3f,%.3f,%.3f..%.3f,%.3f,%.3f",
                box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ));
        }
        return "[" + out + "]";
    }
}
