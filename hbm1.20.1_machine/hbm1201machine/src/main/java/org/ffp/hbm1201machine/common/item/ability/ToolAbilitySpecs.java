package org.ffp.hbm1201machine.common.item.ability;

import java.util.List;

import org.ffp.hbm1201machine.common.item.ability.ToolAbilitySpec.Area;
import org.ffp.hbm1201machine.common.item.ability.ToolAbilitySpec.AreaEntry;
import org.ffp.hbm1201machine.common.item.ability.ToolAbilitySpec.Harvest;
import org.ffp.hbm1201machine.common.item.ability.ToolAbilitySpec.HarvestEntry;

/** Ability lists copied from the old {@code ModItems} definitions for the T2 tools. */
public final class ToolAbilitySpecs {

    private static final List<AreaEntry> COBALT_AREAS = List.of(
        new AreaEntry(Area.RECURSION, 1));
    private static final List<HarvestEntry> COBALT_HARVESTS = List.of(
        new HarvestEntry(Harvest.SILK, 0),
        new HarvestEntry(Harvest.LUCK, 0));

    private static final List<AreaEntry> DECORATED_AREAS = List.of(
        new AreaEntry(Area.RECURSION, 1),
        new AreaEntry(Area.HAMMER, 0),
        new AreaEntry(Area.HAMMER_FLAT, 0));
    private static final List<HarvestEntry> DECORATED_HARVESTS = List.of(
        new HarvestEntry(Harvest.SILK, 0),
        new HarvestEntry(Harvest.LUCK, 2));

    private static final List<AreaEntry> STARMETAL_AREAS = List.of(
        new AreaEntry(Area.RECURSION, 3),
        new AreaEntry(Area.HAMMER, 1),
        new AreaEntry(Area.HAMMER_FLAT, 1));
    private static final List<HarvestEntry> STARMETAL_HARVESTS = List.of(
        new HarvestEntry(Harvest.SILK, 0),
        new HarvestEntry(Harvest.LUCK, 4));

    private static final List<AreaEntry> BISMUTH_AREAS = List.of(
        new AreaEntry(Area.RECURSION, 1),
        new AreaEntry(Area.HAMMER, 1),
        new AreaEntry(Area.HAMMER_FLAT, 1));
    private static final List<HarvestEntry> BISMUTH_HARVESTS = List.of(
        new HarvestEntry(Harvest.SHREDDER, 0),
        new HarvestEntry(Harvest.LUCK, 1),
        new HarvestEntry(Harvest.SILK, 0));

    private static final List<AreaEntry> VOLCANIC_AREAS = List.of(
        new AreaEntry(Area.RECURSION, 1),
        new AreaEntry(Area.HAMMER, 1),
        new AreaEntry(Area.HAMMER_FLAT, 1));
    private static final List<HarvestEntry> VOLCANIC_HARVESTS = List.of(
        new HarvestEntry(Harvest.SMELTER, 0),
        new HarvestEntry(Harvest.LUCK, 2),
        new HarvestEntry(Harvest.SILK, 0));

    private static final List<AreaEntry> CHLOROPHYTE_AREAS = List.of(
        new AreaEntry(Area.RECURSION, 1),
        new AreaEntry(Area.HAMMER, 1),
        new AreaEntry(Area.HAMMER_FLAT, 1));
    private static final List<HarvestEntry> CHLOROPHYTE_HARVESTS = List.of(
        new HarvestEntry(Harvest.LUCK, 3),
        new HarvestEntry(Harvest.CENTRIFUGE, 0),
        new HarvestEntry(Harvest.MERCURY, 0));

    private static final List<AreaEntry> MESE_AREAS = List.of(
        new AreaEntry(Area.RECURSION, 2),
        new AreaEntry(Area.HAMMER, 2),
        new AreaEntry(Area.HAMMER_FLAT, 2),
        new AreaEntry(Area.EXPLOSION, 3));
    private static final List<HarvestEntry> MESE_HARVESTS = List.of(
        new HarvestEntry(Harvest.CRYSTALLIZER, 0),
        new HarvestEntry(Harvest.SILK, 0),
        new HarvestEntry(Harvest.LUCK, 5));

    public static final ToolAbilitySpec COBALT_PICKAXE =
        new ToolAbilitySpec(COBALT_AREAS, COBALT_HARVESTS, 0, -1, -1, -1, false);
    public static final ToolAbilitySpec COBALT_AXE =
        new ToolAbilitySpec(COBALT_AREAS, COBALT_HARVESTS, 0, -1, -1, -1, true);
    public static final ToolAbilitySpec COBALT_SHOVEL =
        new ToolAbilitySpec(COBALT_AREAS, COBALT_HARVESTS, 0, -1, -1, -1, false);

    public static final ToolAbilitySpec COBALT_DECORATED_PICKAXE =
        new ToolAbilitySpec(DECORATED_AREAS, DECORATED_HARVESTS, 0, -1, -1, -1, false);
    public static final ToolAbilitySpec COBALT_DECORATED_AXE =
        new ToolAbilitySpec(DECORATED_AREAS, DECORATED_HARVESTS, 0, -1, -1, -1, true);
    public static final ToolAbilitySpec COBALT_DECORATED_SHOVEL =
        new ToolAbilitySpec(DECORATED_AREAS, DECORATED_HARVESTS, 0, -1, -1, -1, false);

