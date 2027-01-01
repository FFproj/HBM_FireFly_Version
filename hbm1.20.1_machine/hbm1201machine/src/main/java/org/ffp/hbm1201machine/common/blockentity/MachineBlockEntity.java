package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.machine.MachineCapability;
import com.fireflytech.core.api.machine.MachineFaceConfig;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineIoMode;
import com.fireflytech.core.api.render.MachineRenderIdProvider;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.common.init.ModBlocks;
import com.fireflytech.core.common.machine.AbstractMachineBlockEntity;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.config.FeatureConfig;
import org.ffp.hbm1201machine.common.init.MachineDef;
import org.ffp.hbm1201machine.common.init.MachineFootprints;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.init.MachinePortType;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.MachinePorts;
import org.ffp.hbm1201machine.common.init.ManualSliceManifests;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import org.ffp.hbm1201machine.common.init.SliceMultiblock;
import org.ffp.hbm1201machine.common.machine.FluidPortConfigurable;
import org.ffp.hbm1201machine.common.machine.FluidPortsConfig;
import com.fireflytech.core.common.machine.MachineBehaviors;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * First-party machine block entity. All generic FE/behavior/capability/tick/save plumbing lives in
 * {@link AbstractMachineBlockEntity} (core); this subclass keeps the first-party content rules:
 * explicit port cells and sliced/large multiblock formation.
 */
