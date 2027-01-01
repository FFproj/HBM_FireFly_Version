package org.ffp.hbm1201machine.common.reactor.icf;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Proxy state for one converted laser-array block: original state + controller position. Ports
 * keep their FE view, all proxies restore the original block on removal/disassembly.
 */
public class IcfProxyBlockEntity extends BlockEntity {

    @Nullable
    private BlockState original;
    @Nullable
    private BlockPos controllerPos;
    private boolean restoring;

    private final IEnergyStorage energyView = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            IcfControllerBlockEntity controller = controller();
            if (controller == null || amount <= 0) return 0;
            return (int) Math.min(Integer.MAX_VALUE, controller.receiveInternal(amount));
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            IcfControllerBlockEntity controller = controller();
            return controller == null ? 0
                : (int) Math.min(Integer.MAX_VALUE, controller.energyStored());
        }

        @Override
        public int getMaxEnergyStored() {
            IcfControllerBlockEntity controller = controller();
            return controller == null ? 0
                : (int) Math.min(Integer.MAX_VALUE, IcfControllerBlockEntity.MAX_POWER);
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energyView);

    public IcfProxyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICF_PROXY.get(), pos, state);
    }

    public void configure(BlockState original, BlockPos controllerPos) {
        this.original = original;
        this.controllerPos = controllerPos.immutable();
        setChanged();
    }

    @Nullable
    public BlockState original() {
        return original;
    }

    @Nullable
    private IcfControllerBlockEntity controller() {
        if (level == null || controllerPos == null) return null;
        return level.getBlockEntity(controllerPos) instanceof IcfControllerBlockEntity controller
            ? controller : null;
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % 20L != 0L) return;
        IcfControllerBlockEntity controller = controller();
        if (controller == null || !controller.assembled()) restore();
    }

    /** Called from the block's onRemove: notify the controller and restore the original block. */
    public void onProxyRemoved() {
        if (level == null || level.isClientSide) return;
        if (!restoring && original != null) {
            IcfControllerBlockEntity controller = controller();
            if (controller != null) controller.disassemble();
            restore();
        }
    }

    /** Controller hook used when the controller block is removed. */
    public void notifyController() {
        IcfControllerBlockEntity controller = controller();
        if (controller != null) controller.disassemble();
    }

    public void restore() {
        if (level == null || level.isClientSide || original == null || restoring) return;
        BlockState state = original;
        original = null;
        restoring = true;
        level.setBlock(worldPosition, state, 3);
        restoring = false;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY && original != null
            && original.getBlock() instanceof IcfLaserPortBlock) {
            return energyCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (original != null) tag.put("icfOriginal", NbtUtils.writeBlockState(original));
        if (controllerPos != null) tag.putLong("icfControllerPos", controllerPos.asLong());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("icfOriginal")) {
            original = NbtUtils.readBlockState(
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(),
                tag.getCompound("icfOriginal"));
        }
        if (tag.contains("icfControllerPos")) {
            controllerPos = BlockPos.of(tag.getLong("icfControllerPos"));
        }
    }
}
