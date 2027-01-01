package org.ffp.hbm1201resource.common.init;

import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.material.Material;
import com.fireflytech.core.api.material.MaterialProps;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.common.material.MaterialData;
import org.ffp.hbm1201resource.common.material.MaterialInfo;

import java.util.Set;

/**
 * Registers all legacy materials into the core material registry. Colors/autogen shapes live in
 * {@link MaterialData}; core only stores physical props used by machines/radiation.
 */
public final class ModMaterials {

    private static final Set<String> RADIOACTIVE = Set.of(
        "uranium", "u233", "u235", "u238", "th232", "thorium", "plutonium", "rgp",
        "pu238", "pu239", "pu240", "pu241", "rga", "am241", "am242", "neptunium",
        "polonium", "technetium", "radium", "actinium", "co60", "au198", "pb209",
        "schrabidium", "solinium", "schrabidate", "schraranium", "ghiorsium"
    );

    private ModMaterials() {}

    public static void registerDefaults() {
        for (MaterialInfo info : MaterialData.ALL) {
            Material.register(rl(info.id()), props(info.id()));
        }
    }

    private static MaterialProps props(String id) {
        if ("uranium".equals(id)) return MaterialProps.of(19.1, 1132.0, 27.5, 1.0);
        if ("th232".equals(id) || "thorium".equals(id)) return MaterialProps.of(11.7, 1750.0, 54.0, 0.05);
        return MaterialProps.of(1.0, 1000.0, 1.0, RADIOACTIVE.contains(id) ? 1.0 : 0.0);
    }

    private static ResourceLocation rl(String name) {
        return new ResourceLocation(Hbm1201resource.MODID, name);
    }
}
