package org.ffp.hbm1201machine.common.reactor.fusion;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code MachineFusionTorus.layout}: a 15x15x5 hollow torus shell built from
 * {@code fusion_component} variants. Value 1/2/3 is the component variant; 0 is air. The
 * controller sits at the centre of the bottom layer, which the layout leaves empty.
 */
public final class FusionTorusLayout {

    public static final int RADIUS = 7;

    private static final int[][] LAYER_0 = {
        {0,0,0,0,3,3,3,3,3,3,3,0,0,0,0},
        {0,0,0,3,1,1,1,1,1,1,1,3,0,0,0},
        {0,0,3,1,1,1,1,1,1,1,1,1,3,0,0},
        {0,3,1,1,1,1,1,1,1,1,1,1,1,3,0},
        {3,1,1,1,1,3,3,3,3,3,1,1,1,1,3},
        {3,1,1,1,3,3,3,3,3,3,3,1,1,1,3},
        {3,1,1,1,3,3,3,3,3,3,3,1,1,1,3},
        {3,1,1,1,3,3,3,3,3,3,3,1,1,1,3},
        {3,1,1,1,3,3,3,3,3,3,3,1,1,1,3},
        {3,1,1,1,3,3,3,3,3,3,3,1,1,1,3},
        {3,1,1,1,1,3,3,3,3,3,1,1,1,1,3},
        {0,3,1,1,1,1,1,1,1,1,1,1,1,3,0},
        {0,0,3,1,1,1,1,1,1,1,1,1,3,0,0},
        {0,0,0,3,1,1,1,1,1,1,1,3,0,0,0},
        {0,0,0,0,3,3,3,3,3,3,3,0,0,0,0},
    };

    private static final int[][] LAYER_1 = {
        {0,0,0,0,1,1,3,3,3,1,1,0,0,0,0},
        {0,0,0,1,1,1,1,1,1,1,1,1,0,0,0},
        {0,0,1,1,2,2,2,2,2,2,2,1,1,0,0},
        {0,1,1,2,1,1,1,1,1,1,1,2,1,1,0},
        {1,1,2,1,1,1,1,1,1,1,1,1,2,1,1},
        {1,1,2,1,1,3,3,3,3,3,1,1,2,1,1},
        {3,1,2,1,1,3,3,3,3,3,1,1,2,1,3},
        {3,1,2,1,1,3,3,3,3,3,1,1,2,1,3},
        {3,1,2,1,1,3,3,3,3,3,1,1,2,1,3},
        {1,1,2,1,1,3,3,3,3,3,1,1,2,1,1},
        {1,1,2,1,1,1,1,1,1,1,1,1,2,1,1},
        {0,1,1,2,1,1,1,1,1,1,1,2,1,1,0},
        {0,0,1,1,2,2,2,2,2,2,2,1,1,0,0},
        {0,0,0,1,1,1,1,1,1,1,1,1,0,0,0},
        {0,0,0,0,1,1,3,3,3,1,1,0,0,0,0},
    };

    private static final int[][] LAYER_2 = {
        {0,0,0,0,1,1,3,3,3,1,1,0,0,0,0},
        {0,0,0,1,2,2,2,2,2,2,2,1,0,0,0},
        {0,0,1,2,2,2,2,2,2,2,2,2,1,0,0},
        {0,1,2,2,2,2,2,2,2,2,2,2,2,1,0},
        {1,2,2,2,1,1,1,1,1,1,1,2,2,2,1},
        {1,2,2,2,1,3,3,3,3,3,1,2,2,2,1},
        {3,2,2,2,1,3,3,3,3,3,1,2,2,2,3},
        {3,2,2,2,1,3,3,3,3,3,1,2,2,2,3},
        {3,2,2,2,1,3,3,3,3,3,1,2,2,2,3},
        {1,2,2,2,1,3,3,3,3,3,1,2,2,2,1},
        {1,2,2,2,1,1,1,1,1,1,1,2,2,2,1},
        {0,1,2,2,2,2,2,2,2,2,2,2,2,1,0},
        {0,0,1,2,2,2,2,2,2,2,2,2,1,0,0},
        {0,0,0,1,2,2,2,2,2,2,2,1,0,0,0},
        {0,0,0,0,1,1,3,3,3,1,1,0,0,0,0},
    };

    /** One shell cell relative to the controller; {@code value} is the component variant. */
    public record Cell(int dx, int dy, int dz, int value) {
    }

    private static final List<Cell> CELLS = build();

    private FusionTorusLayout() {
    }

    private static List<Cell> build() {
        List<Cell> cells = new ArrayList<>();
        for (int dy = 0; dy < 5; dy++) {
            int layer = dy > 2 ? 4 - dy : dy;
            int[][] rows = layer == 0 ? LAYER_0 : layer == 1 ? LAYER_1 : LAYER_2;
            for (int ix = 0; ix < 15; ix++) {
                for (int iz = 0; iz < 15; iz++) {
                    int value = rows[ix][iz];
                    if (value <= 0) continue;
                    int dx = ix - RADIUS;
                    int dz = iz - RADIUS;
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    cells.add(new Cell(dx, dy, dz, value));
                }
            }
        }
        return List.copyOf(cells);
    }

    public static List<Cell> cells() {
        return CELLS;
    }

    /** Component variant required by a layout value (1..3). */
    public static FusionComponentBlock.Variant variantFor(int value) {
        if (value == 2) return FusionComponentBlock.Variant.BLANKET;
        if (value == 3) return FusionComponentBlock.Variant.MOTOR;
        return FusionComponentBlock.Variant.BSCCO_WELDED;
    }
}
