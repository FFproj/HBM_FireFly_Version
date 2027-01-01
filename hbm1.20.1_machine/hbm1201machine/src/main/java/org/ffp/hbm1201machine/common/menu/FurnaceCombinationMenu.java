package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceCombinationBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the combination oven (old {@code ContainerFurnaceCombo}: 4 slots, 176x186). */
public class FurnaceCombinationMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = FurnaceCombinationBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final FurnaceCombinationBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle tankAmount;
    private final MenuDataBuilder.Handle tankFluid;

    public FurnaceCombinationMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FurnaceCombinationMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.FURNACE_COMBINATION.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof FurnaceCombinationBehavior combo ? combo : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(FurnaceCombinationBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.heat = builder.intValue(() -> behavior == null ? 0 : behavior.heat());
        this.tankAmount = builder.intValue(() -> behavior == null ? 0 : behavior.tank().getAmount());
        this.tankFluid = builder.intValue(() -> {
            Fluid fluid = behavior == null ? null : behavior.tank().getFluid();
            return fluid == null ? -1 : FluidIds.id(fluid);
        });
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerFurnaceCombo coordinates.
        addSlot(new SlotItemHandler(machineInventory, FurnaceCombinationBehavior.INPUT, 26, 36));
        addSlot(new OutputSlot(machineInventory, FurnaceCombinationBehavior.OUTPUT, 89, 36));
        addSlot(new SlotItemHandler(machineInventory, FurnaceCombinationBehavior.CONTAINER_IN, 136, 18));
        addSlot(new OutputSlot(machineInventory, FurnaceCombinationBehavior.CONTAINER_OUT, 136, 54));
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
        } else {
            moved = moveItemStackTo(stack, FurnaceCombinationBehavior.INPUT,
                FurnaceCombinationBehavior.INPUT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int heat() {
        return data.get(heat.index());
    }

    public int tankAmount() {
        return data.get(tankAmount.index());
    }

    @Nullable
    public Fluid tankFluid() {
        return FluidIds.byId(data.get(tankFluid.index()));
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
