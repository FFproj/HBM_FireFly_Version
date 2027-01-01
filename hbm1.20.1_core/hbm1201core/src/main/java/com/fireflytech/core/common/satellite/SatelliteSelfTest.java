package com.fireflytech.core.common.satellite;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.fireflytech.core.api.satellite.ISatChip;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteRegistry;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic checks for the core satellite contract (S1 acceptance:
 * {@code smoke_satellite_core.sh}).
 *
 * <p>Pure data checks run on fresh {@link SatelliteSavedData} instances; only the level-instance and
 * launch checks touch the running world, using a dedicated high frequency so no real satellite is
 * replaced.
 */
public final class SatelliteSelfTest {

    private static final ResourceLocation TEST_ID =
        new ResourceLocation("fireflytechcore", "selftest_satellite");
    private static final ResourceLocation UNKNOWN_ID =
        new ResourceLocation("fireflytechcore", "missing_satellite");
    private static final int LEVEL_TEST_FREQ = 987654;

    private static final SatelliteType TEST_TYPE = new SatelliteType() {
        @Override
        public ResourceLocation id() {
            return TEST_ID;
        }

        @Override
        public Satellite create() {
            return new TestSatellite();
        }
    };

    private SatelliteSelfTest() {
    }

    public static List<String> run(ServerLevel level) {
        List<String> out = new ArrayList<>();
        registry(out);
        data(out);
        nbt(out);
        manager(out, level);
        chips(out);
        return out;
    }

    public static boolean allPassed(List<String> results) {
        for (String line : results) {
            if (line.startsWith("FAIL")) {
                return false;
            }
        }
        return true;
    }

    // ---------------- registry ----------------

    private static void registry(List<String> out) {
        if (SatelliteRegistry.get(TEST_ID) == null) {
            SatelliteRegistry.register(TEST_TYPE);
        }
        check(out, "registry.duplicate", !SatelliteRegistry.register(TEST_TYPE), "second register accepted");
        check(out, "registry.create", SatelliteRegistry.create(TEST_ID) instanceof TestSatellite,
            SatelliteRegistry.create(TEST_ID));
        check(out, "registry.unknown", SatelliteRegistry.get(UNKNOWN_ID) == null, "unknown id resolved");
    }

    // ---------------- saved data ----------------

    private static void data(List<String> out) {
        SatelliteSavedData data = new SatelliteSavedData();
        TestSatellite sat = new TestSatellite();
        sat.payload = 7;
        data.put(42, sat);
        check(out, "freq.taken", data.isFreqTaken(42), data.isFreqTaken(42));
        Satellite found = data.getSatFromFreq(42);
        check(out, "freq.lookup", found instanceof TestSatellite && ((TestSatellite) found).payload == 7,
            found);

        SatelliteSavedData other = new SatelliteSavedData();
        check(out, "data.isolated", !other.isFreqTaken(42) && data.size() == 1,
            "other=" + other.size() + " data=" + data.size());

        Satellite removed = data.remove(42);
        check(out, "freq.remove", removed == sat && !data.isFreqTaken(42) && data.size() == 0,
            "removed=" + removed);
    }

    // ---------------- NBT ----------------

    private static void nbt(List<String> out) {
        SatelliteSavedData data = new SatelliteSavedData();
        TestSatellite sat = new TestSatellite();
        sat.payload = 9;
        data.put(123, sat);

        CompoundTag tag = data.save(new CompoundTag());
        SatelliteSavedData loaded = SatelliteSavedData.load(tag);
        Satellite loadedSat = loaded.getSatFromFreq(123);
        boolean roundTrip = loaded.size() == 1 && loadedSat instanceof TestSatellite
            && ((TestSatellite) loadedSat).payload == 9
            && loadedSat.type().id().equals(TEST_ID);
        check(out, "nbt.roundTrip", roundTrip, "size=" + loaded.size() + " sat=" + loadedSat);

        CompoundTag unknown = new CompoundTag();
        CompoundTag row = new CompoundTag();
        row.putString("type", UNKNOWN_ID.toString());
        row.putInt("freq", 5);
        row.put("data", new CompoundTag());
        ListTag list = new ListTag();
        list.add(row);
        unknown.put("satellites", list);
        check(out, "nbt.unknownSkipped", SatelliteSavedData.load(unknown).size() == 0,
            SatelliteSavedData.load(unknown).size());
    }

