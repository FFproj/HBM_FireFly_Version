package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.hazard.GasMask;
import org.ffp.hbm1201nuclear.common.armor.ArmorModHandler;
import org.ffp.hbm1201nuclear.common.item.mods.GasMaskAttachmentModItem;

/**
 * Old {@code ItemFilter}: durability 20,000, stack size 1. Right-clicking while a gas mask is worn
 * installs it; an already installed filter is swapped back into the hand (or the inventory).
 *
 * <p>Since B2d-2 this also services {@code attachment_mask}/{@code _mono}: when the worn helmet is
 * not a gas-mask item, the filter goes into its {@code helmet_only} attachment mod and the helmet's
 * mod NBT is rewritten (old {@code ItemFilter} behaviour).</p>
 */
public class GasMaskFilterItem extends Item {

    public static final int MAX_DAMAGE = 20_000;

    public GasMaskFilterItem() {
        super(properties());
    }

    /** Kept out of the constructor: devmonitor's constructor instrumentation mishandles chains. */
    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1).durability(MAX_DAMAGE);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);

        if (helmet.getItem() instanceof GasMask mask) {
            if (level.isClientSide) return InteractionResultHolder.success(held);
            ItemStack previous = mask.filter(helmet, player);
            mask.installFilter(helmet, held);
            held.shrink(1);
            return swap(held, previous, player);
        }

        ItemStack mod = GasMaskAttachmentModItem.attachmentStackOf(helmet);
        if (mod.isEmpty()) return InteractionResultHolder.pass(held);
        GasMaskAttachmentModItem attachment = (GasMaskAttachmentModItem) mod.getItem();
        if (level.isClientSide) return InteractionResultHolder.success(held);

        ItemStack previous = attachment.filter(mod);
        attachment.installFilter(mod, held.copyWithCount(1));
        ArmorModHandler.applyMod(helmet, mod);
        held.shrink(1);
        return swap(held, previous, player);
    }

    /** Old behaviour: the installed filter's stack is replaced by the previous one. */
    private static InteractionResultHolder<ItemStack> swap(ItemStack held, ItemStack previous,
                                                          Player player) {
        if (!previous.isEmpty()) {
            if (held.isEmpty()) return InteractionResultHolder.success(previous);
            if (!player.getInventory().add(previous)) player.drop(previous, false);
        }
        return InteractionResultHolder.success(held);
    }
}
