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
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceIronBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the iron furnace: input, two fuel slots, output, upgrade + player inventory. */
public class FurnaceIronMenu extends BaseMenu {

    public static final int INPUT_SLOT = 0;
    public static final int FUEL_A_SLOT = 1;
    public static final int FUEL_B_SLOT = 2;
    public static final int OUTPUT_SLOT = 3;
    public static final int UPGRADE_SLOT = 4;
    public static final int MACHINE_SLOTS = 5;

    private final MachineBlockEntity be;
    @Nullable
    private final FurnaceIronBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle processTime;
    private final MenuDataBuilder.Handle burn;
    private final MenuDataBuilder.Handle maxBurn;
    private final MenuDataBuilder.Handle smelting;
    private final MenuDataBuilder.Handle speed;

    public FurnaceIronMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FurnaceIronMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.FURNACE_IRON.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof FurnaceIronBehavior furnace ? furnace : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(FurnaceIronBehavior.SLOT_COUNT);
        // MenuDataBuilder owns the server suppliers and the client mirror (分析/241 §3.11).
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.processTime = builder.intValue(
            () -> behavior == null ? 0 : behavior.processingTime());
        this.burn = builder.intValue(() -> behavior == null ? 0 : behavior.burnTime());
        this.maxBurn = builder.intValue(() -> behavior == null ? 0 : behavior.maxBurnTime());
        this.smelting = builder.intValue(
            () -> behavior != null && behavior.isSmelting() ? 1 : 0);
        this.speed = builder.intValue(() -> behavior == null ? 0 : behavior.speedLevel());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, FurnaceIronBehavior.INPUT, 53, 17));
        addSlot(new SlotItemHandler(machineInventory, FurnaceIronBehavior.FUEL_A, 53, 53));
        addSlot(new SlotItemHandler(machineInventory, FurnaceIronBehavior.FUEL_B, 71, 53));
        addSlot(new SlotItemHandler(machineInventory, FurnaceIronBehavior.OUTPUT, 125, 35));
        addSlot(new SlotItemHandler(machineInventory, FurnaceIronBehavior.UPGRADE, 17, 35));
        addPlayerInventory(inventory);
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
            moved = moveItemStackTo(stack, UPGRADE_SLOT, UPGRADE_SLOT + 1, false);
        } else if (FurnaceIronBehavior.isFuel(stack)) {
            moved = moveItemStackTo(stack, FUEL_A_SLOT, FUEL_B_SLOT + 1, false);
        } else {
            moved = moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int processingTime() {
        return Math.max(1, data.get(processTime.index()));
    }

    public int burnTime() {
        return data.get(burn.index());
    }

    public int maxBurnTime() {
        return Math.max(1, data.get(maxBurn.index()));
    }

    public boolean isSmelting() {
        return data.get(smelting.index()) != 0;
    }

    public int speedLevel() {
        return data.get(speed.index());
    }
}
