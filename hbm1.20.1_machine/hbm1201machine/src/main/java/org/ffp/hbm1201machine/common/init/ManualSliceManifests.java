package org.ffp.hbm1201machine.common.init;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Manual slice data for machines that must be sliced in direct-place mode but are absent from the
 * generated {@link SliceManifests} (the old geometry generator is not present in this workspace).
 *
 * <p>A 3x3 model without slice parts has no blocks on its overhang cells: pipes cannot attach to
 * the old port cells, collision only covers the master, and right-click works from one quadrant.
 * These entries give the machine the same per-cell parts as {@code heater_oven}: every cell is a
 * full-cube collision part that forwards right-click to the master, and old port cells become
 * capability terminals.
 *
 * <p>Each entry matches the OBJ height: {@code heater_heatex} is one layer, {@code heater_oilburner}
 * is two layers (its model spans y 0..2). Parts are only placed into air, so existing blocks above
 * an old machine are never overwritten.
 *
 * <p>Also trims machines whose OBJ overhangs the old multiblock ({@code getAllDimensions}). The
 * voxelizer marks boundary-touching cells as model cells; a full-cube part there made the machine
 * collide/outline one block larger, and its leftover slice still rendered inside that volume
 * (shadows / texture clipping when the player walked in). Those cells are now removed from CELLS,
 * SOLID and RENDER; the obsolete list lets {@code MachineBlockEntity} delete already-placed parts
 * from older saves.
 */
public final class ManualSliceManifests {

    /** heater_heatex: 3x3 plate, model height 1. */
    private static final List<BlockPos> PLATE_3X3 = build3x3(1);
    /** heater_oilburner: 3x3x2 block, model height 2. */
    private static final List<BlockPos> BLOCK_3X3X2 = build3x3(2);

    /**
     * soyuz_launcher: the old BlockDummyable fills the whole launch-pad structure as parts
     * ({@code getAllDimensions} + the outer ring). Cells are authored in the old EAST frame and
     * rotated to SOUTH here (SliceMultiblock rotates them back for facing=EAST).
     */
    private record LauncherCells(List<BlockPos> cells, List<BlockPos> solid) {}

    private static final LauncherCells SOYUZ_LAUNCHER_DATA = buildSoyuzLauncherData();
    private static final List<BlockPos> SOYUZ_LAUNCHER = SOYUZ_LAUNCHER_DATA.cells();
    /**
     * Only the pad platform/tower and the four visible corner leg frames collide; the old outer
     * ring and the empty bottom volume must stay walk-through (the model has no geometry there).
     */
    private static final List<BlockPos> SOYUZ_LAUNCHER_SOLID = SOYUZ_LAUNCHER_DATA.solid();

    /**
     * ZIRNOX: the old BlockDummyable filled the whole structure with dummy blocks, so the reactor
     * body collides as one solid shell and every shell cell forwards right-click to the master.
     * Without slice parts the 5x5x5 model had collision only on the master cell, so players walked
     * through it and the GUI could not be opened from outside. Two pieces, matching the OBJ:
     * the 5x2x5 main body (old {@code getDimensions} {1,0,2,2,2,2}) and the 3x3 tower above it
     * (old extra box {4,-2,1,1,1,1}, model top at y=5). The master renders the whole static OBJ;
     * the parts render nothing.
     */
    private static final List<BlockPos> ZIRNOX_SHELL = buildZirnoxShell();

    /** ZIRNOX wreck: the old destroyed block only fills the 5x2x5 body (no tower). */
    private static final List<BlockPos> ZIRNOX_DESTROYED_SHELL = buildZirnoxDestroyedShell();

    /**
     * Rotary furnace: old {@code getDimensions} {4,0,1,1,2,2} → 5x5x3 shell (x -2..2, y 0..4,
     * z -1..1, SOUTH frame). The 9-block kiln overhangs the shell in front; the master renders the
     * whole OBJ, so the shell only provides collision and the fluid port cells.
     */
    private static final List<BlockPos> ROTARY_FURNACE_SHELL = buildRotaryFurnaceShell();

