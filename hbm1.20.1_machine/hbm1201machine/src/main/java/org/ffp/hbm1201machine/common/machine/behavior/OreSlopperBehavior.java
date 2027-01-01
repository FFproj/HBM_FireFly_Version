package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.OreSlopperMenu;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.ffp.hbm1201resource.common.item.BedrockOreBaseItem;
import org.ffp.hbm1201resource.common.ore.BedrockOreData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bedrock ore slopper, ported from {@code TileEntityMachineOreSlopper} (分析/258 follow-up).
 *
 * <ul>
 *   <li>11 slots: 0 battery, 1 fluid identifier, 2 bedrock ore input, 3-8 output, 9-10 upgrades;</li>
 *   <li>16,000 mB water tank (input) and 16,000 mB slop tank (output);</li>
 *   <li>100,000 FE buffer; 200 + 100 * SPEED + 200 * EFFECT FE/t
 *       (old {@code consumptionBase=200});</li>
 *   <li>one operation every 600 - 150 * SPEED ticks consumes 1 {@code bedrock_ore} and
 *       1,000 mB water and produces 1,000 mB slop;</li>
 *   <li>the bedrock ore's {@code Material} type id selects the primary material, which is emitted
 *       as {@code fragment_<material>}; each EFFECT level adds 10% and fractions are accumulated
 *       per material until a whole fragment fits;</li>
 *   <li>the battery slot discharges at 10,000 FE/t (old {@code chargeTEFromItems}).</li>
 * </ul>
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (the base owns energy/progress/status). The old
 * loop reset progress when it could not run — no input, no water, tank full or no power — so
 * {@code resetProgressOnNoEnergy} is enabled. The old fluid identifier retyped the water tank;
 * a non-water type maps to no output, which is reproduced here.
 */
public final class OreSlopperBehavior extends ProcessingMachineBehavior {

    public static final String MACHINE = "machine_ore_slopper";

    public static final int SLOT_COUNT = 11;
    public static final int BATTERY_SLOT = 0;
    public static final int FLUID_ID_SLOT = 1;
    public static final int INPUT_SLOT = 2;
    public static final int OUTPUT_START = 3;
    public static final int OUTPUT_END = 9; // exclusive
    public static final int UPGRADE_A = 9;
    public static final int UPGRADE_B = 10;

