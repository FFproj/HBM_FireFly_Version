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
import org.ffp.hbm1201machine.common.machine.behavior.AnnihilatorBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerMachineAnnihilator} (176x208): trash (17,45), fluid id (35,45),
 * six outputs at x=80/98 y=36/54/72, monitor (152,18), request (152,62), payout (152,80).
 */
public class AnnihilatorMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = AnnihilatorBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final AnnihilatorBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle monitor;
    private final MenuDataBuilder.Handle tankAmount;
    private final MenuDataBuilder.Handle tankFluid;

    public AnnihilatorMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public AnnihilatorMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ANNIHILATOR.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof AnnihilatorBehavior mill ? mill : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.monitor = builder.longValue(() -> behavior == null ? 0L : behavior.monitor());
        this.tankAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.tank().getAmount());
        this.tankFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.tank().getFluid()));
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, AnnihilatorBehavior.TRASH_SLOT, 17, 45));
        addSlot(new SlotItemHandler(machineInventory, AnnihilatorBehavior.FLUID_ID_SLOT, 35, 45));
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new OutputSlot(machineInventory,
                    AnnihilatorBehavior.OUTPUT_START + row * 3 + col,
                    80 + col * 18, 36 + row * 18));
            }
        }
        addSlot(new SlotItemHandler(machineInventory, AnnihilatorBehavior.MONITOR_SLOT, 152, 18));
        addSlot(new SlotItemHandler(machineInventory, AnnihilatorBehavior.REQUEST_SLOT, 152, 62));
        addSlot(new OutputSlot(machineInventory, AnnihilatorBehavior.PAYOUT_SLOT, 152, 80));
        addPlayerInventory(inventory, 126, 184);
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
        } else if (stack.getItem() instanceof org.ffp.hbm1201machine.common.item
                .FluidIdentifierItem) {
            moved = moveItemStackTo(stack, AnnihilatorBehavior.FLUID_ID_SLOT,
                AnnihilatorBehavior.FLUID_ID_SLOT + 1, false);
        } else {
            moved = moveItemStackTo(stack, AnnihilatorBehavior.TRASH_SLOT,
                AnnihilatorBehavior.TRASH_SLOT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public net.minecraft.core.BlockPos position() { return be.getBlockPos(); }
    public long monitor() { return longAt(data, monitor.index()); }
    public long tankAmount() { return longAt(data, tankAmount.index()); }
    public int tankFluid() { return data.get(tankFluid.index()); }
    @Nullable public AnnihilatorBehavior behavior() { return behavior; }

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
