package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.material.CrucibleUtil;
import com.fireflytech.core.api.material.MaterialStack;
import org.ffp.hbm1201resource.common.item.MaterialItemLookup;
import org.ffp.hbm1201resource.common.item.ScrapItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Foundry outlet (old {@code TileEntityFoundryOutlet}): no buffer, passes molten material from
 * its back face straight down into an acceptor below (4 blocks). Redstone and material filters
 * are configurable; sneak + empty hand toggles the redstone-invert, sneak + fluid identifier sets
 * the filter.
 */
public class FoundryOutletBehavior extends FoundryBaseBehavior {

    public static final String MACHINE = "foundry_outlet";

    @Nullable
    protected ResourceLocation filter;
    protected boolean invertFilter;
    protected boolean invertRedstone;
    protected double range = 4.0D;
    /** Cached for {@link #renderAux()} (the render source has no host argument). */
    protected boolean closed;

    @Override
    protected void flowTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null) return;
        closed = isClosed(level, be.getBlockPos());
    }

    @Override
    public int capacity() {
        return 0;
    }

    protected boolean isClosed(Level level, BlockPos pos) {
        return invertRedstone ^ level.hasNeighborSignal(pos);
    }

    @Override
    public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY,
                                        double hitZ, Direction side, MaterialStack stack) {
        return false;
    }

    @Override
    public MaterialStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ,
                              Direction side, MaterialStack stack) {
        return stack;
    }

    @Override
    public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        // Old filter rule: reject when (material != filter) XOR invertFilter.
        if (filter != null) {
            boolean mismatch = !filter.equals(stack.material());
            if (mismatch ^ invertFilter) return false;
        }
        if (isClosed(level, pos)) return false;

        Direction facing = facing(level, pos);
        if (facing == null || side != facing.getOpposite()) return false;

        CrucibleUtil.PourTarget target = findTarget(level, pos);
        if (target.acceptor() == null || target.hit() == null) return false;
        net.minecraft.world.phys.BlockHitResult hit = target.hit();
        return target.acceptor().canAcceptPartialPour(level, hit.getBlockPos(),
            hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, Direction.UP, stack);
    }

    @Override
    public MaterialStack flow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        CrucibleUtil.PourTarget target = findTarget(level, pos);
        if (target.acceptor() == null || target.hit() == null) return stack;
        net.minecraft.world.phys.BlockHitResult hit = target.hit();
        MaterialStack left = target.acceptor().pour(level, hit.getBlockPos(),
            hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, Direction.UP, stack);
        if ((left == null ? 0 : left.amount()) < stack.amount()) {
            spawnStream(level, pos, hit.getLocation());
        }
        return left;
    }

    /**
     * Cheap visual for the missing old {@code ParticleFoundry} stream: a vertical line of lava
     * particles from the mouth to the landing point. The proper coloured quad stream needs a
     * parameterised particle type and is still pending (分析/284 §2.4).
     */
    protected void spawnStream(Level level, BlockPos pos, Vec3 target) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        double x = pos.getX() + 0.5D;
        double y0 = pos.getY() + 0.375D;
        double z = pos.getZ() + 0.5D;
        double fall = Math.max(0.0D, y0 - target.y);
        int steps = Math.max(1, (int) Math.ceil(fall * 4.0D));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0.0D : i / (double) steps;
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA,
                x, y0 - fall * t, z, 1, 0.02D, 0.0D, 0.02D, 0.0D);
        }
    }

    protected CrucibleUtil.PourTarget findTarget(Level level, BlockPos pos) {
        Vec3 start = new Vec3(pos.getX() + 0.5, pos.getY() - 0.125, pos.getZ() + 0.5);
        Vec3 end = new Vec3(start.x, start.y - range, start.z);
        net.minecraft.world.phys.BlockHitResult hit = level.clip(
            new net.minecraft.world.level.ClipContext(start, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, null));
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return new CrucibleUtil.PourTarget(null, null);
        }
        return new CrucibleUtil.PourTarget(CrucibleUtil.acceptorAt(level, hit.getBlockPos()), hit);
    }

    @Nullable
    static Direction facing(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return null;
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    // ---------------- player interaction (old FoundryOutlet.onBlockActivated) -----------------

    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return false;
        ItemStack held = player.getItemInHand(hand);

        // Sneak + empty hand clears the filter and the inverted-filter flag (old screwdriver);
        // sneak + scrap toggles the inverted-filter flag (old hand drill).
        if (player.isShiftKeyDown()) {
            if (held.isEmpty()) {
                return clearFilter(be, player);
            }
            if (held.getItem() instanceof ScrapItem) {
                return toggleInvert(be, player);
            }
            return false;
        }

        if (held.getItem() instanceof ScrapItem scrap) {
            MaterialStack contents = ScrapItem.contents(held);
            if (contents != null) {
                filter = contents.material();
                be.setChanged();
                player.displayClientMessage(Component.translatable(
                    "message.hbm1201machine.foundry.filter_set",
                    MaterialItemLookup.display(contents.material()).getString()), true);
                return true;
            }
        }

        // Anything else toggles the redstone behaviour (old default branch).
        invertRedstone = !invertRedstone;
        be.setChanged();
        player.displayClientMessage(Component.translatable(
            "message.hbm1201machine.foundry.redstone_inverted",
            invertRedstone ? "on" : "off"), true);
        return true;
    }

    /** Stage-1 tool entry point: screwdriver clears, hand drill inverts the filter (old paths). */
    @Override
    public boolean onToolUse(MachineHost be, Player player, InteractionHand hand,
                             com.fireflytech.core.api.machine.MachineToolType tool, Direction side) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return false;
        return switch (tool) {
            case SCREWDRIVER -> clearFilter(be, player);
            case HAND_DRILL -> toggleInvert(be, player);
            case WRENCH -> false;
        };
    }

    private boolean clearFilter(MachineHost be, Player player) {
        if (filter == null && !invertFilter) return false;
        filter = null;
        invertFilter = false;
        be.setChanged();
        player.displayClientMessage(
            Component.translatable("message.hbm1201machine.foundry.filter_cleared"), true);
        return true;
    }

    private boolean toggleInvert(MachineHost be, Player player) {
        invertFilter = !invertFilter;
        be.setChanged();
        player.displayClientMessage(Component.translatable(
            "message.hbm1201machine.foundry.filter_inverted",
            invertFilter ? "on" : "off"), true);
        return true;
    }

    // ---------------- render state (filter/lock plates, 分析/284 P1) --------------------------

    @Override
    public int[] renderAux() {
        return new int[]{
            filter != null ? 1 : 0,
            closed ? 1 : 0,
            invertFilter ? 1 : 0,
            invertRedstone ? 1 : 0,
        };
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        List<String> lines = new ArrayList<>(3);
        lines.add("§7Filter: §f" + (filter == null
            ? "any" : MaterialItemLookup.display(filter).getString() + (invertFilter ? " (inverted)" : "")));
        lines.add("§7Redstone: §f" + (invertRedstone ? "closed by default" : "open by default"));
        lines.add("§7State: §f" + (closed ? "closed" : "open"));
        return lines;
    }

    public void setFilter(@Nullable ResourceLocation filter) {
        this.filter = filter;
    }

    public void toggleInvertFilter() {
        this.invertFilter = !this.invertFilter;
    }

    public void toggleInvertRedstone() {
        this.invertRedstone = !this.invertRedstone;
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        if (filter != null) tag.putString("filter", filter.toString());
        tag.putBoolean("invertFilter", invertFilter);
        tag.putBoolean("invertRedstone", invertRedstone);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        super.load(tag, be);
        filter = tag.contains("filter") ? ResourceLocation.tryParse(tag.getString("filter")) : null;
        invertFilter = tag.getBoolean("invertFilter");
        invertRedstone = tag.getBoolean("invertRedstone");
    }
}
