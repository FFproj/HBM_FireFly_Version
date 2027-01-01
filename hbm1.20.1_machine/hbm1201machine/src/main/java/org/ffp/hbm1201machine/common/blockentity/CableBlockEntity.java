package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import com.fireflytech.core.api.energy.CableTier;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.network.nodes.EnergyNet;
import org.ffp.hbm1201machine.common.block.CableBlock;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

import java.util.HashMap;
import java.util.Map;

/**
 * FE cable: a zero-buffer <em>conduit</em> that only defines connectivity between generators and
 * machines. The cable tier caps the component's total transfer per tick (weakest-link rule); it
 * holds no energy and has no loss. GUI-less.
 */
public class CableBlockEntity extends BlockEntity {

    private final CableTier tier;
    /** Foreign energy blocks registered by this cable (D14), with the face they expose. */
    private final Map<BlockPos, Direction> foreignNeighbors = new HashMap<>();

    public CableBlockEntity(BlockPos pos, BlockState state) {
        this(pos, state, state.getBlock() instanceof CableBlock cable ? cable.tier() : CableTier.LV);
    }

    public CableBlockEntity(BlockPos pos, BlockState state, CableTier tier) {
        this(ModBlockEntities.CABLE.get(), pos, state, tier);
    }

    /** Shared by the classic/box/gauge/paintable cable variants. */
    protected CableBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                               BlockPos pos, BlockState state, CableTier tier) {
        super(type, pos, state);
        this.tier = tier;
    }

    public CableTier tier() {
        return tier;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            if (level.getBlockState(worldPosition).getBlock() instanceof CableBlock cable) {
                cable.updateConnections(level, worldPosition);
            }
            EnergyNet.register(level.dimension(), worldPosition, true, worldPosition, tier.transferPerTick());
            refreshForeignNeighbors();
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        // 1.18+ fires setRemoved on chunk unload too, so this single hook covers removal + unload.
        if (level != null && !level.isClientSide) {
            unregisterForeignNeighbors();
            EnergyNet.unregister(level.dimension(), worldPosition);
        }
    }

    /** Re-scan adjacent blocks; called on load and by {@link CableBlock#neighborChanged}. */
    public void refreshForeignNeighbors() {
        if (level == null || level.isClientSide) return;
        if (!Config.networkForeignInterop) {
            unregisterForeignNeighbors();
            return;
        }
        for (Direction direction : Direction.values()) {
            BlockPos pos = worldPosition.relative(direction);
            if (!level.isLoaded(pos)) continue;
            Direction sideTowardCable = direction.getOpposite();
            if (hasEnergyCapability(pos, sideTowardCable)) {
                if (!foreignNeighbors.containsKey(pos)
                    && EnergyNet.registerForeign(level.dimension(), pos, sideTowardCable)) {
                    foreignNeighbors.put(pos, sideTowardCable);
                }
            } else if (foreignNeighbors.remove(pos) != null) {
                EnergyNet.unregisterForeign(level.dimension(), pos);
            }
        }
    }

    private boolean hasEnergyCapability(BlockPos pos, Direction sideTowardCable) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return false;
        if (be.getCapability(ForgeCapabilities.ENERGY, sideTowardCable).isPresent()) return true;
        // Face-authoritative for HBM machines/parts (分析/243); foreign blocks keep the legacy
        // fallback.
        if (be instanceof MachineHost
            || be instanceof com.fireflytech.core.api.machine.MachineFaceAuthority) {
            return false;
        }
        return be.getCapability(ForgeCapabilities.ENERGY, null).isPresent();
    }

    private void unregisterForeignNeighbors() {
        if (level == null || level.isClientSide) return;
        for (BlockPos pos : foreignNeighbors.keySet()) {
            EnergyNet.unregisterForeign(level.dimension(), pos);
        }
        foreignNeighbors.clear();
    }
}
