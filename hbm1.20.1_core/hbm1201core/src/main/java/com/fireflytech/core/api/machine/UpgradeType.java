package com.fireflytech.core.api.machine;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Standard machine upgrade families (分析/242 §1.3). The enum covers the types the first-party
 * machines use; addons that need more can still implement {@link UpgradeItem} with their own
 * string and read it directly.
 */
public enum UpgradeType {
    SPEED,
    EFFECT,
    POWER,
    OVERDRIVE,
    FORTUNE,
    SILK_TOUCH,
    AFTERBURN;

    /** Case-insensitive match against an {@link UpgradeItem#upgradeType()} string. */
    public boolean matches(@Nullable String type) {
        if (type == null) return false;
        String value = type.toUpperCase(Locale.ROOT);
        if (name().equals(value)) return true;
        return switch (this) {
            case SILK_TOUCH -> "SILK".equals(value);
            case AFTERBURN -> "AFTERBURNER".equals(value);
            default -> false;
        };
    }

    /**
     * Data-driven recognition for addons/items without the {@link UpgradeItem} interface:
     * {@code fireflytechcore:upgrades/<type>} item tags (one tier each).
     */
    public TagKey<Item> tag() {
        return ItemTags.create(new ResourceLocation("fireflytechcore",
            "upgrades/" + name().toLowerCase(Locale.ROOT)));
    }

    @Nullable
    public static UpgradeType byName(@Nullable String type) {
        if (type == null) return null;
        for (UpgradeType value : values()) {
            if (value.matches(type)) return value;
        }
        return null;
    }
}
