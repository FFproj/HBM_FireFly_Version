package org.ffp.hbm1201machine.common.reactor.icf;

import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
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
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.IcfPressMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code TileEntityICFPress}: 8 slots, two 16,000 mB generic tanks. A pellet is made from two
 * different fuels, each either 1,000 mB of one of the seven ICF fluids or one ingot of one of the
 * six ICF materials. Fluid-identifier slots type the tanks; a muon capsule gives 16 muon pellets.
 */
public class IcfPressBlockEntity extends BlockEntity implements MenuProvider {

    public static final int TANK_CAPACITY = 16_000;
    public static final int FLUID_COST = 1_000;
    public static final int MAX_MUON = 16;

    public static final int SLOT_PELLET_EMPTY = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int SLOT_MUON = 2;
    public static final int SLOT_MUON_EMPTY = 3;
    public static final int SLOT_FUEL_A = 4;
    public static final int SLOT_FUEL_B = 5;
    public static final int SLOT_IDENTIFIER_A = 6;
    public static final int SLOT_IDENTIFIER_B = 7;

    private final HbmFluidTank first = new HbmFluidTank(null, TANK_CAPACITY, 2,
        HbmFluidTank.Mode.BOTH);
    private final HbmFluidTank second = new HbmFluidTank(null, TANK_CAPACITY, 2,
        HbmFluidTank.Mode.BOTH);
    private final IFluidHandler handler = FluidHandlers.both(first, second);
    private final LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> handler);
    private final ItemStackHandler inventory = new ItemStackHandler(8) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case SLOT_PELLET_EMPTY -> stack.getItem() == ModItems.ICF_PELLET_EMPTY.get();
                case SLOT_MUON -> stack.getItem() == ModItems.PARTICLE_MUON.get();
                case SLOT_FUEL_A, SLOT_FUEL_B -> itemFuel(stack) != null;
                case SLOT_IDENTIFIER_A, SLOT_IDENTIFIER_B ->
                    stack.getItem() instanceof FluidIdentifierItem;
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> inventory);

    private int muon;

    public IcfPressBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICF_PRESS.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        applyIdentifier(first, SLOT_IDENTIFIER_A);
        applyIdentifier(second, SLOT_IDENTIFIER_B);
        intakeMuon();
        press();
        if (level.getGameTime() % 20L == 0L) setChanged();
    }

    private void applyIdentifier(HbmFluidTank tank, int slot) {
        if (tank.getAmount() > 0) return;
        ItemStack identifier = inventory.getStackInSlot(slot);
        if (!(identifier.getItem() instanceof FluidIdentifierItem)) return;
        Fluid fluid = FluidIdentifierItem.selectedFluid(identifier);
        if (fluid != null) tank.setFluid(fluid);
    }

    private void intakeMuon() {
        if (muon > 0) return;
        ItemStack capsule = inventory.getStackInSlot(SLOT_MUON);
        if (capsule.getItem() != ModItems.PARTICLE_MUON.get()) return;
        ItemStack empty = inventory.getStackInSlot(SLOT_MUON_EMPTY);
        ItemStack product = new ItemStack(ModItems.PARTICLE_EMPTY.get());
        if (!empty.isEmpty() && (empty.getItem() != product.getItem()
            || empty.getCount() >= empty.getMaxStackSize())) {
            return;
        }
        capsule.shrink(1);
        inventory.setStackInSlot(SLOT_MUON, capsule.isEmpty() ? ItemStack.EMPTY : capsule);
        if (empty.isEmpty()) inventory.setStackInSlot(SLOT_MUON_EMPTY, product);
        else empty.grow(1);
        muon = MAX_MUON;
        setChanged();
    }

    private void press() {
        ItemStack emptyPellet = inventory.getStackInSlot(SLOT_PELLET_EMPTY);
        if (emptyPellet.getItem() != ModItems.ICF_PELLET_EMPTY.get()) return;
        // Old press refuses to run while the output slot is occupied.
        if (!inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) return;

        FuelChoice fuelA = getFuel(first, SLOT_FUEL_A);
        FuelChoice fuelB = getFuel(second, SLOT_FUEL_B);
        if (fuelA == null || fuelB == null || fuelA.fuel() == fuelB.fuel()) return;

        ItemStack pellet = IcfPelletItem.setup(new ItemStack(ModItems.ICF_PELLET.get()),
            fuelA.fuel(), fuelB.fuel(), muon > 0);
        inventory.setStackInSlot(SLOT_OUTPUT, pellet);
        if (muon > 0) muon--;

        emptyPellet.shrink(1);
        inventory.setStackInSlot(SLOT_PELLET_EMPTY,
            emptyPellet.isEmpty() ? ItemStack.EMPTY : emptyPellet);

        if (fuelA.fromFluid()) first.setAmount(first.getAmount() - FLUID_COST);
        else shrink(SLOT_FUEL_A);
        if (fuelB.fromFluid()) second.setAmount(second.getAmount() - FLUID_COST);
        else shrink(SLOT_FUEL_B);
        setChanged();
    }

    private void shrink(int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        stack.shrink(1);
        inventory.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
    }

    @Nullable
    private FuelChoice getFuel(HbmFluidTank tank, int itemSlot) {
        if (tank.getAmount() >= FLUID_COST) {
            IcfFuel fluidFuel = fluidFuel(tank.getFluid());
            if (fluidFuel != null) return new FuelChoice(fluidFuel, true);
        }
        IcfFuel itemFuel = itemFuel(inventory.getStackInSlot(itemSlot));
        return itemFuel == null ? null : new FuelChoice(itemFuel, false);
    }

    @Nullable
    private static IcfFuel fluidFuel(@Nullable Fluid fluid) {
        if (fluid == null) return null;
        if (same(fluid, "hydrogen")) return IcfFuel.HYDROGEN;
        if (same(fluid, "deuterium")) return IcfFuel.DEUTERIUM;
        if (same(fluid, "tritium")) return IcfFuel.TRITIUM;
        if (same(fluid, "helium3")) return IcfFuel.HELIUM3;
        if (same(fluid, "helium4")) return IcfFuel.HELIUM4;
        if (same(fluid, "oxygen")) return IcfFuel.OXYGEN;
        if (same(fluid, "chlorine")) return IcfFuel.CHLORINE;
        return null;
    }

    @Nullable
    private static IcfFuel itemFuel(@NotNull ItemStack stack) {
        if (stack.isEmpty()) return null;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !"hbm1201resource".equals(id.getNamespace())) return null;
        String path = id.getPath();
        if (path.equals("lithium") || path.equals("ingot_lithium")) return IcfFuel.LITHIUM;
        if (path.equals("ingot_beryllium")) return IcfFuel.BERYLLIUM;
        if (path.equals("ingot_boron")) return IcfFuel.BORON;
        if (path.equals("ingot_graphite")) return IcfFuel.CARBON;
        if (path.equals("ingot_sodium")) return IcfFuel.SODIUM;
        if (path.equals("ingot_calcium")) return IcfFuel.CALCIUM;
        return null;
    }

    private static boolean same(Fluid fluid, String name) {
        return FluidIds.isSame(fluid,
            FluidIds.byNameOrWaterWithNamespace(name, "hbm1201resource"));
    }

    private record FuelChoice(IcfFuel fuel, boolean fromFluid) {
    }

    public HbmFluidTank deuteriumTank() {
        return first;
    }

    public HbmFluidTank tritiumTank() {
        return second;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int muon() {
        return muon;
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
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("icfPressItems", inventory.serializeNBT());
        tag.putInt("icfPressMuon", muon);
        first.writeTo(tag, "icfDeuterium");
        second.writeTo(tag, "icfTritium");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("icfPressItems")) {
            inventory.deserializeNBT(tag.getCompound("icfPressItems"));
        }
        muon = tag.getInt("icfPressMuon");
        first.readFrom(tag, "icfDeuterium");
        second.readFrom(tag, "icfTritium");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.icf_press");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new IcfPressMenu(id, inventory, this);
    }
}
