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
import org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerCrystallizer}: input, output, acid identifier, two upgrades. */
public class CrystallizerMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = CrystallizerBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final CrystallizerBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle tankAmount;
    private final MenuDataBuilder.Handle tankFluid;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle maxEnergy;
    private final MenuDataBuilder.Handle duration;

    public CrystallizerMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public CrystallizerMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.CRYSTALLIZER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof CrystallizerBehavior crystallizer ? crystallizer : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.running = builder.intValue(() -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.tankAmount = builder.longValue(() -> behavior == null ? 0L : behavior.tank().getAmount());
        this.tankFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.tank().getFluid()));
        this.energy = builder.longValue(() -> be.getEnergyStored());
        this.maxEnergy = builder.longValue(() -> Math.max(1, be.getMaxEnergyStored()));
        this.duration = builder.intValue(
            () -> behavior == null ? CrystallizerBehavior.BASE_DURATION : behavior.duration());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, CrystallizerBehavior.INPUT, 62, 45));
        addSlot(new OutputSlot(machineInventory, CrystallizerBehavior.OUTPUT, 113, 45));
        addSlot(new SlotItemHandler(machineInventory, CrystallizerBehavior.IDENTIFIER_SLOT, 35, 72));
        addSlot(new SlotItemHandler(machineInventory, CrystallizerBehavior.UPGRADE_A, 80, 18));
        addSlot(new SlotItemHandler(machineInventory, CrystallizerBehavior.UPGRADE_B, 98, 18));
        addPlayerInventory(inventory, 122, 180);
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
            moved = moveItemStackTo(stack, CrystallizerBehavior.IDENTIFIER_SLOT,
                CrystallizerBehavior.IDENTIFIER_SLOT + 1, false);
        } else if (stack.getItem() instanceof com.fireflytech.core.api.machine.UpgradeItem) {
            moved = moveItemStackTo(stack, CrystallizerBehavior.UPGRADE_A,
                CrystallizerBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, CrystallizerBehavior.INPUT,
                CrystallizerBehavior.INPUT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() { return data.get(progress.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }
    public int tankAmount() { return (int) longAt(data, tankAmount.index()); }
    @Nullable public Fluid tankFluid() { return FluidIds.byId(data.get(tankFluid.index())); }
    public int energy() { return (int) longAt(data, energy.index()); }
    public int maxEnergy() { return (int) longAt(data, maxEnergy.index()); }
    public int duration() { return Math.max(1, data.get(duration.index())); }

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
