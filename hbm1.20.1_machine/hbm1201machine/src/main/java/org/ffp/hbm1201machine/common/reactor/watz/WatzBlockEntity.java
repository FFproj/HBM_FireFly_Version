package org.ffp.hbm1201machine.common.reactor.watz;

import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.menu.WatzMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code TileEntityWatz}: 24 pellet slots, flux/heat reaction, coolant and watz mud tanks.
 * This port keeps the pellet math and cooling; the 7x7x3 shell is validated by
 * {@code struct_watz_core} and only the bottom controller holds the inventory.
 */
public class WatzBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOTS = 24;
    public static final int TANK_CAPACITY = 64_000;
    public static final int COOLANT_HEAT = 300;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getItem() instanceof WatzPelletItem pellet && !pellet.depleted();
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> inventory);
    private final HbmFluidTank coolant = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("coolant", "hbm1201resource"),
        TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank hot = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("coolant_hot", "hbm1201resource"),
        TANK_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final HbmFluidTank watz = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("watz", "hbm1201resource"),
        TANK_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final IFluidHandler handler = FluidHandlers.of(List.of(coolant, hot, watz));
    private final LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> handler);

    private final List<WatzBlock.Variant> shellVariants = new ArrayList<>();
    private final List<BlockPos> shells = new ArrayList<>();
    private boolean formed;
    private boolean on;
    private double heat;
    private double fluxBase;
    private double fluxReaction;

    public WatzBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WATZ.get(), pos, state);
    }

    public boolean formed() {
        return formed;
    }

    public void form(List<BlockPos> shellPositions, List<WatzBlock.Variant> variants) {
        shells.clear();
        shells.addAll(shellPositions);
        shellVariants.clear();
        shellVariants.addAll(variants);
        formed = true;
        setChanged();
    }

    public void deform() {
        if (!formed) return;
        formed = false;
        for (int i = 0; i < shells.size(); i++) {
            if (level == null || !level.isLoaded(shells.get(i))) continue;
            WatzBlock.Variant variant = shellVariants.get(i);
            net.minecraft.world.level.block.Block block =
                org.ffp.hbm1201machine.common.init.ModBlocks.WATZ_ELEMENT.get();
            if (variant == WatzBlock.Variant.COOLER) {
                block = org.ffp.hbm1201machine.common.init.ModBlocks.WATZ_COOLER.get();
            } else if (variant == WatzBlock.Variant.END) {
                block = org.ffp.hbm1201machine.common.init.ModBlocks.WATZ_END.get();
            }
            level.setBlock(shells.get(i), block.defaultBlockState(), 3);
        }
        shells.clear();
        shellVariants.clear();
        setChanged();
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank coolantTank() {
        return coolant;
    }

    public HbmFluidTank hotTank() {
        return hot;
    }

    public HbmFluidTank watzTank() {
        return watz;
    }

    public boolean running() {
        return on;
    }

    public void setRunning(boolean value) {
        on = value;
        setChanged();
    }

    public double heat() {
        return heat;
    }

    public double flux() {
        return fluxBase + fluxReaction;
    }

    public void serverTick() {
        if (level == null || level.isClientSide || !formed) return;
        updateReaction();
        cool();
        if (level.getGameTime() % 20L == 0L) setChanged();
    }

    private void updateReaction() {
        if (!on) {
            fluxBase = 0.0D;
            fluxReaction = 0.0D;
            return;
        }
        List<ItemStack> pellets = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && stack.getItem() instanceof WatzPelletItem pellet
                && !pellet.depleted()) {
                pellets.add(stack);
            }
        }

        double base = 0.0D;
        for (ItemStack stack : pellets) {
            base += ((WatzPelletItem) stack.getItem()).type().passive();
        }
        double input = base + fluxReaction;
        double addedFlux = 0.0D;
        double addedHeat = 0.0D;

        for (ItemStack stack : pellets) {
            WatzPelletType type = ((WatzPelletItem) stack.getItem()).type();
            if (!type.burns()) continue;
            double burn = type.burn(input, heat);
            if (burn <= 0.0D) continue;
            WatzPelletItem.setStoredYield(stack, WatzPelletItem.storedYield(stack) - burn);
            addedFlux += burn;
            addedHeat += type.heatEmission() * burn;
            addWatz((int) Math.round(type.mudContent() * burn));
        }
        for (ItemStack stack : pellets) {
            WatzPelletType type = ((WatzPelletItem) stack.getItem()).type();
            if (!type.absorbs()) continue;
            double absorb = type.absorb(base + fluxReaction);
            addedHeat += absorb;
            WatzPelletItem.setStoredYield(stack, WatzPelletItem.storedYield(stack) - absorb);
            addWatz((int) Math.round(type.mudContent() * absorb));
        }

        heat += addedHeat;
        fluxBase = base;
        fluxReaction = addedFlux;
        depletePellets();
    }

    private void addWatz(int amount) {
        if (amount <= 0) return;
        if (watz.getFluid() == null) {
            watz.setFluid(FluidIds.byNameOrWaterWithNamespace("watz", "hbm1201resource"));
        }
        watz.setAmount(Math.min(watz.getCapacity(), watz.getAmount() + amount));
    }

    private void depletePellets() {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof WatzPelletItem pellet)
                || pellet.depleted()) {
                continue;
            }
            if (WatzPelletItem.storedYield(stack) > 0.0D) continue;
            var depleted = org.ffp.hbm1201machine.common.init.ModItems.WATZ_PELLETS_DEPLETED
                .get(pellet.type().id());
            if (depleted != null) {
                inventory.setStackInSlot(i, new ItemStack(depleted.get()));
            }
        }
    }

    private void cool() {
        if (heat <= 0.0D) return;
        int cycles = (int) Math.min(heat / COOLANT_HEAT,
            Math.min(coolant.getAmount(), hot.getCapacity() - hot.getAmount()));
        if (cycles <= 0) return;
        heat -= (double) COOLANT_HEAT * cycles;
        coolant.setAmount(coolant.getAmount() - cycles);
        hot.setAmount(hot.getAmount() + cycles);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) return itemCapability.cast();
        if (capability == ForgeCapabilities.FLUID_HANDLER) return fluidCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemCapability.invalidate();
        fluidCapability.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("watzFormed", formed);
        tag.putBoolean("watzOn", on);
        tag.putDouble("watzHeat", heat);
        tag.putDouble("watzFluxBase", fluxBase);
        tag.putDouble("watzFluxReaction", fluxReaction);
        tag.put("watzItems", inventory.serializeNBT());
        coolant.writeTo(tag, "watzCoolant");
        hot.writeTo(tag, "watzHot");
        watz.writeTo(tag, "watzMud");
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (int i = 0; i < shells.size(); i++) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", shells.get(i).asLong());
            entry.putString("variant", shellVariants.get(i).getSerializedName());
            list.add(entry);
        }
        tag.put("watzShells", list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        formed = tag.getBoolean("watzFormed");
        on = tag.getBoolean("watzOn");
        heat = tag.getDouble("watzHeat");
        fluxBase = tag.getDouble("watzFluxBase");
        fluxReaction = tag.getDouble("watzFluxReaction");
        if (tag.contains("watzItems")) inventory.deserializeNBT(tag.getCompound("watzItems"));
        coolant.readFrom(tag, "watzCoolant");
        hot.readFrom(tag, "watzHot");
        watz.readFrom(tag, "watzMud");
        shells.clear();
        shellVariants.clear();
        net.minecraft.nbt.ListTag list = tag.getList("watzShells",
            net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            shells.add(BlockPos.of(entry.getLong("pos")));
            shellVariants.add(WatzBlock.Variant.valueOf(entry.getString("variant")
                .toUpperCase(java.util.Locale.ROOT)));
        }
        if (shells.size() != shellVariants.size()) {
            shells.clear();
            shellVariants.clear();
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.watz");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new WatzMenu(id, inventory, this);
    }
}
