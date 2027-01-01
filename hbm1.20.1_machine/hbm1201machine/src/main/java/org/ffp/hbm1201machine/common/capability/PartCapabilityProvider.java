package org.ffp.hbm1201machine.common.capability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import com.fireflytech.core.api.energy.SidedEnergyStorage;
import com.fireflytech.core.api.machine.MachineCapability;
import com.fireflytech.core.api.machine.MachineFaceConfig;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineIoMode;
import com.fireflytech.core.common.capability.MachineItemModeView;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.SlicedMachinePartBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortType;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.MachineProxyInventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Port parts expose the master's capability so a cable/pipe touching the port cell reaches the
 * machine. Kept out of the block entity per code-structure spec §7.2.
 */
public final class PartCapabilityProvider implements ICapabilityProvider {

    private final SlicedMachinePartBlockEntity part;
    /** Wrapper optionals created here; invalidated when the master's port/filter config changes. */
    private final Set<LazyOptional<?>> wrappers = new HashSet<>();

    public PartCapabilityProvider(SlicedMachinePartBlockEntity part) {
        this.part = part;
    }

    /** Track a view we created so {@link #invalidate()} can drop third-party cached copies. */
    private <T> LazyOptional<T> track(LazyOptional<T> optional) {
        wrappers.add(optional);
        return optional;
    }

    /** Invalidate every wrapper created for this part; new queries rebuild them lazily. */
    public void invalidate() {
        wrappers.forEach(LazyOptional::invalidate);
        wrappers.clear();
    }

