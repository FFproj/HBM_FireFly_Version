package org.ffp.hbm1201nuclear.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.recipe.AnvilSmithingRecipe;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerAnvil}: two input slots and one result. The MVP implements the rename
 * smithing recipe (item + name tag with a custom name); the old construction/mold recipes are
 * follow-ups.
 */
public class AnvilMenu extends BaseMenu {

    private final SimpleContainer input = new SimpleContainer(2);
    private final SimpleContainer result = new SimpleContainer(1);
    private final Player player;
    private final int tier;

    public AnvilMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, buf.readVarInt());
    }

    public AnvilMenu(int windowId, Inventory inventory, int tier) {
        super(ModMenus.ANVIL.get(), windowId);
        this.player = inventory.player;
        this.tier = tier;
        addSlot(new Slot(input, 0, 17, 27));
        addSlot(new Slot(input, 1, 53, 27));
        addSlot(new OutputSlot(result, 0, 89, 27, this));
        addPlayerInventory(inventory, 140);
        slotsChanged(input);
    }

    public int tier() {
        return tier;
    }

    /** Recompute the result after an out-of-band input write (JEI transfer). */
    public void refreshResult() {
        slotsChanged(input);
    }

    @Override
    public void slotsChanged(Container container) {
        if (container == result) return;
        ItemStack left = input.getItem(0);
        ItemStack right = input.getItem(1);
        ItemStack renamed = rename(left, right);
        if (!renamed.isEmpty()) {
            result.setItem(0, renamed);
            return;
        }
        result.setItem(0, smith(player == null ? null : player.level(), left, right, tier));
    }

    /** First data-driven smithing recipe that matches the two slots, or {@code null}. */
    @Nullable
    public static AnvilSmithingRecipe findSmithing(Level level, ItemStack left, ItemStack right,
                                                   int tier) {
        if (level == null) return null;
        for (AnvilSmithingRecipe recipe : level.getRecipeManager()
                .getAllRecipesFor(ModRecipeTypes.ANVIL_SMITHING.get())) {
            if (recipe.matchSlots(left, right, tier) != null) return recipe;
        }
        return null;
    }

    /** Result of the rename or data-driven smithing recipe, or {@link ItemStack#EMPTY}. */
    public static ItemStack smith(Level level, ItemStack left, ItemStack right, int tier) {
        AnvilSmithingRecipe recipe = findSmithing(level, left, right, tier);
        return recipe == null ? ItemStack.EMPTY : recipe.result();
    }

    /** Old {@code AnvilSmithingRenameRecipe}: left item + named name tag -> renamed copy. */
    public static ItemStack rename(ItemStack left, ItemStack right) {
        if (left.isEmpty() || !right.is(Items.NAME_TAG)) return ItemStack.EMPTY;
        CompoundTag tag = right.getTag();
        if (tag == null || !tag.contains("display", 10)) return ItemStack.EMPTY;
        CompoundTag display = tag.getCompound("display");
        if (!display.contains("Name", 8)) return ItemStack.EMPTY;
        String name = display.getString("Name");
        if (name.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = left.copyWithCount(1);
        out.setHoverName(net.minecraft.network.chat.Component.literal(
            "§r" + name.replace("\\&", "§")));
        return out;
    }

    /** Consumes the rename pair, or the matched smithing inputs, after the result is taken. */
    void takeResult(Player player, ItemStack stack) {
        ItemStack left = input.getItem(0);
        ItemStack right = input.getItem(1);
        if (!rename(left, right).isEmpty()) {
            input.removeItem(0, 1);
            input.removeItem(1, 1);
        } else {
            AnvilSmithingRecipe recipe = findSmithing(player.level(), left, right, tier);
            if (recipe != null) recipe.consume(input);
        }
        slotsChanged(input);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    private static final class OutputSlot extends Slot {
        private final AnvilMenu menu;

        private OutputSlot(Container container, int index, int x, int y, AnvilMenu menu) {
            super(container, index, x, y);
            this.menu = menu;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return !getItem().isEmpty();
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            menu.takeResult(player, stack);
            super.onTake(player, stack);
        }
    }
}
