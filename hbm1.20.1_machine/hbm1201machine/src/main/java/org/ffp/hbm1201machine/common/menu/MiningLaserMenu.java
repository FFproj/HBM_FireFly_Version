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
import org.ffp.hbm1201machine.common.machine.behavior.MiningLaserBehavior;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerMiningLaser}: battery (8,108), 2x4 upgrades (98,18), 3x7 output
 * (44,72), 176x222 panel. The toggle button flips {@link MiningLaserBehavior#isOn()}.
 */
public class MiningLaserMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = MiningLaserBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final MiningLaserBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle on;
    private final MenuDataBuilder.Handle amount;
    private final MenuDataBuilder.Handle range;

    public MiningLaserMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public MiningLaserMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.MINING_LASER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof MiningLaserBehavior laser ? laser : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MiningLaserBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(
            () -> behavior == null ? 0
                : (int) Math.round(Math.min(1.0D, behavior.progress()) * 1000.0D));
        this.on = builder.intValue(() -> behavior != null && behavior.isOn() ? 1 : 0);
        this.amount = builder.longValue(
            () -> behavior == null ? 0L : behavior.tank().getAmount());
        this.range = builder.intValue(() -> behavior == null ? 0 : behavior.range());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, MiningLaserBehavior.BATTERY, 8, 108));
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 4; col++) {
                addSlot(new SlotItemHandler(machineInventory,
                    MiningLaserBehavior.UPGRADE_START + row * 4 + col, 98 + col * 18, 18 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 7; col++) {
                addSlot(new OutputSlot(machineInventory,
                    MiningLaserBehavior.OUTPUT_START + row * 7 + col, 44 + col * 18, 72 + row * 18));
            }
        }
        addPlayerInventory(inventory, 140);
    }

    public long power() { return longAt(data, power.index()); }
    public int progressScaled(int scale) {
        return (int) Math.round(data.get(progress.index()) / 1000.0D * scale);
    }
    public boolean isOn() { return data.get(on.index()) != 0; }
    public int amount() { return (int) longAt(data, amount.index()); }
    public int capacity() { return behavior == null ? 0 : behavior.tank().getCapacity(); }
    public int range() { return data.get(range.index()); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        if (id == MiningLaserBehavior.BUTTON_TOGGLE) {
            behavior.toggle();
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
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, MiningLaserBehavior.UPGRADE_START,
                MiningLaserBehavior.UPGRADE_END + 1, false);
        } else if (stack.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
            .isPresent()) {
            moved = moveItemStackTo(stack, MiningLaserBehavior.BATTERY,
                MiningLaserBehavior.BATTERY + 1, false);
        } else {
            moved = false;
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
