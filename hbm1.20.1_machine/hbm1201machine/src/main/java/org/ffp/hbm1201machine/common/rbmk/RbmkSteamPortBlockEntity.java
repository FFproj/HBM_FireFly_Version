package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.rbmk.RbmkReaSimBoiler;
import com.fireflytech.core.api.rbmk.RbmkRules;
import com.fireflytech.core.common.network.nodes.FluidNet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Single 32,000 mB tank for {@link RbmkSteamPortBlock}. The inlet only receives water; the outlet
 * only stores superheated steam. Both move fluid to/from the four horizontal RBMK columns while
 * the ReaSim boiler dial is enabled, matching the old block entity update order.
 */
public class RbmkSteamPortBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity
    implements FluidPortRoleProvider {

    public static final int CAPACITY = 32_000;

    private final boolean inlet;
    private final HbmFluidTank tank;
    private final LazyOptional<IFluidHandler> fluidCapability;
    private boolean fluidNode;

    public RbmkSteamPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RBMK_STEAM_PORT.get(), pos, state);
        this.inlet = state.getBlock() instanceof RbmkSteamPortBlock port && port.inlet();
        if (inlet) {
            this.tank = new HbmFluidTank(Fluids.WATER, CAPACITY, 2, HbmFluidTank.Mode.INPUT);
        } else {
            this.tank = new HbmFluidTank(RbmkFluids.of("superhotsteam"), CAPACITY, 3,
                HbmFluidTank.Mode.OUTPUT);
        }
        this.fluidCapability = LazyOptional.of(() -> tank);
    }

    public HbmFluidTank tank() {
        return tank;
    }

    public boolean inlet() {
        return inlet;
    }

    public static void tick(RbmkSteamPortBlockEntity port) {
        if (port.level == null || port.level.isClientSide) return;
        if (!RbmkRules.get(port.level).reasimBoilers()) return;

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos otherPos = port.worldPosition.offset(
                direction.getStepX(), 0, direction.getStepZ());
            if (!(port.level.getBlockEntity(otherPos) instanceof RbmkColumnBlockEntity column)) {
                continue;
            }
            if (port.inlet) {
                int space = RbmkReaSimBoiler.MAX_WATER - column.reasimWater();
                int moved = Math.min(space, port.tank.getAmount());
                if (moved <= 0) continue;
                column.setReasimWater(column.reasimWater() + moved);
                port.tank.setAmount(port.tank.getAmount() - moved);
            } else {
                int space = port.tank.getCapacity() - port.tank.getAmount();
                int moved = Math.min(space, column.reasimSteam());
                if (moved <= 0) continue;
                column.setReasimSteam(column.reasimSteam() - moved);
                port.tank.addInternal(moved);
            }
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
        return inlet ? FluidPortRole.INPUT : FluidPortRole.OUTPUT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tank.writeTo(tag, "rbmkTank");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        tank.readFrom(tag, "rbmkTank");
    }
}
