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
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.CentrifugeBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerCentrifuge}: input, four outputs, two upgrade slots. */
public class CentrifugeMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = CentrifugeBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final CentrifugeBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle maxEnergy;

    public CentrifugeMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public CentrifugeMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.CENTRIFUGE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof CentrifugeBehavior centrifuge ? centrifuge : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.running = builder.intValue(() -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.energy = builder.longValue(() -> be.getEnergyStored());
        this.maxEnergy = builder.longValue(() -> Math.max(1, be.getMaxEnergyStored()));
        this.data = builder.build();
        addDataSlots(data);

        // 1.0.27 ContainerCentrifuge coordinates (the texture this screen uses).
        addSlot(new SlotItemHandler(machineInventory, CentrifugeBehavior.INPUT, 36, 50));
        addSlot(new SlotItemHandler(machineInventory, CentrifugeBehavior.BATTERY, 9, 50));
        for (int i = 0; i < CentrifugeBehavior.OUTPUT_COUNT; i++) {
            addSlot(new OutputSlot(machineInventory, CentrifugeBehavior.OUTPUT_0 + i,
                63 + i * 20, 50));
        }
        addSlot(new SlotItemHandler(machineInventory, CentrifugeBehavior.UPGRADE_A, 149, 22));
        addSlot(new SlotItemHandler(machineInventory, CentrifugeBehavior.UPGRADE_B, 149, 40));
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
        } else if (stack.getCapability(
                net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, CentrifugeBehavior.BATTERY,
                CentrifugeBehavior.BATTERY + 1, false);
        } else if (stack.getItem() instanceof UpgradeItem) {
            moved = moveItemStackTo(stack, CentrifugeBehavior.UPGRADE_A,
                CentrifugeBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, CentrifugeBehavior.INPUT,
                CentrifugeBehavior.INPUT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() { return data.get(progress.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }
    public int energy() { return (int) longAt(data, energy.index()); }
    public int maxEnergy() { return (int) longAt(data, maxEnergy.index()); }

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
