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
import org.ffp.hbm1201machine.common.machine.behavior.RadgenBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerMachineRadGen}: 12 fuel slots (3x4 at 8,17) and 12 result slots
 * (3x4 at 116,17); player inventory at 102/160. GUI 176x184.
 */
public class RadgenMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = RadgenBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final RadgenBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle[] progress = new MenuDataBuilder.Handle[RadgenBehavior.QUEUES];
    private final MenuDataBuilder.Handle[] maxProgress = new MenuDataBuilder.Handle[RadgenBehavior.QUEUES];

    public RadgenMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public RadgenMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.RADGEN.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof RadgenBehavior radgen ? radgen : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(() -> behavior == null ? 0 : behavior.power());
        for (int i = 0; i < RadgenBehavior.QUEUES; i++) {
            final int queue = i;
            progress[i] = builder.intValue(
                () -> behavior == null ? 0 : behavior.progress(queue));
            maxProgress[i] = builder.intValue(
                () -> behavior == null ? 0 : behavior.maxProgress(queue));
        }
        this.data = builder.build();
        addDataSlots(data);

        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new SlotItemHandler(machineInventory, col + row * 3,
                    8 + col * 18, 17 + row * 18));
            }
        }
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new TakeOnlySlot(machineInventory,
                    RadgenBehavior.OUTPUT_START + col + row * 3, 116 + col * 18, 17 + row * 18));
            }
        }
        addPlayerInventory(inventory, 102, 160);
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
            moved = moveItemStackTo(stack, 0, RadgenBehavior.QUEUES, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long power() { return longAt(data, power.index()); }
    public int progress(int queue) { return data.get(progress[queue].index()); }
    public int maxProgress(int queue) { return data.get(maxProgress[queue].index()); }

    private static final class TakeOnlySlot extends SlotItemHandler {
        private TakeOnlySlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