    private boolean oldInventoryOnAllCells() {
        return part.getBlockState().getBlock() instanceof SlicedMachinePartBlock sliced
            && MachineProxyInventory.onAllCells(sliced.machine());
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (part.getLevel() == null) return LazyOptional.empty();
        // Old HBM gave most multiblocks an inventory proxy on every dummy cell, so item automation
        // could attach to any shell cell. A few machines (arc furnace, tank, pump) only proxied
        // their declared port cells; MachineProxyInventory encodes that split. Power/fluid proxies
        // always lived on the declared port cells only.
        boolean port = part.isPort();
        boolean itemAccess = cap == ForgeCapabilities.ITEM_HANDLER
            && (port || oldInventoryOnAllCells());
        if (!itemAccess && !port) return LazyOptional.empty();

        // Old HBM separates setupPowerPorts and setupFluidPorts cells. A port cell only exposes
        // the network(s) its typed table allows; item access keeps the legacy rules above.
        MachinePortType type = null;
        if (port && part.getOffset() != null
            && part.getBlockState().getBlock() instanceof SlicedMachinePartBlock sliced) {
            type = MachinePortViews.typeOf(sliced.machine(), part.getOffset());
        }
        boolean energyPort = port && (type == null || type.allows(MachinePortType.ENERGY));
        boolean fluidPort = port && (type == null || type.allows(MachinePortType.FLUID));
        if (port && cap == ForgeCapabilities.ENERGY && !energyPort) return LazyOptional.empty();
        if (port && cap == ForgeCapabilities.FLUID_HANDLER && !fluidPort) return LazyOptional.empty();

        // Face gate (分析/243): a port connects only on the faces its packet declares. First-party
        // pipes check this in their block, but the provider must enforce it for third-party pipes
        // too. Item access keeps the legacy all-cells proxy rule.
        if (port && side != null && part.getOffset() != null
            && part.getBlockState().getBlock() instanceof SlicedMachinePartBlock sliced) {
            MachinePortType requested = cap == ForgeCapabilities.ENERGY ? MachinePortType.ENERGY
                : cap == ForgeCapabilities.FLUID_HANDLER ? MachinePortType.FLUID : null;
            if (requested != null) {
                Direction facing = part.getBlockState().hasProperty(SlicedMachinePartBlock.FACING)
                    ? part.getBlockState().getValue(SlicedMachinePartBlock.FACING)
                    : Direction.SOUTH;
                if (!MachinePortViews.allowsFace(sliced.machine(), part.getOffset(), requested,
                    side, facing)) {
                    return LazyOptional.empty();
                }
            }
        }

        BlockPos masterPos = part.getMasterPos();
        if (masterPos == null) return LazyOptional.empty();
        BlockEntity master = part.getLevel().getBlockEntity(masterPos);
        if (master == null) return LazyOptional.empty();
        // Per-port input/output configuration (vacuum tower etc.): the behaviour decides what
        // this exact port cell exposes. null = the port is disabled (NONE).
        if (cap == ForgeCapabilities.FLUID_HANDLER && port && part.getOffset() != null
            && master instanceof MachineBlockEntity mbe && mbe.behavior() != null) {
            // portFluidHandler applies, most specific first: faceSettings(offset, side), the
            // per-port override (分析/221) and the behaviour's per-side mode (分析/243 P2b-3).
            IFluidHandler base = mbe.portFluidHandler(part.getOffset(), side);
            IFluidHandler handler = base != null && !mbe.fluidFilter().isEmpty()
                ? new com.fireflytech.core.api.fluid.FilteredFluidHandler(base, mbe::fluidFilter)
                : base;
            return handler == null
                ? LazyOptional.empty()
                : track(LazyOptional.of(() -> handler).cast());
        }
        // Unsided energy query keeps part delegation independent of the master's side gate, but
        // the runtime per-face mode still decides what this port cell exposes (分析/243 P2b-3).
        if (cap == ForgeCapabilities.ENERGY && port) {
            MachineIoMode mode;
            if (side == null) {
                // Network terminals query without a face: use the union over the declared faces.
                mode = aggregateMode(master, part.getOffset(), MachineCapability.ENERGY);
                if (mode == null) mode = MachineIoMode.BOTH;
            } else {
                mode = configuredMode(master, part.getOffset(), side,
                    MachineCapability.ENERGY);
            }
            if (mode == MachineIoMode.NONE) return LazyOptional.empty();
            LazyOptional<T> base = master.getCapability(cap, null);
            if (base.isPresent() && (mode == MachineIoMode.IN || mode == MachineIoMode.OUT)) {
                IEnergyStorage storage = (IEnergyStorage) base.resolve().orElse(null);
                if (storage == null) return LazyOptional.empty();
                final SidedEnergyStorage view =
                    new SidedEnergyStorage(storage, mode.allowsIn(), mode.allowsOut());
                return track(LazyOptional.of(() -> view).cast());
            }
            return base;
        }
        // Item access keeps the legacy proxy on every shell cell, but an explicitly configured
        // (offset, face) narrows or removes it just like the single-block path.
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            if (side == null && !openFace(master, part.getOffset(), MachineCapability.ITEM)) {
                return LazyOptional.empty();
            }
            MachineIoMode mode = configuredMode(master, part.getOffset(), side,
                MachineCapability.ITEM);
            if (mode == MachineIoMode.NONE) return LazyOptional.empty();
            if (mode == MachineIoMode.IN || mode == MachineIoMode.OUT) {
                IItemHandler handler =
                    (IItemHandler) master.getCapability(cap, null).resolve().orElse(null);
                if (handler == null) return LazyOptional.empty();
                final MachineItemModeView view =
                    new MachineItemModeView(handler, mode.allowsIn(), mode.allowsOut());
                return track(LazyOptional.of(() -> view).cast());
            }
        }
        return master.getCapability(cap, side);
    }

    /** False when the runtime config disables every face of this port for {@code capability}. */
    private static boolean openFace(BlockEntity master, @Nullable BlockPos offset,
                                    MachineCapability capability) {
        if (offset == null) return true;
        if (master instanceof MachineBlockEntity mbe) return mbe.hasOpenFace(offset, capability);
        return true;
    }

    /** Union of the declared faces' modes; null when the cell has no machine config. */
    @Nullable
    private static MachineIoMode aggregateMode(BlockEntity master, @Nullable BlockPos offset,
                                               MachineCapability capability) {
        if (offset == null) return MachineIoMode.BOTH;
        if (master instanceof MachineBlockEntity mbe) return mbe.aggregateMode(offset, capability);
        return MachineIoMode.BOTH;
    }

    /** Runtime mode configured for this exact port cell face, or null when the default applies. */
    @Nullable
    private static MachineIoMode configuredMode(BlockEntity master, @Nullable BlockPos offset,
                                                @Nullable Direction side,
                                                MachineCapability capability) {
        if (offset == null || side == null) return null;
        if (master instanceof MachineHost host) {
            MachineFaceConfig config = host.faceConfig();
            if (config != null) return config.mode(offset, side, capability);
        }
        return null;
    }
}
