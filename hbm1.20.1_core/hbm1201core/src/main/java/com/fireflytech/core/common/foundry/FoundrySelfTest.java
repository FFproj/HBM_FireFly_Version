package com.fireflytech.core.common.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.fireflytech.core.api.foundry.FoundryBase;
import com.fireflytech.core.api.foundry.FoundryCastingBase;
import com.fireflytech.core.api.foundry.FoundryNetwork;
import com.fireflytech.core.api.foundry.FoundryNode;
import com.fireflytech.core.api.material.MaterialStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Deterministic checks for the core foundry contract (F1 acceptance:
 * {@code smoke_foundry_core.sh}). Pure logic — no level needed, so the dev command can run it on
 * a bare dedicated server.
 */
public final class FoundrySelfTest {

    private static final ResourceLocation IRON = new ResourceLocation("fireflytechcore_test", "iron");
    private static final ResourceLocation STEEL = new ResourceLocation("fireflytechcore_test", "steel");

    /** A random that never rolls the 1-in-5 swap (and never reorders in a surprising way). */
    private static final Random NO_SWAP = new Random() {
        @Override
        public int nextInt(int bound) {
            return bound <= 1 ? 0 : 1;
        }
    };

    private FoundrySelfTest() {}

    public static List<String> run() {
        List<String> out = new ArrayList<>();
        units(out);
        baseRules(out);
        networkRules(out);
        flowRules(out);
        castingRules(out);
        return out;
    }

    public static boolean allPassed(List<String> results) {
        for (String line : results) {
            if (line.startsWith("FAIL")) return false;
        }
        return true;
    }

    // ---------------- units ----------------

    private static void units(List<String> out) {
        check(out, "units.nugget", FoundryUtil.nuggets(1) == 8, FoundryUtil.nuggets(1));
        check(out, "units.ingot", FoundryUtil.ingots(1) == 72, FoundryUtil.ingots(1));
        check(out, "units.channel2ingots", FoundryUtil.ingots(2) == 144, FoundryUtil.ingots(2));
        check(out, "units.block", FoundryUtil.blocks(1) == 648, FoundryUtil.blocks(1));
        check(out, "units.tank4blocks", FoundryUtil.blocks(4) == 2592, FoundryUtil.blocks(4));
        check(out, "units.castableNull", !FoundryUtil.isCastable(null), "");
    }

    // ---------------- FoundryBase ----------------

    private static void baseRules(List<String> out) {
        TestBase base = new TestBase(100);
        base.setType(IRON);
        base.setAmount(10);
        check(out, "base.typeLock", !base.standardCheck(new MaterialStack(STEEL, 8)), "");
        check(out, "base.sameType", base.standardCheck(new MaterialStack(IRON, 8)), "");

        TestBase empty = new TestBase(100);
        check(out, "base.emptyAcceptsAny", empty.standardCheck(new MaterialStack(STEEL, 8)), "");

        TestBase full = new TestBase(100);
        full.setType(IRON);
        full.setAmount(100);
        check(out, "base.fullRejected", !full.standardCheck(new MaterialStack(IRON, 8)), "");

        TestBase overflow = new TestBase(100);
        overflow.setType(IRON);
        overflow.setAmount(90);
        MaterialStack remainder = overflow.standardAdd(new MaterialStack(IRON, 20));
        check(out, "base.overflowAmount", overflow.amount() == 100 && remainder != null
            && remainder.amount() == 10, overflow.amount() + "/" + (remainder == null ? "null" : remainder.amount()));

        check(out, "base.pourUpOnly",
            base.canAcceptPartialPour(Direction.UP, new MaterialStack(IRON, 8))
                && !base.canAcceptPartialPour(Direction.NORTH, new MaterialStack(IRON, 8)), "");

        TestBase anySide = new TestBase(100) {
            @Override
            public boolean pourSideAllowed(Direction side) {
                return true;
            }
        };
        check(out, "base.pourOverride",
            anySide.canAcceptPartialPour(Direction.NORTH, new MaterialStack(IRON, 8)), "");
    }

    // ---------------- networks ----------------

    private static void networkRules(List<String> out) {
        FoundryNetworkManager manager = new FoundryNetworkManager();
        FoundryNode a = manager.register(new BlockPos(0, 0, 0));
        FoundryNode b = manager.register(new BlockPos(1, 0, 0));
        a.setMaterial(IRON);

        check(out, "network.merged", manager.networks().size() == 1
            && a.network() == b.network() && a.network() != null
            && a.network().size() == 2, manager.networks().size());

        FoundryNetwork network = a.network();
        check(out, "network.acceptsSame", network != null && network.accepts(IRON), "");
        check(out, "network.rejectsOther", network != null && !network.accepts(STEEL), "");

        b.setMaterial(STEEL);
        check(out, "network.rejectsMixed", network != null
            && !network.accepts(IRON) && !network.accepts(STEEL), "");

        FoundryNode c = manager.register(new BlockPos(2, 0, 0));
        check(out, "network.threeLinked", manager.networks().size() == 1
            && c.network() != null && c.network().size() == 3, manager.networks().size());

        manager.unregister(new BlockPos(1, 0, 0));
        check(out, "network.split", manager.networks().size() == 2
            && a.network() != c.network(), manager.networks().size());

        manager.register(new BlockPos(1, 0, 0));
        check(out, "network.rejoin", manager.networks().size() == 1
            && a.network() == c.network(), manager.networks().size());
    }

