package org.ffp.hbm1201nuclear.common.init;

import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.nuke.ComponentNukeSpec;

import java.util.Map;

/**
 * Slot layouts, readiness patterns and yields of the component-filling warheads, transcribed from
 * the old tie classes:
 *
 * <ul>
 *   <li>{@code TileEntityNukeGadget} (6 slots): wiring + 4 first-generation lens arrays + core,
 *       {@code BombConfig.gadgetRadius} 150;</li>
 *   <li>{@code TileEntityNukeMan} (6 slots): igniter + the same 4 lens arrays + core,
 *       {@code BombConfig.manRadius} 175;</li>
 *   <li>{@code TileEntityNukeMike} (8 slots): 4 lens arrays + plutonium core, plus the optional
 *       uranium-coated deuterium tank, deuterium tank and cooling unit,
 *       {@code BombConfig.manRadius} 175 / {@code BombConfig.mikeRadius} 250;</li>
 *   <li>{@code TileEntityNukeFleija} (11 slots): 2 pulse igniters, 3 Schrabidium propellant
 *       charges and 6 U-235 charges, {@code BombConfig.fleijaRadius} 50;</li>
 *   <li>{@code TileEntityNukeSolinium} (9 slots): 4 SOL pulse igniters, 4 SOL compression
 *       charges and one semi-stable solinium core, {@code BombConfig.soliniumRadius} 150.</li>
 * </ul>
 */
public final class ComponentNukeSpecs {

    private static final int[][] GADGET_MAN_LAYOUT = {
        {26, 35}, {8, 17}, {44, 17}, {8, 53}, {44, 53}, {98, 35}
    };
    private static final int[][] MIKE_LAYOUT = {
        {26, 83}, {26, 101}, {44, 83}, {44, 101}, {39, 35}, {98, 91}, {116, 91}, {134, 91}
    };
    private static final int[][] FLEIJA_LAYOUT = {
        {8, 36}, {152, 36}, {44, 18}, {44, 36}, {44, 54},
        {80, 18}, {98, 18}, {80, 36}, {98, 36}, {80, 54}, {98, 54}
    };
    private static final int[][] SOLINIUM_LAYOUT = {
        {26, 18}, {53, 18}, {107, 18}, {134, 18}, {80, 36},
        {26, 54}, {53, 54}, {107, 54}, {134, 54}
    };

    /** Old {@code TileEntityNukeGadget#isReady}: 4 early lenses + wiring + core. */
    public static final ComponentNukeSpec GADGET = new ComponentNukeSpec(
        "nuke_gadget", 176, 166, 84, GADGET_MAN_LAYOUT,
        Map.of(
            0, ModItems.GADGET_WIREING,
            1, ModItems.EARLY_EXPLOSIVE_LENSES,
            2, ModItems.EARLY_EXPLOSIVE_LENSES,
            3, ModItems.EARLY_EXPLOSIVE_LENSES,
            4, ModItems.EARLY_EXPLOSIVE_LENSES,
            5, ModItems.GADGET_CORE),
        Map.of(),
        () -> NuclearConfig.gadgetRadius, () -> NuclearConfig.gadgetRadius);

    /** Old {@code TileEntityNukeMan#isReady}: 4 early lenses + igniter + core. */
    public static final ComponentNukeSpec MAN = new ComponentNukeSpec(
        "nuke_man", 176, 166, 84, GADGET_MAN_LAYOUT,
        Map.of(
            0, ModItems.MAN_IGNITER,
            1, ModItems.EARLY_EXPLOSIVE_LENSES,
            2, ModItems.EARLY_EXPLOSIVE_LENSES,
            3, ModItems.EARLY_EXPLOSIVE_LENSES,
            4, ModItems.EARLY_EXPLOSIVE_LENSES,
            5, ModItems.MAN_CORE),
        Map.of(),
        () -> NuclearConfig.manRadius, () -> NuclearConfig.manRadius);

    /** Old {@code TileEntityNukeMike}: mandatory implosion load, plus the deuterium stage. */
    public static final ComponentNukeSpec MIKE = new ComponentNukeSpec(
        "nuke_mike", 176, 217, 135, MIKE_LAYOUT,
        Map.of(
            0, ModItems.EXPLOSIVE_LENSES,
            1, ModItems.EXPLOSIVE_LENSES,
            2, ModItems.EXPLOSIVE_LENSES,
            3, ModItems.EXPLOSIVE_LENSES,
            4, ModItems.MAN_CORE),
        Map.of(
            5, ModItems.MIKE_CORE,
            6, ModItems.MIKE_DEUT,
            7, ModItems.MIKE_COOLING_UNIT),
        () -> NuclearConfig.manRadius, () -> NuclearConfig.mikeRadius);

    /** Old {@code TileEntityNukeFleija}: 2 igniters, 3 propellant charges, 6 U-235 charges. */
    public static final ComponentNukeSpec FLEIJA = new ComponentNukeSpec(
        "nuke_fleija", 176, 222, 140, FLEIJA_LAYOUT,
        Map.ofEntries(
            Map.entry(0, ModItems.FLEIJA_IGNITER),
            Map.entry(1, ModItems.FLEIJA_IGNITER),
            Map.entry(2, ModItems.FLEIJA_PROPELLANT),
            Map.entry(3, ModItems.FLEIJA_PROPELLANT),
            Map.entry(4, ModItems.FLEIJA_PROPELLANT),
            Map.entry(5, ModItems.FLEIJA_CORE),
            Map.entry(6, ModItems.FLEIJA_CORE),
            Map.entry(7, ModItems.FLEIJA_CORE),
            Map.entry(8, ModItems.FLEIJA_CORE),
            Map.entry(9, ModItems.FLEIJA_CORE),
            Map.entry(10, ModItems.FLEIJA_CORE)),
        Map.of(),
        () -> NuclearConfig.fleijaRadius, () -> NuclearConfig.fleijaRadius,
        ComponentNukeSpec.BlastStyle.FLEIJA);

    /** Old {@code TileEntityNukeSolinium}: four igniters, four charges, one core. */
    public static final ComponentNukeSpec SOLINIUM = new ComponentNukeSpec(
        "nuke_solinium", 176, 222, 140, SOLINIUM_LAYOUT,
        Map.ofEntries(
            Map.entry(0, ModItems.SOLINIUM_IGNITER),
            Map.entry(1, ModItems.SOLINIUM_PROPELLANT),
            Map.entry(2, ModItems.SOLINIUM_PROPELLANT),
            Map.entry(3, ModItems.SOLINIUM_IGNITER),
            Map.entry(4, ModItems.SOLINIUM_CORE),
            Map.entry(5, ModItems.SOLINIUM_IGNITER),
            Map.entry(6, ModItems.SOLINIUM_PROPELLANT),
            Map.entry(7, ModItems.SOLINIUM_PROPELLANT),
            Map.entry(8, ModItems.SOLINIUM_IGNITER)),
        Map.of(),
        () -> NuclearConfig.soliniumRadius, () -> NuclearConfig.soliniumRadius,
        ComponentNukeSpec.BlastStyle.SOLINIUM);

    /** Defensive empty spec for a menu opened while the block state is not available client-side. */
    public static final ComponentNukeSpec FALLBACK = new ComponentNukeSpec(
        "nuke_fallback", 176, 166, 84, new int[0][],
        Map.of(), Map.of(), () -> 0, () -> 0);

    private ComponentNukeSpecs() {}
}
