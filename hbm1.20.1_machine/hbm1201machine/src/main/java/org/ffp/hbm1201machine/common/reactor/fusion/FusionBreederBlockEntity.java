package org.ffp.hbm1201machine.common.reactor.fusion;

import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.FusionBreederMenu;
import org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserRecipes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/** Old {@code TileEntityFusionBreeder}: 10,000 flux per operation. */
public class FusionBreederBlockEntity extends BlockEntity
    implements MenuProvider, IFusionReceiver, FluidPortRoleProvider {

    public static final int SLOT_IDENTIFIER = 0;
    public static final int SLOT_INPUT = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int TANK_CAPACITY = 8_000;
    public static final double CAPACITY = 10_000.0D;

    private record FluidRecipe(String input, int inputAmount, String output, int outputAmount) {
    }

    private static final Map<String, FluidRecipe> FLUID_RECIPES = new LinkedHashMap<>();

    static {
        FLUID_RECIPES.put("gas", new FluidRecipe("gas", 1_000, "syngas", 1_000));
        FLUID_RECIPES.put("lightoil", new FluidRecipe("lightoil", 1_000, "reformgas", 1_000));
        FLUID_RECIPES.put("lightoil_crack",
            new FluidRecipe("lightoil_crack", 1_000, "reformgas", 1_000));
    }

    private final HbmFluidTank input = new HbmFluidTank(null, TANK_CAPACITY, 2,
        HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank output = new HbmFluidTank(null, TANK_CAPACITY, 2,
        HbmFluidTank.Mode.OUTPUT);
    private final IFluidHandler handler = FluidHandlers.both(input, output);
    private final LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> handler);
    private final ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == SLOT_IDENTIFIER) return stack.getItem() instanceof FluidIdentifierItem;
            return slot == SLOT_INPUT;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> inventory);
    private double progress;
    private long lastPower;

    public FusionBreederBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUSION_BREEDER.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        applyIdentifier();
        if (level.getGameTime() % 20L == 0L) setChanged();
        lastPower = 0L;
    }

    private void applyIdentifier() {
        if (input.getAmount() > 0) return;
        ItemStack identifier = inventory.getStackInSlot(SLOT_IDENTIFIER);
        if (identifier.isEmpty() || !(identifier.getItem() instanceof FluidIdentifierItem item)) {
            return;
        }
        Fluid fluid = FluidIdentifierItem.selectedFluid(identifier);
        if (fluid != null) input.setFluid(fluid);
    }

    @Override
    public void receiveFusionPower(long power, double neutronFlux, float r, float g, float b) {
        if (level == null || level.isClientSide) return;
        lastPower = power;
        if (neutronFlux <= 0.0D) return;
        progress += neutronFlux;
        while (progress >= CAPACITY) {
            progress -= CAPACITY;
            if (!process()) break;
        }
        setChanged();
    }

    private boolean process() {
        ItemStack stack = inventory.getStackInSlot(SLOT_INPUT);
        if (!stack.isEmpty()) {
            RbmkOutgasserRecipes.Recipe recipe = RbmkOutgasserRecipes.find(stack);
            if (recipe != null) {
                return processSolid(recipe);
            }
        }
        return processFluid();
    }

    private boolean processSolid(RbmkOutgasserRecipes.Recipe recipe) {
        ItemStack out = recipe.output();
        ItemStack current = inventory.getStackInSlot(SLOT_OUTPUT);
        if (out != null) {
            if (!current.isEmpty() && (!ItemStack.isSameItemSameTags(current, out)
                || current.getCount() + out.getCount() > current.getMaxStackSize())) {
                return false;
            }
        }
        int tritium = recipe.tritium();
        if (tritium > 0) {
            Fluid tritiumFluid = FluidIds.byNameOrWaterWithNamespace("tritium",
                "hbm1201resource");
            if (output.getAmount() > 0 && output.getFluid() != tritiumFluid) return false;
            if (output.getAmount() + tritium > output.getCapacity()) return false;
            output.setFluid(tritiumFluid);
            output.setAmount(output.getAmount() + tritium);
        }
        ItemStack inputStack = inventory.getStackInSlot(SLOT_INPUT);
        inputStack.shrink(1);
        inventory.setStackInSlot(SLOT_INPUT, inputStack.isEmpty() ? ItemStack.EMPTY : inputStack);
        if (out != null) {
            if (current.isEmpty()) inventory.setStackInSlot(SLOT_OUTPUT, out.copy());
            else {
                current.grow(out.getCount());
                inventory.setStackInSlot(SLOT_OUTPUT, current);
            }
        }
        return true;
    }

    private boolean processFluid() {
        Fluid fluid = input.getFluid();
        if (fluid == null || input.getAmount() <= 0) return false;
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        if (key == null) return false;
        FluidRecipe recipe = FLUID_RECIPES.get(key.getPath());
        if (recipe == null || input.getAmount() < recipe.inputAmount()) return false;
        Fluid out = FluidIds.byNameOrWaterWithNamespace(recipe.output(), "hbm1201resource");
        if (output.getAmount() > 0 && output.getFluid() != out) return false;
        if (output.getAmount() + recipe.outputAmount() > output.getCapacity()) return false;
        input.setAmount(input.getAmount() - recipe.inputAmount());
        output.setFluid(out);
        output.setAmount(output.getAmount() + recipe.outputAmount());
        return true;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank inputTank() {
        return input;
    }

    public HbmFluidTank outputTank() {
        return output;
    }

    public double progress() {
        return progress;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) return fluidCapability.cast();
        if (capability == ForgeCapabilities.ITEM_HANDLER) return itemCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidCapability.invalidate();
        itemCapability.invalidate();
    }

    @Override
    public FluidPortRole fluidPortRole(@Nullable Direction side) {
        return FluidPortRole.BOTH;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        input.writeTo(tag, "breederInput");
        output.writeTo(tag, "breederOutput");
        tag.put("breederItems", inventory.serializeNBT());
        tag.putDouble("breederProgress", progress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        input.readFrom(tag, "breederInput");
        output.readFrom(tag, "breederOutput");
        if (tag.contains("breederItems")) {
            inventory.deserializeNBT(tag.getCompound("breederItems"));
        }
        progress = tag.getDouble("breederProgress");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.fusion_breeder");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FusionBreederMenu(id, inventory, this);
    }
}
