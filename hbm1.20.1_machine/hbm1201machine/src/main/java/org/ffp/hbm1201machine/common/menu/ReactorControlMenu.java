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
import org.ffp.hbm1201machine.common.machine.behavior.ReactorControlBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerReactorControl} (176x166): one sensor slot at (92,38). */
public class ReactorControlMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = ReactorControlBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final ReactorControlBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle linked;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle flux;
    private final MenuDataBuilder.Handle level;
    private final MenuDataBuilder.Handle function;
    private final MenuDataBuilder.Handle levelUpper;
    private final MenuDataBuilder.Handle levelLower;
    private final MenuDataBuilder.Handle heatUpper;
    private final MenuDataBuilder.Handle heatLower;

    public ReactorControlMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ReactorControlMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.REACTOR_CONTROL.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ReactorControlBehavior control ? control : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.linked = builder.intValue(() -> behavior != null && behavior.linked() ? 1 : 0);
        this.heat = builder.intValue(() -> behavior == null ? 0 : behavior.heat());
        this.flux = builder.intValue(() -> behavior == null ? 0 : behavior.flux());
        this.level = builder.intValue(
            () -> behavior == null ? 0 : (int) Math.round(behavior.level() * 100.0D));
        this.function = builder.intValue(() -> behavior == null ? 0 : behavior.function().ordinal());
        this.levelUpper = builder.intValue(
            () -> behavior == null ? 100 : (int) Math.round(behavior.levelUpper()));
        this.levelLower = builder.intValue(
            () -> behavior == null ? 0 : (int) Math.round(behavior.levelLower()));
        this.heatUpper = builder.intValue(
            () -> behavior == null ? 0 : (int) Math.round(behavior.heatUpper() / 50.0D));
        this.heatLower = builder.intValue(
            () -> behavior == null ? 0 : (int) Math.round(behavior.heatLower() / 50.0D));
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, ReactorControlBehavior.SENSOR_SLOT, 92, 38));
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
        } else {
            moved = moveItemStackTo(stack, 0, MACHINE_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public boolean linked() { return data.get(linked.index()) != 0; }
    public int heat() { return data.get(heat.index()); }
    public int flux() { return data.get(flux.index()); }
    public int level() { return data.get(level.index()); }
    public int function() { return data.get(function.index()); }
    public int levelUpper() { return data.get(levelUpper.index()); }
    public int levelLower() { return data.get(levelLower.index()); }
    public int heatUpper() { return data.get(heatUpper.index()); }
    public int heatLower() { return data.get(heatLower.index()); }
    public net.minecraft.core.BlockPos position() { return be.getBlockPos(); }
}
