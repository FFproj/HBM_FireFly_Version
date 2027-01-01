package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.network.nodes.FluidNet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Base for RBMK columns with one input and one output tank (boiler, cooler, heat exchanger).
 * Registers an untyped fluid topology node, exposes the composite handler on every face and
 * saves both tanks. The actual conversion is subclass-specific.
 */
public abstract class RbmkFluidColumnBlockEntity extends RbmkColumnBlockEntity
    implements FluidPortRoleProvider {

    protected final HbmFluidTank feed;
    protected final HbmFluidTank product;
    private final IFluidHandler handler;
    private final LazyOptional<IFluidHandler> fluidCapability;
    private boolean fluidNode;

    /**
     * Tanks are built by the subclass after {@code super()} so the constructor never contains
     * method calls before the block-entity super constructor (the dev verifier cannot handle
     * exception handlers on an uninitialised {@code this}).
     */
    protected RbmkFluidColumnBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        this.feed = createFeedTank();
        this.product = createProductTank();
        this.handler = FluidHandlers.both(feed, product);
        this.fluidCapability = LazyOptional.of(() -> handler);
    }

    protected abstract HbmFluidTank createFeedTank();

    protected abstract HbmFluidTank createProductTank();

    public HbmFluidTank feedTank() {
        return feed;
    }

    public HbmFluidTank productTank() {
        return product;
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
        // One adaptive port set: fill feed, drain product. The tank modes narrow each operation.
        return FluidPortRole.BOTH;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        feed.writeTo(tag, "rbmkFeed");
        product.writeTo(tag, "rbmkProduct");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        feed.readFrom(tag, "rbmkFeed");
        product.readFrom(tag, "rbmkProduct");
    }
}