    // ---------------- flow ----------------

    private static void flowRules(List<String> out) {
        // equalisation: half the difference, or a full swap.
        TestBase high = new TestBase(144);
        high.setType(IRON);
        high.setAmount(144);
        TestBase low = new TestBase(144);
        low.setType(IRON);
        low.setAmount(0);
        FoundryFlow.equalizePair(high, low, false);
        check(out, "flow.equalizeHalf", high.amount() == 72 && low.amount() == 72,
            high.amount() + "/" + low.amount());

        TestBase swapA = new TestBase(144);
        swapA.setAmount(100);
        TestBase swapB = new TestBase(144);
        swapB.setAmount(20);
        FoundryFlow.equalizePair(swapA, swapB, true);
        check(out, "flow.equalizeSwap", swapA.amount() == 20 && swapB.amount() == 100,
            swapA.amount() + "/" + swapB.amount());

        // channel pushes into a non-channel acceptor before equalising.
        TestBase channel = new TestBase(144);
        channel.setType(IRON);
        channel.setAmount(144);
        TestSink basin = new TestSink(false, false);
        boolean pushed = FoundryFlow.channelTick(channel,
            List.of(new FoundryFlow.Neighbor(Direction.NORTH, basin)), null, NO_SWAP);
        check(out, "flow.channelPushes", pushed && channel.amount() == 0
            && channel.type() == null && basin.accepted == 144, basin.accepted);

        // two channels equalise 144/0 -> 72/72.
        TestBase source = new TestBase(144);
        source.setType(IRON);
        source.setAmount(144);
        TestBase peer = new TestBase(144);
        peer.setType(IRON);
        peer.setAmount(0);
        FoundryFlow.channelTick(source,
            List.of(new FoundryFlow.Neighbor(Direction.SOUTH, new TestSink(true, false, peer))),
            null, NO_SWAP);
        check(out, "flow.channelEqualizes", source.amount() == 72 && peer.amount() == 72,
            source.amount() + "/" + peer.amount());

        // tank never pushes into a channel.
        TestBase tank = new TestBase(2592);
        tank.setType(IRON);
        tank.setAmount(100);
        TestSink channelSink = new TestSink(true, false);
        FoundryFlow.tankTick(tank, null,
            List.of(new FoundryFlow.Neighbor(Direction.NORTH, channelSink)), NO_SWAP);
        check(out, "flow.tankNeverPushesChannel", tank.amount() == 100 && channelSink.accepted == 0,
            tank.amount() + "/" + channelSink.accepted);

        // ... but pushes into a basin.
        TestSink outletBasin = new TestSink(false, false);
        FoundryFlow.tankTick(tank, null,
            List.of(new FoundryFlow.Neighbor(Direction.NORTH, outletBasin)), NO_SWAP);
        check(out, "flow.tankPushesNonChannel", tank.amount() == 0 && outletBasin.accepted == 100,
            tank.amount() + "/" + outletBasin.accepted);

        // tank fills the tank below first.
        TestBase top = new TestBase(2592);
        top.setType(IRON);
        top.setAmount(100);
        TestBase below = new TestBase(2592);
        FoundryFlow.tankTick(top,
            new FoundryFlow.Neighbor(Direction.DOWN, new TestSink(false, true, below)), List.of(), NO_SWAP);
        check(out, "flow.tankFillsBelow", top.amount() == 0 && below.amount() == 100
            && IRON.equals(below.type()), top.amount() + "/" + below.amount());
    }

    // ---------------- casting ----------------

