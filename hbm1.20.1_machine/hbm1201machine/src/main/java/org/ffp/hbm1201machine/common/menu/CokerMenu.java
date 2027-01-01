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
import org.ffp.hbm1201machine.common.machine.behavior.CokerBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineCoker}: 2 slots, input/byproduct tanks, progress and heat. */
public class CokerMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = CokerBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final CokerBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle inputAmount;
    private final MenuDataBuilder.Handle inputFluid;
    private final MenuDataBuilder.Handle outputAmount;
    private final MenuDataBuilder.Handle outputFluid;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle running;

    public CokerMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public CokerMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.COKER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof CokerBehavior coker ? coker : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.inputAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.inputTank().getAmount());
        this.inputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.inputTank().getFluid()));
        this.outputAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.byproductTank().getAmount());
        this.outputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.byproductTank().getFluid()));
        this.heat = builder.longValue(() -> behavior == null ? 0L : behavior.heat());
        this.progress = builder.longValue(
            () -> behavior == null ? 0L : behavior.progress());
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, CokerBehavior.IDENTIFIER_SLOT, 35, 72));
        addSlot(new SlotItemHandler(machineInventory, CokerBehavior.OUTPUT_SLOT, 97, 27));
        addPlayerInventory(inventory, 122);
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
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, CokerBehavior.IDENTIFIER_SLOT,
                CokerBehavior.IDENTIFIER_SLOT + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int inputAmount() { return (int) longAt(data, inputAmount.index()); }
    @Nullable public Fluid inputFluid() { return FluidIds.byId(data.get(inputFluid.index())); }
    public int byproductAmount() { return (int) longAt(data, outputAmount.index()); }
    @Nullable public Fluid byproductFluid() { return FluidIds.byId(data.get(outputFluid.index())); }
    public int heat() { return (int) longAt(data, heat.index()); }
    public int progress() { return (int) longAt(data, progress.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
