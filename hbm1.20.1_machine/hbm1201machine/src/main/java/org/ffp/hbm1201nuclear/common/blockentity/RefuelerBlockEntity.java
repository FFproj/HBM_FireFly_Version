package org.ffp.hbm1201nuclear.common.blockentity;

import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;
import org.ffp.hbm1201nuclear.common.item.JetpackItem;
import org.jetbrains.annotations.NotNull;

/**
 * Old {@code TileEntityRefueler}: a 4,000 mB fluid tank that transfers fluid into the jetpacks
 * of players standing on the block. The old {@code IFillableItem} interface is replaced by
 * {@link JetpackItem}'s own fuel store.
 */
public class RefuelerBlockEntity extends BlockEntity {

    public static final int TANK_CAPACITY = 4_000;

    private final HbmFluidTank tank = new HbmFluidTank(TANK_CAPACITY, 2);
    private final IFluidHandler handler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int tankIndex) {
            return tank.getFluidStack();
        }

        @Override
        public int getTankCapacity(int tankIndex) {
            return tank.getCapacity();
        }

        @Override
        public boolean isFluidValid(int tankIndex, @NotNull FluidStack stack) {
            return tank.isFluidValid(0, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank.fillInternal(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return tank.drainInternal(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return tank.drainInternal(maxDrain, action);
        }
    };
    private final LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> handler);

    public RefuelerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REFUELER.get(), pos, state);
    }

    public HbmFluidTank tank() {
        return tank;
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return fluidCapability.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidCapability.invalidate();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RefuelerBlockEntity be) {
        if (level.isClientSide) return;
        if (be.tank.getAmount() <= 0) return;
        AABB box = new AABB(
            pos.getX() - 0.25D, pos.getY(), pos.getZ() - 0.25D,
            pos.getX() + 1.25D, pos.getY() + 1.5D, pos.getZ() + 1.25D);
        for (Player player : level.getEntitiesOfClass(Player.class, box)) {
            be.refuelInventory(player);
        }
    }

    private void refuelInventory(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            refuelItem(stack);
        }
        for (ItemStack stack : player.getInventory().armor) {
            refuelItem(stack);
        }
        for (ItemStack stack : player.getInventory().offhand) {
            refuelItem(stack);
        }
    }

    /** Transfers one fill step into the jetpack; returns the fluid consumed. */
    public int refuelItem(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof JetpackItem jetpack)) return 0;
        int space = jetpack.maxFuel() - jetpack.getFuel(stack);
        if (space <= 0) return 0;
        FluidStack contents = tank.getFluidStack();
        if (contents.isEmpty() || !jetpack.accepts(contents.getFluid())) return 0;
        int amount = Math.min(jetpack.fillRate(), Math.min(space, tank.getAmount()));
        if (amount <= 0) return 0;
        tank.setAmount(tank.getAmount() - amount);
        jetpack.setFuel(stack, jetpack.getFuel(stack) + amount);
        setChanged();
        return amount;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tank.writeTo(tag, "tank");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        tank.readFrom(tag, "tank");
    }
}
