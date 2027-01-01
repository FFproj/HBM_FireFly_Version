package org.ffp.hbm1201machine.common.machine.behavior;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.List;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.menu.CyclotronMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Cyclotron, ported from old {@code TileEntityMachineCyclotron}: three parallel lanes of
 * particle-part + dust, one shared 690-tick progress, water cooling and an antimatter tank.
 *
 * <p>Slots: 0-2 particle parts, 3-5 dust in, 6-8 outputs, 9 battery, 10-11 upgrades (accepted,
 * not applied). Energy 100M FE, 1M FE/t; coolant 500 mB/t water -> spent steam; each lane adds
 * its recipe's AMAT (50 mB in the first pass).</p>
 */
public final class CyclotronBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_cyclotron";

    public static final int LANES = 3;
    public static final int SLOT_BATTERY = 9;
    public static final int SLOT_COUNT = 12;
    public static final int DURATION = 690;
    public static final int CONSUMPTION = 1_000_000;
    public static final int COOLANT_PER_TICK = 500;
    public static final int WATER_CAPACITY = 32_000;
    public static final int STEAM_CAPACITY = 32_000;
    public static final int AMAT_CAPACITY = 8_000;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot < 6;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < 3 ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final HbmFluidTank water = new HbmFluidTank(
        FluidIds.byNameOrWater("water"), WATER_CAPACITY, 0);
    private final HbmFluidTank steam = new HbmFluidTank(
        FluidIds.byName("hbm1201resource:spentsteam"), STEAM_CAPACITY, 0);
    private final HbmFluidTank amat = new HbmFluidTank(
        FluidIds.byName("hbm1201resource:amat"), AMAT_CAPACITY, 0);

    private final IFluidHandler fluids = new IFluidHandler() {
        @Override public int getTanks() { return 3; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return switch (tank) {
                case 0 -> water.getFluidStack();
                case 1 -> steam.getFluidStack();
                default -> amat.getFluidStack();
            };
        }
        @Override public int getTankCapacity(int tank) {
            return switch (tank) {
                case 0 -> WATER_CAPACITY;
                case 1 -> STEAM_CAPACITY;
                default -> AMAT_CAPACITY;
            };
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0;
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !water.isFluidValid(0, resource)) return 0;
            int accepted = Math.min(resource.getAmount(), water.getCapacity() - water.getAmount());
            if (action.execute() && accepted > 0) water.addInternal(accepted);
            return accepted;
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return FluidStack.EMPTY;
            if (resource.getFluid() == steam.getFluid()) return drainTank(steam, resource.getAmount(), action);
            if (resource.getFluid() == amat.getFluid()) return drainTank(amat, resource.getAmount(), action);
            return FluidStack.EMPTY;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack out = drainTank(steam, maxDrain, action);
            return out.isEmpty() ? drainTank(amat, maxDrain, action) : out;
        }
    };

    private int progress;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank water() {
        return water;
    }

    public HbmFluidTank steam() {
        return steam;
    }

    public HbmFluidTank amat() {
        return amat;
    }

    public int progress() {
        return progress;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        chargeFromBattery(be);
        if (!canProcess(be)) {
            progress = 0;
            return;
        }
        progress++;
        be.extractEnergyLong(CONSUMPTION);
        water.setAmount(water.getAmount() - COOLANT_PER_TICK);
        steam.setAmount(Math.min(STEAM_CAPACITY, steam.getAmount() + COOLANT_PER_TICK));
        if (progress >= DURATION) {
            process();
            progress = 0;
            be.setChanged();
        }
    }

    private boolean canProcess(MachineHost be) {
        if (be.getEnergyStoredLong() < CONSUMPTION) return false;
        if (water.getAmount() < COOLANT_PER_TICK) return false;
        if (steam.getAmount() + COOLANT_PER_TICK > STEAM_CAPACITY) return false;
        for (int lane = 0; lane < LANES; lane++) {
            Recipe recipe = recipe(inventory.getStackInSlot(lane),
                inventory.getStackInSlot(lane + 3));
            if (recipe != null && outputFits(lane, recipe.output())) return true;
        }
        return false;
    }

    private void process() {
        for (int lane = 0; lane < LANES; lane++) {
            ItemStack particle = inventory.getStackInSlot(lane);
            ItemStack dust = inventory.getStackInSlot(lane + 3);
            Recipe recipe = recipe(particle, dust);
            if (recipe == null || !outputFits(lane, recipe.output())) continue;
            particle.shrink(1);
            dust.shrink(1);
            ItemStack out = inventory.getStackInSlot(lane + 6);
            if (out.isEmpty()) inventory.setStackInSlot(lane + 6, recipe.output().copy());
            else out.grow(recipe.output().getCount());
            amat.setAmount(Math.min(AMAT_CAPACITY, amat.getAmount() + recipe.amat()));
        }
    }

    private boolean outputFits(int lane, ItemStack output) {
        ItemStack out = inventory.getStackInSlot(lane + 6);
        return out.isEmpty() || (ItemStack.isSameItemSameTags(out, output)
            && out.getCount() + output.getCount() <= out.getMaxStackSize());
    }

    private void chargeFromBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(SLOT_BATTERY);
        if (stack.isEmpty()) return;
        IEnergyStorage battery = stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (battery == null) return;
        long room = be.getMaxEnergyStoredLong() - be.getEnergyStoredLong();
        if (room <= 0) return;
        int moved = battery.extractEnergy((int) Math.min(room, 1_000_000L), false);
        if (moved > 0) be.receiveEnergyLong(moved);
    }

    /**
     * Old {@code CyclotronRecipes} (42 recipes): particle part + dust -> powder/ingot/nugget
     * with an AMAT (antimatter) amount. Dust inputs use the forge dust tags where the old
     * recipe used an ore dictionary stack; the rest match the item path directly.
     */
    private record Def(String particle, String inputTag, String inputItem, String output, int amat) {}

    private static final List<Def> RECIPE_DEFS = List.of(
        // LITHIUM (13)
        new Def("part_lithium", "dusts/lithium", null, "powder_beryllium", 50),
        new Def("part_lithium", "dusts/beryllium", null, "powder_boron", 50),
        new Def("part_lithium", "dusts/boron", null, "powder_coal", 50),
        new Def("part_lithium", "dusts/quartz", null, "powder_fire", 50),
        new Def("part_lithium", "dusts/phosphorus", null, "sulfur", 50),
        new Def("part_lithium", "dusts/iron", null, "powder_cobalt", 50),
        new Def("part_lithium", null, "powder_strontium", "powder_zirconium", 50),
        new Def("part_lithium", "dusts/gold", null, "ingot_mercury", 50),
        new Def("part_lithium", "dusts/polonium", null, "powder_astatine", 50),
        new Def("part_lithium", "dusts/lanthanium", null, "powder_cerium", 50),
        new Def("part_lithium", "dusts/actinium", null, "powder_thorium", 50),
        new Def("part_lithium", "dusts/uranium", null, "powder_neptunium", 50),
        new Def("part_lithium", "dusts/neptunium", null, "powder_plutonium", 50),
        // BERYLLIUM (7)
        new Def("part_beryllium", "dusts/lithium", null, "powder_boron", 25),
        new Def("part_beryllium", "dusts/quartz", null, "sulfur", 25),
        new Def("part_beryllium", "dusts/titanium", null, "powder_iron", 25),
        new Def("part_beryllium", "dusts/cobalt", null, "powder_copper", 25),
        new Def("part_beryllium", null, "powder_strontium", "powder_niobium", 25),
        new Def("part_beryllium", null, "powder_cerium", "powder_neodymium", 25),
        new Def("part_beryllium", "dusts/thorium", null, "powder_uranium", 25),
        // CARBON (8)
        new Def("part_carbon", "dusts/boron", null, "powder_aluminium", 10),
        new Def("part_carbon", "dusts/sulfur", null, "powder_titanium", 10),
        new Def("part_carbon", "dusts/titanium", null, "powder_cobalt", 10),
        new Def("part_carbon", null, "powder_caesium", "powder_lanthanium", 10),
        new Def("part_carbon", null, "powder_neodymium", "powder_gold", 10),
        new Def("part_carbon", null, "ingot_mercury", "powder_polonium", 10),
        new Def("part_carbon", "dusts/lead", null, "powder_ra226", 10),
        new Def("part_carbon", null, "powder_astatine", "powder_actinium", 10),
        // COPPER (10)
        new Def("part_copper", "dusts/beryllium", null, "powder_quartz", 15),
        new Def("part_copper", "dusts/coal", null, "powder_bromine", 15),
        new Def("part_copper", "dusts/titanium", null, "powder_strontium", 15),
        new Def("part_copper", "dusts/iron", null, "powder_niobium", 15),
        new Def("part_copper", null, "powder_bromine", "powder_iodine", 15),
        new Def("part_copper", null, "powder_strontium", "powder_neodymium", 15),
        new Def("part_copper", null, "powder_niobium", "powder_caesium", 15),
        new Def("part_copper", null, "powder_iodine", "powder_polonium", 15),
        new Def("part_copper", null, "powder_caesium", "powder_actinium", 15),
        new Def("part_copper", "dusts/gold", null, "powder_uranium", 15),
        // PLUTONIUM (4)
        new Def("part_plutonium", "dusts/phosphorus", null, "powder_tennessine", 100),
        new Def("part_plutonium", "dusts/plutonium", null, "powder_tennessine", 100),
        new Def("part_plutonium", null, "powder_tennessine", "powder_australium", 100),
        new Def("part_plutonium", null, "pellet_charged", "nugget_schrabidium", 1000)
    );

    private static @Nullable Recipe recipe(ItemStack particle, ItemStack dust) {
        if (particle.isEmpty() || dust.isEmpty()) return null;
        ResourceLocation pKey = ForgeRegistries.ITEMS.getKey(particle.getItem());
        ResourceLocation dKey = ForgeRegistries.ITEMS.getKey(dust.getItem());
        String pPath = pKey == null ? "" : pKey.getPath();
        String dPath = dKey == null ? "" : dKey.getPath();
        for (Def def : RECIPE_DEFS) {
            if (!def.particle().equals(pPath)) continue;
            boolean match = def.inputTag() != null
                ? dust.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                    new ResourceLocation("forge", def.inputTag())))
                : def.inputItem().equals(dPath);
            if (match) return recipe(def.output(), def.amat());
        }
        return null;
    }

    private static @Nullable Recipe recipe(String output, int amat) {
        Item item = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation("hbm1201resource", output));
        return item == null ? null : new Recipe(item, amat);
    }

    private record Recipe(Item item, int amat) {
        ItemStack output() {
            return new ItemStack(item);
        }
    }

    private static FluidStack drainTank(HbmFluidTank tank, int amount,
                                        IFluidHandler.FluidAction action) {
        int drained = Math.min(amount, tank.getAmount());
        if (drained <= 0) return FluidStack.EMPTY;
        FluidStack out = new FluidStack(tank.getFluid(), drained);
        if (action.execute()) tank.setAmount(tank.getAmount() - drained);
        return out;
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public @Nullable IFluidHandler fluidHandler() {
        return fluids;
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory,
                                            MachineHost be) {
        return new CyclotronMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("progress", progress);
        tag.putInt("water", water.getAmount());
        tag.putInt("steam", steam.getAmount());
        tag.putInt("amat", amat.getAmount());
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        progress = tag.getInt("progress");
        water.setAmount(tag.getInt("water"));
        steam.setAmount(tag.getInt("steam"));
        amat.setAmount(tag.getInt("amat"));
    }
}
