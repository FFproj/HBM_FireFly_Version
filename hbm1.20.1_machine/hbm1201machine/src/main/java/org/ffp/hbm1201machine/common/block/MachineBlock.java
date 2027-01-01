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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.network.NetworkHooks;
import com.fireflytech.core.api.machine.MachineRole;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.init.ModBlocks;
import com.fireflytech.core.common.machine.AbstractMachineBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.event.MachineChunkEvents;
import org.ffp.hbm1201machine.common.init.MachineDef;
import org.ffp.hbm1201machine.common.init.MachineFootprints;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.MachineShapes;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import org.ffp.hbm1201machine.common.init.SliceMultiblock;
import org.ffp.hbm1201machine.common.item.FluidConfiguratorItem;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import com.fireflytech.core.common.util.ItemDrops;
import com.fireflytech.core.common.machine.MachineBehaviors;
import org.ffp.hbm1201machine.common.machine.behavior.FluidTankBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.HeatBoilerBehavior;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * First-party machine block. The horizontal FACING/light/collision/placement plumbing lives in
 * {@link AbstractMachineBlock} (core); this subclass adds the first-party content rules: sliced
 * multiblock auto-placement, player-assembled large machines, fluid/menu interaction and reporting.
 */
public class MachineBlock extends AbstractMachineBlock {

    /**
     * Global placement mode. {@code false} = every machine is placed like furnace_iron (one block,
     * right-click GUI); the player-assembled {@code machine_part} path stays implemented but
     * dormant for a later phase. Set to {@code true} to re-enable large-machine assembly.
     */
    public static final boolean ASSEMBLY_ENABLED = false;

    private final MachineDef def;
    private final MultiblockHelper.Footprint footprint; // nullable (CUBE machines)
    private final boolean largeMultiblock;              // needs a player-assembled structure (only when enabled)
    private final boolean sliced;                       // auto-placed per-cell slice parts (multi-cell machine)

    public MachineBlock(MachineDef def) {
        super(def, properties(def), MachineShapes.provider(def.name()));
        this.def = def;
        this.footprint = MachineFootprints.footprint(def.name());
        this.largeMultiblock = ASSEMBLY_ENABLED && footprint != null && footprint.isLarge();
        this.sliced = SliceManifests.CELLS.containsKey(def.name());
    }

