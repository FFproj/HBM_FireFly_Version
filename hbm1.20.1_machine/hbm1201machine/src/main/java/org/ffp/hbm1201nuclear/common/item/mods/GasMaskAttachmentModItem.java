package org.ffp.hbm1201nuclear.common.item.mods;

import com.fireflytech.core.api.hazard.ProtectionClass;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModHandler;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;
import org.ffp.hbm1201nuclear.common.item.GasMaskItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Old {@code ItemModGasmask} (attachment_mask / attachment_mask_mono): screws a gas mask onto any
 * helmet in the {@code helmet_only} slot.
 *
 * <p>The filter lives on the mod stack under the same {@code hfrFilter} key as the mask items; the
 * content module's {@code ProtectionRegistry} filter provider reads it per helmet. Rendering uses
 * the M65 model with the mono texture for the mono variant.</p>
 */
public class GasMaskAttachmentModItem extends ArmorModItem {

    private final boolean mono;
    private final Set<ProtectionClass> blacklist;

    public GasMaskAttachmentModItem(boolean mono) {
        super(ArmorModType.HELMET_ONLY, true, false, false, false);
        this.mono = mono;
        this.blacklist = mono
            ? Collections.unmodifiableSet(EnumSet.of(ProtectionClass.GAS_LUNG,
                ProtectionClass.GAS_BLISTERING, ProtectionClass.BACTERIA))
            : Collections.unmodifiableSet(EnumSet.of(ProtectionClass.GAS_BLISTERING));
    }

    public boolean mono() {
        return mono;
    }

    public Set<ProtectionClass> blacklist() {
        return blacklist;
    }

    public ItemStack filter(ItemStack mod) {
        return GasMaskItem.readFilter(mod);
    }

    public void installFilter(ItemStack mod, ItemStack filter) {
        GasMaskItem.writeFilter(mod, filter);
    }

    public ItemStack removeFilter(ItemStack mod) {
        return GasMaskItem.clearFilter(mod);
    }

    /** The attachment installed on a helmet, or {@code null}. */
    @Nullable
    public static GasMaskAttachmentModItem attachmentOf(ItemStack helmet) {
        return ArmorModHandler.modOf(helmet, ArmorModType.HELMET_ONLY).getItem()
            instanceof GasMaskAttachmentModItem attachment ? attachment : null;
    }

    /** The installed attachment stack (for NBT writes + filter reads), or empty. */
    public static ItemStack attachmentStackOf(ItemStack helmet) {
        ItemStack mod = ArmorModHandler.modOf(helmet, ArmorModType.HELMET_ONLY);
        return mod.getItem() instanceof GasMaskAttachmentModItem ? mod : ItemStack.EMPTY;
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("tooltip.hbm1201nuclear.armor_mod.gas_mask").withStyle(ChatFormatting.GREEN));
        ItemStack filter = filter(mod);
        if (filter.isEmpty()) {
            lines.add(Component.translatable("item.hbm1201nuclear.gas_mask.no_filter")
                .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            lines.add(Component.translatable("item.hbm1201nuclear.gas_mask.filter",
                filter.getHoverName()).withStyle(ChatFormatting.GREEN));
        }
        if (!blacklist.isEmpty()) {
            lines.add(Component.translatable("item.hbm1201nuclear.gas_mask.blacklist")
                .withStyle(ChatFormatting.RED));
        }
        return lines;
    }
}
