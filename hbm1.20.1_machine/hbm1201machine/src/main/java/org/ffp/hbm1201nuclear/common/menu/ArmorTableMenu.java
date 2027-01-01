package org.ffp.hbm1201nuclear.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201nuclear.common.armor.ArmorModHandler;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/**
 * Old {@code ContainerArmorTable}: nine upgrade slots around one armor piece.
 *
 * <p>The old container had no block entity — the work happened live in the slots and closing the
 * screen ejected everything. That behaviour is kept: installing/removing a mod rewrites the armor
 * stack's NBT immediately, and {@link #removed(Player)} drops the armor plus any mod left in the
 * grid (after stripping it from the armor).</p>
 */
public class ArmorTableMenu extends AbstractContainerMenu {

    public static final int ARMOR_SLOT = ArmorModType.MOD_SLOTS;

    /**
     * Old slot coordinates minus the 22px armor strip: the strip's player-armor slots let players
     * take their worn set out of the GUI, which reads as a duplicated set (user report 2026-11-19),
     * so the strip and its slots are gone.
     */
    private static final int[][] MOD_SLOT_POS = {
        {26, 27}, {62, 27}, {98, 27}, {134, 45}, {134, 81},
        {98, 99}, {62, 99}, {26, 99}, {8, 63}
    };

    private final SimpleContainer upgrades = new SimpleContainer(ArmorModType.MOD_SLOTS);
    private final SimpleContainer armor = new SimpleContainer(1);
    private final ContainerLevelAccess access;
    private final Player player;

    public ArmorTableMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    public ArmorTableMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenus.ARMOR_TABLE.get(), containerId);
        this.player = inventory.player;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);

        for (int i = 0; i < ArmorModType.MOD_SLOTS; i++) {
            addSlot(new UpgradeSlot(upgrades, i, MOD_SLOT_POS[i][0], MOD_SLOT_POS[i][1]));
        }
        addSlot(new ArmorSlot(armor, 0, 44, 63));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        }
    }

    public ItemStack armorStack() {
        return armor.getItem(0);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.ARMOR_TABLE.get());
    }

    // ------------------------------------------------------------------ quick move

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index <= ARMOR_SLOT) {
            if (!moveItemStackTo(stack, ARMOR_SLOT + 1, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof ArmorItem) {
            if (!moveItemStackTo(stack, ARMOR_SLOT, ARMOR_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof ArmorModItem mod) {
            int target = mod.type().index();
            if (!moveItemStackTo(stack, target, target + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    // ------------------------------------------------------------------ close

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide) return;

        ItemStack armorStack = armor.getItem(0);
        for (int i = 0; i < ArmorModType.MOD_SLOTS; i++) {
            ItemStack mod = upgrades.removeItemNoUpdate(i);
            if (mod.isEmpty()) continue;
            if (ArmorModHandler.isApplicable(armorStack, mod)) {
                uninstall(armorStack, i);
            }
            player.drop(mod, false);
        }
        ItemStack takenArmor = armor.removeItemNoUpdate(0);
        if (!takenArmor.isEmpty()) player.drop(takenArmor, false);
    }

    // ------------------------------------------------------------------ slots

    private void clearGrid() {
        for (int i = 0; i < ArmorModType.MOD_SLOTS; i++) {
            upgrades.setItem(i, ItemStack.EMPTY);
        }
    }

    /** Removes the mod from the armor ({@code removeMod} runs the mod's onRemoved hook). */
    private void uninstall(ItemStack armorStack, int index) {
        ArmorModHandler.removeMod(armorStack, index);
    }

    /** One of the nine upgrade slots; the index is the {@link ArmorModType} ordinal. */
    private final class UpgradeSlot extends Slot {

        private final int index;

        UpgradeSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.index = index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            ItemStack armorStack = armor.getItem(0);
            if (armorStack.isEmpty() || !(stack.getItem() instanceof ArmorModItem mod)) {
                return false;
            }
            return mod.type().index() == index && ArmorModHandler.isApplicable(armorStack, stack);
        }

        @Override
        public void set(ItemStack stack) {
            super.set(stack);
            if (player.level().isClientSide) return;
            ItemStack armorStack = armor.getItem(0);
            if (armorStack.isEmpty()) return;
            if (stack.isEmpty()) {
                uninstall(armorStack, index);
                return;
            }
            if (!ArmorModHandler.isApplicable(armorStack, stack)) return;
            ArmorModHandler.applyMod(armorStack, stack);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            super.onTake(player, stack);
            if (player.level().isClientSide) return;
            ItemStack armorStack = armor.getItem(0);
            if (!armorStack.isEmpty() && ArmorModHandler.isApplicable(armorStack, stack)) {
                uninstall(armorStack, index);
            }
        }
    }

    /** The single armor slot: inserting a piece loads its installed mods into the grid. */
    private final class ArmorSlot extends Slot {

        ArmorSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof ArmorItem;
        }

        @Override
        public void set(ItemStack stack) {
            super.set(stack);
            if (player.level().isClientSide) return;
            if (stack.isEmpty()) {
                clearGrid();
                return;
            }
            ItemStack[] mods = ArmorModHandler.pryMods(stack);
            for (int i = 0; i < ArmorModType.MOD_SLOTS; i++) {
                upgrades.setItem(i, mods[i]);
            }
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            super.onTake(player, stack);
            if (player.level().isClientSide) return;
            for (int i = 0; i < ArmorModType.MOD_SLOTS; i++) {
                ItemStack mod = upgrades.getItem(i);
                if (!mod.isEmpty() && ArmorModHandler.isApplicable(stack, mod)) {
                    upgrades.setItem(i, ItemStack.EMPTY);
                }
            }
        }
    }

    /** Exposed for the screen's tooltip hints. */
    public List<Slot> upgradeSlots() {
        return slots.subList(0, ArmorModType.MOD_SLOTS);
    }
}
