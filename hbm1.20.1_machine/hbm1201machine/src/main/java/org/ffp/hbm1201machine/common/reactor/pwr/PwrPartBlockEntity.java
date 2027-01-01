package org.ffp.hbm1201machine.common.reactor.pwr;

import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.common.network.nodes.FluidNet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Proxy block entity of one assembled PWR cell. Only the port variant exposes the controller's
 * item/fluid handlers and joins the fluid topology; interior cells are inert and merely restore
 * their original block when the reactor falls apart.
 */
public class PwrPartBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos corePos;
    private boolean fluidNode;
    private boolean restoring;

    public PwrPartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PWR_PART.get(), pos, state);
    }

    public PwrPartBlock.Variant variant() {
        return getBlockState().getValue(PwrPartBlock.VARIANT);
    }

    public void setCore(@Nullable BlockPos pos) {
        this.corePos = pos;
        setChanged();
        refreshFluidNode();
    }

    /** Kept as a separate method to avoid a self-referential generic return in the verifier. */
    @Nullable
    public PwrControllerBlockEntity controller() {
        if (level == null || corePos == null) return null;
        if (!(level.getBlockEntity(corePos) instanceof PwrControllerBlockEntity core)) return null;
        return core;
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % 20L != 0L) return;
        PwrControllerBlockEntity core = controller();
        if (core == null || !core.assembled()) {
            restoreSelf();
        }
    }

    private void restoreSelf() {
        if (level == null || restoring) return;
        restoring = true;
        level.setBlock(worldPosition, variant().state(), 3);
    }

    private void refreshFluidNode() {
        if (level == null || level.isClientSide) return;
        if (!(level instanceof ServerLevel)) return;
        boolean shouldRegister = variant() == PwrPartBlock.Variant.PORT;
        if (shouldRegister && !fluidNode) {
            FluidNet.register(level.dimension(), worldPosition, false, corePos, FluidPortRole.BOTH);
            fluidNode = true;
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide && fluidNode) {
            FluidNet.unregister(level.dimension(), worldPosition);
            fluidNode = false;
        }
        if (level != null && !level.isClientSide && !restoring) {
            boolean replaced = level.getBlockState(worldPosition).getBlock() != getBlockState().getBlock();
            if (replaced) {
                PwrControllerBlockEntity core = controller();
                if (core != null && core.assembled()) core.disassembleExcept(worldPosition);
            }
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (corePos != null) tag.putLong("pwrCore", corePos.asLong());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("pwrCore")) corePos = BlockPos.of(tag.getLong("pwrCore"));
        refreshFluidNode();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (variant() == PwrPartBlock.Variant.PORT) {
            PwrControllerBlockEntity core = controller();
            if (core != null && core.assembled()) {
                if (capability == ForgeCapabilities.ITEM_HANDLER) {
                    return core.itemCapability().cast();
                }
                if (capability == ForgeCapabilities.FLUID_HANDLER) {
                    return core.fluidCapability().cast();
                }
            }
        }
        return super.getCapability(capability, side);
    }
}
