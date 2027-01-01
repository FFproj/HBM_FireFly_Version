package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.item.Item;

/**
 * Old {@code ItemOreDensityScanner}. The HUD readout (six densities, average tier, bore fluid)
 * is drawn client-side by {@code BedrockOreHudOverlay}; this item is just the marker.
 */
public class OreDensityScannerItem extends Item {

    public OreDensityScannerItem(Properties properties) {
        super(properties);
    }
}
