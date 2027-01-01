package org.ffp.hbm1201machine.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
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
import org.ffp.hbm1201machine.common.machine.behavior.SoyuzLauncherBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerSoyuzLauncher}: all 27 slots, two tanks and the energy bar, 176x222. */
public class SoyuzLauncherMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = 27;
    public static final int BUTTON_MODE = 0;
    public static final int BUTTON_START = 1;

    private final MachineBlockEntity be;
    @Nullable
    private final SoyuzLauncherBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle keroseneAmount;
    private final MenuDataBuilder.Handle keroseneFluid;
    private final MenuDataBuilder.Handle oxygenAmount;
    private final MenuDataBuilder.Handle oxygenFluid;
    private final MenuDataBuilder.Handle mode;
    private final MenuDataBuilder.Handle starting;
    private final MenuDataBuilder.Handle countdown;
    private final MenuDataBuilder.Handle fuelRequired;
    private final MenuDataBuilder.Handle hasRocket;
    private final MenuDataBuilder.Handle designator;
    private final MenuDataBuilder.Handle orbital;
    private final MenuDataBuilder.Handle satellite;

    public SoyuzLauncherMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public SoyuzLauncherMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.SOYUZ_LAUNCHER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof SoyuzLauncherBehavior launcher ? launcher : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(SoyuzLauncherBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.keroseneAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.kerosene().getAmount());
        this.keroseneFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.kerosene().getFluid()));
        this.oxygenAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.oxygen().getAmount());
        this.oxygenFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.oxygen().getFluid()));
        this.mode = builder.intValue(() -> behavior == null ? 0 : behavior.mode());
        this.starting = builder.intValue(() -> behavior != null && behavior.starting() ? 1 : 0);
        this.countdown = builder.intValue(() -> behavior == null ? 0 : behavior.countdown());
        this.fuelRequired = builder.intValue(() -> behavior == null
            ? SoyuzLauncherBehavior.SATELLITE_FUEL : behavior.fuelRequired(be));
        this.hasRocket = builder.intValue(
            () -> behavior != null && behavior.hasRocket() ? 1 : 0);
        this.designator = builder.intValue(() -> behavior == null ? 0 : behavior.designator());
        this.orbital = builder.intValue(() -> behavior == null ? 0 : behavior.orbital());
        this.satellite = builder.intValue(() -> behavior == null ? 0 : behavior.satellite());
        this.data = builder.build();
        addDataSlots(data);

        // 1.0.27 ContainerSoyuzLauncher coordinate table (176x222).
        addSlot(new SlotItemHandler(machineInventory, 0, 62, 18));   // rocket
        addSlot(new SlotItemHandler(machineInventory, 1, 62, 36));   // designator
        addSlot(new SlotItemHandler(machineInventory, 2, 116, 18));  // satellite
        addSlot(new SlotItemHandler(machineInventory, 3, 116, 36));  // orbital module
        addSlot(new SlotItemHandler(machineInventory, 4, 8, 90));    // kerosene in
        addSlot(new SlotItemHandler(machineInventory, 5, 8, 108));   // kerosene out
        addSlot(new SlotItemHandler(machineInventory, 6, 26, 90));   // oxygen in
        addSlot(new SlotItemHandler(machineInventory, 7, 26, 108));  // oxygen out
        addSlot(new SlotItemHandler(machineInventory, 8, 44, 108));  // battery
        // 18 cargo slots: 6 columns x 3 rows (old j + i*6 + 9).
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 6; j++) {
                addSlot(new SlotItemHandler(machineInventory, j + i * 6 + 9,
                    62 + j * 18, 72 + i * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9,
                    8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        // Old TileEntityMachineBase#getUseRange() = 12. Vanilla's 8-block default closed the
        // screen immediately when the player opened the GUI from a side/tower shell cell.
        if (be.getLevel() == null) return false;
        BlockPos pos = be.getBlockPos();
        if (!be.getLevel().getBlockState(pos).is(be.getBlockState().getBlock())) return false;
        return player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D,
            pos.getZ() + 0.5D) <= 12.0D * 12.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < MENU_MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MENU_MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // Old ContainerSoyuzLauncher only auto-merges player stacks into the rocket slot.
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int keroseneAmount() { return data.get(keroseneAmount.index()); }
    @Nullable public Fluid keroseneFluid() { return FluidIds.byId(data.get(keroseneFluid.index())); }
    public int oxygenAmount() { return data.get(oxygenAmount.index()); }
    @Nullable public Fluid oxygenFluid() { return FluidIds.byId(data.get(oxygenFluid.index())); }
    public int mode() { return data.get(mode.index()); }
    public boolean starting() { return data.get(starting.index()) != 0; }
    public int countdown() { return data.get(countdown.index()); }
    public int fuelRequired() { return data.get(fuelRequired.index()); }
    public boolean hasRocket() { return data.get(hasRocket.index()) != 0; }
    /** 0 = not required, 1 = required but missing, 2 = present. */
    public int designator() { return data.get(designator.index()); }
    /** 0 = not required, 1 = module missing, 2 = present. */
    public int orbital() { return data.get(orbital.index()); }
    /** 0 = not required, 1 = payload missing, 2 = present. */
    public int satellite() { return data.get(satellite.index()); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) {
            return false;
        }
        switch (id) {
            case BUTTON_MODE -> behavior.setMode(behavior.mode() == 0 ? 1 : 0);
            case BUTTON_START -> behavior.startCountdown(be);
            default -> {
                return false;
            }
        }
        be.setChanged();
        return true;
    }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