    /** SILEX: old getDimensions {2,0,1,1,1,1} → 3x3x3 (27 cells). */
    private static final List<BlockPos> SILEX_SHELL = buildBox(-1, 1, 0, 2, -1, 1);
    /** FEL: old getDimensions {2,0,4,2,1,1} → 3x3x7 (63 cells). */
    private static final List<BlockPos> FEL_SHELL = buildBox(-1, 1, 0, 2, -4, 2);
    /** Deuterium tower: old getDimensions {9,0,1,0,0,1} → 2x10x2 (40 cells). */
    private static final List<BlockPos> DEUTERIUM_TOWER_SHELL = buildBox(0, 1, 0, 9, -1, 0);
    /** Radiolysis: old getDimensions {2,0,1,1,1,1} → 3x3x3 (27 cells). */
    private static final List<BlockPos> RADIOLYSIS_SHELL = buildBox(-1, 1, 0, 2, -1, 1);
    /** RTG generator: old getDimensions {2,0,3,2,1,1} → 3x3x6 (54 cells). */
    private static final List<BlockPos> RADGEN_SHELL = buildBox(-1, 1, 0, 2, -3, 2);
    /**
     * Exposure chamber: old {@code getAllDimensions()} core (5x5x5) plus the 6-block beam arm
     * (x -8..-3, y 0..3 at z=0), its y=2 crossbar (z ±1) and the two end caps at x -8..-7 (173
     * cells). The OBJ model is rotated into the same SOUTH frame, so collision now covers the whole
     * chamber instead of only the 5x5x5 core.
     */
    private static final List<BlockPos> EXPOSURE_SHELL = buildExposureShell();
    /** Cyclotron: old getDimensions {2,0,2,2,2,2} → 5x3x5 (75 cells). */
    private static final List<BlockPos> CYCLOTRON_SHELL = buildBox(-2, 2, 0, 2, -2, 2);

    /**
     * Super computer (1048): old {@code MachineSuperComputer} dims {5,0,3,3,3,3} +
     * extras {6,-6,3,3,1,1}, {6,-6,1,1,3,3}, {7,-7,1,1,1,1}, {2,0,-3,8,1,1}
     * → cabinets 7x6x7, three crown layers and the 3x3x6 cable run to the front (z 3..8).
     * Collision was only the 1x1x1 master block after the 7x9x12 dummyable was folded.
     */
    private static final List<BlockPos> SUPERCOMPUTER_SHELL = buildSupercomputerShell();

    /**
     * Big-Ass Tank (1048): old {@code MachineBigAssTank} dims {5,0,4,4,4,4} plus its six
     * cross arms {4,0,5,-4,2,2}, {4,0,-4,5,2,2}, {4,0,2,2,5,-4}, {4,0,2,2,-4,5},
     * {3,0,6,-5,0,0}, {3,0,-5,6,0,0}. The old dummyable filled every cell as a full cube.
     */
    private static final List<BlockPos> BIGASSTANK_SHELL = buildBigAssTankShell();

    /**
     * Annihilator (1048): old dims {2,0,4,4,1,1} → 3x3x9 body (x -1..1, y 0..2, z -4..4)
     * plus the chimney {8,-2,1,1,1,1} at core -3 z → 3x7x3 (x -1..1, y 2..8, z -4..-2).
     */
    private static final List<BlockPos> ANNIHILATOR_SHELL = buildAnnihilatorShell();

    /**
     * Soldering station (1048): old dims {0,0,1,0,1,0} → 2x2x1 (x -1..0, z -1..0), the same
     * four cells as {@link MachinePorts}. The master's old 2x2x1 box remains but the shell parts
     * make the three non-master cells real blocks (collision, outline and port terminals).
     */
    private static final List<BlockPos> SOLDERING_STATION_SHELL = buildBox(-1, 0, 0, 0, -1, 0);

    /**
     * Rock mill (1096): old {@code MachineRockMill} getDimensions {2,0,2,2,2,2} → 5x3x5
     * (x -2..2, y 0..2, z -2..2, SOUTH frame). The old 5x3x5 dummyable was folded into a single
     * block with a 1x1 collision; this restores the full shell and the eight old port cells.
     */
    private static final List<BlockPos> ROCKMILL_SHELL = buildBox(-2, 2, 0, 2, -2, 2);

