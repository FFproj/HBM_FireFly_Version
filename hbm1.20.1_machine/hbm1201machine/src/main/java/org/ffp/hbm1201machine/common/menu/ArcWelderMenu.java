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
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.ArcWelderBehavior;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

/** Arc-welder menu (old {@code ContainerMachineArcWelder}: 8 machine slots, 176x204 GUI). */
public class ArcWelderMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = ArcWelderBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final ArcWelderBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle processTime;
    private final MenuDataBuilder.Handle consumption;
    private final MenuDataBuilder.Handle fluid;
    private final MenuDataBuilder.Handle amount;
    private final MenuDataBuilder.Handle status;
    private final MenuDataBuilder.Handle recipeCount;

    public ArcWelderMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ArcWelderMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ARC_WELDER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ArcWelderBehavior welder ? welder : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(ArcWelderBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.processTime = builder.intValue(
            () -> behavior == null ? 1 : behavior.processTime());
        this.consumption = builder.longValue(
            () -> behavior == null ? 0L : behavior.consumption());
        this.fluid = builder.intValue(() -> behavior == null
            || behavior.tank().getFluid() == null ? -1
            : FluidIds.id(behavior.tank().getFluid()));
        this.amount = builder.intValue(() -> behavior == null ? 0 : behavior.tank().getAmount());
        this.status = builder.intValue(() -> behavior == null
            ? ArcWelderBehavior.STATUS_IDLE : behavior.welderStatus());
        this.recipeCount = builder.intValue(
            () -> behavior == null ? 0 : behavior.loadedRecipes());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, ArcWelderBehavior.INPUT_A, 17, 36));
        addSlot(new SlotItemHandler(machineInventory, ArcWelderBehavior.INPUT_B, 35, 36));
        addSlot(new SlotItemHandler(machineInventory, ArcWelderBehavior.INPUT_C, 53, 36));
        addSlot(new OutputSlot(machineInventory, ArcWelderBehavior.OUTPUT, 107, 36));
        addSlot(new SlotItemHandler(machineInventory, ArcWelderBehavior.BATTERY, 152, 72));
        addSlot(new SlotItemHandler(machineInventory, ArcWelderBehavior.IDENTIFIER, 17, 63));
        addSlot(new SlotItemHandler(machineInventory, ArcWelderBehavior.UPGRADE_A, 89, 63));
        addSlot(new SlotItemHandler(machineInventory, ArcWelderBehavior.UPGRADE_B, 107, 63));
        addPlayerInventory(inventory, 122);
    }

    public long power() { return longAt(data, power.index()); }
    public int progress() { return data.get(progress.index()); }
    public int processTime() { return Math.max(1, data.get(processTime.index())); }
    public long consumption() { return longAt(data, consumption.index()); }
    public int amount() { return data.get(amount.index()); }
    public int status() { return data.get(status.index()); }
    public int recipeCount() { return data.get(recipeCount.index()); }

    /** Input stack for the client-side recipe helper (slots 0-2). */
    public ItemStack inputStack(int index) {
        return machineInventory.getStackInSlot(ArcWelderBehavior.INPUT_A + index);
    }

    @Nullable
    public Fluid fluid() {
        int id = data.get(fluid.index());
        return id < 0 ? null : FluidIds.byId(id);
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
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, ArcWelderBehavior.BATTERY,
                ArcWelderBehavior.BATTERY + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, ArcWelderBehavior.IDENTIFIER,
                ArcWelderBehavior.IDENTIFIER + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, ArcWelderBehavior.UPGRADE_A,
                ArcWelderBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, ArcWelderBehavior.INPUT_A,
                ArcWelderBehavior.INPUT_C + 1, false);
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
