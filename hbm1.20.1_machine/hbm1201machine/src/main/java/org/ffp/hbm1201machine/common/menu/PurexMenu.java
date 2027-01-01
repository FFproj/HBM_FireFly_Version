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
import org.ffp.hbm1201machine.common.machine.behavior.PurexBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerMachinePUREX} (176x256): battery (152,81), schematic (35,126),
 * upgrades (152/170,108), inputs (8,90/108/126), outputs 3x2 at (80,36),
 * player inventory (8,174).
 */
public class PurexMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = PurexBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final PurexBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle duration;
    private final MenuDataBuilder.Handle[] inputAmount = new MenuDataBuilder.Handle[3];
    private final MenuDataBuilder.Handle[] inputFluid = new MenuDataBuilder.Handle[3];
    private final MenuDataBuilder.Handle outputAmount;
    private final MenuDataBuilder.Handle outputFluid;
    private final MenuDataBuilder.Handle running;

    public PurexMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public PurexMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.PUREX.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof PurexBehavior purex ? purex : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.duration = builder.intValue(() -> behavior == null ? 0 : behavior.duration());
        for (int i = 0; i < 3; i++) {
            final int index = i;
            this.inputAmount[i] = builder.longValue(
                () -> behavior == null ? 0L : behavior.inputTank(index).getAmount());
            this.inputFluid[i] = builder.intValue(
                () -> behavior == null ? -1 : fluidId(behavior.inputTank(index).getFluid()));
        }
        this.outputAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.outputTank().getAmount());
        this.outputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.outputTank().getFluid()));
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, PurexBehavior.BATTERY_SLOT, 152, 81));
        addSlot(new SlotItemHandler(machineInventory, PurexBehavior.SCHEMATIC_SLOT, 35, 126));
        addSlot(new SlotItemHandler(machineInventory, PurexBehavior.UPGRADE_A, 152, 108));
        addSlot(new SlotItemHandler(machineInventory, PurexBehavior.UPGRADE_B, 152, 126));
        for (int col = 0; col < 3; col++) {
            addSlot(new SlotItemHandler(machineInventory,
                PurexBehavior.INPUT_START + col, 8 + col * 18, 90));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                addSlot(new OutputSlot(machineInventory,
                    PurexBehavior.OUTPUT_START + row * 2 + col,
                    80 + col * 18, 36 + row * 18));
            }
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
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, PurexBehavior.BATTERY_SLOT,
                PurexBehavior.BATTERY_SLOT + 1, false);
        } else if (stack.getItem() instanceof com.fireflytech.core.api.machine.UpgradeItem) {
            moved = moveItemStackTo(stack, PurexBehavior.UPGRADE_A,
                PurexBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, PurexBehavior.INPUT_START,
                PurexBehavior.INPUT_START + 3, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int progress() { return data.get(progress.index()); }
    public int duration() { return data.get(duration.index()); }
    public long inputAmount(int index) { return longAt(data, inputAmount[index].index()); }
    public int inputFluid(int index) { return data.get(inputFluid[index].index()); }
    public long outputAmount() { return longAt(data, outputAmount.index()); }
    public int outputFluid() { return data.get(outputFluid.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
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