    /** Old structure bounds (x0,x1,y0,y1,z0,z1) in the SOUTH frame. */
    private static final int[] ELECTROLYSER_BOUNDS = {-1, 3, 0, 3, -5, 5};
    private static final int[] FLUIDTANK_BOUNDS = {-2, 2, 0, 2, -1, 1};
    /**
     * The excavator's generated manifest includes a y=-1 base layer: the voxelizer assigns the
     * quad faces lying exactly on the model's y=0 base plane to the cell below. Those cells are
     * not part of the visible shell (the four support pillars start at y=0) and made the machine
     * collide/place one block lower; CMD-281 trims them.
     */
    private static final int[] EXCAVATOR_BOUNDS = {-3, 3, 0, 7, -3, 3};
    /**
     * Mining laser: the y=-3..-1 cells are the hanging emitter rod (a moving BER group), not the
     * 3x3x3 Base shell. Including them in the volume anchored the body three blocks too high;
     * trim to the Base body (y 0..2).
     */
    private static final int[] MINING_LASER_BOUNDS = {-1, 1, 0, 2, -1, 1};

    /** FEnSU: 53 shell cells of the 3x5x5 flywheel housing (slices/machine_fensu). */
    private static final List<BlockPos> FENSU_SHELL = List.of(
        new BlockPos(-1, 0, -2),
        new BlockPos(0, 0, -2),
        new BlockPos(1, 0, -2),
        new BlockPos(-1, 0, -1),
        new BlockPos(0, 0, -1),
        new BlockPos(1, 0, -1),
        new BlockPos(-1, 0, 0),
        new BlockPos(0, 0, 0),
        new BlockPos(1, 0, 0),
        new BlockPos(-1, 0, 1),
        new BlockPos(0, 0, 1),
        new BlockPos(1, 0, 1),
        new BlockPos(-1, 0, 2),
        new BlockPos(0, 0, 2),
        new BlockPos(1, 0, 2),
        new BlockPos(0, 1, -2),
        new BlockPos(-1, 1, -1),
        new BlockPos(0, 1, -1),
        new BlockPos(1, 1, -1),
        new BlockPos(-1, 1, 0),
        new BlockPos(0, 1, 0),
        new BlockPos(1, 1, 0),
        new BlockPos(-1, 1, 1),
        new BlockPos(0, 1, 1),
        new BlockPos(1, 1, 1),
        new BlockPos(0, 1, 2),
        new BlockPos(0, 2, -2),
        new BlockPos(-1, 2, -1),
        new BlockPos(0, 2, -1),
        new BlockPos(1, 2, -1),
        new BlockPos(-1, 2, 0),
        new BlockPos(0, 2, 0),
        new BlockPos(1, 2, 0),
        new BlockPos(-1, 2, 1),
        new BlockPos(0, 2, 1),
        new BlockPos(1, 2, 1),
        new BlockPos(0, 2, 2),
        new BlockPos(0, 3, -2),
        new BlockPos(-1, 3, -1),
        new BlockPos(0, 3, -1),
        new BlockPos(1, 3, -1),
        new BlockPos(-1, 3, 0),
        new BlockPos(0, 3, 0),
        new BlockPos(1, 3, 0),
        new BlockPos(-1, 3, 1),
        new BlockPos(0, 3, 1),
        new BlockPos(1, 3, 1),
        new BlockPos(0, 3, 2),
        new BlockPos(0, 4, -2),
        new BlockPos(0, 4, -1),
        new BlockPos(0, 4, 0),
        new BlockPos(0, 4, 1),
        new BlockPos(0, 4, 2)
    );

    /**
     * Crucible (F4): 9 base cells at y=0 plus the 8 perimeter rim cells at y=1 (the cell above
     * the master stays open). The master keeps the old whole-bounding union for collision; the
     * parts are invisible stubs whose per-cell slices are clipped from the same union, so the
     * upper rim and outer base edges are right-clickable and delegate use to the master.
     */
    private static final List<BlockPos> CRUCIBLE_CELLS = buildCrucibleCells();

