package com.fireflytech.core.common.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineGuiStateSource;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.util.StatusLines;

import java.util.List;

/**
 * Shared "consume energy → advance progress → produce" loop (分析/242 §1.2, 分析/241 §3.8).
 *
 * <p>Subclasses answer {@link #canProcess}, {@link #canOutput} and {@link #finishProcess}; the base
 * handles redstone pause, energy payment, progress, output blocking, status reporting, upgrade
 * multipliers and NBT (with a version tag). Recipe-specific durations are pushed through
 * {@link #setDuration(int)} while matching.
 */
public abstract class ProcessingMachineBehavior
    implements MachineBehavior, StatusLineProvider, MachineGuiStateSource {

    private static final int NBT_VERSION = 1;

    private int progress;
    /** Cached duration of the current recipe; 0 = use {@link #baseDuration(MachineHost)}. */
    private int duration;
    private MachineStatus status = MachineStatus.IDLE;

    // --- subclass contract ------------------------------------------------------------------

    /** Duration used when {@link #setDuration(int)} has not been called (no recipe / default). */
    protected abstract int baseDuration(MachineHost host);

    /** True when a recipe/input is available. */
    protected abstract boolean canProcess(MachineHost host);

    /** True when the product fits; false reports {@link MachineStatus#NO_OUTPUT_SPACE}. */
    protected boolean canOutput(MachineHost host) {
        return true;
    }

    /** Called once when progress reaches the duration; move inputs to outputs here. */
    protected abstract void finishProcess(MachineHost host);

    /** Base FE per tick, before upgrade multipliers. 0 = no energy cost. */
    protected double energyPerTick(MachineHost host) {
        return 0.0D;
    }

    /** Upgrade levels in this machine's slots; the default is none. */
    protected MachineUpgrades.Levels upgrades(MachineHost host) {
        return MachineUpgrades.Levels.NONE;
    }

    /** Status reported when {@link #canProcess} is false (e.g. NO_FLUID for fluid recipes). */
    protected MachineStatus missingInputStatus(MachineHost host) {
        return MachineStatus.NO_INPUT;
    }

    /** Redstone pause policy; subclasses may disable it. */
    protected boolean redstonePaused(MachineHost host) {
        Level level = host.getLevel();
        return level != null && level.hasNeighborSignal(host.getBlockPos());
    }

    /**
     * Whether losing power resets the current operation. The Kit default pauses (progress is
     * kept); several legacy first-party machines restart the operation instead.
     */
    protected boolean resetProgressOnNoEnergy(MachineHost host) {
        return false;
    }

    // --- state ------------------------------------------------------------------------------

    public int progress() {
        return progress;
    }

    public int duration() {
        return duration;
    }

    public MachineStatus status() {
        return status;
    }

    protected void setProgress(int value) {
        progress = Math.max(0, value);
    }

    protected void resetProgress() {
        progress = 0;
    }

    protected void setDuration(int ticks) {
        duration = Math.max(0, ticks);
    }

    protected int effectiveDuration(MachineHost host) {
        if (duration > 0) return duration;
        return host == null ? 1 : Math.max(1, baseDuration(host));
    }

    /** Ticks of progress per server tick after upgrades. */
    protected int workPerTick(MachineHost host) {
        return upgrades(host).workPerTick();
    }

    /** FE taken per tick after upgrades. */
    protected long energyCostPerTick(MachineHost host) {
        double base = energyPerTick(host);
        if (base <= 0.0D) return 0L;
        return Math.max(1L, Math.round(base * upgrades(host).energyMultiplier()));
    }

    // --- tick -------------------------------------------------------------------------------

    @Override
    public void serverTick(MachineHost host) {
        Level level = host.getLevel();
        if (level == null || level.isClientSide) return;

        if (redstonePaused(host)) {
            status = MachineStatus.PAUSED;
            host.setChanged();
            return;
        }
        if (!canProcess(host)) {
            status = missingInputStatus(host);
            progress = 0;
            host.setChanged();
            return;
        }
        if (!canOutput(host)) {
            status = MachineStatus.NO_OUTPUT_SPACE;
            progress = 0;
            host.setChanged();
            return;
        }
        long cost = energyCostPerTick(host);
        if (cost > 0 && host.getEnergyStoredLong() < cost) {
            status = MachineStatus.NO_ENERGY;
            if (resetProgressOnNoEnergy(host)) progress = 0;
            host.setChanged();
            return;
        }

        if (cost > 0) host.extractEnergyLong(cost);
        progress += workPerTick(host);
        status = MachineStatus.WORKING;
        if (progress >= effectiveDuration(host)) {
            progress = 0;
            finishProcess(host);
        }
        host.setChanged();
    }

    // --- status -----------------------------------------------------------------------------

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return MachineStatusLine.of(status);
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        int total = effectiveDuration(host);
        return List.of(
            StatusLines.progress("Progress", progress, total),
            "§7Status: §f" + status.name());
    }

    @Override
    public int guiProgress() {
        return progress;
    }

    @Override
    public int guiDuration(MachineHost host) {
        return effectiveDuration(host);
    }

    @Override
    public MachineStatusLine guiStatus(MachineHost host) {
        return statusLine(host);
    }

    // --- persistence ------------------------------------------------------------------------

    @Override
    public void save(CompoundTag tag, MachineHost host) {
        CompoundTag data = new CompoundTag();
        data.putInt("version", NBT_VERSION);
        data.putInt("progress", progress);
        data.putInt("duration", duration);
        data.putString("status", status.name());
        tag.put("processing", data);
    }

    @Override
    public void load(CompoundTag tag, MachineHost host) {
        if (!tag.contains("processing")) return;
        CompoundTag data = tag.getCompound("processing");
        progress = Math.max(0, data.getInt("progress"));
        duration = Math.max(0, data.getInt("duration"));
        status = parseStatus(data.getString("status"));
    }

    private static MachineStatus parseStatus(String raw) {
        try {
            return MachineStatus.valueOf(raw);
        } catch (IllegalArgumentException ignored) {
            return MachineStatus.IDLE;
        }
    }
}
