package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.MicrowaveBehavior;
import org.jetbrains.annotations.Nullable;

/** Microwave menu (old {@code ContainerMicrowave}: 3 machine slots, 176x168 GUI). */
public class MicrowaveMenu extends BaseMenu {

    public static final int INPUT_SLOT = MicrowaveBehavior.INPUT;
    public static final int OUTPUT_SLOT = MicrowaveBehavior.OUTPUT;
    public static final int BATTERY_SLOT = MicrowaveBehavior.BATTERY;
    public static final int MACHINE_SLOTS = MicrowaveBehavior.SLOT_COUNT;

    public static final int BUTTON_SPEED_UP = 0;
    public static final int BUTTON_SPEED_DOWN = 1;

    private final MachineBlockEntity be;
    @Nullable
    private final MicrowaveBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle time;
    private final MenuDataBuilder.Handle speed;

    public MicrowaveMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public MicrowaveMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.MICROWAVE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof MicrowaveBehavior microwave ? microwave : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MicrowaveBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        this.time = builder.intValue(() -> behavior == null ? 0 : behavior.time());
        this.speed = builder.intValue(() -> behavior == null ? 0 : behavior.speed());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, INPUT_SLOT, 80, 35));
        addSlot(new OutputSlot(machineInventory, OUTPUT_SLOT, 140, 35));
        addSlot(new SlotItemHandler(machineInventory, BATTERY_SLOT, 8, 53));
        addPlayerInventory(inventory, 84);
    }

    public long power() {
        return longAt(data, power.index());
    }

    public int time() {
        return data.get(time.index());
    }

    public int speed() {
        return data.get(speed.index());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        if (id == BUTTON_SPEED_UP) {
            behavior.changeSpeed(1);
            return true;
        }
        if (id == BUTTON_SPEED_DOWN) {
            behavior.changeSpeed(-1);
            return true;
        }
        return false;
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
            moved = moveItemStackTo(stack, BATTERY_SLOT, BATTERY_SLOT + 1, false);
        } else {
            moved = moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + 1, false);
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
