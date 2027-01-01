package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import net.minecraftforge.network.PacketDistributor;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.recipe.ModuleSelection;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.CrucibleBehavior;
import org.ffp.hbm1201machine.common.network.CrucibleContentsPacket;
import org.ffp.hbm1201machine.common.recipe.CrucibleRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Crucible menu (old {@code ContainerCrucible}: 3x3 item buffer, 176x214 GUI). */
public class CrucibleMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = CrucibleBehavior.SLOT_COUNT;
    public static final int BUTTON_CYCLE_RECIPE = 0;

    private final MachineBlockEntity be;
    @Nullable
    private final CrucibleBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle recipeTotal;
    private final MenuDataBuilder.Handle wasteTotal;
    private final MenuDataBuilder.Handle recipeColor;
    private final MenuDataBuilder.Handle wasteColor;
    private final MenuDataBuilder.Handle recipeIndex;
    private final MenuDataBuilder.Handle recipeCount;
    @Nullable private RecipeCatalog catalog;
    private List<ModuleSelection> selections = List.of();

    /** Client mirror of the molten contents (F9 segmented gauges) and the craftable preview. */
    private List<MaterialStack> contentsRecipe = List.of();
    private List<MaterialStack> contentsWaste = List.of();
    private List<ResourceLocation> craftableRecipes = List.of();
    private final Player viewer;
    private int contentsTick;

    public CrucibleMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public CrucibleMenu(int windowId, Inventory inventory, com.fireflytech.core.api.machine.MachineHost host) {
        this(windowId, inventory, (MachineBlockEntity) host);
    }

    public CrucibleMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.CRUCIBLE.get(), windowId);
        this.be = be;
        this.viewer = inventory.player;
        this.behavior = be.behavior() instanceof CrucibleBehavior crucible ? crucible : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(CrucibleBehavior.SLOT_COUNT);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.heat = builder.intValue(() -> behavior == null ? 0 : behavior.heat());
        this.recipeTotal = builder.intValue(
            () -> behavior == null ? 0 : total(behavior.recipeStack()));
        this.wasteTotal = builder.intValue(
            () -> behavior == null ? 0 : total(behavior.wasteStack()));
        this.recipeColor = builder.intValue(
            () -> behavior == null ? 0xFFFFFF : firstColor(behavior.recipeStack()));
        this.wasteColor = builder.intValue(
            () -> behavior == null ? 0xFFFFFF : firstColor(behavior.wasteStack()));
        this.recipeIndex = builder.intValue(this::recipeIndex);
        this.recipeCount = builder.intValue(this::recipeCountInternal);
        this.data = builder.build();
        addDataSlots(data);

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                addSlot(new SlotItemHandler(machineInventory, CrucibleBehavior.INPUT_START + j + i * 3,
                    107 + j * 18, 18 + i * 18));
            }
        }
        addPlayerInventory(inventory, 132);
    }

    private static int total(List<com.fireflytech.core.api.material.MaterialStack> stacks) {
        int total = 0;
        for (var stack : stacks) total += stack.amount();
        return total;
    }

    private static int firstColor(List<com.fireflytech.core.api.material.MaterialStack> stacks) {
        if (stacks.isEmpty()) return 0xFFFFFF;
        return com.fireflytech.core.api.material.MoltenMaterials.colorOf(stacks.get(0).material());
    }

    private int recipeCountInternal() {
        if (behavior == null || be.getLevel() == null) return 0;
        return be.getLevel().getRecipeManager().getAllRecipesFor(
            org.ffp.hbm1201machine.common.init.ModRecipeTypes.CRUCIBLE.get()).size();
    }

    /** Index of the selected recipe in the recipe list, or -1 for "no recipe". */
    private int recipeIndex() {
        if (behavior == null || be.getLevel() == null) return -1;
        String selected = behavior.recipeName();
        if (selected == null) return -1;
        List<CrucibleRecipe> recipes = be.getLevel().getRecipeManager().getAllRecipesFor(
            org.ffp.hbm1201machine.common.init.ModRecipeTypes.CRUCIBLE.get());
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).name().equals(selected)) return i;
        }
        return -1;
    }

    public int progress() { return data.get(progress.index()); }
    public int heat() { return data.get(heat.index()); }
    public int recipeTotal() { return data.get(recipeTotal.index()); }
    public int wasteTotal() { return data.get(wasteTotal.index()); }
    public int recipeColor() { return data.get(recipeColor.index()); }
    public int wasteColor() { return data.get(wasteColor.index()); }
    public int selectedRecipe() { return data.get(recipeIndex.index()); }
    public int recipeCount() { return data.get(recipeCount.index()); }

    // --- shared recipe catalog (RecipeSelectionPanel, 分析/241) --------------------------------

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
        return behavior != null && behavior.selectRecipe(be.getLevel(), id);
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

    // --- molten contents (F9 segmented gauges + recipe preview) ---------------------------------

    public void setContents(List<MaterialStack> recipe, List<MaterialStack> waste,
                            List<ResourceLocation> craftable) {
        this.contentsRecipe = recipe == null ? List.of() : List.copyOf(recipe);
        this.contentsWaste = waste == null ? List.of() : List.copyOf(waste);
        this.craftableRecipes = craftable == null ? List.of() : List.copyOf(craftable);
    }

    public List<MaterialStack> contentsRecipe() { return contentsRecipe; }
    public List<MaterialStack> contentsWaste() { return contentsWaste; }
    public List<ResourceLocation> craftableRecipes() { return craftableRecipes; }

    /** Server side: push a fresh contents snapshot to the viewing player. */
    public void sendContents(ServerPlayer player) {
        if (behavior == null || player.containerMenu.containerId != containerId) return;
        Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new CrucibleContentsPacket(containerId, behavior.contentsRecipe(),
                behavior.contentsWaste(), behavior.craftable(be.getLevel())));
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!(viewer instanceof ServerPlayer player) || behavior == null) return;
        if (++contentsTick >= 10) {
            contentsTick = 0;
            sendContents(player);
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_CYCLE_RECIPE || behavior == null || be.getLevel() == null) return false;
        behavior.cycleRecipe(be.getLevel());
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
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
        } else {
            moved = moveItemStackTo(stack, CrucibleBehavior.INPUT_START,
                CrucibleBehavior.INPUT_END + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
