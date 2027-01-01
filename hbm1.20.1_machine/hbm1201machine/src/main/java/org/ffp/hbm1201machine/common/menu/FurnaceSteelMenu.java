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
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceSteelBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the steel furnace: three inputs, three outputs, heat from below. */
public class FurnaceSteelMenu extends BaseMenu {

    public static final int INPUT_0 = 0;
    public static final int INPUT_1 = 1;
    public static final int INPUT_2 = 2;
    public static final int OUTPUT_0 = 3;
    public static final int OUTPUT_1 = 4;
    public static final int OUTPUT_2 = 5;
    public static final int MACHINE_SLOTS = 6;

    private static final int SMELT_SLOTS = 3;

    private final MachineBlockEntity be;
    @Nullable
    private final FurnaceSteelBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle[] progress = new MenuDataBuilder.Handle[SMELT_SLOTS];
    private final MenuDataBuilder.Handle[] bonus = new MenuDataBuilder.Handle[SMELT_SLOTS];
    private final MenuDataBuilder.Handle smelting;

    public FurnaceSteelMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FurnaceSteelMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.FURNACE_STEEL.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof FurnaceSteelBehavior furnace ? furnace : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(FurnaceSteelBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.heat = builder.longValue(() -> behavior == null ? 0L : behavior.heat());
        for (int i = 0; i < SMELT_SLOTS; i++) {
            final int slot = i;
            this.progress[i] = builder.longValue(
                () -> behavior == null ? 0L : behavior.progress(slot));
        }
        for (int i = 0; i < SMELT_SLOTS; i++) {
            final int slot = i;
            this.bonus[i] = builder.intValue(
                () -> behavior == null ? 0 : behavior.bonus(slot));
        }
        this.smelting = builder.intValue(
            () -> behavior != null && behavior.isSmelting() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, 0, 35, 17));
        addSlot(new SlotItemHandler(machineInventory, 1, 35, 35));
        addSlot(new SlotItemHandler(machineInventory, 2, 35, 53));
        addSlot(new SlotItemHandler(machineInventory, 3, 125, 17));
        addSlot(new SlotItemHandler(machineInventory, 4, 125, 35));
        addSlot(new SlotItemHandler(machineInventory, 5, 125, 53));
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
        } else {
            moved = moveItemStackTo(stack, INPUT_0, INPUT_2 + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long heat() {
        return longAt(data, heat.index());
    }

    public int progress(int index) {
        return (int) longAt(data, progress[index].index());
    }

    public int bonus(int index) {
        return data.get(bonus[index].index());
    }

    public boolean isSmelting() {
        return data.get(smelting.index()) != 0;
    }
}
