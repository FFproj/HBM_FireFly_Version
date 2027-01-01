package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.material.MoltenMaterials;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerMachineRotaryFurnace}: three item inputs (8/26/44,18), fluid identifier
 * (8,54), solid fuel (44,54); player inventory at 104/162. GUI 176x186.
 */
public class RotaryFurnaceMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = RotaryFurnaceBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final RotaryFurnaceBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle burn;
    private final MenuDataBuilder.Handle maxBurn;
    private final MenuDataBuilder.Handle fluidId;
    private final MenuDataBuilder.Handle fluidAmount;
    private final MenuDataBuilder.Handle steamAmount;
    private final MenuDataBuilder.Handle spentAmount;
    private final MenuDataBuilder.Handle outputColor;
    private final MenuDataBuilder.Handle outputAmount;

    public RotaryFurnaceMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public RotaryFurnaceMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ROTARY_FURNACE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof RotaryFurnaceBehavior furnace ? furnace : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(
            () -> behavior == null ? 0 : Math.round(behavior.progress() * 1000.0F));
        this.burn = builder.intValue(() -> behavior == null ? 0 : behavior.burnTime());
        this.maxBurn = builder.intValue(() -> behavior == null ? 0 : behavior.maxBurnTime());
        this.fluidId = builder.intValue(
            () -> behavior == null ? -1 : fluidKey(behavior.fluidTank().getFluid()));
        this.fluidAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.fluidTank().getAmount());
        this.steamAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.steamTank().getAmount());
        this.spentAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.spentSteamTank().getAmount());
        this.outputColor = builder.intValue(() -> behavior == null || behavior.output() == null
            ? -1 : MoltenMaterials.indexOf(behavior.output().material()));
        this.outputAmount = builder.intValue(
            () -> behavior == null || behavior.output() == null ? 0 : behavior.output().amount());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, 0, 8, 18));
        addSlot(new SlotItemHandler(machineInventory, 1, 26, 18));
        addSlot(new SlotItemHandler(machineInventory, 2, 44, 18));
        addSlot(new SlotItemHandler(machineInventory, RotaryFurnaceBehavior.IDENTIFIER_SLOT, 8, 54));
        addSlot(new SlotItemHandler(machineInventory, RotaryFurnaceBehavior.FUEL_SLOT, 44, 54) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0;
            }
        });
        addPlayerInventory(inventory, 104, 162);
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
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, RotaryFurnaceBehavior.IDENTIFIER_SLOT,
                RotaryFurnaceBehavior.IDENTIFIER_SLOT + 1, false);
        } else if (ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0) {
            moved = moveItemStackTo(stack, RotaryFurnaceBehavior.FUEL_SLOT,
                RotaryFurnaceBehavior.FUEL_SLOT + 1, false);
        } else {
            moved = moveItemStackTo(stack, RotaryFurnaceBehavior.INPUT_START,
                RotaryFurnaceBehavior.INPUT_END + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() { return data.get(progress.index()); }
    public int burnTime() { return data.get(burn.index()); }
    public int maxBurnTime() { return data.get(maxBurn.index()); }
    public int fluidAmount() { return data.get(fluidAmount.index()); }
    public int steamAmount() { return data.get(steamAmount.index()); }
    public int spentAmount() { return data.get(spentAmount.index()); }
    /** Registration index of the molten output material, or {@code -1} when empty. */
    public int outputMaterialIndex() { return data.get(outputColor.index()); }
    public int outputAmount() { return data.get(outputAmount.index()); }

    @Nullable
    public Fluid fluid() { return FluidIds.byId(data.get(fluidId.index())); }

    /** Steam is a fixed-type tank, so both sides resolve the same fluid. */
    @Nullable
    public Fluid steamFluid() { return FluidIds.byName("hbm1201resource:steam"); }

    @Nullable
    public Fluid spentFluid() { return FluidIds.byName("hbm1201resource:spentsteam"); }

    private static int fluidKey(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