    // ---------------- manager / per-level store ----------------

    private static void manager(List<String> out, ServerLevel level) {
        SatelliteSavedData a = SatelliteSavedData.get(level);
        SatelliteSavedData b = SatelliteSavedData.get(level);
        check(out, "data.levelInstance", a == b, "different instances for one level");

        TestSatellite.orbits = 0;
        Satellite launched = SatelliteManager.launch(level, TEST_ID, LEVEL_TEST_FREQ, 1.5D, 2.5D, 3.5D);
        check(out, "manager.launch",
            launched instanceof TestSatellite
                && SatelliteManager.get(level, LEVEL_TEST_FREQ) == launched
                && TestSatellite.orbits == 1
                && TestSatellite.lastX == 1.5D
                && TestSatellite.lastY == 2.5D
                && TestSatellite.lastZ == 3.5D,
            "launched=" + launched + " orbits=" + TestSatellite.orbits);

        Satellite descended = SatelliteManager.descend(level, LEVEL_TEST_FREQ);
        check(out, "manager.descend",
            descended == launched && SatelliteManager.get(level, LEVEL_TEST_FREQ) == null,
            "descended=" + descended);

        SatelliteSavedData fresh = new SatelliteSavedData();
        fresh.put(0, new TestSatellite());
        fresh.put(1, new TestSatellite());
        int free = SatelliteManager.randomFreeFreq(fresh, RandomSource.create(1L), 3);
        check(out, "manager.randomFree", free == 2, free);

        fresh.put(2, new TestSatellite());
        check(out, "manager.randomFreeNone",
            SatelliteManager.randomFreeFreq(fresh, RandomSource.create(1L), 3) == -1,
            SatelliteManager.randomFreeFreq(fresh, RandomSource.create(1L), 3));
    }

    // ---------------- ISatChip ----------------

    private static void chips(List<String> out) {
        TestChip chip = new TestChip();
        ItemStack stack = new ItemStack(Items.PAPER);
        check(out, "chip.default", chip.getFreq(stack) == 0, chip.getFreq(stack));

        chip.setFreq(stack, 7);
        boolean stored = stack.getTag() != null && stack.getTag().getInt(ISatChip.FREQ_TAG) == 7;
        check(out, "chip.set", chip.getFreq(stack) == 7 && stored, chip.getFreq(stack));

        check(out, "chip.staticNonChip",
            ISatChip.getFreqS(stack) == 0 && ISatChip.getFreqS(null) == 0,
            ISatChip.getFreqS(stack));
        ISatChip.setFreqS(stack, 11);
        check(out, "chip.staticSetNonChip", chip.getFreq(stack) == 7, chip.getFreq(stack));
    }

    // ---------------- test satellite / chip ----------------

    public static final class TestSatellite extends Satellite {
        public int payload;
        public static int orbits;
        public static double lastX;
        public static double lastY;
        public static double lastZ;

        public TestSatellite() {
        }

        @Override
        public SatelliteType type() {
            return TEST_TYPE;
        }

        @Override
        public void writeToNbt(CompoundTag tag) {
            tag.putInt("payload", payload);
        }

        @Override
        public void readFromNbt(CompoundTag tag) {
            payload = tag.getInt("payload");
        }

        @Override
        public void onOrbit(ServerLevel level, double x, double y, double z) {
            orbits++;
            lastX = x;
            lastY = y;
            lastZ = z;
        }
    }

    private static final class TestChip implements ISatChip {
    }

    // ---------------- assertion helper ----------------

    private static void check(List<String> out, String name, boolean ok, @Nullable Object detail) {
        if (ok) {
            out.add("PASS " + name);
        } else {
            out.add("FAIL " + name + " = " + detail);
        }
    }
}
