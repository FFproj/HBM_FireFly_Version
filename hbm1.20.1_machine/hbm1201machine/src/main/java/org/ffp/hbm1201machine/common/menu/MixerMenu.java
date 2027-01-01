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
import org.ffp.hbm1201machine.common.machine.behavior.MixerBehavior;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMixer}: battery, solid input, fluid id, two upgrades, three tanks. */
public class MixerMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = MixerBehavior.SLOT_COUNT;
    public static final int BUTTON_CYCLE_RECIPE = 0;

    private final MachineBlockEntity be;
    @Nullable
    private final MixerBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle input1;
    private final MenuDataBuilder.Handle input1Fluid;
    private final MenuDataBuilder.Handle input2;
    private final MenuDataBuilder.Handle input2Fluid;
    private final MenuDataBuilder.Handle output;
    private final MenuDataBuilder.Handle outputFluid;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle duration;
    private final MenuDataBuilder.Handle usage;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle recipeIndex;
    private final MenuDataBuilder.Handle recipeCount;

    public MixerMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public MixerMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.MIXER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof MixerBehavior mixer ? mixer : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.input1 = builder.longValue(
            () -> behavior == null ? 0L : behavior.input1Tank().getAmount());
        this.input1Fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.input1Tank().getFluid()));
        this.input2 = builder.longValue(
            () -> behavior == null ? 0L : behavior.input2Tank().getAmount());
        this.input2Fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.input2Tank().getFluid()));
        this.output = builder.longValue(
            () -> behavior == null ? 0L : behavior.outputTank().getAmount());
        this.outputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.outputTank().getFluid()));
        this.progress = builder.longValue(
            () -> behavior == null ? 0L : behavior.progress());
        this.duration = builder.intValue(() -> behavior == null ? 0 : behavior.duration());
        this.usage = builder.intValue(() -> behavior == null ? 0 : behavior.usage());
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.recipeIndex = builder.intValue(
            () -> behavior == null ? 0 : behavior.recipeIndex());
        this.recipeCount = builder.intValue(
            () -> behavior == null ? 0 : behavior.recipeCount());
        this.data = builder.build();
        addDataSlots(data);

        // Coordinates match the port's gui_mixer.png panel (not the 1.7.10 ContainerMixer
        // numbers: this sheet's slots are at 23/43/117 and the upgrades at 139,26/44).
        addSlot(new SlotItemHandler(machineInventory, MixerBehavior.BATTERY_SLOT, 23, 77));
        addSlot(new SlotItemHandler(machineInventory, MixerBehavior.SOLID_SLOT, 43, 77));
        addSlot(new SlotItemHandler(machineInventory, MixerBehavior.FLUID_ID_SLOT, 117, 77));
        addSlot(new SlotItemHandler(machineInventory, MixerBehavior.UPGRADE_A, 137, 24));
        addSlot(new SlotItemHandler(machineInventory, MixerBehavior.UPGRADE_B, 137, 42));
        addPlayerInventory(inventory, 122, 180);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null || id != BUTTON_CYCLE_RECIPE) return false;
        behavior.cycleRecipe();
        return true;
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
            moved = moveItemStackTo(stack, MixerBehavior.BATTERY_SLOT,
                MixerBehavior.BATTERY_SLOT + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, MixerBehavior.FLUID_ID_SLOT,
                MixerBehavior.FLUID_ID_SLOT + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, MixerBehavior.UPGRADE_A,
                MixerBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, MixerBehavior.SOLID_SLOT,
                MixerBehavior.SOLID_SLOT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int input1Amount() { return (int) longAt(data, input1.index()); }
    @Nullable public Fluid input1Fluid() { return FluidIds.byId(data.get(input1Fluid.index())); }
    public int input2Amount() { return (int) longAt(data, input2.index()); }
    @Nullable public Fluid input2Fluid() { return FluidIds.byId(data.get(input2Fluid.index())); }
    public int outputAmount() { return (int) longAt(data, output.index()); }
    @Nullable public Fluid outputFluid() { return FluidIds.byId(data.get(outputFluid.index())); }
    public int progress() { return (int) longAt(data, progress.index()); }
    public int duration() { return data.get(duration.index()); }
    public int usage() { return data.get(usage.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }
    public int recipeIndex() { return data.get(recipeIndex.index()); }
    public int recipeCount() { return data.get(recipeCount.index()); }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }

}