    /** Cells removed from an older manifest, per machine. Read by the master for save migration. */
    private static final Map<String, List<BlockPos>> OBSOLETE = new HashMap<>();

    /**
     * Old mixer manifest was a 19-cell 3x3 footprint. The machine is a 1x1x3 column; these ring
     * cells are no longer part of it and must be deleted from saves created before the fix.
     * The three column cells (0,0,0)/(0,1,0)/(0,2,0) are intentionally excluded.
     */
    private static final List<BlockPos> MIXER_OBSOLETE_RING = List.of(
        new BlockPos(-1, 0, -1), new BlockPos(-1, 0, 0), new BlockPos(-1, 0, 1),
        new BlockPos(-1, 1, 0), new BlockPos(-1, 2, 0),
        new BlockPos(0, 0, -1), new BlockPos(0, 0, 1),
        new BlockPos(0, 1, -1), new BlockPos(0, 1, 1),
        new BlockPos(0, 2, -1), new BlockPos(0, 2, 1),
        new BlockPos(1, 0, -1), new BlockPos(1, 0, 0), new BlockPos(1, 0, 1),
        new BlockPos(1, 1, 0), new BlockPos(1, 2, 0)
    );

    private ManualSliceManifests() {}

    /** Called by {@link SliceManifests} while it builds its immutable maps. */
    public static void addTo(Map<String, List<BlockPos>> cells,
                             Map<String, List<BlockPos>> solid,
                             Map<String, List<BlockPos>> render) {
        add(cells, solid, render, "machine_fensu", FENSU_SHELL);
        add(cells, solid, render, "machine_crucible", CRUCIBLE_CELLS);
        add(cells, solid, render, "soyuz_launcher", SOYUZ_LAUNCHER, SOYUZ_LAUNCHER_SOLID);
        add(cells, solid, render, "heater_oilburner", BLOCK_3X3X2);
        add(cells, solid, render, "heater_heatex", PLATE_3X3);
        add(cells, solid, render, "machine_rotary_furnace", ROTARY_FURNACE_SHELL);
        add(cells, solid, render, "machine_silex", SILEX_SHELL);
        add(cells, solid, render, "machine_fel", FEL_SHELL);
        add(cells, solid, render, "machine_deuterium_tower", DEUTERIUM_TOWER_SHELL);
        add(cells, solid, render, "machine_radiolysis", RADIOLYSIS_SHELL);
        add(cells, solid, render, "machine_exposure_chamber", EXPOSURE_SHELL);
        add(cells, solid, render, "machine_cyclotron", CYCLOTRON_SHELL);
        add(cells, solid, render, "machine_radgen", RADGEN_SHELL);
        add(cells, solid, render, "machine_zirnox", ZIRNOX_SHELL);
        add(cells, solid, render, "machine_zirnox_destroyed", ZIRNOX_DESTROYED_SHELL);
        add(cells, solid, render, "machine_supercomputer", SUPERCOMPUTER_SHELL);
        add(cells, solid, render, "machine_bigasstank", BIGASSTANK_SHELL);
        add(cells, solid, render, "machine_annihilator", ANNIHILATOR_SHELL);
        add(cells, solid, render, "machine_soldering_station", SOLDERING_STATION_SHELL);
        add(cells, solid, render, "machine_rockmill", ROCKMILL_SHELL);
        trim(cells, solid, render, "machine_electrolyser", ELECTROLYSER_BOUNDS);
        trim(cells, solid, render, "machine_fluidtank", FLUIDTANK_BOUNDS);
        // Older generated manifests still carried the tank's top row at y=3. The current data is
        // already trimmed, so trim() records nothing; list the legacy overhang explicitly so
        // save migration removes the old parts.
        OBSOLETE.put("machine_fluidtank", List.of(
            new BlockPos(-2, 3, -1), new BlockPos(-2, 3, 0), new BlockPos(-2, 3, 1),
            new BlockPos(-1, 3, -1), new BlockPos(-1, 3, 0), new BlockPos(-1, 3, 1),
            new BlockPos(0, 3, -1), new BlockPos(0, 3, 0), new BlockPos(0, 3, 1),
            new BlockPos(1, 3, -1), new BlockPos(1, 3, 0), new BlockPos(1, 3, 1),
            new BlockPos(2, 3, -1), new BlockPos(2, 3, 0), new BlockPos(2, 3, 1)));
        trim(cells, solid, render, "machine_excavator", EXCAVATOR_BOUNDS);
        // 1096: the old off-model excavator port extensions at y=1 (the real ports moved to the
        // old core y+1 = master-local y=4); delete stale extension parts from existing saves.
        List<BlockPos> excavatorObsolete =
            new ArrayList<>(OBSOLETE.getOrDefault("machine_excavator", List.of()));
        excavatorObsolete.add(new BlockPos(3, 1, 0));
        excavatorObsolete.add(new BlockPos(-3, 1, 0));
        OBSOLETE.put("machine_excavator", List.copyOf(excavatorObsolete));
        trim(cells, solid, render, "machine_mining_laser", MINING_LASER_BOUNDS);
        OBSOLETE.put("machine_mixer", MIXER_OBSOLETE_RING);
    }

