package org.ffp.hbm1201machine.common.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Client-only RBMK rendering knobs. The defaults match the values tuned in 601-606/723-725;
 * lowering them is the first thing to try on a weak GPU or a very large reactor.
 */
public final class RbmkClientConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue COLUMN_VIEW;
    public static final ForgeConfigSpec.IntValue INSTRUMENT_VIEW;
    public static final ForgeConfigSpec.IntValue ROD_LOD;
    public static final ForgeConfigSpec.BooleanValue CHERENKOV;
    public static final ForgeConfigSpec.BooleanValue COLUMN_GEOMETRY;
    public static final ForgeConfigSpec.BooleanValue STATIC_MESH;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("rbmk");
        COLUMN_VIEW = builder
            .comment("Distance in blocks for column block-entity rendering (caps, rods, lids).")
            .defineInRange("columnViewDistance", 48, 8, 128);
        INSTRUMENT_VIEW = builder
            .comment("Distance in blocks for RTTY instrument panels.")
            .defineInRange("instrumentViewDistance", 32, 8, 128);
        ROD_LOD = builder
            .comment("Distance in blocks that still draws the detailed 112-face rod bundle. "
                + "0 disables the detailed bundle entirely.")
            .defineInRange("detailedRodDistance", 20, 0, 48);
        CHERENKOV = builder
            .comment("Draw the blue Cherenkov glow over burning channels.")
            .define("cherenkov", true);
        COLUMN_GEOMETRY = builder
            .comment("Bake the cap/inner RBMK model into chunk meshes. Disable to test whether "
                + "the baked column geometry is the frame cost.")
            .define("bakeColumnGeometry", true);
        STATIC_MESH = builder
            .comment("Keep the reactor console body and fusion torus on the GPU (baked once) "
                + "instead of pushing their vertices every frame. Falls back automatically on "
                + "failure or with Iris/Oculus installed.")
            .define("staticMesh", true);
        builder.pop();
        SPEC = builder.build();
    }

    private RbmkClientConfig() {}
}
