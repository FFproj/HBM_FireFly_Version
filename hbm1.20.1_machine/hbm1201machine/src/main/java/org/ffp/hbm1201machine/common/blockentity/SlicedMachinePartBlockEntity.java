package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.model.data.ModelData;
import com.fireflytech.core.client.machine.MachinePartModelData;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import com.fireflytech.core.common.network.nodes.EnergyNet;
import com.fireflytech.core.common.network.nodes.FluidNet;
import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.capability.PartCapabilityProvider;
import org.ffp.hbm1201machine.common.init.MachinePortOverrides;
import org.ffp.hbm1201machine.common.init.MachinePortType;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.MachinePorts;
import org.ffp.hbm1201machine.common.init.ManualSliceManifests;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import com.fireflytech.core.api.machine.MachineRole;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import com.fireflytech.core.common.machine.MachineBehaviors;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Block entity for {@code SlicedMachinePartBlock}. Remembers its master (for the orphan self-heal
 * inherited from {@link MachinePartBlockEntity}) plus the master-local cell offset that selects the
 * slice the custom geometry loader renders. Model data is cached — it only changes on link/unlink.
 *
 * <p><b>Networking:</b> parts are network nodes only where the old mod defined a port
 * ({@link MachinePorts}): a port part is a <em>terminal</em> that delegates the capability to the
 * master (so cables/pipes can attach to that exact cell), while machines without extracted ports
 * keep the legacy fallback where every shell cell is a zero-buffer <em>conduit</em>. The master is
 * the only owner of the actual storage; the nets de-duplicate identities, so several ports of one
 * machine never count twice.
 */
