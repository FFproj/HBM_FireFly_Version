package org.ffp.hbm1201machine.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.RadarBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerMachineRadarNT} (216x234 panel):
 *
 * <pre>0..7 sat_relay/linker slots at (26 + i*18, 17), 8 screen linker at (26, 44),
 * 9 battery at (152, 44); player inventory at y=103, hotbar at y=161.</pre>
 *
 * <p>The old GUI is a plain {@code GuiScreen} with manual hit boxes; in the port the side toggles
 * are menu buttons 0..6 (missiles, shells, players, smart, red, map, clear).
 */
public class RadarMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = RadarBehavior.SLOT_COUNT;

    public static final int BUTTON_MISSILES = 0;
    public static final int BUTTON_SHELLS = 1;
    public static final int BUTTON_PLAYERS = 2;
    public static final int BUTTON_SMART = 3;
    public static final int BUTTON_RED = 4;
    public static final int BUTTON_MAP = 5;
    public static final int BUTTON_CLEAR = 6;

    private final MachineBlockEntity be;
    private final boolean remote;
    @Nullable
    private final RadarBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle capacity;
    private final MenuDataBuilder.Handle missiles;
    private final MenuDataBuilder.Handle shells;
    private final MenuDataBuilder.Handle players;
    private final MenuDataBuilder.Handle smart;
    private final MenuDataBuilder.Handle red;
    private final MenuDataBuilder.Handle map;
    private final MenuDataBuilder.Handle powered;
    private final MenuDataBuilder.Handle jammed;

    public RadarMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()),
            // A linked radar screen opens this menu remotely; older callers send only the pos.
            buf.readableBytes() > 0 && buf.readBoolean());
    }

    public RadarMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        this(windowId, inventory, be, false);
    }

    private RadarMenu(int windowId, Inventory inventory, MachineBlockEntity be,
                      boolean remote) {
        super(ModMenus.RADAR.get(), windowId);
        this.be = be;
        this.remote = remote;
        this.behavior = be.behavior() instanceof RadarBehavior radar ? radar : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(RadarBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.capacity = builder.longValue(be::getMaxEnergyStoredLong);
        this.missiles = builder.intValue(
            () -> behavior != null && behavior.scanMissiles ? 1 : 0);
        this.shells = builder.intValue(
            () -> behavior != null && behavior.scanShells ? 1 : 0);
        this.players = builder.intValue(
            () -> behavior != null && behavior.scanPlayers ? 1 : 0);
        this.smart = builder.intValue(
            () -> behavior != null && behavior.smartMode ? 1 : 0);
        this.red = builder.intValue(
            () -> behavior != null && behavior.redMode ? 1 : 0);
        this.map = builder.intValue(
            () -> behavior != null && behavior.showMap ? 1 : 0);
        this.powered = builder.intValue(
            () -> behavior != null && behavior.isPowered() ? 1 : 0);
        this.jammed = builder.intValue(
            () -> behavior != null && behavior.isJammed() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        for (int i = 0; i < 8; i++) {
            addSlot(new SlotItemHandler(machineInventory, i, 26 + i * 18, 17));
        }
        addSlot(new SlotItemHandler(machineInventory, 8, 26, 44));
        addSlot(new SlotItemHandler(machineInventory, 9, 152, 44));
        addPlayerInventory(inventory, 103, 161);

        if (!client && behavior != null && inventory.player instanceof ServerPlayer serverPlayer) {
            behavior.addMapViewer(serverPlayer);
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (behavior != null && player instanceof ServerPlayer serverPlayer) {
            behavior.removeMapViewer(serverPlayer);
        }
    }

    public boolean remote() {
        return remote;
    }

    @Override
    public boolean stillValid(Player player) {
        // Old TileEntityMachineBase#getUseRange() = 12 (vanilla's 8 would close the GUI early).
        if (be.getLevel() == null) return false;
        BlockPos pos = be.getBlockPos();
        if (!be.getLevel().getBlockState(pos).is(be.getBlockState().getBlock())) return false;
        if (remote) return true; // opened through a linked radar screen
        return player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
            <= 12.0D * 12.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // Old container routed batteries to slot 9 and everything else to slots 0..8.
            if (stack.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
                .isPresent()) {
                if (!moveItemStackTo(stack, RadarBehavior.SLOT_BATTERY,
                    RadarBehavior.SLOT_BATTERY + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, 0, RadarBehavior.SLOT_BATTERY, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null || !behavior.guiButton(id)) {
            return false;
        }
        be.setChanged();
        broadcastChanges();
        return true;
    }

    public long energyStored() {
        return longAt(data, energy.index());
    }

    public long energyCapacity() {
        return longAt(data, capacity.index());
    }

    public boolean scanMissiles() { return data.get(missiles.index()) != 0; }
    public boolean scanShells() { return data.get(shells.index()) != 0; }
    public boolean scanPlayers() { return data.get(players.index()) != 0; }
    public boolean smartMode() { return data.get(smart.index()) != 0; }
    public boolean redMode() { return data.get(red.index()) != 0; }
    public boolean showMap() { return data.get(map.index()) != 0; }
    public boolean powered() { return data.get(powered.index()) != 0; }
    public boolean jammed() { return data.get(jammed.index()) != 0; }

    public BlockPos position() {
        return be.getBlockPos();
    }

    /** Scan range, mirrored from the behaviour (the large radar overrides it). */
    public int range() {
        return behavior == null ? 1000 : behavior.range();
    }
}
