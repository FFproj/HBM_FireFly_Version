package org.ffp.hbm1201resource.common.material;

import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.material.MoltenMaterial;
import com.fireflytech.core.api.material.MoltenMaterial.SmeltingBehavior;
import com.fireflytech.core.api.material.MoltenMaterials;
import org.ffp.hbm1201resource.Hbm1201resource;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Registers the legacy material table into the core foundry registry. Smelting behaviour and
 * {@code smeltsInto} conversions are transcribed from the old {@code Mats} definitions (the tsv
 * only carries colors/shapes).
 */
public final class MoltenRegistration {

    /** Old {@code makeNonSmeltable}: items convert, but the material itself never melts. */
    private static final Set<String> NON_SMELTABLE = Set.of(
        "wood", "ivory", "coal", "lignite", "diamond", "bauxite", "cryolite", "ilmenite",
        "emerald", "sodalite", "sulfur", "kno", "fluorite", "phosphorus", "chlorocalcite",
        "molysite", "cinnabar", "asbestos", "rareearth", "polymer", "bakelite", "rubber",
        "hardplastic", "pvc"
    );

    /** Old {@code makeAdditive}: melts, but cannot be poured/cast (alloy additive only). */
    private static final Set<String> ADDITIVE = Set.of("carbon", "hematite", "malachite", "flux");

    /** old {@code setConversion(target, convIn, convOut)}; everything else smelts into itself. */
    private static final Map<String, Conversion> CONVERSIONS = conversions();

    private record Conversion(String target, int convIn, int convOut) {}

    private MoltenRegistration() {}

    public static void registerDefaults() {
        for (MaterialInfo info : MaterialData.ALL) {
            String id = info.id();
            Conversion conversion = CONVERSIONS.get(id);
            String target = conversion == null ? id : conversion.target();
            int convIn = conversion == null ? 1 : conversion.convIn();
            int convOut = conversion == null ? 1 : conversion.convOut();

            SmeltingBehavior behavior = NON_SMELTABLE.contains(id) ? SmeltingBehavior.NOT_SMELTABLE
                : ADDITIVE.contains(id) ? SmeltingBehavior.ADDITIVE
                : SmeltingBehavior.SMELTABLE;

            MoltenMaterials.register(new MoltenMaterial(
                rl(id), info.colorLight(), info.colorDark(), info.colorMolten(),
                behavior, rl(target), convIn, convOut));
        }
        Hbm1201resource.LOGGER.info("[hbm-foundry] registered {} molten materials",
            MoltenMaterials.count());
    }

    public static ResourceLocation rl(String id) {
        return new ResourceLocation(Hbm1201resource.MODID, id);
    }

    private static Map<String, Conversion> conversions() {
        Map<String, Conversion> map = new HashMap<>();
        map.put("coal", new Conversion("carbon", 2, 1));
        map.put("lignite", new Conversion("carbon", 3, 1));
        map.put("coalcoke", new Conversion("carbon", 4, 3));
        map.put("petcoke", new Conversion("carbon", 4, 3));
        map.put("ligcoke", new Conversion("carbon", 4, 3));
        map.put("graphite", new Conversion("carbon", 1, 1));
        map.put("diamond", new Conversion("carbon", 1, 1));
        map.put("emerald", new Conversion("beryllium", 4, 3));
        return Map.copyOf(map);
    }
}