public class SlicedMachinePartBlockEntity extends MachinePartBlockEntity
    implements FluidPortRoleProvider {

    /**
     * Portless machines above this cell count do not register a node per shell cell; the master is
     * the single network attachment. Without this, chungus (201) / excavator (348) create hundreds
     * of conduit nodes and, once fluids are attached, hundreds × fluid-type nodes.
     */
    public static final int LARGE_PORTLESS_LIMIT = 64;

    private final PartCapabilityProvider partCapabilities;

    private BlockPos offset;
    private ModelData cachedData = ModelData.EMPTY;
    /** {@link #isPort()} is hit on every capability lookup; the port table itself is static. */
    private boolean portCacheValid;
    private boolean portCacheValue;

    /** Net nodes this part registered (so setRemoved can undo exactly those). */
    private boolean energyNode;
    /** True when this part registered a fluid-topology node (one per part since 分析/536 P0). */
    private boolean fluidNode;

    public SlicedMachinePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SLICED_MACHINE_PART.get(), pos, state);
        this.partCapabilities = new PartCapabilityProvider(this);
    }

    /** Link to the master and record this part's master-local cell (facing = SOUTH). */
    public void setMaster(BlockPos master, BlockPos offset) {
        setMasterPos(master); // also marks the BE/chunk changed
        this.offset = offset.immutable();
        portCacheValid = false;
        // The server never consumes the render model data; the client builds it in load().
        // Building a ModelData per part here cost ~19 ms for a 533-cell machine.
        if (level != null && level.isClientSide) refreshData();
        registerNetNodes();
        // The part was placed before its offset existed, so an adjacent pipe that recomputed
        // connections during that update saw a non-port cell. Only port cells change capability
        // status; nudging every shell cell was a 493-neighbour-update cost per large machine.
        if (level != null) {
            if (isPort()) {
                level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            }
            // The preceding setBlock() already queued this position for the tick-end block/BE
            // broadcast, and the compact update tag is built then, so the offset is included.
            // Sending a second update per part here only repeated the chunk-map bookkeeping.
        }
    }

    @Override
    public void clearMasterPos() {
        super.clearMasterPos();
        this.offset = null;
        portCacheValid = false;
        unregisterNetNodes();
        refreshData();
    }

    public BlockPos getOffset() {
        return offset;
    }

    /**
     * Role of this exact port cell (分析/212). Resolved from the master behavior every settlement,
     * so changing a face's INPUT/OUTPUT mode needs no node re-registration. Shell/decoration cells
     * and portless machines report {@code UNSPECIFIED}.
     */
    @Override
    public FluidPortRole fluidPortRole(@Nullable Direction side) {
        if (!isPort() || offset == null) return FluidPortRole.UNSPECIFIED;
        BlockPos masterPos = getMasterPos();
        if (masterPos == null || level == null) return FluidPortRole.UNSPECIFIED;
        if (level.getBlockEntity(masterPos) instanceof MachineBlockEntity master) {
            // A player override wins over the behaviour's own derived role (分析/221).
            return master.portRole(offset, side);
        }
        return FluidPortRole.UNSPECIFIED;
    }

    @Override
    public ModelData getModelData() {
        return cachedData;
    }

    /**
     * Forge's default {@link BlockEntity#getUpdateTag()} returns an empty tag and
     * {@code getUpdatePacket()} returns null, so {@code setChanged()} (called by {@link #setMaster}
     * on the server) never sends a {@link ClientboundBlockEntityDataPacket} for a freshly-placed
     * part — the offset stayed null on the client and every part rendered the origin slice. Override
     * both so the server pushes this BE's NBT (including the offset) to the client on placement.
     */
    @Override
    public CompoundTag getUpdateTag() {
        // Compact tag: only master + offset. saveWithoutMetadata() also carried Forge attachment/
        // capability data and was sent once per part (up to 493 packets per large machine).
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void refreshData() {
        cachedData = offset == null ? ModelData.EMPTY : ModelData.builder()
            .with(MachinePartModelData.OFFSET, offset)
            .with(MachinePartModelData.POS, worldPosition)
            .build();
        requestModelDataUpdate();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // setMaster runs on the server, where requestModelDataUpdate() is a no-op; the offset only
        // reaches the client through NBT (load). Re-request the model data here so the client's
        // ModelDataManager cache gets this part's MachinePartModelData.OFFSET and renders the correct slice.
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            return;
        }
        // Save migration for parts on cells removed from the slice manifest (model overhang).
        // The master's onLoad also sweeps these, but a part can sit in a neighbouring chunk that
        // loads later; deleting itself here makes the cleanup independent of load order.
        if (offset != null && getBlockState().getBlock() instanceof SlicedMachinePartBlock block) {
            String machine = block.machine();
            if (ManualSliceManifests.isObsolete(machine, offset) && level != null && level.getServer() != null) {
                BlockPos self = worldPosition;
                BlockPos staleOffset = offset;
                // Defer out of the chunk-load callback; the queue runs it on the server tick.
                MachinePlacementQueue.enqueueTask(() -> {
                    if (isRemoved() || !(getBlockState().getBlock() instanceof SlicedMachinePartBlock current)
                        || !current.machine().equals(machine)
                        || !ManualSliceManifests.isObsolete(machine, staleOffset)) return;
                    clearMasterPos();
                    level.removeBlock(self, false);
                });
                return;
            }
        }
        registerNetNodes();
    }

    /** Port cell this part represents, or {@code null} when the machine has no extracted ports. */
    @Nullable
    private List<BlockPos> portsForThisMachine() {
        Block block = getBlockState().getBlock();
        if (!(block instanceof SlicedMachinePartBlock part)) return null;
        return MachinePorts.of(part.machine());
    }

    /** True for a part that sits on one of the old mod's port cells. Cached: hit on every lookup. */
    public boolean isPort() {
        if (portCacheValid) return portCacheValue;
        if (offset == null) {
            portCacheValid = true;
            portCacheValue = false;
            return false;
        }
        List<BlockPos> ports = portsForThisMachine();
        portCacheValue = ports != null && ports.contains(offset);
        portCacheValid = true;
        return portCacheValue;
    }

    /**
     * Register this part as a network node:
     * <ul>
     *   <li>explicit-port machine: only port cells register, as terminals (claims the master's
     *       storage via {@link #getCapability}); other parts are pure decoration;</li>
     *   <li>machine without ports: every part is a legacy zero-buffer conduit.</li>
     * </ul>
     */
    private void registerNetNodes() {
        if (level == null || level.isClientSide || offset == null) return;
        unregisterNetNodes();

        Block block = getBlockState().getBlock();
        if (!(block instanceof SlicedMachinePartBlock part)) return;
        String machine = part.machine();
        var machineBlock = ModBlocks.MACHINES.get(machine);
        if (machineBlock == null) return;

        List<BlockPos> ports = MachinePorts.of(machine);
        boolean explicit = ports != null;
        boolean portCell = explicit && ports.contains(offset);
        // Machines whose old ports are hard to reach (e.g. the pump's bottom edge centres) opt in
        // to "any shell cell conducts": non-port cells become connectivity-only conduits, while
        // the declared port cells remain the capability terminals.
        boolean shellConductive = explicit && !portCell && MachinePortOverrides.anyShellConducts(machine);
        if (explicit && !portCell && !shellConductive) return;
        if (!explicit) {
            // Legacy fallback: every shell cell was a conduit. For large portless machines this is
            // hundreds of nodes; the master is the only declared attachment point instead.
            List<BlockPos> cells = SliceManifests.CELLS.get(machine);
            if (cells != null && cells.size() > LARGE_PORTLESS_LIMIT) return;
        }
        boolean conduit = !explicit || shellConductive;

        // Legacy networks are typed per cell: setupPowerPorts cells must not join fluid nets and
        // setupFluidPorts cells must not join the energy net. Non-port shell conduits (or machines
        // without an explicit table) keep the legacy both-network behaviour.
        MachinePortType type = portCell ? MachinePortViews.typeOf(machine, offset) : null;
        boolean energyAllowed = !portCell || (type != null && type.allows(MachinePortType.ENERGY));
        boolean fluidAllowed = !portCell || (type != null && type.allows(MachinePortType.FLUID));

        // Port terminals of one machine share the master as owner so the net merges their
        // components; fallback shell conduits stay self-owned.
        BlockPos master = getMasterPos();
        BlockPos owner = !conduit && master != null ? master : worldPosition;

        if (energyAllowed && machineBlock.get().def().role() != MachineRole.PASSIVE) {
            EnergyNet.register(level.dimension(), worldPosition, conduit, owner);
            energyNode = true;
        }
        if (!fluidAllowed) return;
        // One untyped topology node per part (分析/536 P0). A port that is fully switched off
        // exposes no capability; registering it anyway would still merge components through the
        // shared master owner, so skip it exactly like the old per-fluid registration did.
        if (portCell && master != null
            && level.getBlockEntity(master) instanceof MachineBlockEntity masterBe
            && masterBe.portFluidHandler(offset, null) == null) {
            return;
        }
        FluidNet.register(level.dimension(), worldPosition, conduit, owner);
        fluidNode = true;
    }

    /** Re-register this part after the master's per-port fluid/role configuration changed. */
    public void refreshFluidNodes() {
        if (level == null || level.isClientSide) return;
        registerNetNodes();
    }

    private void unregisterNetNodes() {
        if (level == null || level.isClientSide) return;
        if (energyNode) {
            EnergyNet.unregister(level.dimension(), worldPosition);
            energyNode = false;
        }
        if (fluidNode) {
            FluidNet.unregister(level.dimension(), worldPosition);
            fluidNode = false;
        }
    }

    /** Port parts expose the master's capability; routing lives in {@link PartCapabilityProvider}. */
    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        LazyOptional<T> provided = partCapabilities.getCapability(cap, side);
        return provided.isPresent() ? provided : super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        partCapabilities.invalidate();
    }

    @Override
    public void setRemoved() {
        unregisterNetNodes();
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (offset != null) {
            tag.putInt("offsetX", offset.getX());
            tag.putInt("offsetY", offset.getY());
            tag.putInt("offsetZ", offset.getZ());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("offsetX")) {
            offset = new BlockPos(tag.getInt("offsetX"), tag.getInt("offsetY"), tag.getInt("offsetZ"));
            cachedData = ModelData.builder()
                .with(MachinePartModelData.OFFSET, offset)
                .with(MachinePartModelData.POS, worldPosition)
                .build();
            portCacheValid = false;
        }
        // Covers the freshly-placed case where onLoad() has already fired before the update tag
        // arrived (level is set here); requestModelDataUpdate() no-ops when level is null/server.
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
        }
    }
}
