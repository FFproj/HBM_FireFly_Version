package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.common.network.nodes.FluidNet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code rbmk_loader}: an external fluid connection point for an adjacent RBMK boiler,
 * cooler, heat exchanger or outgasser. The port's own tanks are relayed here, so pipes can reach
 * the column from a different face without adding a second tank.
 */
public class RbmkLoaderBlockEntity extends BlockEntity
    implements FluidPortRoleProvider {

    private final LazyOptional<IFluidHandler> fluidCapability =
        LazyOptional.of(RelayHandler::new);
    private boolean fluidNode;

    public RbmkLoaderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RBMK_LOADER.get(), pos, state);
    }

    @Nullable
    public RbmkFluidColumnBlockEntity target() {
        if (level == null) return null;
        for (Direction direction : Direction.values()) {
            BlockEntity be = level.getBlockEntity(worldPosition.relative(direction));
            if (be instanceof RbmkFluidColumnBlockEntity column) return column;
        }
        return null;
    }

    private final class RelayHandler implements IFluidHandler {

        private @Nullable IFluidHandler delegate() {
            RbmkFluidColumnBlockEntity column = target();
            if (column == null) return null;
            return FluidHandlers.both(column.feedTank(), column.productTank());
        }

        @Override
        public int getTanks() {
            IFluidHandler handler = delegate();
            return handler == null ? 0 : handler.getTanks();
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            IFluidHandler handler = delegate();
            return handler == null ? FluidStack.EMPTY : handler.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            IFluidHandler handler = delegate();
            return handler == null ? 0 : handler.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            IFluidHandler handler = delegate();
            return handler != null && handler.isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            IFluidHandler handler = delegate();
            return handler == null ? 0 : handler.fill(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            IFluidHandler handler = delegate();
            return handler == null ? FluidStack.EMPTY : handler.drain(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            IFluidHandler handler = delegate();
            return handler == null ? FluidStack.EMPTY : handler.drain(maxDrain, action);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            FluidNet.register(serverLevel.dimension(), worldPosition, false);
            fluidNode = true;
        }
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel serverLevel && fluidNode) {
            FluidNet.unregister(serverLevel.dimension(), worldPosition);
            fluidNode = false;
        }
        super.setRemoved();
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidCapability.invalidate();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) {
            return fluidCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public FluidPortRole fluidPortRole(@Nullable Direction side) {
        return FluidPortRole.BOTH;
    }
}
