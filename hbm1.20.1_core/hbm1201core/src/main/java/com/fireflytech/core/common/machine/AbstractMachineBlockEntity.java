package com.fireflytech.core.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import com.fireflytech.core.api.energy.EnergyStorage64;
import com.fireflytech.core.api.energy.HbmEnergyStorage;
import com.fireflytech.core.api.energy.SidedEnergyStorage;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineCapability;
import com.fireflytech.core.api.machine.MachineFaceConfig;
import com.fireflytech.core.api.machine.MachineIoMode;
import com.fireflytech.core.api.machine.MachineDefinition;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineRole;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.material.ICrucibleAcceptor;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.blockentity.EnergyBlockEntity;
import com.fireflytech.core.common.capability.CompositeCapabilityProvider;
import com.fireflytech.core.common.network.MachineRenderStatePacket;
import com.fireflytech.core.common.network.Network;
import com.fireflytech.core.common.capability.FluidStorageProvider;
import com.fireflytech.core.common.capability.ItemHandlerProvider;
import com.fireflytech.core.common.capability.MachineItemModeView;
import com.fireflytech.core.common.network.nodes.FluidNet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

/**
 * Generic machine block entity for content modules/addons (D24 stage 2).
 *
 * <p>Owns the FE storage (sized by {@link MachineDefinition#role()}), the per-instance
 * {@link MachineBehavior}, Forge capability routing, server/client tick, save/load and fluid-net
 * registration. Content modules keep only their own extras by overriding hooks
 * ({@link #shouldRegisterTerminal()}) and adding ports/multiblocks in a subclass.
 *
 * <p>No content registry/namespace is referenced here — the caller supplies the
 * {@link BlockEntityType}, definition and behavior factory.
 */
