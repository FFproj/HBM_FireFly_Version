package org.ffp.hbm1201nuclear.common.nuke;

import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;

import java.util.HashMap;
import java.util.Map;

/**
 * Old {@code TileEntityNukeCustom} entry table and stat maths.
 *
 * <p>Every item placed in the 27 slots contributes to one stage. {@code ADD} entries add to the
 * raw stage level, {@code MULT} entries multiply it. The old update loop then applies the stage
 * gates (TNT 16 → nuclear 100 → thermonuclear, nuclear 50 → balefire/schrabidium, balefire 25
 * → solinium, schrabidium → anti-mass) and the adjusted levels add the lower stages' spill-over
 * at halving rates.</p>
 *
 * <p>The table only contains items this port actually has. The community edition lists many more
 * (billets, fluids, barrels); those entries become available when their items are ported.</p>
 */
public final class CustomNukeData {

    public enum Type {
        TNT, NUKE, HYDRO, BALE, DIRTY, SCHRAB, SOL, EUPH
    }

    public enum Mode {
        ADD, MULT
    }

    public record Entry(Type type, Mode mode, float value) {
        static Entry add(Type type, float value) {
            return new Entry(type, Mode.ADD, value);
        }

        static Entry mult(Type type, float value) {
            return new Entry(type, Mode.MULT, value);
        }
    }

    /** Raw stage levels plus the old adjusted (spill-over) levels. */
    public record Stats(float tnt, float nuke, float hydro, float bale, float dirty,
                        float schrab, float sol, float euph) {

        public static final Stats EMPTY = new Stats(0, 0, 0, 0, 0, 0, 0, 0);

        public float tntAdj() {
            return Math.min(tnt, NuclearConfig.customTntRadius);
        }

        public float nukeAdj() {
            if (nuke == 0) return 0;
            return Math.min(nuke + tnt / 2F, NuclearConfig.customNukeRadius);
        }

        public float hydroAdj() {
            if (hydro == 0) return 0;
            return Math.min(hydro + nuke / 2F + tnt / 4F, NuclearConfig.customHydroRadius);
        }

        public float baleAdj() {
            if (bale == 0) return 0;
            return Math.min(bale + hydro / 2F + nuke / 4F + tnt / 8F,
                NuclearConfig.customBaleRadius);
        }

        public float schrabAdj() {
            if (schrab == 0) return 0;
            return Math.min(schrab + bale / 2F + hydro / 4F + nuke / 8F + tnt / 16F,
                NuclearConfig.customSchrabRadius);
        }

        public float solAdj() {
            if (sol == 0) return 0;
            return Math.min(sol + schrab / 2F + bale / 4F + hydro / 8F + nuke / 16F + tnt / 32F,
                NuclearConfig.customSolRadius);
        }

        public float dirtyAdj() {
            return Math.min(dirty, NuclearConfig.customDirtyRadius);
        }

        public float euphAdj() {
            return Math.min(euph, NuclearConfig.customEuphLevel);
        }

        /** True when at least one stage would produce a blast. */
        public boolean armed() {
            return tnt > 0 || nuke > 0 || hydro > 0 || bale > 0 || schrab > 0 || sol > 0
                || euph > 0;
        }
    }

    private static volatile Map<Item, Entry> entries;

    private CustomNukeData() {}

    /** Lazily built because the entries reference registered items. */
    public static Map<Item, Entry> entries() {
        Map<Item, Entry> table = entries;
        if (table == null) {
            synchronized (CustomNukeData.class) {
                table = entries;
                if (table == null) {
                    table = build();
                    entries = table;
                }
            }
        }
        return table;
    }