    /** Cells that older manifests placed outside the old structure; used to delete stale parts. */
    public static List<BlockPos> obsoleteCells(String machine) {
        return OBSOLETE.getOrDefault(machine, List.of());
    }

    /** True when a placed part at {@code cell} belongs to a removed overhang cell. */
    public static boolean isObsolete(String machine, BlockPos cell) {
        return OBSOLETE.getOrDefault(machine, List.of()).contains(cell);
    }

    /** Keeps only cells inside the old structure box and records the removed ones. */
    private static void trim(Map<String, List<BlockPos>> cells,
                             Map<String, List<BlockPos>> solid,
                             Map<String, List<BlockPos>> render,
                             String machine, int[] bounds) {
        List<BlockPos> all = cells.get(machine);
        if (all == null) return;
        List<BlockPos> kept = new ArrayList<>(all.size());
        List<BlockPos> removed = new ArrayList<>();
        for (BlockPos pos : all) {
            if (inside(pos, bounds)) kept.add(pos);
            else removed.add(pos);
        }
        List<BlockPos> immutableKept = List.copyOf(kept);
        cells.put(machine, immutableKept);
        solid.put(machine, immutableKept);
        render.put(machine, immutableKept);
        OBSOLETE.put(machine, List.copyOf(removed));
    }

    private static boolean inside(BlockPos pos, int[] b) {
        return pos.getX() >= b[0] && pos.getX() <= b[1]
            && pos.getY() >= b[2] && pos.getY() <= b[3]
            && pos.getZ() >= b[4] && pos.getZ() <= b[5];
    }

    private static void add(Map<String, List<BlockPos>> cells,
                            Map<String, List<BlockPos>> solid,
                            Map<String, List<BlockPos>> render,
                            String machine, List<BlockPos> shape) {
        add(cells, solid, render, machine, shape, shape);
    }

    private static void add(Map<String, List<BlockPos>> cells,
                            Map<String, List<BlockPos>> solid,
                            Map<String, List<BlockPos>> render,
                            String machine, List<BlockPos> shape, List<BlockPos> solidShape) {
        cells.put(machine, shape);
        solid.put(machine, solidShape);
        // The master renders the whole OBJ; parts must render nothing.
        render.put(machine, List.of());
    }

    /**
     * ZIRNOX shell: 5x2x5 body (y 0..1) plus the 3x3 tower (y 2..4); the master cell is included
     * like every other manifest and skipped by placement.
     */
    /** Inclusive box helper: x0..x1, y0..y1, z0..z1. */
    private static List<BlockPos> buildBox(int x0, int x1, int y0, int y1, int z0, int z1) {
        List<BlockPos> out = new ArrayList<>((x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1));
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return List.copyOf(out);
    }

