package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.block.SixWayMachineBlock;

import java.util.List;

/**
 * Industrial fan, ported from {@code MachineFan.TileEntityFan}. Redstone-powered, blows every entity
 * in a 10-block cone along its facing direction (stops at the first solid block). The old settings
 * were toggled with the screwdriver/hand-drill/defuser tools; this port uses sneak + empty hand to
 * flip {@code suck} and keeps {@code falloff} on (documented in CMD-300).
 *
 * <p>Old {@code IBlowable} blocks (fire, etc.) are not implemented yet; only the entity push is
 * ported. The blade spin lives in {@code FanBladesController} and is driven by {@code working}.
 */
public final class FanBehavior
    implements MachineBehavior, MachineRenderStateSource, StatusLineProvider {

    public static final String MACHINE = "fan";

    /** Old {@code range}. */
    private static final int RANGE = 10;
    /** Old per-tick acceleration before falloff. */
    private static final double PUSH = 0.1D;

    private boolean falloff = true;
    private boolean suck = false;
    private boolean powered;

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(SixWayMachineBlock.FACING)) return;
        Direction facing = state.getValue(SixWayMachineBlock.FACING);

        powered = level.hasNeighborSignal(pos);
        if (!powered) return;

        int effective = RANGE;
        for (int i = 1; i <= RANGE; i++) {
            BlockPos next = pos.relative(facing, i);
            if (!level.isLoaded(next)) {
                effective = i - 1;
                break;
            }
            if (level.getBlockState(next).isSolidRender(level, next)) {
                effective = i - 1;
                break;
            }
        }
        if (effective <= 0) return;

        double centerX = pos.getX() + 0.5D;
        double centerY = pos.getY() + 0.5D;
        double centerZ = pos.getZ() + 0.5D;
        double endX = facing.getStepX() * effective;
        double endY = facing.getStepY() * effective;
        double endZ = facing.getStepZ() * effective;
        AABB box = new AABB(
            centerX + Math.min(endX, 0.0D), centerY + Math.min(endY, 0.0D),
            centerZ + Math.min(endZ, 0.0D),
            centerX + Math.max(endX, 0.0D), centerY + Math.max(endY, 0.0D),
            centerZ + Math.max(endZ, 0.0D)).inflate(0.5D);

        for (Entity entity : level.getEntitiesOfClass(Entity.class, box)) {
            double coefficient = PUSH;
            if (falloff) {
                double distance = Math.sqrt(entity.distanceToSqr(centerX, centerY, centerZ));
                coefficient *= 1.5D * (1.0D - distance / RANGE / 2.0D);
            }
            if (suck) coefficient *= -1.0D;
            entity.push(facing.getStepX() * coefficient, facing.getStepY() * coefficient,
                facing.getStepZ() * coefficient);
        }
    }

    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        if (!player.isShiftKeyDown() || !player.getItemInHand(hand).isEmpty()) return false;
        return toggleSuck(be, player);
    }

    /** Stage-1 tool entry point: the old screwdriver/hand-drill toggle. */
    @Override
    public boolean onToolUse(MachineHost be, Player player, InteractionHand hand,
                             com.fireflytech.core.api.machine.MachineToolType tool, Direction side) {
        if (tool != com.fireflytech.core.api.machine.MachineToolType.SCREWDRIVER
            && tool != com.fireflytech.core.api.machine.MachineToolType.HAND_DRILL) return false;
        return toggleSuck(be, player);
    }

    private boolean toggleSuck(MachineHost be, Player player) {
        suck = !suck;
        be.setChanged();
        player.displayClientMessage(Component.translatable(suck
            ? "status.hbm1201machine.fan.suck_on"
            : "status.hbm1201machine.fan.suck_off"), true);
        return true;
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.putBoolean("falloff", falloff);
        tag.putBoolean("suck", suck);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        falloff = !tag.contains("falloff") || tag.getBoolean("falloff");
        suck = tag.getBoolean("suck");
    }

    @Override
    public boolean renderWorking() {
        return powered;
    }

    @Override
    public int renderProgress() {
        return 0;
    }

    @Override
    public int renderDuration() {
        return 0;
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable(powered
            ? (suck ? "status.hbm1201machine.fan.sucking" : "status.hbm1201machine.fan.blowing")
            : "status.hbm1201machine.fan.idle").getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(powered ? MachineStatus.WORKING : MachineStatus.IDLE,
            Component.translatable(powered
                ? (suck ? "status.hbm1201machine.fan.sucking" : "status.hbm1201machine.fan.blowing")
                : "status.hbm1201machine.fan.idle"));
    }
}