    private static Map<Item, Entry> build() {
        Map<Item, Entry> map = new HashMap<>();

        // --- conventional -----------------------------------------------------
        map.put(net.minecraft.world.item.Items.GUNPOWDER, Entry.add(Type.TNT, 0.8F));
        map.put(net.minecraft.world.item.Items.TNT, Entry.add(Type.TNT, 4.0F));
        map.put(org.ffp.hbm1201nuclear.common.init.ModItems.CUSTOM_TNT.get(),
            Entry.add(Type.TNT, 10.0F));
        map.put(org.ffp.hbm1201nuclear.common.init.ModItems.N2_CHARGE.get(),
            Entry.mult(Type.TNT, 1.25F));
        map.put(net.minecraft.world.item.Items.REDSTONE, Entry.mult(Type.TNT, 1.005F));
        map.put(net.minecraft.world.item.Items.REDSTONE_BLOCK, Entry.mult(Type.TNT, 1.05F));

        // --- fission ----------------------------------------------------------
        map.put(org.ffp.hbm1201nuclear.common.init.ModItems.CUSTOM_NUKE.get(),
            Entry.add(Type.NUKE, 30.0F));
        map.put(org.ffp.hbm1201resource.common.init.ModItems.INGOT_URANIUM.get(),
            Entry.mult(Type.NUKE, 1.05F));
        map.put(org.ffp.hbm1201resource.common.init.ModItems.DUST_URANIUM.get(),
            Entry.mult(Type.NUKE, 1.05F));

        // --- thermonuclear ----------------------------------------------------
        map.put(org.ffp.hbm1201resource.common.init.ModItems.CELL_DEUTERIUM.get(),
            Entry.add(Type.HYDRO, 20.0F));
        map.put(org.ffp.hbm1201resource.common.init.ModItems.CELL_TRITIUM.get(),
            Entry.add(Type.HYDRO, 30.0F));
        map.put(org.ffp.hbm1201nuclear.common.init.ModItems.CUSTOM_HYDRO.get(),
            Entry.add(Type.HYDRO, 30.0F));

        // --- balefire / antimatter -------------------------------------------
        map.put(org.ffp.hbm1201resource.common.init.ModItems.CELL_ANTIMATTER.get(),
            Entry.add(Type.BALE, 5.0F));
        map.put(org.ffp.hbm1201nuclear.common.init.ModItems.EGG_BALEFIRE.get(),
            Entry.add(Type.BALE, 150.0F));
        map.put(org.ffp.hbm1201nuclear.common.init.ModItems.CUSTOM_AMAT.get(),
            Entry.add(Type.BALE, 15.0F));

        // --- salted -----------------------------------------------------------
        map.put(org.ffp.hbm1201nuclear.common.init.ModItems.CUSTOM_DIRTY.get(),
            Entry.add(Type.DIRTY, 10.0F));

        // --- schrabidium ------------------------------------------------------
        map.put(org.ffp.hbm1201resource.common.init.ModItems.CELL_SAS3.get(),
            Entry.add(Type.SCHRAB, 7.5F));
        map.put(org.ffp.hbm1201resource.common.init.ModItems.CELL_ANTI_SCHRABIDIUM.get(),
            Entry.add(Type.SCHRAB, 15.0F));
        map.put(org.ffp.hbm1201nuclear.common.init.ModItems.CUSTOM_SCHRAB.get(),
            Entry.add(Type.SCHRAB, 15.0F));

        // --- solinium ---------------------------------------------------------
        map.put(org.ffp.hbm1201nuclear.common.init.ModItems.CUSTOM_SOL.get(),
            Entry.add(Type.SOL, 15.0F));

        // --- anti-mass --------------------------------------------------------
        map.put(org.ffp.hbm1201nuclear.common.init.ModItems.CUSTOM_EUPH.get(),
            Entry.add(Type.EUPH, 1.0F));

        return Map.copyOf(map);
    }

    /** Old {@code updateEntity} stat loop, including the stage gates. */
    public static Stats compute(Container container) {
        float tnt = 0F, tntMod = 1F;
        float nuke = 0F, nukeMod = 1F;
        float hydro = 0F, hydroMod = 1F;
        float bale = 0F, baleMod = 1F;
        float dirty = 0F, dirtyMod = 1F;
        float schrab = 0F, schrabMod = 1F;
        float sol = 0F, solMod = 1F;
        float euph = 0F;

        Map<Item, Entry> table = entries();
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) continue;
            Entry entry = table.get(stack.getItem());
            if (entry == null) continue;
            int count = stack.getCount();
            float value = entry.value() * count;
            if (entry.mode() == Mode.MULT) {
                switch (entry.type()) {
                    case TNT -> tntMod *= value;
                    case NUKE -> nukeMod *= value;
                    case HYDRO -> hydroMod *= value;
                    case BALE -> baleMod *= value;
                    case DIRTY -> dirtyMod *= value;
                    case SCHRAB -> schrabMod *= value;
                    case SOL -> solMod *= value;
                    case EUPH -> { }
                }
            } else {
                switch (entry.type()) {
                    case TNT -> tnt += value;
                    case NUKE -> nuke += value;
                    case HYDRO -> hydro += value;
                    case BALE -> bale += value;
                    case DIRTY -> dirty += value;
                    case SCHRAB -> schrab += value;
                    case SOL -> sol += value;
                    case EUPH -> euph += value;
                }
            }
        }

        tnt *= tntMod;
        nuke *= nukeMod;
        hydro *= hydroMod;
        bale *= baleMod;
        dirty *= dirtyMod;
        schrab *= schrabMod;
        sol *= solMod;

        // Old stage gates.
        if (tnt < 16) nuke = 0;
        if (nuke < 100) hydro = 0;
        if (nuke < 50) {
            bale = 0;
            schrab = 0;
        }
        if (bale < 25) sol = 0;
        if (schrab == 0) euph = 0;

        return new Stats(tnt, nuke, hydro, bale, dirty, schrab, sol, euph);
    }
}
