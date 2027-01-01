package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.network.NetworkHooks;
import com.fireflytech.core.common.block.MachinePartBlock;
import net.minecraftforge.fluids.FluidUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.FluidConfiguratorItem;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.FluidTankBehavior;
import org.ffp.hbm1201machine.common.blockentity.SlicedMachinePartBlockEntity;
import org.ffp.hbm1201machine.common.init.SliceMultiblock;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Auto-placed structure block of a sliced large machine. Renders the machine's per-cell slice
 * (selected by the block entity's offset) and supplies one cell of collision. FACING matches the
 * master so the blockstate y-rotation turns the SOUTH-frame slice to the machine's facing.
 */
public class SlicedMachinePartBlock extends MachinePartBlock
    implements org.ffp.hbm1201machine.common.conveyor.IConveyorBelt {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /**
     * Machines whose master renders the whole OBJ (R5-0 conversion). Their shell cells must not
     * render per-cell slices, otherwise the whole model and the parts duplicate/ghost.
     */
    private static final java.util.Set<String> WHOLE_RENDERED = java.util.Set.of(
        "machine_liquefactor", "machine_mixer", "machine_condenser_powered",
        "machine_chemical_plant", "machine_chemical_factory", "machine_steam_engine",
        "machine_combustion_engine", "machine_large_turbine", "machine_industrial_turbine",
        "machine_turbinegas", "pump_steam", "machine_solar_boiler", "machine_chungus",
        "machine_hephaestus", "machine_turbofan", "machine_turbine", "machine_fluidtank",
        "machine_bat9000", "machine_orbus", "machine_excavator", "machine_mining_laser",
        "soyuz_launcher");

    private final String machine;

    public SlicedMachinePartBlock(String machine) {
        super();
        this.machine = machine;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** The controller machine id this part belongs to. */
    public String machine() {
        return machine;
    }

    /**
     * The ZIRNOX wreck shell shares the old block's blast resistance (800). Meltdown places the
     * wreck before the blast so this shell shields the foundation underneath the reactor.
     */
    @SuppressWarnings("deprecation")
    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos,
                                        net.minecraft.world.level.Explosion explosion) {
        if ("machine_zirnox_destroyed".equals(machine)) return 800.0F;
        return super.getExplosionResistance(state, level, pos, explosion);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SlicedMachinePartBlockEntity(pos, state);
    }

    @SuppressWarnings("deprecation")
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return WHOLE_RENDERED.contains(machine) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape cell = cellShape(state, level, pos);
        return cell != null ? cell : super.getCollisionShape(state, level, pos, context);
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // Outline == collision (like stairs), so the crosshair shows the real slice shape, not a
        // full cube.
        VoxelShape cell = cellShape(state, level, pos);
        return cell != null ? cell : super.getShape(state, level, pos, context);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        // Auto-placed shell cells are not player-owned blocks: breaking one dismantles the whole
        // machine and drops the master item. A structure-part item would only be litter (and can
        // be placed as an orphan full-cube ghost with no master).
        return List.of();
    }

    /**
     * Clicking any part of a large machine opens the master's GUI (when it has one). This makes the
     * machine's UI reachable from the whole footprint instead of only the master cell.
     */
    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof SlicedMachinePartBlockEntity part && part.getMasterPos() != null) {
            BlockPos master = part.getMasterPos();
            if (level.getBlockEntity(master) instanceof MachineBlockEntity be) {
                ItemStack held = player.getItemInHand(hand);
                // Holding a block (pipes, cables, ...) must fall through to normal placement.
                // Returning SUCCESS here eats the click, so no pipe could ever be attached to a
                // machine shell. A behaviour may claim the item first (sawmill: logs/planks/
                // saplings are BlockItems but are its input).
                if (held.getItem() instanceof BlockItem
                    && (be.behavior() == null
                        || !be.behavior().interceptsPlacement(be, held))) {
                    return InteractionResult.PASS;
                }
                if (level.isClientSide) return InteractionResult.sidedSuccess(true);
                // Legacy tools forwarded from any shell cell: the behavior acts on the master, and
                // a multiblock never rotates in place (its footprint was fixed at placement).
                if (held.getItem() instanceof com.fireflytech.core.api.machine.MachineTool machineTool) {
                    com.fireflytech.core.api.machine.MachineToolType toolType = machineTool.machineToolType();
                    if (toolType == com.fireflytech.core.api.machine.MachineToolType.WRENCH) {
                        player.displayClientMessage(Component.translatable(
                            "message.hbm1201machine.tool.multiblock"), true);
                        return InteractionResult.CONSUME;
                    }
                    if (be.behavior() != null
                        && be.behavior().onToolUse(be, player, hand, toolType, hit.getDirection())) {
                        if (held.isDamageableItem()) {
                            held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                        }
                        return InteractionResult.CONSUME;
                    }
                    return InteractionResult.PASS;
                }
                // Configurator (分析/536 P2): cycle this exact port cell's clicked face through
                // MachineFaceConfig, the same storage the unified panel writes. Sneak opens that
                // panel focused on the clicked face; non-port shell cells keep the port overview.
                BlockPos offset = part.getOffset();
                if (held.getItem() instanceof FluidConfiguratorItem && be.behavior() != null
                    && offset != null) {
                    Direction face = hit.getDirection();
                    boolean faceConfigurable = be.supportsFaceCapability(offset, face,
                        com.fireflytech.core.api.machine.MachineCapability.FLUID);
                    if (player.isShiftKeyDown()) {
                        if (player instanceof ServerPlayer serverPlayer) {
                            if (faceConfigurable) {
                                org.ffp.hbm1201machine.common.menu.MachineFaceConfigMenu.open(
                                    serverPlayer, be, offset,
                                    org.ffp.hbm1201machine.common.menu.MachineFaceConfigMenu
                                        .focusIndex(face));
                            } else if (org.ffp.hbm1201machine.common.init.MachinePorts
                                .has(be.def().name())) {
                                NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                                    (id, inv, p)
                                        -> new org.ffp.hbm1201machine.common.menu.FluidPortMenu(
                                            id, inv, be),
                                    be.getBlockState().getBlock().getName()), master);
                            }
                        }
                        return InteractionResult.CONSUME;
                    }
                    if (faceConfigurable) {
                        com.fireflytech.core.api.machine.MachineIoMode next = be.cycleFaceMode(
                            offset, face, com.fireflytech.core.api.machine.MachineCapability.FLUID);
                        if (next != null) {
                            player.displayClientMessage(Component.literal(
                                "Fluid face " + face.getSerializedName() + ": " + next), true);
                            return InteractionResult.CONSUME;
                        }
                    }
                }
                if (held.getItem() instanceof FluidIdentifierItem
                    && be.behavior() != null
                    && be.behavior().onFluidIdentifier(be, held, player)) {
                    return InteractionResult.CONSUME;
                }
                if (held.getItem() instanceof FluidIdentifierItem copier && player.isShiftKeyDown()
                    && be.behavior() != null && be.behavior().fluidHandler() != null) {
                    copier.copyFrom(held, be.behavior().fluidHandler(), player);
                    return InteractionResult.CONSUME;
                }
                if (held.getItem() instanceof FluidIdentifierItem identifier
                    && be.behavior() instanceof FluidTankBehavior tank) {
                    if (identifier.applyTo(held, tank, player)) {
                        // The tank type decides which fluid graphs the port cells join (215 S2).
                        be.refreshFluidNodes();
                        be.setChanged();
                        return InteractionResult.CONSUME;
                    }
                }
                // Same rule as MachineBlock: a container click only eats the interaction when a
                // transfer happened; otherwise the menu opens (sneak always opens the menu).
                boolean fluidContainer = !held.isEmpty()
                    && (held.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()
                        || held.getItem() instanceof BucketItem);
                if (fluidContainer && !player.isShiftKeyDown()) {
                    if (FluidUtil.interactWithFluidHandler(player, hand, level, master, hit.getDirection())) {
                        return InteractionResult.CONSUME;
                    }
                    if (be.behavior() != null && be.behavior().fluidHandler() != null
                        && FluidUtil.interactWithFluidHandler(player, hand, be.behavior().fluidHandler())) {
                        return InteractionResult.CONSUME;
                    }
                    // Empty bucket/container fallback: recover fluid from INPUT-only tanks too.
                    if (be.behavior() != null
                        && org.ffp.hbm1201machine.common.machine.ManualFluidExtraction
                            .tryExtract(player, hand, be.behavior())) {
                        return InteractionResult.CONSUME;
                    }
                }
                // GUI-less behaviours handle their own right-click (sawmill: blade/output/input);
                // delegate from every shell cell so the player does not have to find the master.
                if (be.behavior() != null
                    && be.behavior().onUse(be, player, hand, hit.getDirection())) {
                    return InteractionResult.CONSUME;
                }
                if (be.hasMenu()) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        NetworkHooks.openScreen(serverPlayer, be, buf -> buf.writeBlockPos(master));
                    }
                    return InteractionResult.CONSUME;
                }
            }
        }
        // Unformed part (or no master BE): keep normal block placement/fall-through.
        if (player.getItemInHand(hand).getItem() instanceof BlockItem) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        return super.use(state, level, pos, player, hand, hit);
    }

    // --- conveyor press shell acts as a belt segment on its top cell -------------------------
    @Override
    public boolean canItemStay(Level level, BlockPos pos, net.minecraft.world.phys.Vec3 itemPos) {
        return "machine_conveyor_press".equals(machine);
    }

    @Override
    public net.minecraft.world.phys.Vec3 getTravelLocation(Level level, BlockPos pos,
            net.minecraft.world.phys.Vec3 itemPos, double speed) {
        Direction dir = level.getBlockState(pos).getValue(FACING);
        net.minecraft.world.phys.Vec3 snap = getClosestSnappingPosition(level, pos, itemPos);
        net.minecraft.world.phys.Vec3 dest = snap.add(dir.getStepX() * speed,
            dir.getStepY() * speed, dir.getStepZ() * speed);
        net.minecraft.world.phys.Vec3 motion = dest.subtract(itemPos);
        double len = motion.length();
        if (len < 1.0E-6D) return itemPos;
        return itemPos.add(motion.scale(speed / len));
    }

    @Override
    public net.minecraft.world.phys.Vec3 getClosestSnappingPosition(Level level, BlockPos pos,
            net.minecraft.world.phys.Vec3 itemPos) {
        Direction dir = level.getBlockState(pos).getValue(FACING);
        double x = Math.max(pos.getX(), Math.min(pos.getX() + 1.0D, itemPos.x));
        double z = Math.max(pos.getZ(), Math.min(pos.getZ() + 1.0D, itemPos.z));
        double snapX = pos.getX() + 0.5D;
        double snapZ = pos.getZ() + 0.5D;
        if (dir.getStepX() != 0) snapX = x;
        if (dir.getStepZ() != 0) snapZ = z;
        return new net.minecraft.world.phys.Vec3(snapX, pos.getY() + 0.25D, snapZ);
    }

    /** Per-cell shape rotated to this block's FACING, or {@code null} if not yet resolvable. */
    @Nullable
    private VoxelShape cellShape(BlockState state, BlockGetter level, BlockPos pos) {
        // Collide as the cell's own slice (a full cube, hand-written bounding slice, or empty); the
        // offset is not known until the placement packet reaches the client, so fall back to a full cube.
        BlockEntity be = level.getBlockEntity(pos);
        BlockPos offset = be instanceof SlicedMachinePartBlockEntity s ? s.getOffset() : null;
        return offset != null ? SliceMultiblock.cellShape(machine, offset, state.getValue(FACING)) : null;
    }
}
