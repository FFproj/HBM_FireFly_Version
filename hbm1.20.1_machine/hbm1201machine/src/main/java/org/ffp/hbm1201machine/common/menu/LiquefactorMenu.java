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
import org.ffp.hbm1201machine.common.machine.behavior.LiquefactorBehavior;
import org.ffp.hbm1201machine.common.recipe.LiquefactionRecipe;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerLiquefactor}: input/battery/upgrades, tank gauge, energy and progress. */
public class LiquefactorMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = LiquefactorBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final LiquefactorBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle tankAmount;
    private final MenuDataBuilder.Handle tankFluid;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle duration;
    private final MenuDataBuilder.Handle usage;
    private final MenuDataBuilder.Handle running;

    public LiquefactorMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public LiquefactorMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.LIQUEFACTOR.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof LiquefactorBehavior liquefactor ? liquefactor : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.tankAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.tank().getAmount());
        this.tankFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.tank().getFluid()));
        this.progress = builder.longValue(
            () -> behavior == null ? 0L : behavior.progress());
        this.duration = builder.intValue(
            () -> behavior == null ? 0 : behavior.duration());
        this.usage = builder.intValue(
            () -> behavior == null ? 0 : behavior.usage());
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, LiquefactorBehavior.INPUT_SLOT, 35, 54));
        addSlot(new SlotItemHandler(machineInventory, LiquefactorBehavior.BATTERY_SLOT, 134, 72));
        addSlot(new SlotItemHandler(machineInventory, LiquefactorBehavior.UPGRADE_A, 98, 36));
        addSlot(new SlotItemHandler(machineInventory, LiquefactorBehavior.UPGRADE_B, 98, 54));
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
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, LiquefactorBehavior.BATTERY_SLOT,
                LiquefactorBehavior.BATTERY_SLOT + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, LiquefactorBehavior.UPGRADE_A,
                LiquefactorBehavior.UPGRADE_B + 1, false);
        } else if (LiquefactionRecipe.find(be.getLevel(), stack) != null) {
            moved = moveItemStackTo(stack, LiquefactorBehavior.INPUT_SLOT,
                LiquefactorBehavior.INPUT_SLOT + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int tankAmount() { return (int) longAt(data, tankAmount.index()); }
    @Nullable public Fluid tankFluid() { return FluidIds.byId(data.get(tankFluid.index())); }
    public int progress() { return (int) longAt(data, progress.index()); }
    public int duration() { return data.get(duration.index()); }
    public int usage() { return data.get(usage.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