    /** Super computer: cabinets + three crown layers + front cable run (SOUTH frame). */
    private static List<BlockPos> buildSupercomputerShell() {
        Set<BlockPos> out = new LinkedHashSet<>();
        // main {5,0,3,3,3,3}: x -3..3, y 0..5, z -3..3
        box(out, -3, 3, 0, 5, -3, 3);
        // {6,-6,3,3,1,1}: y 6 slab 3x7 (z -3..3)
        box(out, -1, 1, 6, 6, -3, 3);
        // {6,-6,1,1,3,3}: y 6 slab 7x3 (x -3..3)
        box(out, -3, 3, 6, 6, -1, 1);
        // {7,-7,1,1,1,1}: y 7 3x3 cap
        box(out, -1, 1, 7, 7, -1, 1);
        // {2,0,-3,8,1,1}: front cable run x -1..1, y 0..2, z 3..8
        box(out, -1, 1, 0, 2, 3, 8);
        return List.copyOf(out);
    }

    /** Big-Ass Tank: 9x6x9 body + six cross arms out to z ±6 / x ±5 (SOUTH frame). */
    private static List<BlockPos> buildBigAssTankShell() {
        Set<BlockPos> out = new LinkedHashSet<>();
        // main {5,0,4,4,4,4}: x -4..4, y 0..5, z -4..4
        box(out, -4, 4, 0, 5, -4, 4);
        // arms from MachineBigAssTank (1.7 getAllDimensions)
        box(out, -2, 2, 0, 4, -5, -4); // {4,0,5,-4,2,2}
        box(out, -2, 2, 0, 4, 4, 5);   // {4,0,-4,5,2,2}
        box(out, -5, -4, 0, 4, -2, 2); // {4,0,2,2,5,-4}
        box(out, 4, 5, 0, 4, -2, 2);   // {4,0,2,2,-4,5}
        box(out, 0, 0, 0, 3, -6, -5);  // {3,0,6,-5,0,0}
        box(out, 0, 0, 0, 3, 5, 6);    // {3,0,-5,6,0,0}
        return List.copyOf(out);
    }

    /** Annihilator: 3x3x9 body + 3x7x3 rear chimney (SOUTH frame). */
    private static List<BlockPos> buildAnnihilatorShell() {
        Set<BlockPos> out = new LinkedHashSet<>();
        // {2,0,4,4,1,1}: x -1..1, y 0..2, z -4..4
        box(out, -1, 1, 0, 2, -4, 4);
        // chimney at core -3 z, {8,-2,1,1,1,1}: x -1..1, y 2..8, z -4..-2
        box(out, -1, 1, 2, 8, -4, -2);
        return List.copyOf(out);
    }

    /** Exposure chamber: old core + arm + crossbar + end caps, deduplicated (173 cells). */
    private static List<BlockPos> buildExposureShell() {
        LinkedHashSet<BlockPos> out = new LinkedHashSet<>(buildBox(-2, 2, 0, 4, -2, 2));
        for (int x = -8; x <= -3; x++) {
            for (int y = 0; y <= 3; y++) out.add(new BlockPos(x, y, 0));
            out.add(new BlockPos(x, 2, -1));
            out.add(new BlockPos(x, 2, 1));
        }
        for (int x = -8; x <= -7; x++) {
            for (int y = 0; y <= 3; y++) {
                out.add(new BlockPos(x, y, -1));
                out.add(new BlockPos(x, y, 1));
            }
        }
        return List.copyOf(out);
    }

    /** Rotary furnace shell: 5x5x3 footprint (old {@code getDimensions} {4,0,1,1,2,2}). */
    private static List<BlockPos> buildRotaryFurnaceShell() {
        List<BlockPos> out = new ArrayList<>(75);
        for (int y = 0; y <= 4; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -1; z <= 1; z++) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return List.copyOf(out);
    }

