package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.rbmk.RbmkFlux;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkTickContext;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.menu.RbmkOutgasserMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityRBMKOutgasser}: consumes incoming flux to irradiate one input item and
 * produce a solid result and/or tritium. 10,000 flux per operation.
 */
public class RbmkOutgasserBlockEntity extends RbmkColumnBlockEntity
    implements FluidPortRoleProvider, MenuProvider {

    public static final int DURATION = 10_000;
    public static final int GAS_CAPACITY = 64_000;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot == 0 && RbmkOutgasserRecipes.find(stack) != null;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? 64 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final HbmFluidTank gas = new HbmFluidTank(RbmkFluids.of("tritium"),
        GAS_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final IFluidHandler fluidHandler = FluidHandlers.both(null, gas);
    private final LazyOptional<IFluidHandler> fluidCapability =
        LazyOptional.of(() -> fluidHandler);
    private boolean fluidNode;
    private double progress;

    public RbmkOutgasserBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank gasTank() {
        return gas;
    }

    public double progress() {
        return progress;
    }

    public void dropContents() {
        if (level == null) return;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.extractItem(slot, inventory.getSlotLimit(slot), false);
            if (!stack.isEmpty()) Block.popResource(level, worldPosition, stack);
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
        if (capability == ForgeCapabilities.FLUID_HANDLER) return fluidCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public FluidPortRole fluidPortRole(@Nullable Direction side) {
        return FluidPortRole.OUTPUT;
    }

    @Override
    public boolean canReceiveFluxNow() {
        return canProcess();
    }

    @Override
    public void onReactorTick(RbmkReactorView view, RbmkTickContext context) {
        super.onReactorTick(view, context);
        if (level == null || level.isClientSide) return;
        if (!canProcess()) {
            progress = 0.0D;
            return;
        }
        // Old TileEntityRBMKOutgasser#receiveFlux: slow neutrons are fully effective, fast
        // neutrons only 20% (1 - fastRatio * 0.8), then the dial speed modifier applies.
        RbmkFlux received = receivedFlux();
        double efficiency = Math.max(0.0D,
            Math.min(1.0D, 1.0D - received.fastRatio() * 0.8D));
        progress += received.quantity() * efficiency * context.rules().outgasserSpeed();
        if (progress >= DURATION) process();
    }

    private boolean canProcess() {
        RbmkOutgasserRecipes.Recipe recipe =
            RbmkOutgasserRecipes.find(inventory.getStackInSlot(0));
        if (recipe == null) return false;
        if (recipe.tritium() > 0
            && gas.getCapacity() - gas.getAmount() < recipe.tritium()) {
            return false;
        }
        ItemStack output = recipe.output();
        if (output == null || output.isEmpty()) return true;
        ItemStack existing = inventory.getStackInSlot(1);
        if (existing.isEmpty()) return true;
        return ItemStack.isSameItemSameTags(existing, output)
            && existing.getCount() + output.getCount() <= existing.getMaxStackSize();
    }

    private void process() {
        RbmkOutgasserRecipes.Recipe recipe =
            RbmkOutgasserRecipes.find(inventory.getStackInSlot(0));
        if (recipe == null) return;
        inventory.extractItem(0, 1, false);
        if (recipe.tritium() > 0) gas.addInternal(recipe.tritium());
        ItemStack output = recipe.output();
        if (output != null && !output.isEmpty()) {
            ItemStack existing = inventory.getStackInSlot(1);
            if (existing.isEmpty()) {
                inventory.setStackInSlot(1, output.copy());
            } else {
                existing.grow(output.getCount());
            }
        }
        progress = 0.0D;
        setChanged();
        syncNow();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("rbmkOutgasserItems", inventory.serializeNBT());
        tag.putDouble("rbmkOutgasserProgress", progress);
        gas.writeTo(tag, "rbmkOutgasserGas");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("rbmkOutgasserItems")) {
            inventory.deserializeNBT(tag.getCompound("rbmkOutgasserItems"));
        }
        progress = tag.getDouble("rbmkOutgasserProgress");
        gas.readFrom(tag, "rbmkOutgasserGas");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_outgasser");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new RbmkOutgasserMenu(id, playerInventory, this);
    }
}
