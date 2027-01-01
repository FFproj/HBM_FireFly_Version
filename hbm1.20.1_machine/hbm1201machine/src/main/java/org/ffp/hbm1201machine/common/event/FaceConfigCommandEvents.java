package org.ffp.hbm1201machine.common.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import org.ffp.hbm1201machine.common.machine.MachinePlacement;
import org.ffp.hbm1201machine.common.machine.PlacementRelocation;
import org.ffp.hbm1201machine.common.menu.MachineFaceConfigMenu;

/**
 * Dev-only command that drives {@link MachineFaceConfigMenu#applyClick} without a GUI, so the
 * face-config smoke can exercise the exact menu-button path (validation + cycling + batch/reset).
 *
 * <pre>
 * /hbm face click &lt;master&gt; &lt;offsetX&gt; &lt;offsetY&gt; &lt;offsetZ&gt; &lt;button&gt;
 * </pre>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FaceConfigCommandEvents {

    private FaceConfigCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (FMLEnvironment.production) return; // dev-only harness
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("hbm");
        root.then(Commands.literal("face")
            .then(Commands.literal("click")
                .then(Commands.argument("master", BlockPosArgument.blockPos())
                    .then(Commands.argument("ox", IntegerArgumentType.integer())
                        .then(Commands.argument("oy", IntegerArgumentType.integer())
                            .then(Commands.argument("oz", IntegerArgumentType.integer())
                                .then(Commands.argument("button", IntegerArgumentType.integer())
                                    .executes(ctx -> click(ctx))))))))
            // 分析/536 P2b dev harness: per-face filter/pressure, same MachineFaceConfig storage.
            .then(Commands.literal("filter")
                .then(Commands.argument("master", BlockPosArgument.blockPos())
                    .then(Commands.argument("ox", IntegerArgumentType.integer())
                        .then(Commands.argument("oy", IntegerArgumentType.integer())
                            .then(Commands.argument("oz", IntegerArgumentType.integer())
                                .then(Commands.argument("face", StringArgumentType.word())
                                    .then(Commands.argument("fluid", StringArgumentType.word())
                                        .executes(FaceConfigCommandEvents::filter))))))))
            .then(Commands.literal("pressure")
                .then(Commands.argument("master", BlockPosArgument.blockPos())
                    .then(Commands.argument("ox", IntegerArgumentType.integer())
                        .then(Commands.argument("oy", IntegerArgumentType.integer())
                            .then(Commands.argument("oz", IntegerArgumentType.integer())
                                .then(Commands.argument("face", StringArgumentType.word())
                                    .then(Commands.argument("min",
                                            IntegerArgumentType.integer(-1, 5))
                                        .then(Commands.argument("max",
                                                IntegerArgumentType.integer(-1, 5))
                                            .executes(FaceConfigCommandEvents::pressure))))))))));
        // 分析/536 P3: pipe per-face toggle without a GUI (also used by the smoke).
        root.then(Commands.literal("pipe")
            .then(Commands.literal("side")
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .then(Commands.argument("face", StringArgumentType.word())
                        .then(Commands.argument("state", StringArgumentType.word())
                            .executes(FaceConfigCommandEvents::pipeSide))))));
        // Dev-only: run a real BlockItem.place with a synthetic context. Used by
        // smoke_placement_offset.sh to verify slice anchoring (ground and ceiling mounts).
        root.then(Commands.literal("place")
            .then(Commands.argument("machine", StringArgumentType.word())
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(ctx -> place(ctx, Direction.UP))
                    .then(Commands.argument("face", StringArgumentType.word())
                        .executes(ctx -> place(ctx, parseFace(ctx, "face")))))));
        // Dev-only: place through the real item useOn path with a fake player standing inside
        // the footprint, so the large-machine relocation hook can be verified server-side.
        root.then(Commands.literal("placeplayer")
            .then(Commands.argument("machine", StringArgumentType.word())
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(FaceConfigCommandEvents::placeAsPlayer))));
        event.getDispatcher().register(root);
    }

    private static Direction parseFace(CommandContext<CommandSourceStack> ctx, String argument) {
        try {
            return Direction.valueOf(StringArgumentType.getString(ctx, argument)
                .toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Direction.UP;
        }
    }

    /**
     * Places a machine item at {@code pos} through the normal {@code BlockItem.place} path. The
     * context has no player (facing SOUTH); the face drives the vertical anchor (UP = stand on
     * the cell, DOWN = hang below it).
     */
    private static int place(CommandContext<CommandSourceStack> ctx, Direction face) {
        CommandSourceStack source = ctx.getSource();
        String machine = StringArgumentType.getString(ctx, "machine");
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        if (!SliceManifests.CELLS.containsKey(machine)) {
            source.sendFailure(Component.literal("[place] not a sliced machine: " + machine));
            return 0;
        }
        RegistryObject<MachineBlock> registered = ModBlocks.MACHINES.get(machine);
        if (registered == null) {
            source.sendFailure(Component.literal("[place] no machine block: " + machine));
            return 0;
        }
        ItemStack stack = new ItemStack(registered.get());
        ServerLevel level = source.getLevel();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
        BlockPlaceContext context =
            new BlockPlaceContext(level, null, InteractionHand.MAIN_HAND, stack, hit);
        BlockPos master = MachinePlacement.masterPos(context, machine);
        InteractionResult result = ((BlockItem) stack.getItem()).place(context);
        source.sendSuccess(() -> Component.literal("[place] " + result
            + " face=" + face.getName() + " master=" + master.toShortString()), false);
        return result.consumesAction() ? 1 : 0;
    }

    /**
     * Places a machine with a {@link FakePlayer} standing on the master cell and runs the
     * {@code MachineBlockItem.useOn} path. Reports whether the player was relocated out of the
     * footprint and cleans up the test block afterwards.
     */
    private static int placeAsPlayer(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        String machine = StringArgumentType.getString(ctx, "machine");
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        RegistryObject<MachineBlock> registered = ModBlocks.MACHINES.get(machine);
        if (!SliceManifests.CELLS.containsKey(machine) || registered == null) {
            source.sendFailure(Component.literal("[placeplayer] invalid sliced machine: " + machine));
            return 0;
        }
        ServerLevel level = source.getLevel();
        if (!level.getBlockState(pos).isAir()) {
            source.sendFailure(Component.literal("[placeplayer] target cell is not air: "
                + pos.toShortString()));
            return 0;
        }
        FakePlayer fake = FakePlayerFactory.getMinecraft(level);
        Vec3 oldPos = fake.position();
        float oldYaw = fake.getYRot();
        float oldPitch = fake.getXRot();
        fake.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        fake.setYRot(0.0F);
        fake.setXRot(0.0F);
        Direction predictedFacing = fake.getDirection().getOpposite();
        boolean beforeInside = PlacementRelocation.isInsideFootprint(
            fake, machine, pos, predictedFacing);

        ItemStack stack = new ItemStack(registered.get());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        UseOnContext useContext =
            new UseOnContext(level, fake, InteractionHand.MAIN_HAND, stack, hit);
        InteractionResult result = stack.getItem().useOn(useContext);
        BlockState state = level.getBlockState(pos);
        Direction facing = state.hasProperty(MachineBlock.FACING)
            ? state.getValue(MachineBlock.FACING) : predictedFacing;
        boolean placed = state.getBlock() == registered.get();
        boolean afterInside = placed
            && PlacementRelocation.isInsideFootprint(fake, machine, pos, facing);
        boolean moved = fake.position().distanceToSqr(pos.getX() + 0.5D, pos.getY(),
            pos.getZ() + 0.5D) > 0.25D;
        boolean pass = placed && result.consumesAction() && beforeInside && !afterInside && moved;

        String detail = " machine=" + machine + " result=" + result + " placed=" + placed
            + " beforeInside=" + beforeInside + " afterInside=" + afterInside + " moved=" + moved
            + " after=" + String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f",
                fake.getX(), fake.getY(), fake.getZ());
        if (placed) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        fake.setPos(oldPos.x, oldPos.y, oldPos.z);
        fake.setYRot(oldYaw);
        fake.setXRot(oldPitch);
        fake.setDeltaMovement(Vec3.ZERO);
        if (pass) {
            source.sendSuccess(() -> Component.literal("[placeplayer] PASS" + detail), false);
            return 1;
        }
        source.sendFailure(Component.literal("[placeplayer] FAIL" + detail));
        return 0;
    }

    /** /hbm pipe side &lt;pos&gt; &lt;face&gt; &lt;open|close|toggle&gt; */
    private static int pipeSide(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        Direction face = parseFace(ctx, "face");
        String state = StringArgumentType.getString(ctx, "state");
        if (!(source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity pipe)) {
            source.sendFailure(Component.literal("[pipe] no fluid pipe at " + pos.toShortString()));
            return 0;
        }
        boolean open;
        if (state.equalsIgnoreCase("open")) {
            open = true;
        } else if (state.equalsIgnoreCase("close") || state.equalsIgnoreCase("closed")) {
            open = false;
        } else if (state.equalsIgnoreCase("toggle")) {
            open = !pipe.isSideOpen(face);
        } else {
            source.sendFailure(Component.literal("[pipe] state must be open|close|toggle"));
            return 0;
        }
        pipe.setSideOpen(face, open);
        source.sendSuccess(() -> Component.literal("[pipe] " + face.getSerializedName() + " "
            + (open ? "OPEN" : "CLOSED") + " at " + pos.toShortString()), false);
        return 1;
    }

    /** /hbm face filter &lt;master&gt; &lt;ox&gt; &lt;oy&gt; &lt;oz&gt; &lt;face&gt; &lt;fluid|clear&gt; */
    private static int filter(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos master;
        try {
            master = BlockPosArgument.getLoadedBlockPos(ctx, "master");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockPos offset = new BlockPos(
            IntegerArgumentType.getInteger(ctx, "ox"),
            IntegerArgumentType.getInteger(ctx, "oy"),
            IntegerArgumentType.getInteger(ctx, "oz"));
        Direction face = parseFace(ctx, "face");
        String name = StringArgumentType.getString(ctx, "fluid");
        BlockEntity be = source.getLevel().getBlockEntity(master);
        if (!(be instanceof MachineBlockEntity machine)) {
            source.sendFailure(Component.literal("[face] no machine at " + master.toShortString()));
            return 0;
        }
        if (name.equalsIgnoreCase("clear")) {
            machine.faceConfig().clearFluidRule(offset, face);
            machine.onPortConfigChanged();
            source.sendSuccess(() -> Component.literal("[face] cleared filter " + face
                + " at " + offset.toShortString()), false);
            return 1;
        }
        net.minecraft.world.level.material.Fluid fluid =
            com.fireflytech.core.api.fluid.FluidIds.byName(name);
        if (fluid == null && !name.contains(":")) {
            fluid = com.fireflytech.core.api.fluid.FluidIds.byName(
                "hbm1201resource:" + name);
        }
        if (fluid == null || fluid == net.minecraft.world.level.material.Fluids.EMPTY) {
            source.sendFailure(Component.literal("[face] unknown fluid " + name));
            return 0;
        }
        net.minecraft.resources.ResourceLocation id =
            net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(fluid);
        if (id == null) {
            source.sendFailure(Component.literal("[face] unregistered fluid " + name));
            return 0;
        }
        machine.faceConfig().setFluidFilter(offset, face,
            com.fireflytech.core.api.fluid.FluidFilter.ofFluid(id, false));
        machine.onPortConfigChanged();
        source.sendSuccess(() -> Component.literal("[face] filter " + face + " = "
            + id + " at " + offset.toShortString()), false);
        return 1;
    }

    /** /hbm face pressure &lt;master&gt; &lt;ox&gt; &lt;oy&gt; &lt;oz&gt; &lt;face&gt; &lt;min&gt; &lt;max&gt; (-1 clears). */
    private static int pressure(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos master;
        try {
            master = BlockPosArgument.getLoadedBlockPos(ctx, "master");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockPos offset = new BlockPos(
            IntegerArgumentType.getInteger(ctx, "ox"),
            IntegerArgumentType.getInteger(ctx, "oy"),
            IntegerArgumentType.getInteger(ctx, "oz"));
        Direction face = parseFace(ctx, "face");
        int min = IntegerArgumentType.getInteger(ctx, "min");
        int max = IntegerArgumentType.getInteger(ctx, "max");
        BlockEntity be = source.getLevel().getBlockEntity(master);
        if (!(be instanceof MachineBlockEntity machine)) {
            source.sendFailure(Component.literal("[face] no machine at " + master.toShortString()));
            return 0;
        }
        if (min < 0 || max < 0) {
            machine.faceConfig().setPressureRange(offset, face, -1, -1);
            machine.onPortConfigChanged();
            source.sendSuccess(() -> Component.literal("[face] cleared pressure " + face
                + " at " + offset.toShortString()), false);
            return 1;
        }
        if (min > max) {
            source.sendFailure(Component.literal("[face] min must be <= max"));
            return 0;
        }
        machine.faceConfig().setPressureRange(offset, face, min, max);
        machine.onPortConfigChanged();
        source.sendSuccess(() -> Component.literal("[face] pressure " + face + " = "
            + min + ".." + max + " at " + offset.toShortString()), false);
        return 1;
    }

    private static int click(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos master;
        try {
            master = BlockPosArgument.getLoadedBlockPos(ctx, "master");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockPos offset = new BlockPos(
            IntegerArgumentType.getInteger(ctx, "ox"),
            IntegerArgumentType.getInteger(ctx, "oy"),
            IntegerArgumentType.getInteger(ctx, "oz"));
        int button = IntegerArgumentType.getInteger(ctx, "button");
        BlockEntity be = source.getLevel().getBlockEntity(master);
        if (!(be instanceof MachineBlockEntity machine)) {
            source.sendFailure(Component.literal("[face] no machine at " + master.toShortString()));
            return 0;
        }
        boolean applied = MachineFaceConfigMenu.applyClick(machine, offset, button);
        source.sendSuccess(() -> Component.literal("[face] button " + button + " "
            + (applied ? "applied" : "rejected") + " at " + offset.toShortString()), false);
        return applied ? 1 : 0;
    }
}
