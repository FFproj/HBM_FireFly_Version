package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.recipe.ModuleSelection;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.ChemicalPlantBehavior;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ContainerMachineChemicalPlant}: battery, blueprint (reserved), two upgrades, three
 * item inputs and three item outputs. The old fluid-container slots (10-21) are not wired yet;
 * fluids are fed through the machine's tanks/ports.
 */
public class ChemicalPlantMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = 10;
    public static final int BUTTON_CYCLE_RECIPE = 0;

    private static final int TANK_COUNT = 3;

    private final MachineBlockEntity be;
    @Nullable private final ChemicalPlantBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    /** Per tank: [0] amount (long), [1] fluid id. */
    private final MenuDataBuilder.Handle[][] inputs =
        new MenuDataBuilder.Handle[TANK_COUNT][2];
    private final MenuDataBuilder.Handle[][] outputs =
        new MenuDataBuilder.Handle[TANK_COUNT][2];
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle duration;
    private final MenuDataBuilder.Handle usage;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle recipeIndex;
    private final MenuDataBuilder.Handle recipeCount;
    @Nullable private RecipeCatalog catalog;
    private List<ModuleSelection> selections = List.of();

    public ChemicalPlantMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ChemicalPlantMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.CHEMICAL_PLANT.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ChemicalPlantBehavior plant ? plant : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(ChemicalPlantBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        for (int t = 0; t < TANK_COUNT; t++) {
            final int tank = t;
            this.inputs[t][0] = builder.longValue(
                () -> behavior == null ? 0L : behavior.inputTank(tank).getAmount());
            this.inputs[t][1] = builder.intValue(() -> behavior == null ? -1
                : fluidId(behavior.inputTank(tank).getFluid()));
            this.outputs[t][0] = builder.longValue(
                () -> behavior == null ? 0L : behavior.outputTank(tank).getAmount());
            this.outputs[t][1] = builder.intValue(() -> behavior == null ? -1
                : fluidId(behavior.outputTank(tank).getFluid()));
        }
        this.progress = builder.longValue(() -> behavior == null ? 0L
            : (long) Math.round(behavior.progress()));
        this.duration = builder.intValue(() -> behavior == null ? 0 : behavior.duration());
        this.usage = builder.longValue(() -> behavior == null ? 0L : behavior.usage());
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.recipeIndex = builder.intValue(
            () -> behavior == null ? 0 : behavior.recipeIndex());
        this.recipeCount = builder.intValue(
            () -> behavior == null ? 0 : behavior.recipeCount());
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerMachineChemicalPlant coordinates (gui_chemplant.png).
        addSlot(new SlotItemHandler(machineInventory, ChemicalPlantBehavior.BATTERY_SLOT, 152, 81));
        addSlot(new SlotItemHandler(machineInventory, ChemicalPlantBehavior.BLUEPRINT_SLOT, 35, 126));
        addSlot(new SlotItemHandler(machineInventory, ChemicalPlantBehavior.UPGRADE_A, 152, 108));
        addSlot(new SlotItemHandler(machineInventory, ChemicalPlantBehavior.UPGRADE_B, 152, 126));
        for (int i = 0; i < 3; i++) {
            addSlot(new SlotItemHandler(machineInventory, ChemicalPlantBehavior.ITEM_IN + i,
                8 + i * 18, 99));
            addSlot(new SlotItemHandler(machineInventory, ChemicalPlantBehavior.ITEM_OUT + i,
                80 + i * 18, 99));
        }
        // Fluid-container holes of the old sheet: slots 10..21 stay disabled by the behavior
        // (the port moves fluids through the network), but the visual layout matches the old GUI.
        for (int i = 0; i < 3; i++) {
            addSlot(new SlotItemHandler(machineInventory, 10 + i, 8 + i * 18, 54));
            addSlot(new SlotItemHandler(machineInventory, 13 + i, 8 + i * 18, 72));
            addSlot(new SlotItemHandler(machineInventory, 16 + i, 80 + i * 18, 54));
            addSlot(new SlotItemHandler(machineInventory, 19 + i, 80 + i * 18, 72));
        }
        addPlayerInventory(inventory, 174);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null || id != BUTTON_CYCLE_RECIPE) return false;
        behavior.cycleRecipe();
        return true;
    }

    // --- W1.2 recipe catalog sync ---

    public RecipeCatalog buildCatalog() {
        return behavior == null ? new RecipeCatalog(0, List.of()) : behavior.catalog(be.getLevel());
    }

    public ModuleSelection selection() {
        if (!selections.isEmpty()) return selections.get(0);
        return behavior == null
            ? new ModuleSelection(0, RecipeSelectionMode.FIRST_MATCH, null)
            : behavior.selection();
    }

    public boolean selectRecipe(@Nullable ResourceLocation id) {
        return behavior != null && behavior.selectRecipe(id);
    }

    public boolean selectAuto() {
        return behavior != null && behavior.selectAuto();
    }

    public void setCatalog(RecipeCatalog catalog, List<ModuleSelection> selections) {
        this.catalog = catalog;
        this.selections = selections == null ? List.of() : List.copyOf(selections);
    }

    public void updateSelection(ModuleSelection selection) {
        this.selections = selection == null ? List.of() : List.of(selection);
    }

    @Nullable public RecipeCatalog catalog() { return catalog; }
    public List<ModuleSelection> selections() { return selections; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < MENU_MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MENU_MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, ChemicalPlantBehavior.BATTERY_SLOT,
                ChemicalPlantBehavior.BATTERY_SLOT + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, ChemicalPlantBehavior.UPGRADE_A,
                ChemicalPlantBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, ChemicalPlantBehavior.ITEM_IN,
                ChemicalPlantBehavior.ITEM_IN + 3, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int inputAmount(int index) { return (int) longAt(data, inputs[index][0].index()); }
    @Nullable public Fluid inputFluid(int index) {
        return FluidIds.byId(data.get(inputs[index][1].index()));
    }
    public int outputAmount(int index) { return (int) longAt(data, outputs[index][0].index()); }
    @Nullable public Fluid outputFluid(int index) {
        return FluidIds.byId(data.get(outputs[index][1].index()));
    }
    public int progress() { return (int) longAt(data, progress.index()); }
    public int duration() { return data.get(duration.index()); }
    public long usage() { return longAt(data, usage.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }
    public int recipeIndex() { return data.get(recipeIndex.index()); }
    public int recipeCount() { return data.get(recipeCount.index()); }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }

}
