package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.MachinePressBehavior;
import org.ffp.hbm1201resource.common.item.LegacyStampItem;
import org.jetbrains.annotations.Nullable;

/** Solid-fuel press menu (old {@code ContainerMachinePress} slots). */
public class MachinePressMenu extends BaseMenu {

    public static final int FUEL_SLOT = 0;
    public static final int STAMP_SLOT = 1;
    public static final int INPUT_SLOT = 2;
    public static final int OUTPUT_SLOT = 3;
    /** Old container declares 13 machine slots; 4-12 are the unused 9-slot row in the GUI. */
    public static final int MACHINE_SLOTS = 13;

    /** Stamp currently installed in the machine (used by the JEI transfer availability check). */
    public ItemStack stampStack() {
        return machineInventory.getStackInSlot(STAMP_SLOT);
    }

    private final MachineBlockEntity be;
    @Nullable
    private final MachinePressBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle press;
    private final MenuDataBuilder.Handle speed;
    private final MenuDataBuilder.Handle burn;

    public MachinePressMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public MachinePressMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.MACHINE_PRESS.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof MachinePressBehavior press ? press : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MachinePressBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.press = builder.intValue(() -> behavior == null ? 0 : behavior.press());
        this.speed = builder.intValue(() -> behavior == null ? 0 : behavior.speed());
        this.burn = builder.intValue(
            () -> behavior == null ? 0 : Math.min(30_000, behavior.burnTime()));
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, FUEL_SLOT, 26, 53));
        addSlot(new SlotItemHandler(machineInventory, STAMP_SLOT, 80, 17));
        addSlot(new SlotItemHandler(machineInventory, INPUT_SLOT, 80, 53));
        addSlot(new SlotItemHandler(machineInventory, OUTPUT_SLOT, 140, 35));
        // Old ContainerMachinePress declares slots 4-12 at (8 + i*18, 84); they have no logic
        // in the old mod, but the GUI art and the container still show them.
        for (int i = 4; i < MACHINE_SLOTS; i++) {
            addSlot(new SlotItemHandler(machineInventory, i, 8 + (i - 4) * 18, 84));
        }
        addPlayerInventory(inventory, 120, 178);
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
        } else if (stack.getItem() instanceof LegacyStampItem) {
            moved = moveItemStackTo(stack, STAMP_SLOT, STAMP_SLOT + 1, false);
        } else if (MachinePressBehavior.isFuel(stack)) {
            moved = moveItemStackTo(stack, FUEL_SLOT, FUEL_SLOT + 1, false);
        } else {
            moved = moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int press() {
        return data.get(press.index());
    }

    public int speed() {
        return data.get(speed.index());
    }

    public int burnTime() {
        return data.get(burn.index());
    }
}
