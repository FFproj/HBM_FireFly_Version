package com.fireflytech.core.common.blockentity;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import com.fireflytech.core.common.network.nodes.EnergyNet;
import com.fireflytech.core.api.energy.EnergyPriority;
import com.fireflytech.core.api.energy.EnergyStorage64;
import com.fireflytech.core.api.energy.HbmEnergyStorage;
import com.fireflytech.core.common.capability.EnergyStorageProvider;
import com.fireflytech.core.common.util.NbtUtils;

/**
 * Base for any block entity exposing a native-FE capability. Owns the
 * {@link HbmEnergyStorage} + {@link EnergyStorageProvider} pair and implements the
 * capability plumbing and energy save/load once, so subclasses only write their own
 * extra fields (code-structure spec §13.1 / §7.2).
 *
 * <p>The storage may be {@code null} — a passive block with no energy — in which case the
 * energy capability is simply not advertised and {@link #getEnergyStored()} reads 0.
 *
 * <p>Subclasses with a further capability chain {@code getCapability} themselves and fall
 * back to {@code super.getCapability} for everything they do not handle.
 */
@ApiStatus.Internal
public abstract class EnergyBlockEntity extends BlockEntity {

    /** FE storage; {@code null} for passive (energy-less) blocks. */
    @Nullable
    protected final HbmEnergyStorage energy;

    @Nullable
    private final EnergyStorageProvider energyProvider;

    protected EnergyBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                @Nullable HbmEnergyStorage energy) {
        super(type, pos, state);
        this.energy = energy;
        this.energyProvider = energy == null ? null : new EnergyStorageProvider(energy);
    }

    public int getEnergyStored() {
        return energy == null ? 0 : energy.getEnergyStored();
    }

    public int getMaxEnergyStored() {
        return energy == null ? 0 : energy.getMaxEnergyStored();
    }

    /**
     * Cycles the receiver priority (LOWEST..HIGHEST). Returns {@code null} for passive blocks or
     * foreign storages without the long HBM implementation. Used by the network configurator
     * until the priority UI lands.
     */
    @Nullable
    public EnergyPriority cyclePriority() {
        if (!(energy instanceof EnergyStorage64 storage)) return null;
        EnergyPriority next = EnergyPriority.values()[
            (storage.getPriority().ordinal() + 1) % EnergyPriority.values().length];
        storage.priority(next);
        setChanged();
        return next;
    }

    @Nullable
    public EnergyPriority energyPriority() {
        return energy instanceof EnergyStorage64 storage ? storage.getPriority() : null;
    }

    /**
     * Whether this block entity registers itself as an EnergyNet terminal. Default preserves the
     * historical behaviour (any non-passive storage registers). Content modules override this to
     * suppress the master terminal when the master cell is not an energy port.
     */
    protected boolean shouldRegisterEnergyTerminal() {
        return energy != null;
    }

    /**
     * Whether the energy capability is exposed on this face. Default true. Content modules
     * override this to mirror the old HBM per-side {@code canConnect} rules.
     */
    protected boolean isEnergySideAllowed(@Nullable Direction side) {
        return true;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY && !isEnergySideAllowed(side)) {
            return super.getCapability(cap, side);
        }
        if (energyProvider == null) return super.getCapability(cap, side);
        LazyOptional<T> provided = energyProvider.getCapability(cap, side);
        return provided.isPresent() ? provided : super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        if (energyProvider != null) energyProvider.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (energy != null) NbtUtils.writeEnergy(energy, tag, "energy");
        if (energy instanceof EnergyStorage64 storage) {
            tag.putByte("energyPriority", (byte) storage.getPriority().ordinal());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (energy != null) NbtUtils.readEnergy(energy, tag, "energy");
        if (energy instanceof EnergyStorage64 storage) {
            int priority = tag.contains("energyPriority")
                ? tag.getByte("energyPriority") : EnergyPriority.NORMAL.ordinal();
            if (priority < 0 || priority >= EnergyPriority.values().length) {
                priority = EnergyPriority.NORMAL.ordinal();
            }
            storage.priority(EnergyPriority.values()[priority]);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // Register as an energy-net terminal; passive blocks and content module opt-outs stay out.
        if (shouldRegisterEnergyTerminal() && level != null && !level.isClientSide) {
            EnergyNet.register(level.dimension(), worldPosition, false);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        // 1.18+ fires setRemoved on chunk unload too, so this single hook covers removal + unload.
        if (shouldRegisterEnergyTerminal() && level != null && !level.isClientSide) {
            EnergyNet.unregister(level.dimension(), worldPosition);
        }
    }
}
