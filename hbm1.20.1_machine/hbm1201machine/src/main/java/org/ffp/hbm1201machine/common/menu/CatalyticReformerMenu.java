package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.CatalyticReformerBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineCatalyticReformer}: 11 machine slots + 4 tank gauges + energy. */
public class CatalyticReformerMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = CatalyticReformerBehavior.SLOT_COUNT;

    private static final int OUTPUT_COUNT = 3;

    private final MachineBlockEntity be;
    @Nullable
    private final CatalyticReformerBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle inputAmount;
    private final MenuDataBuilder.Handle inputFluid;
    private final MenuDataBuilder.Handle inputPressure;
    private final MenuDataBuilder.Handle[] outputAmount = new MenuDataBuilder.Handle[OUTPUT_COUNT];
    private final MenuDataBuilder.Handle[] outputFluid = new MenuDataBuilder.Handle[OUTPUT_COUNT];
    private final MenuDataBuilder.Handle[] outputPressure = new MenuDataBuilder.Handle[OUTPUT_COUNT];
    private final MenuDataBuilder.Handle running;

    public CatalyticReformerMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public CatalyticReformerMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.CATALYTIC_REFORMER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof CatalyticReformerBehavior reformer ? reformer : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.inputAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.inputTank().getAmount());
        this.inputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.inputTank().getFluid()));
        this.inputPressure = builder.intValue(
            () -> behavior == null ? 0 : behavior.inputTank().getPressure());
        for (int i = 0; i < OUTPUT_COUNT; i++) {
            final int out = i;
            this.outputAmount[i] = builder.longValue(
                () -> behavior == null ? 0L : behavior.outputTank(out).getAmount());
            this.outputFluid[i] = builder.intValue(
                () -> behavior == null ? -1 : fluidId(behavior.outputTank(out).getFluid()));
            this.outputPressure[i] = builder.intValue(
                () -> behavior == null ? 0 : behavior.outputTank(out).getPressure());
        }
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, CatalyticReformerBehavior.BATTERY_SLOT, 17, 90));
        addSlot(new SlotItemHandler(machineInventory, CatalyticReformerBehavior.INPUT_CANISTER_SLOT, 35, 90));
        addSlot(new SlotItemHandler(machineInventory, CatalyticReformerBehavior.INPUT_CANISTER_OUT, 35, 108));
        addSlot(new SlotItemHandler(machineInventory, 3, 107, 90));
        addSlot(new SlotItemHandler(machineInventory, 4, 107, 108));
        addSlot(new SlotItemHandler(machineInventory, 5, 125, 90));
        addSlot(new SlotItemHandler(machineInventory, 6, 125, 108));
        addSlot(new SlotItemHandler(machineInventory, 7, 143, 90));
        addSlot(new SlotItemHandler(machineInventory, 8, 143, 108));
        addSlot(new SlotItemHandler(machineInventory, CatalyticReformerBehavior.FLUID_ID_SLOT, 17, 108));
        addSlot(new SlotItemHandler(machineInventory, CatalyticReformerBehavior.CATALYST_SLOT, 71, 36));
        addPlayerInventory(inventory, 156);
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
            moved = moveItemStackTo(stack, CatalyticReformerBehavior.BATTERY_SLOT,
                CatalyticReformerBehavior.BATTERY_SLOT + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, CatalyticReformerBehavior.FLUID_ID_SLOT,
                CatalyticReformerBehavior.FLUID_ID_SLOT + 1, false);
        } else if (CatalyticReformerBehavior.isCatalyst(stack)) {
            moved = moveItemStackTo(stack, CatalyticReformerBehavior.CATALYST_SLOT,
                CatalyticReformerBehavior.CATALYST_SLOT + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, 1, 9, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int inputAmount() { return (int) longAt(data, inputAmount.index()); }
    @Nullable public Fluid inputFluid() { return FluidIds.byId(data.get(inputFluid.index())); }
    public int inputPressure() { return data.get(inputPressure.index()); }
    public int outputAmount(int index) { return (int) longAt(data, outputAmount[index].index()); }
    @Nullable public Fluid outputFluid(int index) {
        return FluidIds.byId(data.get(outputFluid[index].index()));
    }
    public int outputPressure(int index) { return data.get(outputPressure[index].index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
