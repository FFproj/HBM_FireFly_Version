package org.ffp.hbm1201machine.common.reactor.fusion;

import com.fireflytech.core.api.energy.SimpleEnergyStorage;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.network.nodes.FluidNet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.menu.FusionKlystronMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Old {@code TileEntityFusionKlystron}: target output per tick, paid in FE and air. */
public class FusionKlystronBlockEntity extends BlockEntity
    implements MenuProvider, FluidPortRoleProvider {

    public static final int AIR_CONSUMPTION = 2_500;
    public static final long MAX_POWER = 1_000_000_000L;
    public static final int TORUS_RANGE = 8;

    private final SimpleEnergyStorage energy =
        new SimpleEnergyStorage((int) MAX_POWER, (int) MAX_POWER, 0);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energy);
    private final HbmFluidTank air = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("air", "hbm1201resource"),
        AIR_CONSUMPTION * 60, 2, HbmFluidTank.Mode.INPUT);
    private final LazyOptional<IFluidHandler> airCapability = LazyOptional.of(() -> air);

    private long outputTarget = 1_000_000L;
    private long output;
    private boolean fluidNode;
    @Nullable
    private BlockPos torusPos;
    private int torusTimer;

    public FusionKlystronBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUSION_KLYSTRON.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;

        if (!fluidNode) {
            FluidNet.register(level.dimension(), worldPosition, false,
                worldPosition, FluidPortRole.INPUT);
            fluidNode = true;
        }

        boolean creative = creative();
        long target = creative ? Math.max(outputTarget, 1L) : outputTarget;
        long powerReq = target;
        int airReq = AIR_CONSUMPTION;
        output = 0L;

        boolean hasPower = energy.getEnergyStoredLong() >= powerReq;
        boolean hasAir = air.getAmount() >= airReq;
        if (creative) {
            hasPower = true;
            hasAir = true;
        }
        if (target > 0 && hasPower && hasAir) {
            if (!creative) {
                energy.consumeEnergyInternal(powerReq);
                air.setAmount(air.getAmount() - airReq);
            }
            output = target;
        }

        deliver();
        if (level.getGameTime() % 20L == 0L) setChanged();
    }

    private void deliver() {
        if (output <= 0L) return;
        if (--torusTimer <= 0) {
            torusTimer = 20;
            torusPos = findTorus();
        }
        if (torusPos == null) return;
        if (!(level.getBlockEntity(torusPos) instanceof FusionTorusBlockEntity torus)) {
            torusPos = null;
            return;
        }
        torus.addKlystronEnergy(output);
    }

    @Nullable
    private BlockPos findTorus() {
        if (!(level instanceof ServerLevel server)) return null;
        BlockPos min = worldPosition.offset(-TORUS_RANGE, -TORUS_RANGE, -TORUS_RANGE);
        BlockPos max = worldPosition.offset(TORUS_RANGE, TORUS_RANGE, TORUS_RANGE);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (server.getBlockEntity(pos) instanceof FusionTorusBlockEntity torus
                && torus.formed()) {
                return pos.immutable();
            }
        }
        return null;
    }

    public long outputTarget() {
        return outputTarget;
    }

    public void setOutputTarget(long value) {
        outputTarget = Math.max(0L, Math.min(MAX_POWER, value));
        setChanged();
    }

    public long energyStored() {
        return energy.getEnergyStoredLong();
    }

    public long output() {
        return output;
    }

    public HbmFluidTank airTank() {
        return air;
    }

    public boolean creative() {
        return getBlockState().getBlock() instanceof FusionKlystronBlock klystron
            && klystron.creative();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) return energyCapability.cast();
        if (capability == ForgeCapabilities.FLUID_HANDLER) return airCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
        airCapability.invalidate();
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
    public FluidPortRole fluidPortRole(@Nullable Direction side) {
        return FluidPortRole.INPUT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("klystronTarget", outputTarget);
        tag.putLong("klystronEnergy", energy.getEnergyStoredLong());
        air.writeTo(tag, "klystronAir");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        outputTarget = tag.contains("klystronTarget") ? tag.getLong("klystronTarget") : 1_000_000L;
        energy.addEnergyInternal(tag.getLong("klystronEnergy"));
        air.readFrom(tag, "klystronAir");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.fusion_klystron");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FusionKlystronMenu(id, inventory, this);
    }
}
