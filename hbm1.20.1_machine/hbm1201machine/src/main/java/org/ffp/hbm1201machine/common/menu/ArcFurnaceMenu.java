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
import org.ffp.hbm1201machine.common.machine.behavior.ArcFurnaceBehavior;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

/** Menu for the solid-mode arc furnace (30 slots, old GUI layout). */
public class ArcFurnaceMenu extends BaseMenu {

    public static final int BATTERY = ArcFurnaceBehavior.BATTERY;
    public static final int UPGRADE = ArcFurnaceBehavior.UPGRADE;
    public static final int INPUT_START = ArcFurnaceBehavior.INPUT_START;
    public static final int INPUT_END = ArcFurnaceBehavior.INPUT_START + ArcFurnaceBehavior.INPUT_COUNT;
    public static final int OUTPUT_START = ArcFurnaceBehavior.OUTPUT_START;
    public static final int OUTPUT_END = ArcFurnaceBehavior.OUTPUT_START + ArcFurnaceBehavior.OUTPUT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final ArcFurnaceBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle duration;
    private final MenuDataBuilder.Handle running;

    public ArcFurnaceMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ArcFurnaceMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ARC_FURNACE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ArcFurnaceBehavior arc ? arc : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(ArcFurnaceBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(
            () -> behavior == null ? 0 : behavior.progress());
        this.duration = builder.intValue(
            () -> behavior == null ? 0 : behavior.duration());
        this.running = builder.intValue(
            () -> behavior != null && behavior.progress() > 0 ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        // Electrode slots are visual-only in the solid-mode first version.
        for (int i = 0; i < 3; i++) addSlot(new SlotItemHandler(machineInventory, i, 62 + i * 18, 22));
        addSlot(new SlotItemHandler(machineInventory, BATTERY, 8, 108));
        addSlot(new SlotItemHandler(machineInventory, UPGRADE, 152, 108));
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 5; col++) {
                addSlot(new SlotItemHandler(machineInventory, INPUT_START + col + row * 5,
                    44 + col * 18, 54 + row * 18));
            }
        }
        for (int i = 0; i < 5; i++) {
            addSlot(new SlotItemHandler(machineInventory, OUTPUT_START + i, 44 + i * 18, 129));
        }
        addPlayerInventory(inventory, 174, 232);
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
        if (index < ArcFurnaceBehavior.SLOT_COUNT) {
            moved = moveItemStackTo(stack, ArcFurnaceBehavior.SLOT_COUNT, slots.size(), true);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, BATTERY, BATTERY + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, UPGRADE, UPGRADE + 1, false);
        } else {
            moved = moveItemStackTo(stack, INPUT_START, INPUT_END, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() {
        return longAt(data, energy.index());
    }

    public long maxEnergy() {
        return be.getMaxEnergyStoredLong();
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int duration() {
        return Math.max(1, data.get(duration.index()));
    }

    public boolean isRunning() {
        return data.get(running.index()) != 0;
    }
}
