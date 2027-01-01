package org.ffp.hbm1201machine.common.reactor.fusion;

import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.common.network.nodes.FluidNet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Shell cell of a formed fusion torus: proxies the controller's fluid handler and topology. */
public class FusionShellBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos corePos;
    private boolean fluidNode;

    public FusionShellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUSION_SHELL.get(), pos, state);
    }

    public void setCore(BlockPos core) {
        corePos = core;
        setChanged();
        refreshNode();
    }

    @Nullable
    public FusionTorusBlockEntity controller() {
        if (level == null || corePos == null) return null;
        if (!(level.getBlockEntity(corePos) instanceof FusionTorusBlockEntity torus)) return null;
        return torus;
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % 20L != 0L) return;
        FusionTorusBlockEntity torus = controller();
        if (torus == null || !torus.formed()) {
            // The controller is gone; put the original component block back.
            FusionComponentBlock.Variant variant =
                getBlockState().getValue(FusionTorusBlock.VARIANT);
            net.minecraft.world.level.block.Block block =
                org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_COMPONENT.get();
            level.setBlock(worldPosition, block.defaultBlockState()
                .setValue(FusionComponentBlock.VARIANT, variant), 3);
        }
    }

    private void refreshNode() {
        if (level == null || level.isClientSide || corePos == null) return;
        if (!fluidNode) {
            FluidNet.register(level.dimension(), worldPosition, false, corePos,
                FluidPortRole.BOTH);
            fluidNode = true;
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide && fluidNode) {
            FluidNet.unregister(level.dimension(), worldPosition);
            fluidNode = false;
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (corePos != null) tag.putLong("fusionCore", corePos.asLong());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("fusionCore")) corePos = BlockPos.of(tag.getLong("fusionCore"));
        refreshNode();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        FusionTorusBlockEntity torus = controller();
        if (torus != null && torus.formed()) {
            if (capability == ForgeCapabilities.FLUID_HANDLER) {
                return torus.fluidCapability().cast();
            }
            if (capability == ForgeCapabilities.ITEM_HANDLER) {
                return torus.itemCapability().cast();
            }
        }
        return super.getCapability(capability, side);
    }
}