    private static List<BlockPos> buildZirnoxShell() {
        List<BlockPos> out = new ArrayList<>(77);
        for (int y = 0; y <= 1; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        for (int y = 2; y <= 4; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return List.copyOf(out);
    }

    /** ZIRNOX wreck: 5x2x5 body only (old destroyed block getDimensions {1,0,2,2,2,2}). */
    private static List<BlockPos> buildZirnoxDestroyedShell() {
        List<BlockPos> out = new ArrayList<>(50);
        for (int y = 0; y <= 1; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return List.copyOf(out);
    }

    private static List<BlockPos> buildCrucibleCells() {
        List<BlockPos> out = new ArrayList<>(17);
        for (int y = 0; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (y == 1 && x == 0 && z == 0) continue; // open top above the master
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return List.copyOf(out);
    }

    private static LauncherCells buildSoyuzLauncherData() {
        Set<BlockPos> east = new LinkedHashSet<>();
        // component pad + front/back extensions + two high platforms
        box(east, -6, 6, 3, 4, -6, 6);
        box(east, -1, 1, 3, 4, -8, -7);
        box(east, -2, 2, 3, 4, 7, 9);
        box(east, -2, 2, 51, 51, 5, 9);
        box(east, -1, 1, 38, 38, -8, -6);
        // concrete legs and strips
        box(east, 3, 6, 0, 2, 3, 6);
        box(east, -6, -3, 0, 2, 3, 6);
        box(east, -6, -3, 0, 2, -6, -3);
        box(east, 3, 6, 0, 2, -6, -3);
        box(east, -1, 1, 0, 2, -8, -6);
        box(east, -2, 2, 0, 2, 5, 9);
        // scaffold tower + side column
        box(east, -1, 1, 5, 50, 6, 8);
        box(east, 0, 0, 5, 37, -7, -7);
        // outer 13x13 ring at the base (old makeExtra)
        for (int i = -6; i <= 6; i++) {
            for (int y = 0; y <= 1; y++) {
                east.add(new BlockPos(i, y, -6));
                east.add(new BlockPos(i, y, 6));
                east.add(new BlockPos(-6, y, i));
                east.add(new BlockPos(6, y, i));
            }
        }

        Set<BlockPos> solidEast = new LinkedHashSet<>();
        for (BlockPos pos : east) {
            // Only the platform/tower and the visible corner leg frames collide. The outer ring
            // and the empty bottom volume are walk-through (old makeExtra/leg strips had no
            // model geometry there).
            if (pos.getY() >= 3) solidEast.add(pos);
        }
        int[][] cornerLegs = {{-6, -6}, {-6, 3}, {3, -6}, {3, 3}};
        for (int[] leg : cornerLegs) {
            int x0 = leg[0];
            int z0 = leg[1];
            for (int x = x0; x <= x0 + 3; x++) {
                for (int z = z0; z <= z0 + 3; z++) {
                    if (x != x0 && x != x0 + 3 && z != z0 && z != z0 + 3) continue;
                    for (int y = 0; y <= 2; y++) solidEast.add(new BlockPos(x, y, z));
                }
            }
        }

        List<BlockPos> south = new ArrayList<>(east.size());
        List<BlockPos> southSolid = new ArrayList<>(solidEast.size());
        for (BlockPos pos : east) {
            // The old fillSpace regions are relative to the struct core, which sits 4 blocks
            // below the launcher master (SoyuzLauncher.height). The cell manifest is
            // master-relative and the merged OBJ already bakes RenderSoyuzLauncher's -4 offset,
            // so shift the cells down by 4 or every part/collision box floats above the model.
            south.add(new BlockPos(pos.getX(), pos.getY() - 4, pos.getZ())
                .rotate(Rotation.CLOCKWISE_90));
        }
        for (BlockPos pos : solidEast) {
            southSolid.add(new BlockPos(pos.getX(), pos.getY() - 4, pos.getZ())
                .rotate(Rotation.CLOCKWISE_90));
        }
        return new LauncherCells(List.copyOf(south), List.copyOf(southSolid));
    }

    private static void box(Set<BlockPos> out, int x0, int x1, int y0, int y1, int z0, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
    }

    private static List<BlockPos> build3x3(int height) {
        List<BlockPos> out = new ArrayList<>(9 * height);
        for (int y = 0; y < height; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return List.copyOf(out);
    }
}
