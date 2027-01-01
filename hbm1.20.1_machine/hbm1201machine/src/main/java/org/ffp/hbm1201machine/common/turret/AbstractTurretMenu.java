package org.ffp.hbm1201machine.common.turret;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.Nullable;

/**
 * Shared turret panel layout from old {@code ContainerTurretBase}: AI chip at (98,27), a 3x3
 * ammo grid at (79,62), battery at (152,99) and the player inventory at 140/198 inside the
 * 176x222 sheet. Subclasses only pass their menu type and block entity.
 */
public abstract class AbstractTurretMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = AbstractTurretBlockEntity.ITEM_SLOTS;
    public static final int BUTTON_PLAYERS = 0;
    public static final int BUTTON_ANIMALS = 1;
    public static final int BUTTON_MOBS = 2;
    public static final int BUTTON_MACHINES = 3;
    /** Old {@code handleButtonPacket(meta 5)}: cycle the firing mode. */
    public static final int BUTTON_MODE = 4;

    protected final AbstractTurretBlockEntity turret;

    protected AbstractTurretMenu(@Nullable MenuType<?> type, int windowId, Inventory inventory,
                                 AbstractTurretBlockEntity turret) {
        super(type, windowId);
        this.turret = turret;

        IItemHandler handler = turret.ammoHandler();
        addSlot(new SlotItemHandler(handler, AbstractTurretBlockEntity.SLOT_CHIP, 98, 27) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ModItems.isTurretChip(stack);
            }
        });
        for (int i = 0; i < AbstractTurretBlockEntity.AMMO_SLOTS; i++) {
            int index = AbstractTurretBlockEntity.SLOT_AMMO_START + i;
            addSlot(new SlotItemHandler(handler, index,
                79 + (i % 3) * 18, 62 + (i / 3) * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return turret.isAmmo(stack);
                }
            });
        }
        addSlot(new SlotItemHandler(handler, AbstractTurretBlockEntity.SLOT_BATTERY, 152, 99) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            }
        });
        addPlayerInventory(inventory, 140, 198);
    }

    public AbstractTurretBlockEntity blockEntity() {
        return this.turret;
    }

    public int energy() {
        return this.turret.energy();
    }

    public int capacity() {
        return this.turret.energyCapacity();
    }

    public int flags() {
        return this.turret.flags();
    }

    public int modeCount() {
        return this.turret.modeCount();
    }

    public int mode() {
        return this.turret.mode();
    }

    public String modeKey() {
        return this.turret.modeKey();
    }

    /** Extra status lines drawn on the panel (empty by default). */
    public java.util.List<net.minecraft.network.chat.Component> extraStatus() {
        return java.util.List.of();
    }

    /** Row of the old 18x18 mode overlay on the sheet (u=210), or -1 when none is drawn. */
    public int modeOverlayRow() {
        return -1;
    }

    public int ammoCount() {
        return this.turret.ammoCount();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < BUTTON_PLAYERS || id > BUTTON_MODE) return false;
        if (id == BUTTON_MODE && this.turret.modeCount() <= 1) return false;
        this.turret.handleButton(id);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(this.turret.getLevel(),
            this.turret.getBlockPos()), player, this.turret.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, this.slots.size(), true);
        } else if (ModItems.isTurretChip(stack)) {
            moved = moveItemStackTo(stack, AbstractTurretBlockEntity.SLOT_CHIP,
                AbstractTurretBlockEntity.SLOT_CHIP + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, AbstractTurretBlockEntity.SLOT_BATTERY,
                AbstractTurretBlockEntity.SLOT_BATTERY + 1, false);
        } else {
            moved = moveItemStackTo(stack, AbstractTurretBlockEntity.SLOT_AMMO_START,
                AbstractTurretBlockEntity.SLOT_AMMO_START + AbstractTurretBlockEntity.AMMO_SLOTS,
                false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
