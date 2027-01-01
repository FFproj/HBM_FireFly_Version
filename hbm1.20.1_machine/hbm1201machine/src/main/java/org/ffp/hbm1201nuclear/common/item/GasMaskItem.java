package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.hazard.GasMask;
import com.fireflytech.core.api.hazard.ProtectionClass;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Old {@code ArmorGasMask} / {@code ArmorLiquidatorMask}: a helmet that accepts a filter.
 *
 * <p>The filter lives in the old {@code hfrFilter} NBT key. Protection comes from the filter's
 * registered {@link ProtectionClass}es minus this mask's blacklist; the old masks all blacklist
 * {@code GAS_BLISTERING} except the full-hood liquidator helmet, which has no blacklist.</p>
 */
public class GasMaskItem extends LegacyArmorItem implements GasMask {

    /** Old {@code ArmorUtil.FILTERK_KEY}. */
    public static final String FILTER_TAG = "hfrFilter";

    private final Set<ProtectionClass> blacklist;

    public GasMaskItem(ArmorMaterial material, ArmorItem.Type type,
                       Properties properties, @Nullable String armorTexture,
                       ProtectionClass... blacklist) {
        super(material, type, properties, armorTexture);
        if (blacklist.length == 0) {
            this.blacklist = Collections.emptySet();
        } else {
            this.blacklist = Collections.unmodifiableSet(EnumSet.copyOf(List.of(blacklist)));
        }
    }

    // ------------------------------------------------------------------ filter storage

    public static ItemStack readFilter(ItemStack mask) {
        CompoundTag tag = mask.getTag();
        if (tag == null || !tag.contains(FILTER_TAG)) return ItemStack.EMPTY;
        return ItemStack.of(tag.getCompound(FILTER_TAG));
    }

    public static void writeFilter(ItemStack mask, ItemStack filter) {
        CompoundTag tag = mask.getOrCreateTag();
        CompoundTag saved = new CompoundTag();
        filter.copyWithCount(1).save(saved);
        tag.put(FILTER_TAG, saved);
    }

    public static ItemStack clearFilter(ItemStack mask) {
        ItemStack current = readFilter(mask);
        CompoundTag tag = mask.getTag();
        if (tag != null) {
            tag.remove(FILTER_TAG);
            if (tag.isEmpty()) mask.setTag(null);
        }
        return current;
    }

    // ------------------------------------------------------------------ GasMask

    @Override
    public ItemStack filter(ItemStack mask, @Nullable LivingEntity entity) {
        return readFilter(mask);
    }

    @Override
    public Set<ProtectionClass> blacklist(ItemStack mask, @Nullable LivingEntity entity) {
        return blacklist;
    }

    @Override
    public void installFilter(ItemStack mask, ItemStack filter) {
        writeFilter(mask, filter);
    }

    @Override
    public ItemStack removeFilter(ItemStack mask) {
        return clearFilter(mask);
    }

    // ------------------------------------------------------------------ behavior

    /** Old sneak + right-click on the mask removes the filter. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            ItemStack removed = removeFilter(stack);
            if (!removed.isEmpty()) {
                if (!level.isClientSide) {
                    if (!player.getInventory().add(removed)) player.drop(removed, false);
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        ItemStack filter = readFilter(stack);
        if (filter.isEmpty()) {
            tooltip.add(Component.translatable("item.hbm1201nuclear.gas_mask.no_filter")
                .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("item.hbm1201nuclear.gas_mask.filter",
                filter.getHoverName()).withStyle(ChatFormatting.GREEN));
        }
        if (!blacklist.isEmpty()) {
            tooltip.add(Component.translatable("item.hbm1201nuclear.gas_mask.blacklist")
                .withStyle(ChatFormatting.RED));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
