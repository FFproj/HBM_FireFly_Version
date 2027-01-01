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
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.recipe.ModuleSelection;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.ChemicalFactoryBehavior;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code ContainerMachineChemicalFactory}: battery, three upgrades, and four module columns
 * (template + 3 solid inputs + 3 solid outputs). Fluid container slots do not exist; the coolant
 * and recipe tanks are pipe-only.
 */
public class ChemicalFactoryMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = ChemicalFactoryBehavior.SLOT_COUNT;

    private static final int MODULE_COUNT = 4;
    private static final int TANKS_PER_MODULE = 3;

    private final MachineBlockEntity be;
    @Nullable private final ChemicalFactoryBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle[][] modules =
        new MenuDataBuilder.Handle[MODULE_COUNT][5];
    private final MenuDataBuilder.Handle[][][] inputs =
        new MenuDataBuilder.Handle[MODULE_COUNT][TANKS_PER_MODULE][2];
    private final MenuDataBuilder.Handle[][][] outputs =
        new MenuDataBuilder.Handle[MODULE_COUNT][TANKS_PER_MODULE][2];
    private final MenuDataBuilder.Handle waterAmount;
    private final MenuDataBuilder.Handle waterFluid;
    private final MenuDataBuilder.Handle lpsAmount;
    private final MenuDataBuilder.Handle lpsFluid;
    @Nullable private RecipeCatalog catalog;
    private List<ModuleSelection> selections = List.of();

    public ChemicalFactoryMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ChemicalFactoryMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.CHEMICAL_FACTORY.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ChemicalFactoryBehavior factory ? factory : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(ChemicalFactoryBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        for (int m = 0; m < MODULE_COUNT; m++) {
            final int module = m;
            this.modules[m][0] = builder.intValue(
                () -> behavior == null ? 0 : behavior.moduleProgress(module));
            this.modules[m][1] = builder.intValue(
                () -> behavior == null ? 0 : behavior.moduleDuration(module));
            this.modules[m][2] = builder.intValue(
                () -> behavior != null && behavior.moduleRunning(module) ? 1 : 0);
            this.modules[m][3] = builder.intValue(
                () -> behavior == null ? 0 : behavior.moduleRecipeIndex(module));
            this.modules[m][4] = builder.intValue(
                () -> behavior == null ? 0 : behavior.recipeCount());
            for (int t = 0; t < TANKS_PER_MODULE; t++) {
                final int tank = t;
                this.inputs[m][t][0] = builder.intValue(() -> behavior == null ? 0
                    : behavior.inputTank(module, tank).getAmount());
                this.inputs[m][t][1] = builder.intValue(() -> behavior == null ? -1
                    : fluidId(behavior.inputTank(module, tank).getFluid()));
                this.outputs[m][t][0] = builder.intValue(() -> behavior == null ? 0
                    : behavior.outputTank(module, tank).getAmount());
                this.outputs[m][t][1] = builder.intValue(() -> behavior == null ? -1
                    : fluidId(behavior.outputTank(module, tank).getFluid()));
            }
        }
        this.waterAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.waterTank().getAmount());
        this.waterFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.waterTank().getFluid()));
        this.lpsAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.lpsTank().getAmount());
        this.lpsFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.lpsTank().getFluid()));
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, ChemicalFactoryBehavior.BATTERY_SLOT,
            224, 88));
        for (int i = 0; i < 3; i++) {
            addSlot(new SlotItemHandler(machineInventory, ChemicalFactoryBehavior.UPGRADE_A + i,
                206, 125 + i * 18));
        }
        for (int module = 0; module < 4; module++) {
            int y = 20 + module * 22;
            addSlot(new SlotItemHandler(machineInventory, 4 + module * 7, 93, y));
            for (int i = 0; i < 3; i++) {
                addSlot(new SlotItemHandler(machineInventory, 5 + module * 7 + i,
                    10 + i * 16, y));
                addSlot(new SlotItemHandler(machineInventory, 8 + module * 7 + i,
                    139 + i * 16, y));
            }
        }
        addPlayerInventoryAt(inventory, 26, 134);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null || id < 0 || id >= 4) return false;
        behavior.cycleRecipe(id);
        return true;
    }

    // --- W1.2 recipe catalog sync ---

    public RecipeCatalog buildCatalog() {
        return behavior == null ? new RecipeCatalog(0, List.of()) : behavior.catalog(be.getLevel());
    }

    public ModuleSelection selection(int module) {
        for (ModuleSelection selection : selections) {
            if (selection.module() == module) return selection;
        }
        return behavior == null
            ? new ModuleSelection(module, RecipeSelectionMode.FIRST_MATCH, null)
            : behavior.selection(module);
    }

    public boolean selectRecipe(int module, @Nullable ResourceLocation id) {
        return behavior != null && behavior.selectRecipe(module, id);
    }

    public boolean selectAuto(int module) {
        return behavior != null && behavior.selectAuto(module);
    }

    public void setCatalog(RecipeCatalog catalog, List<ModuleSelection> selections) {
        this.catalog = catalog;
        this.selections = selections == null ? List.of() : List.copyOf(selections);
    }

    public void updateSelection(ModuleSelection selection) {
        if (selection == null) return;
        List<ModuleSelection> next = new ArrayList<>(selections);
        boolean replaced = false;
        for (int i = 0; i < next.size(); i++) {
            if (next.get(i).module() == selection.module()) {
                next.set(i, selection);
                replaced = true;
                break;
            }
        }
        if (!replaced) next.add(selection);
        this.selections = List.copyOf(next);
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
            moved = moveItemStackTo(stack, ChemicalFactoryBehavior.BATTERY_SLOT,
                ChemicalFactoryBehavior.BATTERY_SLOT + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, ChemicalFactoryBehavior.UPGRADE_A,
                ChemicalFactoryBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, 5, 8, false)
                || moveItemStackTo(stack, 12, 15, false)
                || moveItemStackTo(stack, 19, 22, false)
                || moveItemStackTo(stack, 26, 29, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int moduleProgress(int module) { return data.get(modules[module][0].index()); }
    public int moduleDuration(int module) { return data.get(modules[module][1].index()); }
    public boolean moduleRunning(int module) { return data.get(modules[module][2].index()) != 0; }
    public int moduleRecipeIndex(int module) { return data.get(modules[module][3].index()); }
    public int moduleRecipeCount(int module) { return data.get(modules[module][4].index()); }

    public int inputAmount(int module, int index) {
        return data.get(inputs[module][index][0].index());
    }
    @Nullable public Fluid inputFluid(int module, int index) {
        return FluidIds.byId(data.get(inputs[module][index][1].index()));
    }
    public int outputAmount(int module, int index) {
        return data.get(outputs[module][index][0].index());
    }
    @Nullable public Fluid outputFluid(int module, int index) {
        return FluidIds.byId(data.get(outputs[module][index][1].index()));
    }
    public int waterAmount() { return data.get(waterAmount.index()); }
    @Nullable public Fluid waterFluid() { return FluidIds.byId(data.get(waterFluid.index())); }
    public int lpsAmount() { return data.get(lpsAmount.index()); }
    @Nullable public Fluid lpsFluid() { return FluidIds.byId(data.get(lpsFluid.index())); }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }

}
