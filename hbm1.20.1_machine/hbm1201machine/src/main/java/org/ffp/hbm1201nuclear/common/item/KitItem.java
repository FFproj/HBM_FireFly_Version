package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Supplier;

/**
 * Old {@code ItemStarterKit}: right-clicking hands out a pre-assembled bomb plus its parts.
 *
 * <p>The old kit also swapped the player's armour for a hazmat suit of the requested tier: every
 * worn piece was dropped where the player stood and replaced. The kit itself is <b>not</b>
 * consumed, matching the old item.</p>
 */
public class KitItem extends Item {

    private final List<Supplier<ItemStack>> contents;
    /** Helmet, chest, legs, boots; empty for kits that do not hand out a suit. */
    private final List<Supplier<Item>> armor;

    public KitItem(List<Supplier<ItemStack>> contents, List<Supplier<Item>> armor) {
        super(properties());
        this.contents = contents;
        this.armor = armor;
    }

    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    /** The stacks the kit hands out; used by the self-test. */
    public List<Supplier<ItemStack>> contents() {
        return contents;
    }

    /** Whether the kit equips a hazmat suit (helmet, chest, legs, boots). */
    public boolean hasArmor() {
        return armor.size() == 4;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);

        for (Supplier<ItemStack> entry : contents) {
            ItemStack given = entry.get();
            if (!player.getInventory().add(given)) {
                player.drop(given, false);
            }
        }
        if (hasArmor()) {
            equipArmor(player);
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    private void equipArmor(Player player) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET};
        for (int i = 0; i < slots.length; i++) {
            ItemStack worn = player.getItemBySlot(slots[i]);
            if (!worn.isEmpty()) {
                // Old giveHaz: the previous piece is thrown out where the player stands.
                player.drop(worn.copy(), false);
            }
            player.setItemSlot(slots[i], new ItemStack(armor.get(i).get()));
        }
    }
}