    private static void castingRules(List<String> out) {
        TestCasting casting = new TestCasting();
        casting.inventory().setStackInSlot(FoundryCastingBase.MOLD_SLOT, new ItemStack(Items.STONE));
        casting.setType(IRON);
        casting.setAmount(648);
        check(out, "cast.capacity", casting.capacity() == 648, casting.capacity());

        boolean outputEarly = false;
        for (int i = 0; i < 99; i++) {
            casting.castingTick();
            if (!casting.inventory().getStackInSlot(FoundryCastingBase.OUTPUT_SLOT).isEmpty()) {
                outputEarly = true;
                break;
            }
        }
        check(out, "cast.cooloff100", !outputEarly && casting.cooloff() == 1, casting.cooloff());

        casting.castingTick();
        boolean cast = !casting.inventory().getStackInSlot(FoundryCastingBase.OUTPUT_SLOT).isEmpty();
        check(out, "cast.produces", cast && casting.amount() == 0 && casting.type() == null
            && casting.cooloff() == FoundryCastingBase.COOLOFF, casting.amount() + "/" + casting.cooloff());

        TestCasting blocked = new TestCasting();
        blocked.inventory().setStackInSlot(FoundryCastingBase.MOLD_SLOT, new ItemStack(Items.STONE));
        blocked.inventory().setStackInSlot(FoundryCastingBase.OUTPUT_SLOT, new ItemStack(Items.STONE));
        blocked.setType(IRON);
        blocked.setAmount(648);
        for (int i = 0; i < 150; i++) blocked.castingTick();
        check(out, "cast.blockedByOutput", blocked.amount() == 648
            && blocked.cooloff() == FoundryCastingBase.COOLOFF, blocked.amount() + "/" + blocked.cooloff());

        TestCasting empty = new TestCasting();
        empty.setType(IRON);
        empty.setAmount(0);
        empty.castingTick();
        check(out, "cast.clearsTypeWhenEmpty", empty.type() == null, empty.type());

        // automation: only the output slot is extractable (old getSlotsForFace).
        TestCasting auto = new TestCasting();
        auto.inventory().setStackInSlot(FoundryCastingBase.MOLD_SLOT, new ItemStack(Items.STONE));
        auto.inventory().setStackInSlot(FoundryCastingBase.OUTPUT_SLOT, new ItemStack(Items.IRON_INGOT, 3));
        net.minecraftforge.items.IItemHandler side = auto.automationView().forSide(Direction.NORTH);
        boolean outputExtractable = side != null
            && !side.extractItem(FoundryCastingBase.OUTPUT_SLOT, 1, true).isEmpty();
        boolean moldLocked = side != null
            && side.extractItem(FoundryCastingBase.MOLD_SLOT, 1, true).isEmpty();
        check(out, "cast.automationOutputOnly", outputExtractable && moldLocked,
            outputExtractable + "/" + moldLocked);

        // break drop: the buffer becomes one scrap stack.
        TestCasting debris = new TestCasting();
        debris.setType(IRON);
        debris.setAmount(648);
        check(out, "cast.breakScrap", !debris.scrapOnBreak().isEmpty(), debris.scrapOnBreak());
    }

    // ---------------- test doubles ----------------

    private static class TestBase implements FoundryBase {
        @Nullable
        private ResourceLocation type;
        private int amount;
        private final int capacity;

        TestBase(int capacity) {
            this.capacity = capacity;
        }

        @Override
        @Nullable
        public ResourceLocation type() {
            return type;
        }

        @Override
        public int amount() {
            return amount;
        }

        @Override
        public int capacity() {
            return capacity;
        }

        @Override
        public void setType(@Nullable ResourceLocation type) {
            this.type = type;
        }

        @Override
        public void setAmount(int amount) {
            this.amount = Math.max(0, amount);
        }
    }

    private static final class TestSink implements FoundryFlow.Sink {
        private final boolean channel;
        private final boolean tank;
        @Nullable
        private final TestBase base;
        int accepted;

        TestSink(boolean channel, boolean tank) {
            this(channel, tank, null);
        }

        TestSink(boolean channel, boolean tank, @Nullable TestBase base) {
            this.channel = channel;
            this.tank = tank;
            this.base = base;
        }

        @Override
        public boolean isChannel() {
            return channel;
        }

        @Override
        public boolean isTank() {
            return tank;
        }

        @Override
        @Nullable
        public FoundryBase base() {
            return base;
        }

        @Override
        public boolean canAccept(MaterialStack stack) {
            return base == null || base.standardCheck(stack);
        }

        @Override
        @Nullable
        public MaterialStack accept(MaterialStack stack) {
            if (base != null) return base.standardAdd(stack);
            accepted += stack.amount();
            return null;
        }
    }

    private static final class TestCasting extends FoundryCastingBase {
        @Override
        public int moldSize() {
            return 1;
        }

        @Override
        public ItemStack installedMold() {
            return inventory().getStackInSlot(MOLD_SLOT);
        }

        @Override
        public int moldCost(ItemStack mold) {
            return 648;
        }

        @Override
        public boolean moldAccepts(ItemStack mold, ResourceLocation material) {
            return true;
        }

        @Override
        public ItemStack createOutput(ItemStack mold, ResourceLocation material) {
            return new ItemStack(Items.IRON_INGOT, 9);
        }

        @Override
        public ItemStack createScrap(ResourceLocation material, int amount) {
            return new ItemStack(Items.IRON_NUGGET);
        }
    }

    // ---------------- assertion helper ----------------

    private static void check(List<String> out, String name, boolean ok, Object detail) {
        if (ok) {
            out.add("PASS " + name);
        } else {
            out.add("FAIL " + name + " = " + detail);
        }
    }
}