    public static final int TANK_CAPACITY = 16_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 100_000L;
    public static final int CONSUMPTION_BASE = 200;
    public static final int PROCESS_TIME_BASE = 600;
    public static final int WATER_PER_OP = 1_000;
    public static final int SPEED_STEP = 150;
    public static final double EFFECT_BONUS = 0.1D;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case FLUID_ID_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                case INPUT_SLOT -> stack.is(ModItems.BEDROCK_ORE_BASE.get());
                case UPGRADE_A, UPGRADE_B -> stack.getItem() instanceof UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT || slot == FLUID_ID_SLOT ? 1 : 64;
        }
    };

    /** Old getAccessibleSlotsFromSide {2, 3..8}: input inserts, outputs extract, on every side. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_SLOT)
        .extractAllSides(OUTPUT_START, OUTPUT_START + 1, OUTPUT_START + 2,
            OUTPUT_START + 3, OUTPUT_START + 4, OUTPUT_START + 5)
        .build();

    private final HbmFluidTank water = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank slop = new HbmFluidTank(slopFluid(), TANK_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    /**
     * Accumulated base-ore quantities per bedrock type id (old {@code double[] ores}); EFFECT
     * bonuses add up across operations.
     */
    private final Map<String, Double> pending = new LinkedHashMap<>();

    private Fluid inputType = Fluids.WATER;
    private int usage = CONSUMPTION_BASE;
    private int effectLevel;

    public OreSlopperBehavior() {
        water.setFluid(Fluids.WATER);
        setDuration(PROCESS_TIME_BASE);
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank waterTank() { return water; }
    public HbmFluidTank slopTank() { return slop; }
    public int usage() { return usage; }
    public boolean isRunning() { return status() == MachineStatus.WORKING; }

    // --- ProcessingMachineBehavior hooks -----------------------------------------------------

    @Override
    protected int baseDuration(MachineHost host) {
        return PROCESS_TIME_BASE;
    }

    @Override
    protected double energyPerTick(MachineHost host) {
        return usage;
    }

    /** Old canSlop() failed without power and zeroed the progress in that tick. */
    @Override
    protected boolean resetProgressOnNoEnergy(MachineHost host) {
        return true;
    }

    /** Old tile entity never reacted to redstone. */
    @Override
    protected boolean redstonePaused(MachineHost host) {
        return false;
    }

    @Override
    protected MachineStatus missingInputStatus(MachineHost host) {
        if (water.getAmount() < WATER_PER_OP) return MachineStatus.NO_FLUID;
        return MachineStatus.NO_INPUT;
    }

    @Override
    protected boolean canProcess(MachineHost host) {
        int speed = upgradeLevel(UpgradeType.SPEED);
        effectLevel = upgradeLevel(UpgradeType.EFFECT);
        setDuration(PROCESS_TIME_BASE - SPEED_STEP * speed);
        usage = CONSUMPTION_BASE + (CONSUMPTION_BASE / 2) * speed + CONSUMPTION_BASE * effectLevel;

        Fluid stored = water.getFluid();
        if (!FluidIds.isSame(stored, Fluids.WATER)) return false;
        if (water.getAmount() < WATER_PER_OP) return false;
        if (slop.getAmount() + WATER_PER_OP > slop.getCapacity()) return false;

        ItemStack input = inventory.getStackInSlot(INPUT_SLOT);
        return !input.isEmpty() && input.is(ModItems.BEDROCK_ORE_BASE.get());
    }

    /** Old canSlop never checked output slot space: surplus accumulates in the internal array. */
    @Override
    protected boolean canOutput(MachineHost host) {
        return true;
    }

    @Override
    protected void finishProcess(MachineHost host) {
        ItemStack input = inventory.getStackInSlot(INPUT_SLOT);
        if (input.isEmpty() || !input.is(ModItems.BEDROCK_ORE_BASE.get())) return;
        double multiplier = 1.0D + effectLevel * EFFECT_BONUS;
        for (BedrockOreData.Type type : BedrockOreData.ALL) {
            double amount = BedrockOreBaseItem.getAmount(input, type);
            if (amount > 0D) pending.merge(type.id(), amount * multiplier, Double::sum);
        }
        input.shrink(1);
        inventory.setStackInSlot(INPUT_SLOT, input.isEmpty() ? ItemStack.EMPTY : input);
        water.setAmount(water.getAmount() - WATER_PER_OP);
        slop.setFluid(slopFluid());
        slop.addInternal(WATER_PER_OP);
    }

    @Override
    public void serverTick(MachineHost be) {
        if (be.getLevel() == null || be.getLevel().isClientSide) return;
        applyIdentifier();
        syncInputType();
        dischargeBattery(be);
        super.serverTick(be);
        if (flushOutputs()) be.setChanged();
    }

    // --- slot helpers ------------------------------------------------------------------------

    private int upgradeLevel(UpgradeType type) {
        return MachineUpgrades.level(inventory, new int[]{UPGRADE_A, UPGRADE_B}, type);
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY_SLOT);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY_SLOT, stack);
        }
    }

    /**
     * Old {@code tanks[0].setType(1, slots)}: a fluid identifier retypes the input tank and clears
     * its contents. Only water produces slop, so any other type simply stops the machine.
     */
    private void applyIdentifier() {
        if (!water.isEmpty()) return;
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID_SLOT);
        if (!(identifier.getItem() instanceof FluidIdentifierItem item)) return;
        if (!item.hasExplicitFluid(identifier)) return;
        Fluid selected = FluidIds.canonical(item.selected(identifier));
        if (selected == null || selected == inputType) return;
        inputType = selected;
        water.setAmount(0);
        water.setFluid(selected);
    }

    /** A generic tank unbinds its fluid when empty; keep it restricted to the configured type. */
    private void syncInputType() {
        if (water.getFluid() == null) water.setFluid(inputType);
    }

    @Nullable
    private ItemStack baseOre(String typeId) {
        BedrockOreData.Type type = BedrockOreData.byId(typeId);
        net.minecraftforge.registries.RegistryObject<Item> registered =
            ModItems.BEDROCK_ORE_ITEMS.get(
                BedrockOreData.gradedItemId(BedrockOreData.GRADES.get(0), type));
        if (registered == null) return null;
        return new ItemStack(registered.get());
    }

    /**
     * Moves whole accumulated BASE grade ores into slots 3-8 (existing matching stacks first,
     * then empty slots, like CE/old {@code TileEntityMachineOreSlopper}) and keeps fractions.
     */
    private boolean flushOutputs() {
        boolean changed = false;
        for (BedrockOreData.Type type : BedrockOreData.ALL) {
            double stored = pending.getOrDefault(type.id(), 0D);
            if (stored < 1D) continue;
            ItemStack template = baseOre(type.id());
            if (template == null) {
                pending.remove(type.id());
                changed = true;
                continue;
            }
            outer:
            while (stored >= 1D) {
                for (int slot = OUTPUT_START; slot < OUTPUT_END; slot++) {
                    ItemStack out = inventory.getStackInSlot(slot);
                    if (!out.isEmpty() && ItemStack.isSameItemSameTags(out, template)
                        && out.getCount() < out.getMaxStackSize()) {
                        out.grow(1);
                        inventory.setStackInSlot(slot, out);
                        stored -= 1D;
                        changed = true;
                        continue outer;
                    }
                }
                for (int slot = OUTPUT_START; slot < OUTPUT_END; slot++) {
                    if (inventory.getStackInSlot(slot).isEmpty()) {
                        ItemStack placed = template.copy();
                        placed.setCount(1);
                        inventory.setStackInSlot(slot, placed);
                        stored -= 1D;
                        changed = true;
                        continue outer;
                    }
                }
                break;
            }
            if (stored < 1.0E-9D) pending.remove(type.id());
            else pending.put(type.id(), stored);
        }
        return changed;
    }

    // --- fluid storage -----------------------------------------------------------------------

    @Override
    public IFluidHandler fluidHandler() {
        return tanks;
    }

    @Override
    public @Nullable Fluid fluidType() {
        Fluid stored = water.getFluid();
        if (stored != null) return stored;
        return inputType;
    }

    @Override
    public List<Fluid> fluidTypes() {
        List<Fluid> result = new ArrayList<>(2);
        Fluid from = water.getFluid();
        if (from == null) from = inputType;
        if (from != null) result.add(from);
        Fluid to = slop.getFluid();
        if (to != null && !result.contains(to)) result.add(to);
        return List.copyOf(result);
    }

    private List<HbmFluidTank> fluidTanks() {
        return List.of(water, slop);
    }

    /** Every port is a transceiver, like the old {@code IFluidStandardTransceiverMK2}. */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return PortFluids.roleOf(fluidTanks());
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override
    public @Nullable FluidSideMode fluidSideMode(Direction side) {
        return FluidSideMode.BOTH;
    }

    @Override
    public IFluidHandler fluidHandler(@Nullable Direction side) {
        return tanks;
    }

    @Nullable
    private static Fluid slopFluid() {
        Fluid fluid = ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", "slop"));
        if (fluid == null) return Fluids.WATER;
        return fluid;
    }

    /** Two-tank view: water fills, slop drains (per-tank modes enforce the direction). */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            if (tank == 0) return water.getFluidStack();
            return slop.getFluidStack();
        }

        @Override
        public int getTankCapacity(int tank) {
            return TANK_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            if (tank != 0) return false;
            return FluidIds.isSame(stack.getFluid(), water.getFluid());
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return water.fill(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return slop.drain(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return slop.drain(maxDrain, action);
        }

        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return MACHINE; }
    }

    // --- item handler / menu / persistence ---------------------------------------------------

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(@Nullable Direction side) {
        if (side == null) return inventory;
        return sided.forSide(side);
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new OreSlopperMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        water.writeTo(tag, "water");
        slop.writeTo(tag, "slop");
        tag.putString("input_type", FluidIds.nameOf(inputType));
        CompoundTag pendingTag = new CompoundTag();
        for (Map.Entry<String, Double> entry : pending.entrySet()) {
            pendingTag.putDouble(entry.getKey(), entry.getValue());
        }
        tag.put("pending", pendingTag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        water.readFrom(tag, "water");
        slop.readFrom(tag, "slop");
        inputType = Fluids.WATER;
        if (tag.contains("input_type")) {
            Fluid stored = FluidIds.byName(tag.getString("input_type"));
            if (stored != null) inputType = FluidIds.canonical(stored);
        }
        if (water.getFluid() == null) water.setFluid(inputType);
        if (slop.getFluid() == null) slop.setFluid(slopFluid());
        pending.clear();
        if (tag.contains("pending")) {
            CompoundTag pendingTag = tag.getCompound("pending");
            for (String key : pendingTag.getAllKeys()) {
                double amount = pendingTag.getDouble(key);
                if (amount > 0) pending.put(key, amount);
            }
        }
        if (tag.contains("processing")) super.load(tag, be);
    }
}
