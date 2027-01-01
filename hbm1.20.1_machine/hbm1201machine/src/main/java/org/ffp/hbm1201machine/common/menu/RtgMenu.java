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
import org.ffp.hbm1201machine.common.machine.behavior.RtgBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerMachineRTG}: 15 pellet slots in a 5x3 grid at (16,18), player inventory at
 * 106/164. GUI 176x188; the heat and power bars live at x=124 and x=146.
 */
public class RtgMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = RtgBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final RtgBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle power;

    public RtgMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public RtgMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.RTG.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof RtgBehavior rtg ? rtg : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.heat = builder.intValue(() -> behavior == null ? 0 : behavior.heat());
        this.power = builder.longValue(() -> behavior == null ? 0 : behavior.power());
        this.data = builder.build();
        addDataSlots(data);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 5; col++) {
                addSlot(new SlotItemHandler(machineInventory, col + row * 5,
                    16 + col * 18, 18 + row * 18));
            }
        }
        addPlayerInventory(inventory, 106, 164);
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
            moved = moveItemStackTo(stack, 0, MACHINE_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int heat() {
        return data.get(heat.index());
    }

    public long power() {
        return longAt(data, power.index());
    }

    public long capacity() {
        return be.getMaxEnergyStoredLong();
    }
}