public class MachineBlockEntity extends AbstractMachineBlockEntity
    implements MachineRenderIdProvider, FluidPortRoleProvider, FluidPortConfigurable {

    private final MachineDef def;
    /** Endpoint fluid filter (only the fill direction); empty = accept anything. */
    private com.fireflytech.core.api.fluid.FluidFilter fluidFilter =
        com.fireflytech.core.api.fluid.FluidFilter.none();
    /** Per-port INPUT/OUTPUT/OFF overrides set with the fluid configurator (分析/221). */
    private final FluidPortsConfig portOverrides = new FluidPortsConfig();
    /** Filtered fluid views, cached so a filter/port change invalidates third-party caches. */
    private final Map<Direction, LazyOptional<IFluidHandler>> filteredFluidViews = new HashMap<>();
    /** One-slot filter cartridge shown in the IO panel; a fluid container seeds the filter. */
    private final net.minecraftforge.items.ItemStackHandler filterSlot =
        new net.minecraftforge.items.ItemStackHandler(1) {
            @Override
            public boolean isItemValid(int slot, @NotNull net.minecraft.world.item.ItemStack stack) {
                return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            protected void onContentsChanged(int slot) {
                if (getStackInSlot(slot).isEmpty()) {
                    // Removing the cartridge drops a fluid filter; tag filters stay.
                    if (fluidFilter.kind() == com.fireflytech.core.api.fluid.FluidFilter.Kind.FLUID) {
                        setFluidFilter(com.fireflytech.core.api.fluid.FluidFilter.none());
                    }
                    return;
                }
                getStackInSlot(slot).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).ifPresent(item -> {
                    net.minecraftforge.fluids.FluidStack content = item.getFluidInTank(0);
                    if (content.isEmpty()) return;
                    ResourceLocation id =
                        net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(content.getFluid());
                    if (id != null) {
                        setFluidFilter(com.fireflytech.core.api.fluid.FluidFilter.ofFluid(id,
                            fluidFilter.blacklist()));
                    }
                });
            }
        };
    private boolean formed;
    private boolean deforming;
    /** Bounded placement cursor for large slices; see {@link #runDeferredPlacementStep(int)}. */
    private boolean placementRunning;
    private int placementIndex;
    private int placementPlaced;
    private int placementPresent;
    private List<BlockPos> placementCells = List.of();
    private Direction placementFacing = Direction.NORTH;
    private final List<BlockPos> placementBlocked = new ArrayList<>();
    private final List<BlockPos> placementUnloaded = new ArrayList<>();

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.MACHINE.get(), pos, state, ((MachineBlock) state.getBlock()).def());
    }

    /**
     * Tier 2 extension constructor: an addon registers its own {@link BlockEntityType} and passes
     * it here. The behavior factory still comes from the shared id-keyed registry.
     */
    protected MachineBlockEntity(BlockEntityType<? extends MachineBlockEntity> type, BlockPos pos,
                                 BlockState state, MachineDef def) {
        super(type, pos, state, def, () -> MachineBehaviors.create(def.name()));
        this.def = def;
    }

    /** Server/client ticker entry point, supplied by {@link MachineBlock#getTicker}. */
    public static void tick(Level level, BlockPos pos, BlockState state, MachineBlockEntity be) {
        be.tick();
    }

    /** Last per-port fluid signature; null until the first periodic check. */
    private List<List<Fluid>> lastPortFluidSignature;

    /**
     * Vanilla ticker entry plus the port-fluid watcher (分析/215 S3): tank types change at runtime
     * (a product appears, an identifier retypes an empty tank), and the ports register fluids from
     * those types. Re-registering once a second when the set moved keeps pipe input/output working
     * without every behaviour having to remember to refresh.
     */
    @Override
    public void tick() {
        // Feature gate (分析/1031): a blacklisted machine, or a nuclear machine with the nuclear
        // module off, stays registered but stops ticking; the block/behaviour instance is kept.
        if (!FeatureConfig.isMachineActive(def.name())) return;
        super.tick();
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % 20L != 0L) return;
        List<List<Fluid>> signature = portFluidSignature();
        if (lastPortFluidSignature == null) {
            lastPortFluidSignature = signature;
            return;
        }
        if (signature.equals(lastPortFluidSignature)) return;
        lastPortFluidSignature = signature;
        refreshFluidNodes();
    }

    /** Fluids the master and every port would register right now, in a stable order. */
    private List<List<Fluid>> portFluidSignature() {
        List<List<Fluid>> signature = new ArrayList<>();
        MachineBehavior behavior = behavior();
        if (behavior == null) return signature;
        signature.add(List.copyOf(behavior.fluidTypesForMaster(this)));
        List<BlockPos> ports = MachinePorts.of(def.name());
        if (ports != null) {
            for (BlockPos offset : ports) {
                signature.add(List.copyOf(behavior.fluidTypesForPort(this, offset)));
            }
        }
        return signature;
    }

    /** Master + every port part re-register their fluid terminals after a port config change. */
    @Override
    public void refreshFluidNodes() {
        super.refreshFluidNodes();
        if (level == null || level.isClientSide) return;
        lastPortFluidSignature = portFluidSignature();
        List<BlockPos> ports = MachinePorts.of(def.name());
        if (ports == null) return;
        Direction facing = getBlockState().hasProperty(MachineBlock.FACING)
            ? getBlockState().getValue(MachineBlock.FACING) : Direction.SOUTH;
        Rotation rotation = MultiblockHelper.rotation(facing);
        for (BlockPos offset : ports) {
            BlockPos portPos = worldPosition.offset(offset.rotate(rotation));
            if (level.getBlockEntity(portPos) instanceof SlicedMachinePartBlockEntity part) {
                part.refreshFluidNodes();
            }
        }
    }

    public MachineDef def() {
        return def;
    }

    @Override
    public ResourceLocation renderMachineId() {
        return new ResourceLocation(org.ffp.hbm1201machine.Hbm1201machine.MODID, def.name());
    }

    @Override
    public float renderYRotation() {
        Direction facing = getBlockState().hasProperty(MachineBlock.FACING)
            ? getBlockState().getValue(MachineBlock.FACING)
            : Direction.SOUTH;
        // soyuz_launcher's merged model keeps the old EAST frame, so its blockstate maps
        // east=0 / south=90 / west=180 / north=270 (the only nonstandard mapping).
        if ("soyuz_launcher".equals(def.name())) {
            return switch (facing) {
                case EAST -> 0.0F;
                case SOUTH -> 90.0F;
                case WEST -> 180.0F;
                case NORTH -> 270.0F;
                default -> 0.0F;
            };
        }
        if ("machine_annihilator".equals(def.name())) {
            // Old RenderAnnihilator adds a fixed 90-degree turn (same mapping as the soldering station).
            return switch (facing) {
                case SOUTH -> 90.0F;
                case WEST -> 180.0F;
                case NORTH -> 270.0F;
                case EAST -> 0.0F;
                default -> 0.0F;
            };
        }
        // Matches the blockstate y values: south=0, west=90, north=180, east=270.
        return switch (facing) {
            case SOUTH -> 0.0F;
            case WEST -> 90.0F;
            case NORTH -> 180.0F;
            case EAST -> 270.0F;
            default -> 0.0F;
        };
    }

    /**
     * Animated groups can extend beyond the master block. Without an expanded render box the
     * block entity dispatcher frustum-culls the BER while the machine is still on screen.
     */
    @Override
    public AABB getRenderBoundingBox() {
        Direction facing = getBlockState().hasProperty(MachineBlock.FACING)
            ? getBlockState().getValue(MachineBlock.FACING)
            : Direction.NORTH;
        return MachineRenderBounds.expanded(worldPosition, def.name(), facing);
    }

    /**
     * True when this machine is a sliced multiblock whose old port table has entries. Single-block
     * machines must ignore the port table: the old mod authored their ports on neighbouring dummy
     * cells (e.g. stirling's four sides), which do not exist here — the master cell is the only
     * attachable cell and has to register like the legacy fallback.
     */
    private boolean explicitPorts() {
        return SliceManifests.CELLS.containsKey(def.name()) && MachinePorts.has(def.name());
    }

    /** True when the master's own cell is one of the old ports (so the master joins the net). */
    private boolean masterIsPort() {
        List<BlockPos> ports = MachinePorts.of(def.name());
        return ports != null && ports.contains(BlockPos.ZERO);
    }

    @Override
    protected boolean shouldRegisterTerminal() {
        return !explicitPorts() || masterIsPort();
    }

    @Override
    protected boolean shouldRegisterFluidTerminal() {
        if (!explicitPorts()) return super.shouldRegisterFluidTerminal();
        MachinePortType type = MachinePortViews.typeOrNull(def.name(), BlockPos.ZERO);
        return type != null && type.allows(MachinePortType.FLUID);
    }

    @Override
    protected boolean shouldRegisterEnergyTerminal() {
        if (!explicitPorts()) return super.shouldRegisterEnergyTerminal();
        MachinePortType type = MachinePortViews.typeOrNull(def.name(), BlockPos.ZERO);
        return type != null && type.allows(MachinePortType.ENERGY);
    }

    @Override
    protected boolean isEnergySideAllowed(@Nullable Direction side) {
        // Unsided queries are internal (part delegation, automation); keep them open.
        if (side == null) return true;
        if (!explicitPorts()) return super.isEnergySideAllowed(side);
        MachinePortType type = MachinePortViews.typeOrNull(def.name(), BlockPos.ZERO);
        return type != null && type.allows(MachinePortType.ENERGY);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                     @Nullable Direction side) {
        // A master that is not a fluid port must not accept pipes directly. Part cells use the
        // typed PartCapabilityProvider/fluidHandlerForPort path instead.
        if (explicitPorts() && cap == ForgeCapabilities.FLUID_HANDLER && side != null) {
            MachinePortType type = MachinePortViews.typeOrNull(def.name(), BlockPos.ZERO);
            if (type == null || !type.allows(MachinePortType.FLUID)) return LazyOptional.empty();
        }
        // A per-port override on the master cell narrows the handler (分析/221).
        if (cap == ForgeCapabilities.FLUID_HANDLER && portOverrides.get(BlockPos.ZERO) != null) {
            IFluidHandler narrowed = portFluidHandler(BlockPos.ZERO, side);
            if (narrowed != null && !fluidFilter.isEmpty()) {
                narrowed = new com.fireflytech.core.api.fluid.FilteredFluidHandler(narrowed,
                    this::fluidFilter);
            }
            if (narrowed == null) return LazyOptional.empty();
            return cachedFluidView(side, narrowed);
        }
        LazyOptional<T> provided = super.getCapability(cap, side);
        if (cap != ForgeCapabilities.FLUID_HANDLER || fluidFilter.isEmpty()) return provided;
        if (provided.isPresent() && provided.resolve().orElse(null)
            instanceof net.minecraftforge.fluids.capability.IFluidHandler raw) {
            return cachedFluidView(side,
                new com.fireflytech.core.api.fluid.FilteredFluidHandler(raw, this::fluidFilter));
        }
        return provided;
    }

    /** Cache one wrapped handler per face; {@link #refreshCapabilityViews()} invalidates them. */
    @SuppressWarnings("unchecked")
    private <T> LazyOptional<T> cachedFluidView(@Nullable Direction side, IFluidHandler handler) {
        LazyOptional<IFluidHandler> view = filteredFluidViews.get(side);
        if (view == null || !view.isPresent()) {
            view = LazyOptional.of(() -> handler);
            filteredFluidViews.put(side, view);
        }
        return (LazyOptional<T>) (LazyOptional<?>) view;
    }

    @Override
    protected void refreshCapabilityViews() {
        filteredFluidViews.values().forEach(LazyOptional::invalidate);
        filteredFluidViews.clear();
        super.refreshCapabilityViews();
    }

    public net.minecraftforge.items.ItemStackHandler filterSlot() {
        return filterSlot;
    }

    public com.fireflytech.core.api.fluid.FluidFilter fluidFilter() {
        return fluidFilter;
    }

    public void setFluidFilter(com.fireflytech.core.api.fluid.FluidFilter filter) {
        this.fluidFilter = filter == null ? com.fireflytech.core.api.fluid.FluidFilter.none() : filter;
        setChanged();
        refreshCapabilityViews();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    /** Single-block machine: the master port is the whole machine (offset 0,0,0). */
    @Override
    public FluidPortRole fluidPortRole(@Nullable Direction side) {
        return portRole(BlockPos.ZERO, side);
    }

    // --- per-port INPUT/OUTPUT overrides (分析/221) ---------------------------------------------

    @Override
    public FluidPortsConfig fluidPorts() {
        return portOverrides;
    }

    /** Only cells the port table types as fluid (or untyped) are adjustable fluid ports. */
    @Override
    public boolean isFluidPort(MachineHost host, BlockPos offset) {
        if (!FluidPortConfigurable.super.isFluidPort(host, offset)) return false;
        MachinePortType type = MachinePortViews.typeOrNull(def.name(), offset);
        return type == null || type.allows(MachinePortType.FLUID);
    }

    /** Starting value of the port overview: whatever the behaviour derives for that port. */
    @Override
    public FluidPortsConfig.Setting defaultFluidPortSetting(MachineHost host, BlockPos offset) {
        FluidPortRole derived = behavior() == null
            ? FluidPortRole.BOTH
            : behavior().fluidPortRole(this, offset, null);
        return new FluidPortsConfig.Setting(derived, null);
    }

    @Override
    public void setFluidPort(BlockPos offset, FluidPortRole role, @Nullable Fluid fluid) {
        portOverrides.set(offset, role, fluid);
        onPortConfigChanged();
    }

    /** Apply one runtime per-face mode and notify pipes/cables around this machine (N1 entry). */
    public boolean setFaceMode(BlockPos offset, Direction face, MachineCapability capability,
                               MachineIoMode mode) {
        if (!supportsFaceCapability(offset, face, capability)) return false;
        faceConfig().set(offset, face, capability, mode);
        onPortConfigChanged();
        return true;
    }

    /**
     * Cycle one face BOTH → NONE → IN → OUT → BOTH (分析/536 P2). This is the in-world
     * configurator's single click path for every machine, including barrels and tanks; the old
     * port-wide role and behaviour-owned side maps remain only as defaults/old-save input.
     *
     * @return the new mode, or {@code null} when the face cannot be configured
     */
    @Nullable
    public MachineIoMode cycleFaceMode(BlockPos offset, Direction face,
                                       MachineCapability capability) {
        MachineIoMode[] modes = MachineIoMode.values();
        MachineIoMode next = modes[(faceMode(offset, face, capability).ordinal() + 1) % modes.length];
        return setFaceMode(offset, face, capability, next) ? next : null;
    }

    /**
     * Validated assignment without the neighbour refresh, for batch operations (N2 "apply to all").
     * Call {@link #onPortConfigChanged()} once after the loop.
     */
    public boolean applyFaceModeSilent(BlockPos offset, Direction face,
                                       MachineCapability capability, MachineIoMode mode) {
        if (!supportsFaceCapability(offset, face, capability)) return false;
        faceConfig().set(offset, face, capability, mode);
        return true;
    }

    /** Reset the runtime overrides of one cell (all capabilities or just one). */
    public void clearFaceModes(BlockPos offset, @Nullable MachineCapability capability) {
        if (capability == null) faceConfig().clearOffset(offset);
        else faceConfig().clearOffset(offset, capability);
        onPortConfigChanged();
    }

    /**
     * Static boundary for the unified face panel: whether this cell/face/capability can be
     * configured at all. Player configuration may only narrow these limits (分析/243 §4).
     */
    public boolean supportsFaceCapability(BlockPos offset, Direction face,
                                          MachineCapability capability) {
        if (behavior() == null || face == null) return false;
        if (!behavior().faceSpec().connects(face, capability)) return false;
        if (capability == MachineCapability.ITEM) {
            return behavior().itemHandler() != null;
        }
        // An explicit port table types every cell: a non-port shell cell exposes no fluid/energy.
        MachinePortType type = MachinePortViews.typeOrNull(def.name(), offset);
        if (type == null) return false;
        MachinePortType requested =
            capability == MachineCapability.FLUID ? MachinePortType.FLUID : MachinePortType.ENERGY;
        if (!type.allows(requested)) return false;
        if (capability == MachineCapability.FLUID) {
            if (behavior().fluidHandlerForPort(this, offset, face) == null) return false;
        } else if (getMaxEnergyStoredLong() <= 0) {
            return false;
        }
        Direction facing = getBlockState().hasProperty(MachineBlock.FACING)
            ? getBlockState().getValue(MachineBlock.FACING) : Direction.SOUTH;
        return MachinePortViews.allowsFace(def.name(), offset, requested, face, facing);
    }

    /**
     * Effective mode shown by the unified panel for one cell/face/capability: runtime override →
     * port-wide override → behaviour default (fluid) → BOTH.
     */
    public MachineIoMode faceMode(BlockPos offset, Direction face, MachineCapability capability) {
        MachineIoMode configured = faceConfig().mode(offset, face, capability);
        if (configured != null) return configured;
        if (capability != MachineCapability.FLUID) return MachineIoMode.BOTH;
        FluidPortsConfig.Setting override = portOverrides.get(offset);
        if (override != null) return roleMode(override.role());
        if (behavior() != null) {
            FluidSideMode sideMode = behavior().fluidSideMode(face);
            if (sideMode != null) return MachineIoMode.fromFluidSideMode(sideMode);
            FluidPortRole role = behavior().fluidPortRole(this, offset, face);
            if (role != null && role != FluidPortRole.UNSPECIFIED) return roleMode(role);
        }
        return MachineIoMode.BOTH;
    }

    /**
     * Directionless (network node) view of a cell: the union of the effective modes over the
     * port's declared faces. A face configuration that leaves fill/drain possible on any declared
     * face keeps that direction in the union, so an OUT face still blocks fill when the port has
     * a single declared face. Cells without direction data report BOTH (legacy behaviour).
     */
    public MachineIoMode aggregateMode(BlockPos offset, MachineCapability capability) {
        List<Direction> faces = MachinePortDirections.worldOf(this, def.name(), offset);
        if (faces.isEmpty()) return MachineIoMode.BOTH;
        boolean in = false;
        boolean out = false;
        for (Direction face : faces) {
            MachineIoMode mode = faceMode(offset, face, capability);
            if (mode == null) mode = MachineIoMode.BOTH;
            in |= mode.allowsIn();
            out |= mode.allowsOut();
        }
        if (in && out) return MachineIoMode.BOTH;
        if (in) return MachineIoMode.IN;
        if (out) return MachineIoMode.OUT;
        return MachineIoMode.NONE;
    }

    /** True when the player configured this cell (face or port-wide override). */
    private boolean hasRuntimeConfig(BlockPos offset) {
        return portOverrides.get(offset) != null || faceConfig().hasOffset(offset);
    }

    private static MachineIoMode roleMode(FluidPortRole role) {
        return switch (role) {
            case INPUT -> MachineIoMode.IN;
            case OUTPUT -> MachineIoMode.OUT;
            case BOTH -> MachineIoMode.BOTH;
            case UNSPECIFIED -> MachineIoMode.NONE;
        };
    }

    /**
     * Persist and announce a runtime port/face configuration change: re-register the fluid nodes,
     * then nudge the master cell, every port cell and every face-configured cell so adjacent
     * pipes/cables recompute their joints (分析/243 P2b-3).
     */
    public void onPortConfigChanged() {
        setChanged();
        // A face/filter change can alter the handler a pipe/cable already cached.
        refreshCapabilityViews();
        if (level == null || level.isClientSide) return;
        // Push the role/face data to clients so the analyzer overlay recolours immediately.
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        refreshFluidNodes();
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        notifyConfiguredCellNeighbours();
    }

    private void notifyConfiguredCellNeighbours() {
        if (level == null) return;
        LinkedHashSet<BlockPos> offsets = new LinkedHashSet<>();
        List<BlockPos> ports = MachinePorts.of(def.name());
        if (ports != null) offsets.addAll(ports);
        offsets.addAll(faceConfig().offsets());
        if (offsets.isEmpty()) return;
        Direction facing = getBlockState().hasProperty(MachineBlock.FACING)
            ? getBlockState().getValue(MachineBlock.FACING) : Direction.SOUTH;
        Rotation rotation = MultiblockHelper.rotation(facing);
        for (BlockPos offset : offsets) {
            BlockPos pos = worldPosition.offset(offset.rotate(rotation));
            if (pos.equals(worldPosition) || !level.isLoaded(pos)) continue;
            if (level.getBlockEntity(pos) instanceof SlicedMachinePartBlockEntity part
                && worldPosition.equals(part.getMasterPos())) {
                // The part delegates the master's filtered/face views; drop any cached copies.
                part.invalidateCaps();
                level.updateNeighborsAt(pos, part.getBlockState().getBlock());
            }
        }
    }

    /**
     * Role of one port. Resolution order (分析/243 P2b-3): this exact {@code (offset, face)}
     * runtime setting → the port-wide {@code portSettings} override → the behaviour's derived
     * role.
     */
    public FluidPortRole portRole(BlockPos offset, @Nullable Direction side) {
        if (side != null) {
            MachineIoMode face = faceConfig().mode(offset, side, MachineCapability.FLUID);
            if (face != null) return face.asFluidPortRole();
        } else if (hasRuntimeConfig(offset)
            && !MachinePortDirections.worldOf(this, def.name(), offset).isEmpty()) {
            // Network nodes query without a face: use the union over the declared faces when the
            // player configured this cell. Untouched cells keep the behaviour's derived role.
            return aggregateMode(offset, MachineCapability.FLUID).asFluidPortRole();
        }
        FluidPortsConfig.Setting override = portOverrides.get(offset);
        if (override != null) return override.role();
        if (behavior() == null) return FluidPortRole.UNSPECIFIED;
        return behavior().fluidPortRole(this, offset, side);
    }

    /**
     * Handler of one port. Resolution order (分析/243 P2b-3): this exact {@code (offset, face)}
     * runtime setting → the port-wide {@code portSettings} override → the behaviour's per-side
     * {@code fluidSideMode} → the behaviour's handler unchanged (BOTH). NONE exposes nothing, so
     * the pipe does not attach; IN/OUT narrow the handler structurally.
     */
    @Nullable
    public IFluidHandler portFluidHandler(BlockPos offset, @Nullable Direction side) {
        MachineIoMode faceMode = side == null
            ? null : faceConfig().mode(offset, side, MachineCapability.FLUID);
        if (faceMode == MachineIoMode.NONE) return null;
        MachineIoMode unsidedMode = null;
        if (side == null) {
            // Unsided lookups (network terminals, foreign probes) must still see a fully disabled
            // port as absent, and must honour per-face narrowing for single-face ports. Untouched
            // cells keep the behaviour's handler unchanged.
            if (!hasOpenFace(offset, MachineCapability.FLUID)) return null;
            if (hasRuntimeConfig(offset)) {
                unsidedMode = aggregateMode(offset, MachineCapability.FLUID);
                if (unsidedMode == MachineIoMode.NONE) return null;
            }
        }

        IFluidHandler base = behavior() == null
            ? null
            : behavior().fluidHandlerForPort(this, offset, side);
        if (base == null) return null;
        IFluidHandler result;
        if (faceMode != null) {
            result = applyFluidMode(base, faceMode);
        } else if (unsidedMode != null) {
            result = applyFluidMode(base, unsidedMode);
        } else {
            FluidPortsConfig.Setting override = portOverrides.get(offset);
            if (override != null) {
                result = switch (override.role()) {
                    case INPUT -> FluidHandlers.both(base, null);
                    case OUTPUT -> FluidHandlers.both(null, base);
                    case UNSPECIFIED -> null;
                    case BOTH -> base;
                };
            } else if (side != null && behavior() != null
                && behavior().fluidSideMode(side) != null) {
                result = applyFluidMode(base,
                    MachineIoMode.fromFluidSideMode(behavior().fluidSideMode(side)));
            } else {
                result = base;
            }
        }
        // 分析/536 P2b: per-face filter/pressure window, also for the unsided network view.
        return applyFaceFluidRules(offset, side, result);
    }

    @Override
    protected Direction[] aggregateFaceDirections(BlockPos offset) {
        List<Direction> faces = MachinePortDirections.worldOf(this, def.name(), offset);
        return faces.isEmpty() ? Direction.values() : faces.toArray(new Direction[0]);
    }

    private static IFluidHandler applyFluidMode(IFluidHandler base, MachineIoMode mode) {
        return switch (mode) {
            case NONE -> null;
            case IN -> FluidHandlers.both(base, null);
            case OUT -> FluidHandlers.both(null, base);
            case BOTH -> base;
        };
    }

    /** Fluids this port registers; a port switched OFF joins no fluid graph at all. */
    public List<Fluid> portFluidTypes(BlockPos offset) {
        FluidPortsConfig.Setting override = portOverrides.get(offset);
        if (override != null && override.role() == FluidPortRole.UNSPECIFIED) return List.of();
        if (behavior() == null) return List.of();
        // Every declared face of this port configured NONE = the port serves nothing.
        if (!hasOpenFace(offset, MachineCapability.FLUID)) return List.of();
        return behavior().fluidTypesForPort(this, offset);
    }

    /**
     * True unless the runtime config disables every face this port declares. Used by the
     * unsided capability path too: a fully disabled port must not be found by a network node
     * (those nodes query without a face).
     */
    public boolean hasOpenFace(BlockPos offset, MachineCapability capability) {
        if (faceConfig().isEmpty()) return true;
        List<Direction> faces = MachinePortDirections.worldOf(this, def.name(), offset);
        if (faces.isEmpty()) return true;
        for (Direction face : faces) {
            if (faceConfig().mode(offset, face, capability) != MachineIoMode.NONE) return true;
        }
        return false;
    }

    /**
     * Direct-place migration and self-heal: place any missing slice parts on load. This covers
     * old worlds (no parts at all), manifest upgrades (e.g. a machine that gained a second
     * collision layer), and parts that were removed while the master stayed formed. Replaceable
     * blocks are overwritten; hard blocks and unloaded chunks are reported by the placement
     * result and retried by {@link org.ffp.hbm1201machine.common.event.MachineChunkEvents}.
     * {@code formed} is set only when every cell is present.
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!SliceManifests.CELLS.containsKey(def.name())) return;
        // Defer out of the chunk-load callback: placement can wait on this chunk's own future and
        // place hundreds of blocks. MachinePlacementQueue resolves it on the server tick.
        MachinePlacementQueue.enqueueMachine(serverLevel, worldPosition);
    }

    /** Result of one bounded placement pass, used by the tick queue. */
    record PlacementStep(int placed, int present, boolean done) {}

    /**
     * Server tick: place/self-heal the slice parts after the owning chunk has finished loading.
     * At most {@code budget} cells are processed (0 = the whole machine); a large machine resumes
     * on the following ticks instead of stalling one tick for hundreds of setBlock calls.
     */
    PlacementStep runDeferredPlacementStep(int budget) {
        if (level == null || level.isClientSide || isRemoved()) {
            placementRunning = false;
            return new PlacementStep(0, 0, true);
        }
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MachineBlock block)
            || !block.def().name().equals(def.name())) {
            placementRunning = false;
            return new PlacementStep(0, 0, true);
        }
        if (!SliceManifests.CELLS.containsKey(def.name())) {
            placementRunning = false;
            return new PlacementStep(0, 0, true);
        }
        SlicedMachinePartBlock part =
            org.ffp.hbm1201machine.common.init.ModBlocks.SLICED_PARTS.get(def.name()).get();
        if (!placementRunning) {
            // Older manifests placed parts on model-overhang cells. The current CELLS list no
            // longer contains them; delete the stale parts so their slice does not keep rendering.
            placementFacing = state.hasProperty(MachineBlock.FACING)
                ? state.getValue(MachineBlock.FACING)
                : Direction.NORTH;
            placementCells = MachinePortViews.placementCells(def.name());
            removeObsoleteParts(placementFacing);
            placementRunning = true;
            placementIndex = 0;
            placementPlaced = 0;
            placementPresent = 0;
            placementBlocked.clear();
            placementUnloaded.clear();
        }
        SliceMultiblock.StepResult step = SliceMultiblock.placeStep(level, worldPosition,
            placementFacing, placementCells, part, placementIndex, budget);
        placementIndex = step.nextIndex();
        placementPlaced += step.placed();
        placementPresent += step.present();
        placementBlocked.addAll(step.blocked());
        placementUnloaded.addAll(step.unloaded());
        if (!step.done()) return new PlacementStep(step.placed(), step.present(), false);

        boolean complete = placementBlocked.isEmpty() && placementUnloaded.isEmpty();
        if (formed != complete) {
            formed = complete;
            setChanged();
        }
        if (!complete && level instanceof ServerLevel serverLevel) {
            org.ffp.hbm1201machine.common.event.MachineChunkEvents.track(
                serverLevel, worldPosition);
        }
        placementRunning = false;
        return new PlacementStep(step.placed(), step.present(), true);
    }

    /** Full placement pass; kept for commands/tests that want the complete result in one call. */
    SliceMultiblock.PlacementResult runDeferredPlacement() {
        placementRunning = false;
        placementIndex = 0;
        placementPlaced = 0;
        placementPresent = 0;
        placementBlocked.clear();
        placementUnloaded.clear();
        while (!runDeferredPlacementStep(0).done()) {
            // budget 0 already means "whole machine"; the loop only guards an invalid state
        }
        return new SliceMultiblock.PlacementResult(placementPlaced, placementPresent,
            List.copyOf(placementBlocked), List.copyOf(placementUnloaded));
    }

    /**
     * Removes parts that an older manifest placed on model-overhang cells (now outside CELLS).
     * The master link is cleared first so {@code MachinePartBlock.onRemove} does not deform the
     * rest of the machine.
     */
    private void removeObsoleteParts(Direction facing) {
        List<BlockPos> obsolete = ManualSliceManifests.obsoleteCells(def.name());
        if (obsolete.isEmpty() || level == null) return;
        for (BlockPos cell : obsolete) {
            BlockPos pos = worldPosition.offset(SliceMultiblock.worldOffset(cell, facing));
            if (!level.isLoaded(pos)) continue;
            if (level.getBlockEntity(pos) instanceof SlicedMachinePartBlockEntity part
                && worldPosition.equals(part.getMasterPos())) {
                part.clearMasterPos();
                level.removeBlock(pos, false);
            }
        }
    }

    public boolean isFormed() {
        return formed;
    }

    public void setFormed(boolean formed) {
        this.formed = formed;
        setChanged();
    }

    /**
     * Dismantle the structure: unlink and remove every part block (dropping it), skipping
     * {@code skip} (the part the player just broke — it already dropped). Idempotent and
     * re-entrancy safe: {@code formed} is cleared first so the master's own {@code onRemove}
     * does not trigger a second pass.
     */
    public void deformStructure(BlockPos skip) {
        if (deforming || level == null || level.isClientSide) return;
        deforming = true;
        formed = false;
        try {
            // SixWayMachineBlock (fan) has a 6-way FACING instead of the horizontal one; it is never
            // sliced/large, so the fallback is only a safety net.
            BlockState state = getBlockState();
            Direction facing = state.hasProperty(MachineBlock.FACING)
                ? state.getValue(MachineBlock.FACING)
                : Direction.NORTH;
            if (SliceManifests.CELLS.containsKey(def.name())) {
                SlicedMachinePartBlock part =
                    org.ffp.hbm1201machine.common.init.ModBlocks.SLICED_PARTS.get(def.name()).get();
                removeObsoleteParts(facing);
                SliceMultiblock.deform(level, worldPosition, facing,
                    MachinePortViews.placementCells(def.name()), part, skip);
            } else {
                MultiblockHelper.Footprint footprint = MachineFootprints.footprint(def.name());
                if (footprint != null && footprint.isLarge()) {
                    MultiblockHelper.deform(level, worldPosition,
                        ModBlocks.MACHINE_PART.get().defaultBlockState(), footprint, facing, skip);
                }
            }
        } finally {
            deforming = false;
        }
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("formed", formed);
        if (!fluidFilter.isEmpty()) tag.put("FluidFilter", fluidFilter.save());
        tag.put("FilterSlot", filterSlot.serializeNBT());
        portOverrides.save(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        // /data merge and the configurator both re-load the live block entity. Keep the previous
        // settings so a changed port/face map can re-register nodes and nudge the neighbours once
        // the tag has been applied (分析/243 P2b-3).
        Map<MachineFaceConfig.Key, Map<MachineCapability, MachineIoMode>> facesBefore =
            faceConfig().snapshot();
        Map<MachineFaceConfig.Key, MachineFaceConfig.FluidRule> rulesBefore =
            faceConfig().fluidRulesSnapshot();
        Map<BlockPos, FluidPortsConfig.Setting> portsBefore = portOverrides.snapshot();
        super.load(tag);
        formed = tag.getBoolean("formed");
        if (tag.contains("FilterSlot")) filterSlot.deserializeNBT(tag.getCompound("FilterSlot"));
        fluidFilter = tag.contains("FluidFilter")
            ? com.fireflytech.core.api.fluid.FluidFilter.load(tag.getCompound("FluidFilter"))
            : com.fireflytech.core.api.fluid.FluidFilter.none();
        portOverrides.load(tag);
        if (level != null && !level.isClientSide
            && (!facesBefore.equals(faceConfig().snapshot())
            || !rulesBefore.equals(faceConfig().fluidRulesSnapshot())
            || !portsBefore.equals(portOverrides.snapshot()))) {
            onPortConfigChanged();
        }
    }

    /** Needed so a port-role change (sendBlockUpdated) reaches clients for the overlay colours. */
    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
