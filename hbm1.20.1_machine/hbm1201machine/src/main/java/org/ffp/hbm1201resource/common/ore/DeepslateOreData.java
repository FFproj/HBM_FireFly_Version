package org.ffp.hbm1201resource.common.ore;

import java.util.List;

/** Generated CE-style deepslate twins (ore_<mat>_deepslate), hardness x1.5 — do not edit by hand. */
public final class DeepslateOreData {

    public record Info(String id, String baseOre, float hardness, float resistance) {}

    public static final List<Info> ALL = List.of(
        new Info("ore_uranium_deepslate", "ore_uranium", 7.5F, 10F),
        new Info("ore_titanium_deepslate", "ore_titanium", 7.5F, 10F),
        new Info("ore_sulfur_deepslate", "ore_sulfur", 7.5F, 10F),
        new Info("ore_thorium_deepslate", "ore_thorium", 7.5F, 10F),
        new Info("ore_niter_deepslate", "ore_niter", 7.5F, 10F),
        new Info("ore_copper_deepslate", "ore_copper", 7.5F, 10F),
        new Info("ore_tungsten_deepslate", "ore_tungsten", 7.5F, 10F),
        new Info("ore_aluminium_deepslate", "ore_aluminium", 7.5F, 10F),
        new Info("ore_fluorite_deepslate", "ore_fluorite", 7.5F, 10F),
        new Info("ore_lead_deepslate", "ore_lead", 7.5F, 10F),
        new Info("ore_beryllium_deepslate", "ore_beryllium", 7.5F, 15F),
        new Info("ore_rare_deepslate", "ore_rare", 7.5F, 10F),
        new Info("ore_cobalt_deepslate", "ore_cobalt", 7.5F, 10F),
        new Info("ore_cinnebar_deepslate", "ore_cinnebar", 7.5F, 10F),
        new Info("ore_lignite_deepslate", "ore_lignite", 7.5F, 15F),
        new Info("ore_asbestos_deepslate", "ore_asbestos", 7.5F, 15F)
    );

    private DeepslateOreData() {}
}
