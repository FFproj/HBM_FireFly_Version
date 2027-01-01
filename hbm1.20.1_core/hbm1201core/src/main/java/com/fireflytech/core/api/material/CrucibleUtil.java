package com.fireflytech.core.api.material;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Pouring helpers, ported from {@code com.hbm.util.CrucibleUtil}. The foundry stream is a
 * straight-down hit scan; the first {@link ICrucibleAcceptor} hit receives the material.
 *
 * <p>{@code safe} mode (the default for machine pouring) never spills: a pour that finds no
 * acceptor simply keeps the material in the source.
 */
public final class CrucibleUtil {

    private CrucibleUtil() {}

    /** Result of a hit scan: the acceptor (if any) and where the stream impacts. */
    public record PourTarget(@Nullable ICrucibleAcceptor acceptor, @Nullable BlockHitResult hit) {}

    /** Casts a hit scan from {@code start} down by {@code range}. */
    public static PourTarget getPouringTarget(Level level, Vec3 start, double range) {
        Vec3 end = new Vec3(start.x, start.y - range, start.z);
        BlockHitResult hit = level.clip(new ClipContext(start, end,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return new PourTarget(null, null);
        }
        BlockState state = level.getBlockState(hit.getBlockPos());
        ICrucibleAcceptor acceptor = acceptorAt(level, hit.getBlockPos());
        return new PourTarget(acceptor, hit);
    }

    /** Resolves the acceptor at a position (block first, then block entity). */
    @Nullable
    public static ICrucibleAcceptor acceptorAt(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ICrucibleAcceptor acceptor) {
            return acceptor;
        }
        return level.getBlockEntity(pos) instanceof ICrucibleAcceptor acceptor ? acceptor : null;
    }

    /**
     * Pours a list of stacks. The original stacks are mutated (drained) just like the old mod;
     * returns the material that was removed, or {@code null} when nothing was poured.
     */
    @Nullable
    public static MaterialStack pourFullStack(Level level, Vec3 start, double range, boolean safe,
                                              List<MaterialStack> stacks, int quanta) {
        if (stacks.isEmpty()) return null;

        PourTarget target = getPouringTarget(level, start, range);
        if (target.acceptor() == null) {
            return spill(target.hit(), safe, stacks, quanta);
        }

        BlockHitResult hit = target.hit();
        for (MaterialStack stack : stacks) {
            if (stack.material() == null) continue;

            int amountToPour = Math.min(stack.amount(), quanta);
            if (amountToPour <= 0) continue;
            MaterialStack toPour = new MaterialStack(stack.material(), amountToPour);
            MaterialStack left = tryPourStack(level, target.acceptor(), hit, toPour);

            if (left != null) {
                stack.setAmount(stack.amount() - (amountToPour - left.amount()));
                return new MaterialStack(stack.material(), stack.amount() - left.amount());
            }
        }

        return spill(hit, safe, stacks, quanta);
    }

    /**
     * Tries one stack against the acceptor. Returns the leftover, or {@code null} when it was
     * rejected (no acceptor/pour, or the material is not castable).
     */
    @Nullable
    public static MaterialStack tryPourStack(Level level, ICrucibleAcceptor acceptor,
                                             BlockHitResult hit, MaterialStack stack) {
        MoltenMaterial material = MoltenMaterials.get(stack.material());
        if (material == null || !material.isCastable()) return null;

        BlockPos pos = hit.getBlockPos();
        Direction side = hit.getDirection();
        Vec3 location = hit.getLocation();
        if (acceptor.canAcceptPartialPour(level, pos, location.x, location.y, location.z, side, stack)) {
            MaterialStack left = acceptor.pour(level, pos, location.x, location.y, location.z, side, stack);
            // A fully accepted pour returns null; normalise it so the caller can tell success
            // from rejection (old CrucibleUtil did the same).
            return left == null ? new MaterialStack(stack.material(), 0) : left;
        }
        return null;
    }

    /**
     * Spill routine for a pour with no acceptor. In {@code safe} mode nothing is lost; otherwise
     * up to {@code quanta} of the first stack is discarded (the old mod's behaviour).
     */
    @Nullable
    public static MaterialStack spill(@Nullable BlockHitResult hit, boolean safe,
                                      List<MaterialStack> stacks, int quanta) {
        if (safe || stacks.isEmpty()) return null;
        MaterialStack top = stacks.get(0);
        MaterialStack lost = new MaterialStack(top.material(), Math.min(top.amount(), quanta));
        top.setAmount(top.amount() - lost.amount());
        stacks.removeIf(MaterialStack::isEmpty);
        return lost;
    }

    /** Drops empty stacks from a list (mutating). */
    public static void clean(List<MaterialStack> stacks) {
        Iterator<MaterialStack> it = stacks.iterator();
        while (it.hasNext()) {
            if (it.next().isEmpty()) it.remove();
        }
    }

    /** Finds an existing stack of the material, or null. */
    @Nullable
    public static MaterialStack find(List<MaterialStack> stacks, net.minecraft.resources.ResourceLocation material) {
        for (MaterialStack stack : stacks) {
            if (stack.matches(material)) return stack;
        }
        return null;
    }

    /** Adds to an existing stack or appends a copy. */
    public static void add(List<MaterialStack> stacks, MaterialStack toAdd) {
        MaterialStack existing = find(stacks, toAdd.material());
        if (existing != null) {
            existing.setAmount(existing.amount() + toAdd.amount());
        } else {
            stacks.add(toAdd.copy());
        }
    }

    /** Sum of all amounts. */
    public static int total(List<MaterialStack> stacks) {
        int total = 0;
        for (MaterialStack stack : stacks) total += stack.amount();
        return total;
    }

    /** Deep copy of a stack list (for writing into NBT). */
    public static List<MaterialStack> copy(List<MaterialStack> stacks) {
        List<MaterialStack> out = new ArrayList<>(stacks.size());
        for (MaterialStack stack : stacks) out.add(stack.copy());
        return out;
    }
}
