package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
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
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.AssemblyMachineBehavior;
import org.ffp.hbm1201machine.common.recipe.AssemblyRecipe;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Assembly-machine menu (old {@code ContainerMachineAssemblyMachine}: 17 slots, 176x256 GUI). */
public class AssemblyMachineMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = AssemblyMachineBehavior.SLOT_COUNT;
    public static final int BUTTON_CYCLE_RECIPE = 0;

    private final MachineBlockEntity be;
    @Nullable private final AssemblyMachineBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle duration;
    private final MenuDataBuilder.Handle usage;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle recipeIndex;
    private final MenuDataBuilder.Handle recipeCount;
    private final MenuDataBuilder.Handle fluidIn;
    private final MenuDataBuilder.Handle fluidInAmount;
    private final MenuDataBuilder.Handle fluidOut;
    private final MenuDataBuilder.Handle fluidOutAmount;
    private final MenuDataBuilder.Handle status;
    @Nullable private List<AssemblyRecipe> clientRecipes;
    @Nullable private RecipeManager clientRecipeManager;
    @Nullable private RecipeCatalog catalog;
    private List<ModuleSelection> selections = List.of();

    public AssemblyMachineMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public AssemblyMachineMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ASSEMBLY_MACHINE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof AssemblyMachineBehavior assembler ? assembler : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(AssemblyMachineBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(
            () -> behavior == null ? 0 : (int) Math.round(behavior.progress()));
        this.duration = builder.intValue(
            () -> behavior == null ? 1 : Math.max(1, behavior.duration()));
        this.usage = builder.longValue(
            () -> behavior == null ? 0L : behavior.usage());
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.recipeIndex = builder.intValue(
            () -> behavior == null || behavior.selectedRecipe() == null
                ? -1 : behavior.recipeIndex());
        this.recipeCount = builder.intValue(
            () -> behavior == null ? 0 : behavior.recipeCount());
        this.fluidIn = builder.intValue(
            () -> behavior == null || behavior.inputTank().getFluid() == null
                ? -1 : FluidIds.id(behavior.inputTank().getFluid()));
        this.fluidInAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.inputTank().getAmount());
        this.fluidOut = builder.intValue(
            () -> behavior == null || behavior.outputTank().getFluid() == null
                ? -1 : FluidIds.id(behavior.outputTank().getFluid()));
        this.fluidOutAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.outputTank().getAmount());
        this.status = builder.intValue(
            () -> behavior == null
                ? AssemblyMachineBehavior.STATUS_NO_RECIPE : behavior.assemblyStatus());
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerMachineAssemblyMachine coordinates (gui_assembler.png, 176x256).
        addSlot(new SlotItemHandler(machineInventory, AssemblyMachineBehavior.BATTERY, 152, 81));
        addSlot(new SlotItemHandler(machineInventory, AssemblyMachineBehavior.SCHEMATIC, 35, 126));
        addSlot(new SlotItemHandler(machineInventory, AssemblyMachineBehavior.UPGRADE_A, 152, 108));
        addSlot(new SlotItemHandler(machineInventory, AssemblyMachineBehavior.UPGRADE_B, 152, 126));
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new SlotItemHandler(machineInventory,
                    AssemblyMachineBehavior.INPUT_START + row * 3 + col,
                    8 + col * 18, 18 + row * 18));
            }
        }
        addSlot(new OutputSlot(machineInventory, AssemblyMachineBehavior.OUTPUT, 98, 45));
        addPlayerInventory(inventory, 174);
    }

    public long power() { return longAt(data, energy.index()); }
    public int progress() { return data.get(progress.index()); }
    public int duration() { return Math.max(1, data.get(duration.index())); }
    public long usage() { return longAt(data, usage.index()); }
    public boolean running() { return data.get(running.index()) != 0; }
    public int status() { return data.get(status.index()); }
    public int recipeIndex() { return data.get(recipeIndex.index()); }
    public int recipeCount() { return data.get(recipeCount.index()); }
    public int inputAmount() { return data.get(fluidInAmount.index()); }
    public int outputAmount() { return data.get(fluidOutAmount.index()); }

    @Nullable public Fluid inputFluid() { return fluid(fluidIn.index()); }
    @Nullable public Fluid outputFluid() { return fluid(fluidOut.index()); }

    /**
     * Client-side copy of the recipe list (the recipe manager syncs custom recipes to the client).
     * Sorted by id exactly like the behaviour, so the synced index resolves to the same recipe.
     */
    private List<AssemblyRecipe> displayRecipes() {
        Level level = be.getLevel();
        if (level == null) return List.of();
        RecipeManager manager = level.getRecipeManager();
        if (manager != clientRecipeManager) {
            clientRecipeManager = manager;
            List<AssemblyRecipe> found = AssemblyRecipe.findAll(level);
            found.sort(java.util.Comparator.comparing(recipe -> recipe.getId().toString()));
            clientRecipes = found;
        }
        return clientRecipes == null ? List.of() : clientRecipes;
    }

    @Nullable
    public AssemblyRecipe selectedDisplayRecipe() {
        int index = recipeIndex();
        List<AssemblyRecipe> list = displayRecipes();
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    /** The output icon shown on the selector knob (null when no recipe is selected). */
    @Nullable
    public ItemStack selectedResult() {
        AssemblyRecipe recipe = selectedDisplayRecipe();
        return recipe == null ? null : recipe.output();
    }

    /**
     * Old {@code maxPower}: {@code max(100_000, recipe.power * 100)}. The physical buffer is 25M,
     * but the gauge keeps the old per-recipe scale so a plate recipe still fills the bar.
     */
    public long displayedCapacity() {
        AssemblyRecipe recipe = selectedDisplayRecipe();
        return recipe == null ? 100_000L : Math.max(100_000L, recipe.power() * 100L);
    }

    // --- shared recipe catalog (RecipeSelectionPanel) ----------------------------------------

    public RecipeCatalog buildCatalog() {
        return behavior == null || be.getLevel() == null
            ? new RecipeCatalog(0, List.of()) : behavior.catalog(be.getLevel());
    }

    public ModuleSelection selection() {
        return behavior == null
            ? new ModuleSelection(0, RecipeSelectionMode.FIRST_MATCH, null)
            : behavior.selection();
    }

    public boolean selectRecipe(@Nullable net.minecraft.resources.ResourceLocation id) {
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

    @Nullable
    private Fluid fluid(int index) {
        int id = data.get(index);
        return id < 0 ? null : FluidIds.byId(id);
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

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, AssemblyMachineBehavior.BATTERY,
                AssemblyMachineBehavior.BATTERY + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, AssemblyMachineBehavior.UPGRADE_A,
                AssemblyMachineBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, AssemblyMachineBehavior.INPUT_START,
                AssemblyMachineBehavior.INPUT_START + AssemblyMachineBehavior.INPUT_COUNT, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    private static final class OutputSlot extends SlotItemHandler {
        private OutputSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }

}