public abstract class AbstractMachineBlockEntity extends EnergyBlockEntity
    implements MenuProvider, IHeatSource, MachineHost, ICrucibleAcceptor {

    // Foundry glue: a behaviour that implements ICrucibleAcceptor receives pours/flows through
    // the block entity, so CrucibleUtil can resolve foundry blocks generically.
    @Override
    public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY,
                                        double hitZ, Direction side, MaterialStack stack) {
        return behavior instanceof ICrucibleAcceptor acceptor
            && acceptor.canAcceptPartialPour(level, pos, hitX, hitY, hitZ, side, stack);
    }

    @Override
    public MaterialStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ,
                              Direction side, MaterialStack stack) {
        return behavior instanceof ICrucibleAcceptor acceptor
            ? acceptor.pour(level, pos, hitX, hitY, hitZ, side, stack) : stack;
    }

    @Override
    public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        return behavior instanceof ICrucibleAcceptor acceptor
            && acceptor.canAcceptPartialFlow(level, pos, side, stack);
    }

    @Override
    public MaterialStack flow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        return behavior instanceof ICrucibleAcceptor acceptor
            ? acceptor.flow(level, pos, side, stack) : stack;
    }

    private static final int DEFAULT_TRANSFER = 1_000;
    private static final int SOURCE_CAPACITY = 50_000;
    private static final int CONSUMER_CAPACITY = 10_000;
    private static final int STORAGE_CAPACITY = 100_000;

    private final MachineDefinition definition;
    /** Player-configured per-face overrides (P2b); empty means "use the behaviour defaults". */
    private final MachineFaceConfig faceConfig = new MachineFaceConfig();

    @Nullable
    private final MachineBehavior behavior;

    @Nullable
    private final FluidStorageProvider fluidProvider;
    @Nullable
    private final ItemHandlerProvider itemProvider;
    @Nullable
    private final CompositeCapabilityProvider capabilities;

    /** Per-face energy views, cached so third-party caches can be invalidated on a mode change. */
    private final EnumMap<Direction, LazyOptional<IEnergyStorage>> faceEnergyViews =
        new EnumMap<>(Direction.class);

    /** True when the master registered its one untyped fluid-topology node (分析/536 P0). */
    private boolean fluidNode;

    protected AbstractMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                         MachineDefinition definition,
                                         @Nullable Supplier<MachineBehavior> behaviorFactory) {
        super(type, pos, state, createStorage(definition));
        this.definition = definition;
        this.behavior = behaviorFactory == null ? null : behaviorFactory.get();

        IFluidHandler fluid = behavior == null ? null : behavior.fluidHandler();
        this.fluidProvider = fluid == null ? null : new FluidStorageProvider(this::fluidForSide);
        IItemHandler items = behavior == null ? null : behavior.itemHandler();
        this.itemProvider = items == null ? null : new ItemHandlerProvider(this::itemForSide);

        List<ICapabilityProvider> providers = new ArrayList<>(2);
        if (fluidProvider != null) providers.add(fluidProvider);
        if (itemProvider != null) providers.add(itemProvider);
        this.capabilities = providers.isEmpty()
            ? null
            : new CompositeCapabilityProvider(providers.toArray(new ICapabilityProvider[0]));
        // Any face/filter mutation must drop cached views so third-party pipes re-query.
        this.faceConfig.setChangeListener(this::refreshCapabilityViews);
    }

    private static HbmEnergyStorage createStorage(MachineDefinition definition) {
        MachineRole role = definition.role();
        long capacity = definition.energyCapacity() > 0
            ? definition.energyCapacity() : defaultCapacity(role);
        long receive = definition.energyReceiveRate() > 0
            ? definition.energyReceiveRate() : DEFAULT_TRANSFER;
        long extract = definition.energyExtractRate() > 0
            ? definition.energyExtractRate() : DEFAULT_TRANSFER;
        return switch (role) {
            case PASSIVE -> null;
            case SOURCE -> new EnergyStorage64(capacity, 0, extract);
            case CONSUMER -> new EnergyStorage64(capacity, receive, 0);
            case STORAGE -> new EnergyStorage64(capacity, receive, extract);
        };
    }

    private static long defaultCapacity(MachineRole role) {
        return switch (role) {
            case PASSIVE -> 0;
            case SOURCE -> SOURCE_CAPACITY;
            case CONSUMER -> CONSUMER_CAPACITY;
            case STORAGE -> STORAGE_CAPACITY;
        };
    }

    // --- per-face connectivity (分析/243) ---

    /**
     * Whether this face may expose {@code capability}. Unsided queries are internal (automation
     * delegation, port lookup) and always pass. A disabled face returns no capability at all, so
     * pipes/cables do not attach there.
     */
    protected boolean faceAllows(@Nullable Direction side, MachineCapability capability) {
        if (side == null) return true;
        MachineIoMode configured = faceConfig.mode(BlockPos.ZERO, side, capability);
        if (configured == MachineIoMode.NONE) return false;
        return behavior == null || behavior.faceSpec().connects(side, capability);
    }

    /** Runtime per-face configuration; behaviours read it to keep network roles in sync. */
    @Override
    public MachineFaceConfig faceConfig() {
        return faceConfig;
    }

    /** The behaviour is the status provider when it implements the shared interface. */
    @Override
    public @Nullable StatusLineProvider statusProvider() {
        return behavior instanceof StatusLineProvider provider ? provider : null;
    }

    @Nullable
    private IFluidHandler fluidForSide(@Nullable Direction side) {
        if (behavior == null || !faceAllows(side, MachineCapability.FLUID)) return null;
        IFluidHandler base = behavior.fluidHandler(side);
        if (base == null) return null;
        if (side != null) {
            MachineIoMode configured =
                faceConfig.mode(BlockPos.ZERO, side, MachineCapability.FLUID);
            if (configured != null) {
                base = switch (configured) {
                    case NONE -> null;
                    case IN -> FluidHandlers.both(base, null);
                    case OUT -> FluidHandlers.both(null, base);
                    case BOTH -> base;
                };
            } else {
                FluidSideMode mode = behavior.fluidSideMode(side);
                if (mode != null) {
                    base = switch (mode) {
                        case NONE -> null;
                        case INPUT -> FluidHandlers.both(base, null);
                        case OUTPUT -> FluidHandlers.both(null, base);
                        case BOTH -> base;
                    };
                }
            }
        }
        return applyFaceFluidRules(BlockPos.ZERO, side, base);
    }

    /**
     * Wraps a fluid handler with the face's filter/pressure window (分析/536 P2b). Sided queries
     * use that exact face; unsided network queries use the aggregate over all faces, because one
     * terminal cannot know which face a pipe will use.
     */
    /** Faces aggregated for an unsided network view; multiblocks override with declared ports. */
    protected Direction[] aggregateFaceDirections(BlockPos offset) {
        return Direction.values();
    }

    @Nullable
    protected IFluidHandler applyFaceFluidRules(BlockPos offset, @Nullable Direction side,
                                                @Nullable IFluidHandler handler) {
        if (handler == null) return null;
        Direction[] faces = side == null ? aggregateFaceDirections(offset)
            : new Direction[] {side};
        com.fireflytech.core.api.fluid.FluidFilter filter = side == null
            ? faceConfig.aggregateFluidFilter(offset, faces)
            : faceConfig.fluidFilter(offset, side);
        int[] range = side == null
            ? faceConfig.aggregatePressureRange(offset, faces)
            : faceConfig.pressureRange(offset, side);
        if (filter != null && !filter.isEmpty()) {
            final com.fireflytech.core.api.fluid.FluidFilter active = filter;
            handler = new com.fireflytech.core.api.fluid.FilteredFluidHandler(handler,
                () -> active);
        }
        if (range != null) {
            handler = new com.fireflytech.core.api.fluid.PressureRangeFluidView(handler,
                range[0], range[1]);
        }
        return handler;
    }

    @Nullable
    private IItemHandler itemForSide(@Nullable Direction side) {
        if (behavior == null || !faceAllows(side, MachineCapability.ITEM)) return null;
        IItemHandler base = behavior.itemHandler(side);
        if (base == null || side == null) return base;
        MachineIoMode configured = faceConfig.mode(BlockPos.ZERO, side, MachineCapability.ITEM);
        if (configured == null || configured == MachineIoMode.BOTH) return base;
        if (configured == MachineIoMode.NONE) return null;
        return new MachineItemModeView(base, configured.allowsIn(), configured.allowsOut());
    }

    @Override
    protected boolean isEnergySideAllowed(@Nullable Direction side) {
        return faceAllows(side, MachineCapability.ENERGY) && super.isEnergySideAllowed(side);
    }

    /** Tick entry point; content blocks call this from their ticker. */
    public void tick() {
        if (behavior == null || level == null) return;
        if (level.isClientSide) {
            behavior.clientTick(this);
        } else {
            behavior.serverTick(this);
            if (behavior instanceof MachineRenderStateSource source) {
                syncRenderState(source);
            }
        }
    }

    // Semantic render state sync: only working/progress/duration/lid/speed/aux, never per-frame poses.
    private int renderStateTicks;
    private boolean lastRenderWorking;
    private int lastRenderProgress;
    private int lastRenderDuration;
    private float lastRenderLid;
    private int lastRenderSpeed;
    private int[] lastRenderAux = new int[0];
    private ItemStack lastRenderDisplayItem = ItemStack.EMPTY;
    @org.jetbrains.annotations.Nullable
    private net.minecraft.resources.ResourceLocation lastRenderFluidType;
    private float lastRenderFill;
    private int lastRenderFluidColor = 0xFFFFFF;

    private void syncRenderState(MachineRenderStateSource source) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        boolean working = source.renderWorking();
        int progress = Math.max(0, source.renderProgress());
        int duration = Math.max(0, source.renderDuration());
        float lid = source.renderLid();
        int speed = source.renderSpeed();
        int[] aux = source.renderAux();
        if (aux == null) aux = new int[0];
        ItemStack displayItem = source.renderDisplayItem();
        if (displayItem == null) displayItem = ItemStack.EMPTY;
        float fill = Math.max(0.0F, Math.min(1.0F, source.renderFill()));
        net.minecraft.resources.ResourceLocation fluidType = source.renderFluidType();
        int fluidColor = source.renderFluidColor() & 0xFFFFFF;

        renderStateTicks++;
        int bucket = duration > 0 ? Math.min(15, progress * 16 / duration) : 0;
        int lastBucket = lastRenderDuration > 0
            ? Math.min(15, lastRenderProgress * 16 / lastRenderDuration) : 0;
        int fillBucket = Math.min(15, (int) (fill * 16.0F));
        int lastFillBucket = Math.min(15, (int) (lastRenderFill * 16.0F));
        boolean changed = working != lastRenderWorking
            || duration != lastRenderDuration
            || speed != lastRenderSpeed
            || Math.abs(lid - lastRenderLid) > 0.01F
            || bucket != lastBucket
            || fillBucket != lastFillBucket
            || !java.util.Objects.equals(fluidType, lastRenderFluidType)
            || fluidColor != lastRenderFluidColor
            || !java.util.Arrays.equals(aux, lastRenderAux)
            || !ItemStack.matches(displayItem, lastRenderDisplayItem);
        int interval = working ? 5 : 20;
        if (!changed && renderStateTicks % interval != 0) return;

        Network.sendToTracking(server, worldPosition, new MachineRenderStatePacket(
            worldPosition, working, progress, duration, lid, speed, aux, displayItem,
            fluidType, fill, fluidColor));
        lastRenderWorking = working;
        lastRenderProgress = progress;
        lastRenderDuration = duration;
        lastRenderLid = lid;
        lastRenderSpeed = speed;
        lastRenderAux = aux.clone();
        lastRenderDisplayItem = displayItem.copy();
        lastRenderFluidType = fluidType;
        lastRenderFill = fill;
        lastRenderFluidColor = fluidColor;
    }

    @Override
    public MachineDefinition definition() {
        return definition;
    }

    @Nullable
    @Override
    public MachineBehavior behavior() {
        return behavior;
    }

    public boolean hasMenu() {
        return behavior != null && behavior.hasMenu();
    }

    // --- MachineHost: energy helpers for behaviors ---

    @Override
    public long getEnergyStoredLong() {
        return energy == null ? 0 : energy.getEnergyStoredLong();
    }

    @Override
    public long getMaxEnergyStoredLong() {
        return energy == null ? 0 : energy.getMaxEnergyStoredLong();
    }

    @Override
    public long extractEnergyLong(long amount) {
        // Processing cost / internal drain: must bypass maxExtract, which is 0 for CONSUMER
        // machines so that cables cannot pull their buffer back out.
        if (energy instanceof EnergyStorage64 storage) return storage.consumeEnergyInternal(amount);
        return energy == null ? 0 : energy.extractEnergyLong(amount, false);
    }

    @Override
    public long receiveEnergyLong(long amount) {
        // Internal transfer (battery items, item discharge): bypass the receiver rate and the
        // external access gate; the item's own transfer rate is the limit.
        if (energy instanceof EnergyStorage64 storage) return storage.addEnergyInternal(amount);
        return energy == null ? 0 : energy.receiveEnergyLong(amount, false);
    }

    @Override
    public void setEnergyAccess(boolean receive, boolean extract) {
        if (energy instanceof EnergyStorage64 storage) storage.setExternalAccess(receive, extract);
    }

    @Override
    public void setEnergyPriority(com.fireflytech.core.api.energy.EnergyPriority priority) {
        if (energy instanceof EnergyStorage64 storage && priority != null) storage.priority(priority);
    }

    @Override
    public long addEnergyLong(long amount) {
        return energy instanceof EnergyStorage64 storage ? storage.addEnergyInternal(amount) : 0;
    }

    // --- MenuProvider ---

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
        return behavior == null ? null : behavior.createMenu(windowId, inventory, this);
    }

    // --- capabilities: energy (super) + behaviour fluid/item ---

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        // Per-face energy mode (分析/243 P2b): IN/OUT hand out a receive-only/extract-only view,
        // NONE exposes nothing. Unsided queries and BOTH keep the normal provider.
        if (cap == ForgeCapabilities.ENERGY && side != null && energy != null) {
            MachineIoMode configured =
                faceConfig.mode(BlockPos.ZERO, side, MachineCapability.ENERGY);
            if (configured == MachineIoMode.NONE) return LazyOptional.empty();
            if (configured == MachineIoMode.IN || configured == MachineIoMode.OUT) {
                final boolean receive = configured.allowsIn();
                final boolean extract = configured.allowsOut();
                LazyOptional<IEnergyStorage> view = faceEnergyViews.get(side);
                if (view == null || !view.isPresent()) {
                    view = LazyOptional.of(() ->
                        new SidedEnergyStorage(energy, receive, extract));
                    faceEnergyViews.put(side, view);
                }
                return view.cast();
            }
        }
        if (capabilities != null) {
            LazyOptional<T> provided = capabilities.getCapability(cap, side);
            if (provided.isPresent()) return provided;
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        refreshCapabilityViews();
    }

    /**
     * Invalidate every cached per-face/filtered view and the underlying providers. The providers
     * rebuild lazily on the next query, so this is safe to call on a face/filter change as well as
     * on removal. Third-party pipes/cables that cached a {@link LazyOptional} see it go away.
     */
    protected void refreshCapabilityViews() {
        faceEnergyViews.values().forEach(LazyOptional::invalidate);
        faceEnergyViews.clear();
        if (fluidProvider != null) fluidProvider.invalidate();
        if (itemProvider != null) itemProvider.invalidate();
    }

    // --- net lifecycle ---

    /**
     * Content modules with explicit port cells can return false when the master cell must not be
     * a terminal (the port parts handle it). Default: the master is a terminal.
     */
    protected boolean shouldRegisterTerminal() {
        return true;
    }

    /**
     * Fluid-terminal gate. Defaults to {@link #shouldRegisterTerminal()} for compatibility;
     * content modules can override energy and fluid independently (old setupPowerPorts vs
     * setupFluidPorts).
     */
    protected boolean shouldRegisterFluidTerminal() {
        return shouldRegisterTerminal();
    }

    /**
     * Energy-terminal gate. Keeps the historical "master only when shouldRegisterTerminal()"
     * behaviour, then lets {@link EnergyBlockEntity} apply its own energy-specific hook.
     */
    @Override
    protected boolean shouldRegisterEnergyTerminal() {
        return shouldRegisterTerminal() && super.shouldRegisterEnergyTerminal();
    }

    @Override
    public void onLoad() {
        // Always let the energy base run: it consults shouldRegisterEnergyTerminal() itself.
        // The old early-return tied energy registration to the fluid-port gate.
        super.onLoad();
        if (behavior != null) behavior.onLoad(this);
        if (!shouldRegisterFluidTerminal() || behavior == null || fluidProvider == null
            || level == null || level.isClientSide) {
            return;
        }
        unregisterFluidNodes();
        // One untyped topology node for the master (分析/536 P0). The fluids are discovered at
        // settlement, so an identifier tank changing type requires no re-registration.
        FluidNet.register(level.dimension(), worldPosition, false);
        fluidNode = true;
    }

    @Override
    public void setRemoved() {
        if (behavior != null) behavior.onUnload(this);
        super.setRemoved();
        unregisterFluidNodes();
    }

    /** Re-register the master's fluid terminal after a runtime port/role configuration change. */
    public void refreshFluidNodes() {
        if (level == null || level.isClientSide || behavior == null || fluidProvider == null) return;
        unregisterFluidNodes();
        // Explicit-port machines keep the master out of the fluid graphs; without this gate a
        // config refresh would merge all port components through the master owner and expose the
        // whole tank set regardless of the per-port role.
        if (!shouldRegisterFluidTerminal()) return;
        FluidNet.register(level.dimension(), worldPosition, false);
        fluidNode = true;
    }

    private void unregisterFluidNodes() {
        if (level == null || level.isClientSide || !fluidNode) return;
        FluidNet.unregister(level.dimension(), worldPosition);
        fluidNode = false;
    }

    // --- heat source (delegates only when the behaviour owns heat) ---

    @Override
    public int getHeatStored() {
        return behavior instanceof IHeatSource heat ? heat.getHeatStored() : 0;
    }

    @Override
    public void useUpHeat(int heat) {
        if (behavior instanceof IHeatSource source) source.useUpHeat(heat);
    }

    /** Hand insert hook used by content menus; default delegates to the behaviour. */
    public ItemStack insertItem(ItemStack stack) {
        return behavior == null ? stack : behavior.insertItem(this, stack);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        faceConfig.save(tag);
        if (behavior != null) {
            CompoundTag behaviorTag = new CompoundTag();
            behavior.save(behaviorTag, this);
            tag.put("behavior", behaviorTag);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        faceConfig.load(tag);
        if (behavior != null && tag.contains("behavior")) {
            behavior.load(tag.getCompound("behavior"), this);
        }
    }

}
