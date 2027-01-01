package org.ffp.hbm1201machine.common.init;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fireflytech.core.api.machine.MachineShapeProvider;
import org.ffp.hbm1201machine.common.block.MachineBlock;

import java.util.List;
import java.util.Map;

/**
 * First-party shape provider: the old HBM {@code getDimensions()}/{@code bounding} geometry,
 * precomputed for all four horizontal facings. This data stays in the machine content module;
 * the generic block core only sees {@link MachineShapeProvider}.
 */
public final class MachineShapes {

    private static final Direction[] FACINGS =
        {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};

    private MachineShapes() {
    }

    /**
     * Old blocks with hand-written {@code setBlockBoundsBasedOnState} (not {@code getDimensions}),
     * expressed as a SOUTH-frame box and rotated like every other machine shape. Values are the
     * old 1.7 bound boxes in block units.
     */
    private static final Map<String, double[]> LEGACY_BOXES = Map.ofEntries(
        // Radiobox: x 4..12, y 1..15, z 11..16 in the metadata-2 (canonical) frame.
        Map.entry("radiobox", new double[]{4 / 16.0D, 1 / 16.0D, 11 / 16.0D, 12 / 16.0D, 15 / 16.0D, 1.0D}),
        // Broadcaster: x 1..15, y 0..10, z 4..12 in the metadata-3 (canonical) frame.
        Map.entry("broadcaster_pc", new double[]{1 / 16.0D, 0.0D, 4 / 16.0D, 15 / 16.0D, 10 / 16.0D, 12 / 16.0D}),
        // Radiorec reuses the broadcaster model; same old metadata-3 bound box.
        Map.entry("radiorec", new double[]{1 / 16.0D, 0.0D, 4 / 16.0D, 15 / 16.0D, 10 / 16.0D, 12 / 16.0D}),
        // Foundry family (分析/284 §4): basin is a full block; the channel's connected cross is
        // 0.5 high; outlet/slagtap are the 0.375-wide chute at the front (SOUTH frame).
        Map.entry("foundry_basin", new double[]{0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D}),
        Map.entry("foundry_channel", new double[]{0.0D, 0.0D, 0.0D, 1.0D, 0.5D, 1.0D}),
        Map.entry("foundry_outlet", new double[]{0.3125D, 0.0D, 0.625D, 0.6875D, 0.5D, 1.0D}),
        Map.entry("foundry_slagtap", new double[]{0.3125D, 0.0D, 0.625D, 0.6875D, 0.5D, 1.0D}),
        // Small wall / floor fixtures whose old blocks already had hand-written bounds.
        // Charger (old meta 3 NORTH-wall canonical box, 6x8x4 px).
        Map.entry("charger", new double[]{5 / 16.0D, 0.25D, 0.0D, 11 / 16.0D, 0.75D, 4 / 16.0D}),
        // Filing cabinet (old BlockDecoModel .setBlockBoundsTo(.1875,0,0,.8125,1,.75)).
        Map.entry("filing_cabinet", new double[]{3 / 16.0D, 0.0D, 0.0D, 13 / 16.0D, 1.0D, 12 / 16.0D}),
        // Storage drum (old 2 px inset around a full-height drum).
        Map.entry("machine_storage_drum", new double[]{2 / 16.0D, 0.0D, 2 / 16.0D, 14 / 16.0D, 1.0D, 14 / 16.0D}),
        // Tape drive: 0.75 deep against the wall (old MachineTapeDrive bounds).
        Map.entry("machine_tape_drive", new double[]{0.0D, 0.0D, 0.0D, 0.75D, 1.0D, 1.0D}),
        // Microwave: old BlockMachineBase had no bounds override; the model is a small 0.75 x 0.40 x 0.61 desktop box.
        Map.entry("machine_microwave", new double[]{0.137268D, 0.0D, 0.0D, 0.887891D, 0.398358D, 0.612214D})
    );

    public static MachineShapeProvider provider(String name) {
        VoxelShape[] byFacing = new VoxelShape[4];
        double[] legacy = LEGACY_BOXES.get(name);
        if (legacy != null) {
            VoxelShape base = Shapes.box(legacy[0], legacy[1], legacy[2],
                legacy[3], legacy[4], legacy[5]);
            for (Direction facing : FACINGS) {
                byFacing[facing.get2DDataValue()] = ShapeRotations.rotateY(base, facing);
            }
            return facing -> byFacing[facing.get2DDataValue()];
        }
        // Direct-place mode: a player-assembled machine has no machine_part cells to provide
        // collision. Keep the master solid; overhang beyond one cell is visual only.
        boolean directPlace = !MachineBlock.ASSEMBLY_ENABLED
            && MachineFootprints.footprint(name) != null;
        if (directPlace && MachineFootprints.footprint(name).isLarge()) {
            for (Direction facing : FACINGS) {
                byFacing[facing.get2DDataValue()] = Shapes.block();
            }
            return facing -> byFacing[facing.get2DDataValue()];
        }
        if (MachineBounding.isWhole(name)) {
            // Use the full old AABB union: the model (crucible/sawmill) spans 3x3, so clipping it
            // to the master's 2x2 left most of the visible shell without a hitbox. Vanilla's
            // BlockCollisions queries a 1-block margin around the entity, which covers the full
            // 3x3 shape attached to the centre cell. Checked before slices: a sliced whole
            // machine (crucible, F4) keeps the union on the master and puts per-cell slices on
            // the parts.
            List<double[]> whole = MachineBounding.whole(name);
            VoxelShape base = union(whole);
            for (Direction facing : FACINGS) {
                byFacing[facing.get2DDataValue()] = ShapeRotations.rotateY(base, facing);
            }
        } else if (SliceManifests.CELLS.containsKey(name)) {
            for (Direction facing : FACINGS) {
                byFacing[facing.get2DDataValue()] =
                    SliceMultiblock.cellShape(name, BlockPos.ZERO, facing);
            }
        } else {
            double[] box = MachineBoxes.box(name);
            if (box != null) {
                if (directPlace) {
                    // Iron-furnace rule (分析/64, 分析/92): a directly placed machine keeps at
                    // most a 2x2 cell collision around the master. A 3x3 box (old getDimensions)
                    // puts the targeting shape outside the master cell and makes the GUI
                    // unreliable; cap it instead of shipping an oversized VoxelShape.
                    box = new double[]{
                        Math.max(box[0], -1.0), box[1], Math.max(box[2], -1.0),
                        Math.min(box[3], 1.0), box[4], Math.min(box[5], 1.0)
                    };
                }
                VoxelShape base = Shapes.box(box[0], box[1], box[2], box[3], box[4], box[5]);
                for (Direction facing : FACINGS) {
                    byFacing[facing.get2DDataValue()] = ShapeRotations.rotateY(base, facing);
                }
            }
            // else: non-dummyable/unported -> null for every facing -> vanilla full cube
        }
        return facing -> byFacing[facing.get2DDataValue()];
    }

    private static VoxelShape union(List<double[]> boxes) {
        VoxelShape out = null;
        for (double[] b : boxes) {
            VoxelShape box = Shapes.box(b[0], b[1], b[2], b[3], b[4], b[5]);
            out = out == null ? box : Shapes.or(out, box);
        }
        return out == null ? Shapes.empty() : out;
    }
}
