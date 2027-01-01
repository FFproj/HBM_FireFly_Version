package org.ffp.hbm1201nuclear.common.bomb;

import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Old {@code Landmine} constructor arguments plus the blast data from
 * {@code Landmine#explode}. The old VNT damage values are absolute; the port's
 * {@code ExplosionSpec.entityDamage} is in units of 20 damage, so the values below are
 * {@code oldDamage / 20}.
 */
public record LandmineSpec(String id, double range, double height, float blastRadius,
                           float entityDamage, Style style, VoxelShape shape) {

    public enum Style {
        /** No terrain damage, small piercing blast (old ExplosionVNT without a block allocator). */
        AP,
        /** Standard block-destroying blast. */
        HE,
        /** No terrain damage plus shrapnel; the shrapnel entity is approximated by extra damage. */
        SHRAP,
        /** Nuclear mine: small MK5-style blast with a cloud. */
        FAT,
        /** Naval mine: large water blast; this port only applies the damage sphere. */
        NAVAL
    }

    private static VoxelShape box(double x1, double y1, double z1, double x2, double y2,
                                  double z2) {
        return Shapes.box(x1 / 16.0D, y1 / 16.0D, z1 / 16.0D, x2 / 16.0D, y2 / 16.0D,
            z2 / 16.0D);
    }

    /** Old {@code new Landmine(Material.iron, 1.5, 1)}. */
    public static final LandmineSpec AP = new LandmineSpec("mine_ap", 1.5D, 1.0D, 3.0F, 0.5F,
        Style.AP, box(5, 0, 5, 11, 1, 11));

    /** Old {@code new Landmine(Material.iron, 2, 5)}. */
    public static final LandmineSpec HE = new LandmineSpec("mine_he", 2.0D, 5.0D, 4.0F, 1.75F,
        Style.HE, box(4, 0, 4, 12, 2, 12));

    /** Old {@code new Landmine(Material.iron, 1.5, 1)} with the shrapnel shower. */
    public static final LandmineSpec SHRAP = new LandmineSpec("mine_shrap", 1.5D, 1.0D, 3.0F,
        0.375F, Style.SHRAP, box(5, 0, 5, 11, 1, 11));

    /** Old {@code new Landmine(Material.iron, 2.5, 1)} with the MUKE cloud. */
    public static final LandmineSpec FAT = new LandmineSpec("mine_fat", 2.5D, 1.0D, 10.0F, 5.0F,
        Style.FAT, box(5, 0, 4, 11, 6, 12));

    /** Old {@code new Landmine(Material.iron, 2.5, 1)}. */
    public static final LandmineSpec NAVAL = new LandmineSpec("mine_naval", 2.5D, 1.0D, 25.0F,
        3.0F, Style.NAVAL, Shapes.block());
}
