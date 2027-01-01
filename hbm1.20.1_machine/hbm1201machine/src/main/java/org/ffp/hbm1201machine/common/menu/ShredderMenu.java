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
import org.ffp.hbm1201machine.common.machine.behavior.ShredderBehavior;
import org.ffp.hbm1201resource.common.item.LegacyBladesItem;
import org.jetbrains.annotations.Nullable;

/** Shredder menu (old {@code ContainerMachineShredder}: 30 machine slots, 176x233 GUI). */
public class ShredderMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = ShredderBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final ShredderBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle gearLeft;
    private final MenuDataBuilder.Handle gearRight;

    public ShredderMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ShredderMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.SHREDDER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ShredderBehavior shredder ? shredder : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(ShredderBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.gearLeft = builder.intValue(() -> behavior == null ? 0 : behavior.gearLeft());
        this.gearRight = builder.intValue(() -> behavior == null ? 0 : behavior.gearRight());
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerMachineShredder coordinates.
        int[][] inputXY = {{44, 18}, {62, 18}, {80, 18}, {44, 36}, {62, 36}, {80, 36},
            {44, 54}, {62, 54}, {80, 54}};
        for (int i = 0; i < inputXY.length; i++) {
            addSlot(new SlotItemHandler(machineInventory, ShredderBehavior.INPUT_START + i,
                inputXY[i][0], inputXY[i][1]));
        }
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new OutputSlot(machineInventory, ShredderBehavior.OUTPUT_START + row * 3 + col,
                    116 + col * 18, 18 + row * 18));
            }
        }
        addSlot(new SlotItemHandler(machineInventory, ShredderBehavior.BLADE_LEFT, 44, 108));
        addSlot(new SlotItemHandler(machineInventory, ShredderBehavior.BLADE_RIGHT, 80, 108));
        addSlot(new SlotItemHandler(machineInventory, ShredderBehavior.BATTERY, 8, 108));
        addPlayerInventory(inventory, 151);
    }

    public long power() {
        return longAt(data, power.index());
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int gearLeft() {
        return data.get(gearLeft.index());
    }

    public int gearRight() {
        return data.get(gearRight.index());
    }

    public boolean bladesBroken() {
        int left = gearLeft();
        int right = gearRight();
        return left == 0 || left == 3 || right == 0 || right == 3;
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
            moved = moveItemStackTo(stack, ShredderBehavior.BATTERY,
                ShredderBehavior.BATTERY + 1, false);
        } else if (stack.getItem() instanceof LegacyBladesItem) {
            moved = moveItemStackTo(stack, ShredderBehavior.BLADE_LEFT,
                ShredderBehavior.BLADE_RIGHT + 1, false);
        } else {
            moved = moveItemStackTo(stack, ShredderBehavior.INPUT_START,
                ShredderBehavior.INPUT_START + ShredderBehavior.INPUT_COUNT, false);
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