    /** Old starmetal tools apply STUN 1: three seconds of slowness/weakness. */
    public static final ToolAbilitySpec STARMETAL_PICKAXE =
        new ToolAbilitySpec(STARMETAL_AREAS, STARMETAL_HARVESTS, 3, -1, -1, -1, false);
    public static final ToolAbilitySpec STARMETAL_AXE =
        new ToolAbilitySpec(STARMETAL_AREAS, STARMETAL_HARVESTS, 3, -1, -1, -1, true);
    public static final ToolAbilitySpec STARMETAL_SHOVEL =
        new ToolAbilitySpec(STARMETAL_AREAS, STARMETAL_HARVESTS, 3, -1, -1, -1, false);

    public static final ToolAbilitySpec BISMUTH_PICKAXE =
        new ToolAbilitySpec(BISMUTH_AREAS, BISMUTH_HARVESTS, 5, 0, -1, -1, true);
    public static final ToolAbilitySpec BISMUTH_AXE =
        new ToolAbilitySpec(BISMUTH_AREAS, BISMUTH_HARVESTS, 10, 1, -1, -1, true);

    public static final ToolAbilitySpec VOLCANIC_PICKAXE =
        new ToolAbilitySpec(VOLCANIC_AREAS, VOLCANIC_HARVESTS, 0, 0, 0, -1, true);
    public static final ToolAbilitySpec VOLCANIC_AXE =
        new ToolAbilitySpec(VOLCANIC_AREAS, VOLCANIC_HARVESTS, 0, 1, 1, -1, true);

    public static final ToolAbilitySpec CHLOROPHYTE_PICKAXE =
        new ToolAbilitySpec(CHLOROPHYTE_AREAS, CHLOROPHYTE_HARVESTS, 10, 2, -1, -1, true);
    public static final ToolAbilitySpec CHLOROPHYTE_AXE =
        new ToolAbilitySpec(CHLOROPHYTE_AREAS, CHLOROPHYTE_HARVESTS, 15, 3, -1, -1, true);

    public static final ToolAbilitySpec MESE_PICKAXE =
        new ToolAbilitySpec(MESE_AREAS, MESE_HARVESTS, 10, -1, -1, 0, true);
    public static final ToolAbilitySpec MESE_AXE =
        new ToolAbilitySpec(MESE_AREAS, MESE_HARVESTS, 15, -1, -1, 1, true);

    private static final List<AreaEntry> ELEC_AREAS = List.of(
        new AreaEntry(Area.HAMMER, 0),
        new AreaEntry(Area.HAMMER_FLAT, 0),
        new AreaEntry(Area.RECURSION, 2));
    private static final List<HarvestEntry> ELEC_HARVESTS = List.of(
        new HarvestEntry(Harvest.SILK, 0),
        new HarvestEntry(Harvest.LUCK, 1));

    /** Old ItemToolAbilityPower: 500k FE, 1k FE/t charge rate, 100 FE per operation. */
    public static final ToolAbilitySpec ELEC_PICKAXE =
        new ToolAbilitySpec(ELEC_AREAS, ELEC_HARVESTS, 0, -1, -1, -1, false,
            500_000, 1_000, 100);
    public static final ToolAbilitySpec ELEC_AXE =
        new ToolAbilitySpec(ELEC_AREAS, ELEC_HARVESTS, 0, -1, -1, -1, true,
            500_000, 1_000, 100);
    public static final ToolAbilitySpec ELEC_SHOVEL =
        new ToolAbilitySpec(ELEC_AREAS, ELEC_HARVESTS, 0, -1, -1, -1, false,
            500_000, 1_000, 100);

    public static final ToolAbilitySpec DWARVEN_PICKAXE =
        new ToolAbilitySpec(List.of(new AreaEntry(Area.HAMMER, 0),
            new AreaEntry(Area.HAMMER_FLAT, 0)), List.of(), 0, -1, -1, -1, false);
    public static final ToolAbilitySpec CENTRI_STICK =
        new ToolAbilitySpec(List.of(), List.of(new HarvestEntry(Harvest.CENTRIFUGE, 0)),
            0, -1, -1, -1, false);
    public static final ToolAbilitySpec SMASHING_HAMMER =
        new ToolAbilitySpec(List.of(), List.of(new HarvestEntry(Harvest.SHREDDER, 0)),
            0, -1, -1, -1, false);

    /** Old ItemChainsaw: 5,000 mB tank, 1 mB per operation, 250 mB per fill. */
    public static final ToolAbilitySpec CHAINSAW =
        new ToolAbilitySpec(List.of(new AreaEntry(Area.RECURSION, 2)),
            List.of(new HarvestEntry(Harvest.SILK, 0)), 0, -1, -1, -1, true,
            5_000, 1, 250, List.of("petroil", "diesel", "kerosene", "biofuel", "gasoline",
                "diesel_crack", "petroil_leaded", "gasoline_leaded", "coalgas",
                "coalgas_leaded"));

    private ToolAbilitySpecs() {}
}