    private static BlockBehaviour.Properties properties(MachineDef def) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(3.5f)
            // A piston must not move the master out of its slice footprint (parts are already
            // PushReaction.BLOCK); moved=true would skip part placement and orphan the shell.
            .pushReaction(PushReaction.BLOCK)
            .noOcclusion();
        if (def.name().equals("machine_zirnox_destroyed")) {
            // Old ZirnoxDestroyed: hardness 100, blast resistance 800. The wreck is placed before
            // the meltdown blast so it shields the foundation below the reactor.
            props.strength(100.0F, 800.0F);
        }
        return props;
    }

    public MachineDef def() {
        return def;
    }

    /** True when this machine auto-places per-cell slice parts (see {@code SliceManifests}). */
    public boolean sliced() {
        return sliced;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineBlockEntity(pos, state);
    }

    /**
     * Only machines with a registered {@link MachineBehaviors} entry tick; a passive skeleton
     * machine returns {@code null} and costs nothing. The tick runs on both sides: the server
     * drives behaviour logic, the client drives {@code clientTick} (particles/sounds that need the
     * synced semantic state, e.g. the powered condenser's cloud puffs).
     */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (!MachineBehaviors.has(def.name())) return null;
        return createTickerHelper(type, ModBlockEntities.MACHINE.get(), MachineBlockEntity::tick);
    }

    /**
     * Refuse player placement when the slice footprint is occupied by hard blocks. Replaceable
     * blocks (grass/snow/water) are fine — {@link SliceMultiblock#place} overwrites them. Unloaded
     * cells are allowed here; the formed flag/chunk retry handles them.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null || !sliced) return state;
        Level level = context.getLevel();
        Direction facing = state.getValue(FACING);
        BlockPos pos = context.getClickedPos();
        SlicedMachinePartBlock part =
            org.ffp.hbm1201machine.common.init.ModBlocks.SLICED_PARTS.get(def.name()).get();
        List<BlockPos> blocked = SliceMultiblock.blockedCells(level, pos, facing,
            MachinePortViews.placementCells(def.name()), part);
        if (blocked.isEmpty()) return state;
        if (!level.isClientSide && context.getPlayer() != null) {
            context.getPlayer().displayClientMessage(Component.translatable("message.hbm1201machine.placement.blocked",
                getName(), blocked.size()),
                false);
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        // Sliced large machines auto-place their per-cell slice parts (full cube per solid cell).
        // formed is only set when every cell could be placed; blocked/unloaded cells are retried by
        // MachineChunkEvents when the obstruction is cleared / the chunk loads.
        if (!moved && !level.isClientSide && sliced
                && level.getBlockEntity(pos) instanceof MachineBlockEntity be) {
            List<BlockPos> cells = MachinePortViews.placementCells(def.name());
            // A 533-cell machine costs ~50 ms if placed synchronously. Slices above 192 cells
            // (tower/coker/excavator/electrolyser class) are handed to the tick queue, which
            // places at most 32 cells per tick; smaller machines keep immediate formation.
            if (cells != null && cells.size() > 192 && level instanceof ServerLevel serverLevel) {
                org.ffp.hbm1201machine.common.blockentity.MachinePlacementQueue
                    .enqueueMachine(serverLevel, pos);
                return;
            }
            SlicedMachinePartBlock part =
                org.ffp.hbm1201machine.common.init.ModBlocks.SLICED_PARTS.get(def.name()).get();
            SliceMultiblock.PlacementResult result = SliceMultiblock.place(level, pos,
                state.getValue(FACING), cells, part);
            be.setFormed(result.complete());
            if (!result.complete() && level instanceof ServerLevel serverLevel) {
                MachineChunkEvents.track(serverLevel, pos);
            }
        }
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        // Behaviour inventories (battery, upgrades, identifier, catalyst, cans) would otherwise
        // be voided: the master's loot table only drops the machine item.
        if (blockEntity instanceof MachineBlockEntity be && be.behavior() != null) {
            be.behavior().onBroken(be, level, pos);
            if (be.behavior().itemHandler() != null) {
                ItemDrops.dropAll(level, pos, be.behavior().itemHandler());
            }
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        // Always dismantle the shell, even when formed=false: a partially placed machine can still
        // have parts in the world, and they must not be left behind.
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MachineBlockEntity be) {
            be.deformStructure(null);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void onPartBroken(Level level, BlockPos masterPos, BlockPos partPos) {
        if (level.isClientSide) return;
        if (level.getBlockEntity(masterPos) instanceof MachineBlockEntity be) {
            be.deformStructure(partPos); // drops the other parts
            // Breaking a shell cell removes the master with drops disabled; drop the behaviour's
            // inventory here so the machine's contents are not voided.
            if (be.behavior() != null) {
                be.behavior().onBroken(be, level, masterPos);
                if (be.behavior().itemHandler() != null) {
                    ItemDrops.dropAll(level, masterPos, be.behavior().itemHandler());
                }
            }
            level.removeBlock(masterPos, false);
            Block.popResource(level, masterPos, new ItemStack(asItem()));
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        MachineBlockEntity be = level.getBlockEntity(pos) instanceof MachineBlockEntity m ? m : null;
        // Holding a block (pipes, cables, ...) must fall through to normal placement: returning
        // SUCCESS eats the click, so automation could never be attached to a machine face. A
        // behaviour may claim the item first (sawmill: logs/planks/saplings are BlockItems but are
        // its input), in which case it must not be placed.
        if (held.getItem() instanceof BlockItem
            && (be == null || be.behavior() == null
                || !be.behavior().interceptsPlacement(be, held))) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        if (be == null) return InteractionResult.PASS;
        // Skeleton/decorative blocks have no behaviour at all: say so instead of reporting 0 FE.
        if (be.behavior() == null) {
            reportUnimplemented(be, player);
            return InteractionResult.SUCCESS;
        }
        // Legacy tools (stage 1). The wrench rotates one-block machines; screwdriver/hand drill
        // trigger the behavior's onToolUse, which mirrors the existing sneak + empty-hand actions.
        if (held.getItem() instanceof com.fireflytech.core.api.machine.MachineTool machineTool) {
            com.fireflytech.core.api.machine.MachineToolType toolType = machineTool.machineToolType();
            if (toolType == com.fireflytech.core.api.machine.MachineToolType.WRENCH) {
                if (!player.isShiftKeyDown()) {
                    InteractionResult rotated = rotateMachine(level, pos, state, player);
                    if (rotated != InteractionResult.PASS) return rotated;
                }
            } else if (be.behavior() != null
                && be.behavior().onToolUse(be, player, hand, toolType, hit.getDirection())) {
                if (held.isDamageableItem()) {
                    held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                }
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }
        // Configurator (分析/536 P2): one click cycles the clicked face through MachineFaceConfig
        // for every machine — barrels and tanks included. Sneak opens the unified 6x3 face panel
        // focused on the clicked face; machines without face support fall back to the old
        // per-port overview. The behaviour's own side map is now only a default/legacy input.
        if (held.getItem() instanceof FluidConfiguratorItem && be.behavior() != null) {
            Direction face = hit.getDirection();
            BlockPos offset = BlockPos.ZERO;
            boolean faceConfigurable = be.supportsFaceCapability(offset, face,
                com.fireflytech.core.api.machine.MachineCapability.FLUID);
            if (player.isShiftKeyDown()) {
                if (player instanceof ServerPlayer serverPlayer) {
                    if (faceConfigurable) {
                        // FluidConfigMenu now writes the same MachineFaceConfig and keeps the
                        // machine-wide filter cartridges reachable (分析/536 P2).
                        NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                            (id, inv, p) -> new org.ffp.hbm1201machine.common.menu.FluidConfigMenu(
                                id, inv, be),
                            be.getBlockState().getBlock().getName()), pos);
                    } else {
                        NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                            (id, inv, p) -> new org.ffp.hbm1201machine.common.menu.FluidPortMenu(
                                id, inv, be),
                            be.getBlockState().getBlock().getName()), pos);
                    }
                }
                return InteractionResult.CONSUME;
            }
            if (faceConfigurable) {
                com.fireflytech.core.api.machine.MachineIoMode next = be.cycleFaceMode(offset,
                    face, com.fireflytech.core.api.machine.MachineCapability.FLUID);
                if (next != null) {
                    player.displayClientMessage(Component.translatable("message.hbm1201machine.fluid_face",
                        face.getSerializedName(), next), true);
                    return InteractionResult.CONSUME;
                }
            }
        }
        // GUI-less machines change their input type by right-clicking with an identifier.
        if (held.getItem() instanceof FluidIdentifierItem
            && be.behavior() != null
            && be.behavior().onFluidIdentifier(be, held, player)) {
            return InteractionResult.CONSUME;
        }
        // Sneak + identifier: copy the fluid this machine holds into the identifier, so a type can
        // be picked from a filled tank instead of cycling through the whole fluid table.
        if (held.getItem() instanceof FluidIdentifierItem copier && player.isShiftKeyDown()
            && be.behavior() != null && be.behavior().fluidHandler() != null) {
            copier.copyFrom(held, be.behavior().fluidHandler(), player);
            return InteractionResult.CONSUME;
        }
        // Fluid identifier on an empty tank (N2a). Only eats the click when the type was applied;
        // otherwise fall through so the player still reaches the menu.
        if (held.getItem() instanceof FluidIdentifierItem identifier
            && be.behavior() instanceof FluidTankBehavior tank) {
            if (identifier.applyTo(held, tank, player)) {
                // The tank type decides which fluid graphs the port cells join (分析/215 S2).
                be.refreshFluidNodes();
                be.setChanged();
                return InteractionResult.CONSUME;
            }
        }
        // Bucket / fluid-container interaction. The click is consumed only when a transfer really
        // happened; a failed attempt (wrong fluid, wrong IO mode, full/empty tank) falls through to
        // the menu, which shows the tank and the mode and therefore explains the failure. Sneak
        // skips the transfer entirely, so the GUI is always one sneak-right-click away (分析/92).
        boolean fluidContainer = !held.isEmpty()
            && (held.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()
                || held.getItem() instanceof BucketItem);
        if (fluidContainer && !player.isShiftKeyDown()) {
            if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
                return InteractionResult.CONSUME;
            }
            // Fallback through the behaviour's own handler: some sliced/port setups do not expose
            // the composite tank on the clicked face, but the behaviour always has it.
            if (be.behavior() != null && be.behavior().fluidHandler() != null
                && FluidUtil.interactWithFluidHandler(player, hand, be.behavior().fluidHandler())) {
                return InteractionResult.CONSUME;
            }
            // Last resort for an empty bucket/container: input-only tanks and composite handlers
            // refuse the normal drain above, so let the player recover the fluid by hand.
            if (be.behavior() != null
                && org.ffp.hbm1201machine.common.machine.ManualFluidExtraction
                    .tryExtract(player, hand, be.behavior())) {
                return InteractionResult.CONSUME;
            }
        }

        // Dormant large-machine assembly path; disabled globally by ASSEMBLY_ENABLED.
        if (ASSEMBLY_ENABLED && largeMultiblock && !sliced && !be.isFormed()) {
            List<BlockPos> missing = MultiblockHelper.missingCells(level, pos,
                ModBlocks.MACHINE_PART.get().defaultBlockState(), footprint, state.getValue(FACING));
            if (missing.isEmpty()) {
                MultiblockHelper.form(level, pos, footprint, state.getValue(FACING));
                be.setFormed(true);
                player.displayClientMessage(Component.translatable("message.hbm1201machine.multiblock.formed"), false);
            } else {
                player.displayClientMessage(Component.translatable("message.hbm1201machine.multiblock.missing",
                    missing.size(), missing.get(0).toShortString()), false);
            }
            return InteractionResult.SUCCESS;
        }

        // Behaviour-specific right-click (GUI-less machines: insert tool, take output).
        if (be.behavior() != null
            && be.behavior().onUse(be, player, hand, hit.getDirection())) {
            return InteractionResult.CONSUME;
        }

        // Machines with a behaviour menu open their GUI.
        if (be.hasMenu()) {
            if (player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, be, buf -> buf.writeBlockPos(pos));
            }
            return InteractionResult.CONSUME;
        }

        report(be, player);
        return InteractionResult.SUCCESS;
    }

    /**
     * Wrench rotation (stage-1 adaptation of the old pipe-anchor wrench). Only one-block machines
     * rotate: sliced/assembled multiblocks have a fixed shell footprint and re-forming them in
     * place would leave orphaned parts. The facing change also moves the render and fluid ports.
     */
    private InteractionResult rotateMachine(Level level, BlockPos pos, BlockState state,
                                            Player player) {
        net.minecraft.world.level.block.state.properties.DirectionProperty property;
        Direction current;
        Direction target;
        if (state.hasProperty(SixWayMachineBlock.FACING)) {
            // Piston-style six-way machines (the fan) face where the player looks, like placement.
            property = SixWayMachineBlock.FACING;
            current = state.getValue(property);
            net.minecraft.world.phys.Vec3 look = player.getViewVector(1.0F);
            target = Direction.getNearest(look.x, look.y, look.z);
        } else if (state.hasProperty(FACING)) {
            property = FACING;
            current = state.getValue(property);
            target = player.getDirection().getOpposite();
        } else {
            return InteractionResult.PASS;
        }
        if (sliced || footprint != null) {
            player.displayClientMessage(Component.translatable(
                "message.hbm1201machine.tool.multiblock"), true);
            return InteractionResult.CONSUME;
        }
        if (target == current) {
            player.displayClientMessage(Component.translatable(
                "message.hbm1201machine.tool.already_facing"), true);
            return InteractionResult.CONSUME;
        }
        level.setBlock(pos, state.setValue(property, target), Block.UPDATE_ALL);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.LEVER_CLICK,
            net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 1.0F);
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity be) {
            be.refreshFluidNodes();
            be.setChanged();
        }
        level.updateNeighborsAt(pos, state.getBlock());
        return InteractionResult.CONSUME;
    }

    private void report(MachineBlockEntity be, Player player) {
        String name = be.getBlockState().getBlock().getName().getString();
        if (be.behavior() == null) {
            reportUnimplemented(be, player);
            return;
        }
        // GUI-less fluid machines are configured by hand; report their live tanks instead of FE.
        if (be.behavior() instanceof HeatBoilerBehavior boiler) {
            player.displayClientMessage(Component.literal(name + " — " + boiler.statusLine()), false);
            return;
        }
        if (be.def().role() == MachineRole.PASSIVE) {
            player.displayClientMessage(Component.translatable("message.hbm1201machine.status.passive", name), false);
        } else {
            player.displayClientMessage(Component.translatable("message.hbm1201machine.status.energy_role",
                name, be.def().role(), be.getEnergyStored(), be.getMaxEnergyStored()), false);
        }
    }

    private void reportUnimplemented(MachineBlockEntity be, Player player) {
        String name = be.getBlockState().getBlock().getName().getString();
        player.displayClientMessage(Component.translatable("message.hbm1201machine.status.unimplemented",
            name, be.def().name()), false);
    }
}
