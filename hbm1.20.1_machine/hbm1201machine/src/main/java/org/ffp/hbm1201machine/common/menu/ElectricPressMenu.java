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
import org.ffp.hbm1201machine.common.machine.behavior.ElectricPressBehavior;
import org.ffp.hbm1201resource.common.item.LegacyStampItem;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

/** FE press menu (old {@code ContainerMachineEPress} slots). */
public class ElectricPressMenu extends BaseMenu {

    public static final int BATTERY_SLOT = 0;
    public static final int STAMP_SLOT = 1;
    public static final int INPUT_SLOT = 2;
    public static final int OUTPUT_SLOT = 3;
    public static final int UPGRADE_SLOT = 4;
    public static final int MACHINE_SLOTS = 5;

    /** Stamp currently installed in the machine (used by the JEI transfer availability check). */
    public ItemStack stampStack() {
        return machineInventory.getStackInSlot(STAMP_SLOT);
    }

    private final MachineBlockEntity be;
    @Nullable
    private final ElectricPressBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle press;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle speed;

    public ElectricPressMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ElectricPressMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ELECTRIC_PRESS.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ElectricPressBehavior press ? press : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(ElectricPressBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.press = builder.intValue(() -> behavior == null ? 0 : behavior.press());
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.speed = builder.intValue(() -> behavior == null ? 0 : behavior.speedLevel());
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerMachineEPress from the asset-matched jar: battery (44,53), stamp (80,17),
        // input (80,53), output (140,35), upgrade (44,21); player rows at 84/142.
        addSlot(new SlotItemHandler(machineInventory, BATTERY_SLOT, 44, 53));
        addSlot(new SlotItemHandler(machineInventory, STAMP_SLOT, 80, 17));
        addSlot(new SlotItemHandler(machineInventory, INPUT_SLOT, 80, 53));
        addSlot(new SlotItemHandler(machineInventory, OUTPUT_SLOT, 140, 35));
        addSlot(new SlotItemHandler(machineInventory, UPGRADE_SLOT, 44, 21));
        addPlayerInventory(inventory, 84, 142);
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
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, UPGRADE_SLOT, UPGRADE_SLOT + 1, false);
        } else if (stack.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, BATTERY_SLOT, BATTERY_SLOT + 1, false);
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

    public long energy() {
        return longAt(data, energy.index());
    }

    public int speedLevel() {
        return data.get(speed.index());
    }
}
