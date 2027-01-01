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
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.item.RtgPelletItem;
import org.ffp.hbm1201machine.common.machine.behavior.RadiolysisBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerRadiolysis} (GUI 230x166): 2x5 RTG pellet slots at (188/206, 8..80),
 * fluid identifier in/out (34,17)/(34,53), item in/out (148,17)/(148,53), battery (8,53);
 * player inventory at 84/142.
 */
public class RadiolysisMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = RadiolysisBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final RadiolysisBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle inputFluid;
    private final MenuDataBuilder.Handle inputAmount;
    private final MenuDataBuilder.Handle out1Fluid;
    private final MenuDataBuilder.Handle out1Amount;
    private final MenuDataBuilder.Handle out2Fluid;
    private final MenuDataBuilder.Handle out2Amount;
    private final MenuDataBuilder.Handle running;

    public RadiolysisMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public RadiolysisMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.RADIOLYSIS.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof RadiolysisBehavior radiolysis ? radiolysis : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(() -> behavior == null ? 0 : behavior.power());
        this.heat = builder.intValue(() -> behavior == null ? 0 : behavior.heat());
        this.inputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidKey(behavior.inputTank().getFluid()));
        this.inputAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.inputTank().getAmount());
        this.out1Fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidKey(behavior.outputTank1().getFluid()));
        this.out1Amount = builder.intValue(
            () -> behavior == null ? 0 : behavior.outputTank1().getAmount());
        this.out2Fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidKey(behavior.outputTank2().getFluid()));
        this.out2Amount = builder.intValue(
            () -> behavior == null ? 0 : behavior.outputTank2().getAmount());
        this.running = builder.intValue(() -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        for (int col = 0; col < 2; col++) {
            for (int row = 0; row < 5; row++) {
                addSlot(new SlotItemHandler(machineInventory, row + col * 5,
                    188 + col * 18, 8 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return stack.getItem() instanceof RtgPelletItem;
                    }
                });
            }
        }
        addSlot(new SlotItemHandler(machineInventory, RadiolysisBehavior.IDENTIFIER_IN, 34, 17) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof FluidIdentifierItem;
            }
        });
        addSlot(new TakeOnlySlot(machineInventory, RadiolysisBehavior.IDENTIFIER_OUT, 34, 53));
        addSlot(new SlotItemHandler(machineInventory, RadiolysisBehavior.ITEM_IN, 148, 17));
        addSlot(new TakeOnlySlot(machineInventory, RadiolysisBehavior.ITEM_OUT, 148, 53));
        addSlot(new SlotItemHandler(machineInventory, RadiolysisBehavior.BATTERY, 8, 53));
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
        } else if (stack.getItem() instanceof RtgPelletItem) {
            moved = moveItemStackTo(stack, RadiolysisBehavior.PELLET_START,
                RadiolysisBehavior.PELLET_END + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, RadiolysisBehavior.IDENTIFIER_IN,
                RadiolysisBehavior.IDENTIFIER_IN + 1, false);
        } else {
            moved = moveItemStackTo(stack, RadiolysisBehavior.ITEM_IN,
                RadiolysisBehavior.ITEM_IN + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long power() { return longAt(data, power.index()); }
    public int heat() { return data.get(heat.index()); }
    @Nullable public Fluid inputFluid() { return FluidIds.byId(data.get(inputFluid.index())); }
    public int inputAmount() { return data.get(inputAmount.index()); }
    @Nullable public Fluid out1Fluid() { return FluidIds.byId(data.get(out1Fluid.index())); }
    public int out1Amount() { return data.get(out1Amount.index()); }
    @Nullable public Fluid out2Fluid() { return FluidIds.byId(data.get(out2Fluid.index())); }
    public int out2Amount() { return data.get(out2Amount.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }

    private static int fluidKey(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }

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
