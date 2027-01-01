package com.fireflytech.core.common.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Base menu for all HBM containers. Provides the standard player-inventory layout and helpers for
 * syncing 64-bit values through vanilla data slots.
 */
public abstract class BaseMenu extends AbstractContainerMenu {

    /** Player inventory x of the first column (old standard 176-wide GUI). */
    public static final int PLAYER_INV_X = 8;
    /** Main inventory y of a standard 176x166 GUI (rows at 84, 102, 120). */
    public static final int PLAYER_INV_Y = 84;
    /** Hotbar offset below the main inventory rows (old standard: +58). */
    public static final int HOTBAR_OFFSET = 58;

    protected BaseMenu(@Nullable MenuType<?> type, int windowId) {
        super(type, windowId);
    }

    /**
     * Standard player inventory for a 176x166 panel: three rows at y=84 and the hotbar at y=142
     * (same coordinates the old containers use, so old GUI sheets line up unchanged).
     */
    protected void addPlayerInventory(Inventory inventory) {
        addPlayerInventory(inventory, PLAYER_INV_Y);
    }

    /** Player inventory for a taller panel; the hotbar sits {@link #HOTBAR_OFFSET} below. */
    protected void addPlayerInventory(Inventory inventory, int mainY) {
        addPlayerInventory(inventory, mainY, mainY + HOTBAR_OFFSET);
    }

    protected void addPlayerInventory(Inventory inventory, int mainY, int hotbarY) {
        addPlayerInventoryAt(inventory, PLAYER_INV_X, mainY, hotbarY);
    }

    /**
     * Player inventory at a custom horizontal offset: the old 1.7.10
     * {@code ContainerBase#playerInv(invPlayer, x, y)} puts the three main rows at {@code y} and
     * the hotbar at {@code y + 58}. Wide panels (crates, chemical factory, assembly factory,
     * refinery, cyclotron) rely on the shifted x.
     */
    protected void addPlayerInventoryAt(Inventory inventory, int x, int mainY) {
        addPlayerInventoryAt(inventory, x, mainY, mainY + HOTBAR_OFFSET);
    }

    protected void addPlayerInventoryAt(Inventory inventory, int x, int mainY, int hotbarY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, x + col * 18, mainY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, x + col * 18, hotbarY));
        }
    }

    // --- 64-bit values over vanilla data slots -------------------------------------------------
    // ContainerData is broadcast through ClientboundContainerSetDataPacket, which writes each value
    // with FriendlyByteBuf#writeShort. Anything above 32767 therefore has to be split. Two indices
    // (low 16 bits, high 16 bits) carry an unsigned 32-bit value, which covers every HBM buffer
    // (FE/mB/TU stay far below 4.29e9); a value above 0xFFFFFFFF needs four indices or a custom
    // packet. Data-slot IDs are assigned globally in call order (each DataSlot keeps its local
    // index), so several addDataSlots calls do not collide — but keep one ContainerData per menu
    // for clarity and make getCount() constant.

    public static int longLow(long value) {
        return (int) (value & 0xFFFFL);
    }

    public static int longHigh(long value) {
        return (int) ((value >>> 16) & 0xFFFFL);
    }

    /**
     * Recombine a value split at {@code lowIndex} / {@code lowIndex + 1}. Masks both halves because
     * the client receives sign-extended shorts.
     */
    public static long longAt(ContainerData data, int lowIndex) {
        long low = data.get(lowIndex) & 0xFFFFL;
        long high = data.get(lowIndex + 1) & 0xFFFFL;
        return low | (high << 16);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    // --- data-slot probes ----------------------------------------------------------------------
    // Dev commands and smokes build a menu server-side and read the synced values. AbstractContainer
    // Menu keeps its DataSlot list private, so track the ContainerData we register instead. Indices
    // are global in registration order, exactly like the vanilla data-slot ids.

    private final List<ContainerData> trackedData = new ArrayList<>();

    @Override
    public void addDataSlots(ContainerData data) {
        trackedData.add(data);
        super.addDataSlots(data);
    }

    /** Number of data slots registered by this menu. */
    public int dataCount() {
        int total = 0;
        for (ContainerData data : trackedData) total += data.getCount();
        return total;
    }

    /** Value of one data slot (server suppliers, or the client mirror). */
    public int dataValue(int index) {
        if (index < 0) return 0;
        for (ContainerData data : trackedData) {
            int count = data.getCount();
            if (index < count) return data.get(index);
            index -= count;
        }
        return 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
