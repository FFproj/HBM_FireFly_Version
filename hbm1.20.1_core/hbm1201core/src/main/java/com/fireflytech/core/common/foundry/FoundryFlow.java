package com.fireflytech.core.common.foundry;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.foundry.FoundryBase;
import com.fireflytech.core.api.material.MaterialStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Side-neutral flow algorithms from {@code TileEntityFoundryChannel} and
 * {@code TileEntityFoundryTank}. The content module supplies neighbours as {@link Sink}s
 * (wrapping {@code ICrucibleAcceptor} + level/position), so the exact old rules are testable
 * without a world:
 *
 * <ul>
 *   <li><b>channel</b>: push into the first non-channel acceptor (last flow direction preferred,
 *       the rest shuffled); when nothing accepted, equalise with adjacent channels (diff / 2,
 *       1-in-5 full swap or amount == 1);</li>
 *   <li><b>tank</b>: fill a tank below first, then push into a non-tank/non-channel acceptor, then
 *       equalise adjacent tanks. <b>A tank never pushes into a channel.</b></li>
 * </ul>
 */
public final class FoundryFlow {

    private FoundryFlow() {}

    /** A neighbour as seen by a foundry source. */
    public interface Sink {
        boolean isChannel();

        boolean isTank();

        /** Foundry buffer behind the neighbour, or {@code null} for non-foundry acceptors. */
        @Nullable
        FoundryBase base();

        /** Side is already resolved by the caller ({@code side.getOpposite()}). */
        boolean canAccept(MaterialStack stack);

        /** Returns the leftover, or {@code null} when everything was accepted. */
        @Nullable
        MaterialStack accept(MaterialStack stack);

        /** Called when equalisation propagates the source material onto this neighbour. */
        default void onTypeSet(@Nullable ResourceLocation type) {}
    }

    public record Neighbor(Direction side, Sink sink) {}

    // ---------------- channel ----------------

    /**
     * Old {@code TileEntityFoundryChannel.updateEntity} push half. Returns true when a non-channel
     * acceptor took material.
     */
    public static boolean channelPush(FoundryBase self, List<Neighbor> neighbors,
                                      @Nullable Direction lastFlow, Random random) {
        if (self.type() == null || self.amount() <= 0) return false;
        for (Neighbor neighbor : ordered(neighbors, lastFlow, random)) {
            if (neighbor.sink().isChannel()) continue;
            if (pushInto(self, neighbor.sink())) return true;
        }
        return false;
    }

    /**
     * Old channel equalisation half. Returns the sides that were equalised (so the channel can
     * set each neighbour's {@code lastFlow} to the opposite side).
     */
    public static List<Direction> channelEqualize(FoundryBase self, List<Neighbor> neighbors,
                                                  Random random) {
        if (self.type() == null) return List.of();
        List<Direction> touched = new ArrayList<>();
        for (Neighbor neighbor : neighbors) {
            if (!neighbor.sink().isChannel()) continue;
            FoundryBase other = neighbor.sink().base();
            if (other == null) continue;
            ResourceLocation otherType = other.type();
            if (otherType != null && !otherType.equals(self.type()) && other.amount() > 0) continue;

            other.setType(self.type());
            neighbor.sink().onTypeSet(self.type());
            boolean swap = random.nextInt(5) == 0 || self.amount() == 1;
            equalizePair(self, other, swap);
            touched.add(neighbor.side());
        }
        return touched;
    }

    /** Push first, equalise when nothing accepted (the old channel tick). */
    public static boolean channelTick(FoundryBase self, List<Neighbor> neighbors,
                                      @Nullable Direction lastFlow, Random random) {
        boolean pushed = channelPush(self, neighbors, lastFlow, random);
        if (!pushed) channelEqualize(self, neighbors, random);
        return pushed;
    }

    // ---------------- tank ----------------

    /** Old {@code TileEntityFoundryTank.updateEntity}. */
    public static void tankTick(FoundryBase self, @Nullable Neighbor below,
                                List<Neighbor> neighbors, Random random) {
        if (self.type() == null || self.amount() <= 0) return;

        // 1. Fill the tank directly below (same material or empty).
        if (below != null && below.sink().isTank()) {
            FoundryBase tank = below.sink().base();
            if (tank != null && (tank.type() == null || tank.type().equals(self.type()))
                && tank.amount() < tank.capacity()) {
                tank.setType(self.type());
                int moved = Math.min(self.amount(), tank.capacity() - tank.amount());
                self.setAmount(self.amount() - moved);
                tank.setAmount(tank.amount() + moved);
                if (self.amount() == 0) self.setType(null);
                return;
            }
        }

        // The old tick shuffles once and uses the same order for push and equalisation.
        List<Neighbor> ordered = shuffled(neighbors, random);

        // 2. Push into a non-tank/non-channel acceptor.
        for (Neighbor neighbor : ordered) {
            if (neighbor.sink().isTank() || neighbor.sink().isChannel()) continue;
            if (pushInto(self, neighbor.sink())) return;
        }

        // 3. Equalise adjacent tanks (never channels).
        for (Neighbor neighbor : ordered) {
            if (!neighbor.sink().isTank()) continue;
            FoundryBase other = neighbor.sink().base();
            if (other == null) continue;
            ResourceLocation otherType = other.type();
            if (otherType != null && !otherType.equals(self.type()) && other.amount() > 0) continue;
            other.setType(self.type());
            neighbor.sink().onTypeSet(self.type());
            equalizePair(self, other, random.nextInt(5) == 0);
        }
    }

    // ---------------- shared primitives ----------------

    /** Transfers up to {@code other.capacity() - other.amount()} and returns true when any moved. */
    public static boolean pushInto(FoundryBase self, Sink sink) {
        if (self.type() == null || self.amount() <= 0) return false;
        MaterialStack stack = new MaterialStack(self.type(), self.amount());
        if (!sink.canAccept(stack)) return false;
        MaterialStack left = sink.accept(stack);
        self.setAmount(left == null ? 0 : left.amount());
        if (self.amount() == 0) self.setType(null);
        return true;
    }

    /**
     * Old equalisation: a full swap on {@code swap}, otherwise half the difference when
     * {@code self} holds more. Returns the transferred amount (0 on swap).
     */
    public static int equalizePair(FoundryBase self, FoundryBase other, boolean swap) {
        int selfAmount = self.amount();
        if (swap) {
            self.setAmount(other.amount());
            other.setAmount(selfAmount);
            return 0;
        }
        int diff = selfAmount - other.amount();
        if (diff <= 0) return 0;
        diff /= 2;
        self.setAmount(selfAmount - diff);
        other.setAmount(other.amount() + diff);
        return diff;
    }

    private static List<Neighbor> ordered(List<Neighbor> neighbors, @Nullable Direction lastFlow,
                                          Random random) {
        List<Neighbor> ordered = shuffled(neighbors, random);
        if (lastFlow != null) {
            for (int i = 0; i < ordered.size(); i++) {
                if (ordered.get(i).side() == lastFlow) {
                    ordered.add(ordered.remove(i));
                    break;
                }
            }
        }
        return ordered;
    }

    private static List<Neighbor> shuffled(List<Neighbor> neighbors, Random random) {
        List<Neighbor> copy = new ArrayList<>(neighbors);
        Collections.shuffle(copy, random);
        return copy;
    }
}
