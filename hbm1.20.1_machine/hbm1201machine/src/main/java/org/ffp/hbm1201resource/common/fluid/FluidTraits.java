package org.ffp.hbm1201resource.common.fluid;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Read-only lookup for ported legacy fluid traits.
 *
 * <p>Machines should query this instead of hard-coding fluid ids. The map is built once from
 * {@link FluidData#ALL} and never mutated afterwards.
 */
public final class FluidTraits {

    private static final Map<String, FluidInfo> BY_ID;

    static {
        Map<String, FluidInfo> map = new LinkedHashMap<>();
        for (FluidInfo info : FluidData.ALL) {
            map.put(info.id(), info);
        }
        BY_ID = Map.copyOf(map);
    }

    public static FluidInfo get(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static boolean has(String id, int trait) {
        FluidInfo info = get(id);
        return info != null && info.has(trait);
    }

    public static boolean isGaseous(String id) {
        FluidInfo info = get(id);
        return info != null && (info.has(FluidInfo.GASEOUS) || info.has(FluidInfo.GASEOUS_ART));
    }

    public static long flammableEnergy(String id) {
        FluidInfo info = get(id);
        return info == null ? 0L : info.flammableEnergy();
    }

    public static long combustionEnergy(String id) {
        FluidInfo info = get(id);
        return info == null ? 0L : info.combustionEnergy();
    }

    public static FluidInfo.FuelGrade fuelGrade(String id) {
        FluidInfo info = get(id);
        return info == null ? FluidInfo.FuelGrade.NONE : info.fuelGrade();
    }

    public static int corrosiveRating(String id) {
        FluidInfo info = get(id);
        return info == null ? 0 : info.corrosiveRating();
    }

    public static int poisonLevel(String id) {
        FluidInfo info = get(id);
        return info == null ? 0 : info.poisonLevel();
    }

    public static float ventRadiation(String id) {
        FluidInfo info = get(id);
        return info == null ? 0.0F : info.ventRadiation();
    }

    public static double pwrModerator(String id) {
        FluidInfo info = get(id);
        return info == null ? 0.0D : info.pwrModerator();
    }

    public static boolean needsLeadContainer(String id) {
        return has(id, FluidInfo.LEAD_CONTAINER);
    }

    private FluidTraits() {}
}
