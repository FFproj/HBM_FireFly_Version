package org.ffp.hbm1201machine.common.reactor.icf;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Old port proxy: exposes the controller's FE buffer through the port. Cables push into the port;
 * the wrapper forwards each call to the controller found by flood-filling the laser array.
 */
public class IcfLaserPortBlockEntity extends BlockEntity {

    private static final int MAX_SEARCH = 1024;

    @Nullable
    private BlockPos controllerPos;

    private final IEnergyStorage energyView = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            IcfControllerBlockEntity controller = findController();
            if (controller == null || amount <= 0) return 0;
            return (int) Math.min(Integer.MAX_VALUE, controller.receiveInternal(amount));
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            IcfControllerBlockEntity controller = findController();
            return controller == null ? 0
                : (int) Math.min(Integer.MAX_VALUE, controller.energyStored());
        }

        @Override
        public int getMaxEnergyStored() {
            IcfControllerBlockEntity controller = findController();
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

    public IcfLaserPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICF_LASER_PORT.get(), pos, state);
    }

    @Nullable
    private IcfControllerBlockEntity findController() {
        if (level == null) return null;
        if (controllerPos != null
            && level.getBlockEntity(controllerPos) instanceof IcfControllerBlockEntity cached) {
            return cached;
        }
        controllerPos = null;
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(worldPosition);
        while (!queue.isEmpty() && visited.size() < MAX_SEARCH) {
            BlockPos pos = queue.poll();
            if (!visited.add(pos)) continue;
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (!level.isLoaded(next)) continue;
                if (level.getBlockEntity(next) instanceof IcfControllerBlockEntity controller) {
                    controllerPos = next.immutable();
                    return controller;
                }
                if (isArrayBlock(level.getBlockState(next).getBlock())) queue.add(next);
            }
        }
        return null;
    }

    private static boolean isArrayBlock(Block block) {
        return block == ModBlocks.ICF_LASER_COMPONENT.get()
            || block == ModBlocks.ICF_LASER_PORT.get()
            || block == ModBlocks.ICF_LASER_CELL.get()
            || block == ModBlocks.ICF_LASER_EMITTER.get()
            || block == ModBlocks.ICF_LASER_CAPACITOR.get()
            || block == ModBlocks.ICF_LASER_TURBO.get();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) return energyCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
    }
}
