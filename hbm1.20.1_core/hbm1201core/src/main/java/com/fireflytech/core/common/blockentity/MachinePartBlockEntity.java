package com.fireflytech.core.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import com.fireflytech.core.api.material.ICrucibleAcceptor;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.world.MultiblockOwner;
import com.fireflytech.core.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity for {@code MachinePartBlock}: remembers which {@link MultiblockOwner} master
 * owns it once the machine has formed. The master position is the link that makes the
 * multiblock self-healing — when a chunk reloads a part whose master no longer exists (the
 * master was broken while this chunk was unloaded), the part deletes itself instead of
 * lingering as an orphaned structure block.
 */
public class MachinePartBlockEntity extends BlockEntity
    implements com.fireflytech.core.api.machine.MachineFaceAuthority, ICrucibleAcceptor {

    private BlockPos masterPos;

    public MachinePartBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.MACHINE_PART.get(), pos, state);
    }

    /** Subclass constructor so content modules can register their own part block entity types. */
    protected MachinePartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public void setMasterPos(BlockPos pos) {
        this.masterPos = pos.immutable();
        setChanged();
    }

    public void clearMasterPos() {
        this.masterPos = null;
        setChanged();
    }

    public BlockPos getMasterPos() {
        return masterPos;
    }

    /**
     * Old HBM dummy cells carried a {@code TileEntityProxyCombo().inventory()} proxy, so item
     * automation could attach to any part of the multiblock. Delegate only the item capability:
     * power/fluid remain on the declared port cells (or the master for machines without ports).
     */
    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && masterPos != null && level != null) {
            BlockEntity master = level.getBlockEntity(masterPos);
            if (master != null) {
                return master.getCapability(cap, side);
            }
        }
        return super.getCapability(cap, side);
    }

    // Foundry: pours that land on a shell cell are forwarded to the master behaviour, with this
    // cell's position so the behaviour can validate which cells accept molten metal.
    private @Nullable ICrucibleAcceptor masterAcceptor() {
        if (masterPos == null || level == null) return null;
        BlockEntity master = level.getBlockEntity(masterPos);
        return master instanceof ICrucibleAcceptor acceptor ? acceptor : null;
    }

    @Override
    public boolean canAcceptPartialPour(net.minecraft.world.level.Level level, BlockPos pos,
                                        double hitX, double hitY, double hitZ, Direction side,
                                        MaterialStack stack) {
        ICrucibleAcceptor acceptor = masterAcceptor();
        return acceptor != null
            && acceptor.canAcceptPartialPour(level, getBlockPos(), hitX, hitY, hitZ, side, stack);
    }

    @Override
    public MaterialStack pour(net.minecraft.world.level.Level level, BlockPos pos, double hitX,
                              double hitY, double hitZ, Direction side, MaterialStack stack) {
        ICrucibleAcceptor acceptor = masterAcceptor();
        return acceptor == null ? stack
            : acceptor.pour(level, getBlockPos(), hitX, hitY, hitZ, side, stack);
    }

    @Override
    public boolean canAcceptPartialFlow(net.minecraft.world.level.Level level, BlockPos pos,
                                        Direction side, MaterialStack stack) {
        return false;
    }

    @Override
    public MaterialStack flow(net.minecraft.world.level.Level level, BlockPos pos, Direction side,
                              MaterialStack stack) {
        return stack;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (masterPos != null) {
            tag.putInt("masterX", masterPos.getX());
            tag.putInt("masterY", masterPos.getY());
            tag.putInt("masterZ", masterPos.getZ());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("masterX")) {
            masterPos = new BlockPos(tag.getInt("masterX"), tag.getInt("masterY"), tag.getInt("masterZ"));
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level == null || level.isClientSide || masterPos == null) {
            return;
        }
        // Master chunk is unloaded: cannot verify now. The master's own onRemove handles
        // the loaded case; this check only catches the "broken while unloaded" orphan.
        if (!level.isLoaded(masterPos)) {
            return;
        }
        if (level.getBlockState(masterPos).getBlock() instanceof MultiblockOwner) {
            return; // master still alive
        }
        // Orphaned: defer the removal one server tick so we do not mutate the level while
        // it is still iterating freshly loaded block entities.
        if (level.getServer() != null) {
            level.getServer().execute(() -> {
                if (!isRemoved() && level.getBlockState(worldPosition).is(getBlockState().getBlock())) {
                    level.removeBlock(worldPosition, false);
                }
            });
        }
    }
}
