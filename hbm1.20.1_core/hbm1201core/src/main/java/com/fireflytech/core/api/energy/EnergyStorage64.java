package com.fireflytech.core.api.energy;

/**
 * Long-backed FE storage: internal state is {@code long} so nuclear-scale energy (which exceeds
 * FE's int cap of {@link Integer#MAX_VALUE}, 2.147G) cannot overflow internally. The Forge
 * {@link net.minecraftforge.energy.IEnergyStorage} methods clamp to {@code Integer.MAX_VALUE} at
 * the FE boundary — cross-mod FE interop still sees int FE, but a single storage can hold far more.
 *
 * <p>The int FE view is what {@link EnergyNet} settles on for now; a storage whose capacity
 * exceeds 2.147G will not drain fully through the int settle path until the net moves to 64-bit
 * settlement (see {@link EnergyNet}'s known-simplification note).
 */
public class EnergyStorage64 implements HbmEnergyStorage {

    protected long energy;
    protected final long capacity;
    protected final long maxReceive;
    protected final long maxExtract;
    /** Receiver priority; set via {@link #priority(EnergyPriority)}. */
    protected EnergyPriority priority = EnergyPriority.NORMAL;

    /** External-network access gates (battery input/output/none modes). */
    private boolean externalReceive = true;
    private boolean externalExtract = true;

    public EnergyStorage64(long capacity, long maxReceive, long maxExtract) {
        this(capacity, maxReceive, maxExtract, 0);
    }

    public EnergyStorage64(long capacity, long maxReceive, long maxExtract, long energy) {
        this.capacity = capacity;
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
        this.energy = Math.max(0, Math.min(capacity, energy));
    }

    // --- internal 64-bit API (use for nuclear-scale storage) ---

    public long getEnergyStoredLong() {
        return energy;
    }

    public long getMaxEnergyStoredLong() {
        return capacity;
    }

    public long receiveEnergyLong(long amount, boolean simulate) {
        if (!canReceive() || amount <= 0) return 0;
        long received = Math.min(capacity - energy, Math.min(maxReceive, amount));
        if (!simulate) energy += received;
        return received;
    }

    public long extractEnergyLong(long amount, boolean simulate) {
        if (!canExtract() || amount <= 0) return 0;
        long extracted = Math.min(energy, Math.min(maxExtract, amount));
        if (!simulate) energy -= extracted;
        return extracted;
    }

    /**
     * Internal generation hook (e.g. a generator behavior filling its source buffer). Bypasses the
     * {@code maxReceive} limit but still clamps to capacity. Returns the accepted amount.
     */
    public long addEnergyInternal(long amount) {
        if (amount <= 0) return 0;
        long accepted = Math.min(capacity - energy, amount);
        if (accepted > 0) energy += accepted;
        return accepted;
    }

    /**
     * Internal consumption hook (a machine paying its own processing cost). Bypasses the
     * {@code maxExtract} limit but never goes below zero. Returns the consumed amount.
     *
     * <p>{@code maxExtract} is the <em>external</em> drain limit. Consumers are created with
     * {@code maxExtract = 0} so cables cannot drain their buffer; a behaviour paying FE must use
     * this method (via {@code MachineHost#extractEnergyLong}), not the Forge-facing one.
     */
    public long consumeEnergyInternal(long amount) {
        if (amount <= 0) return 0;
        long consumed = Math.min(energy, amount);
        if (consumed > 0) energy -= consumed;
        return consumed;
    }

    // --- Forge FE (int) boundary, clamped ---

    @Override
    public int getEnergyStored() {
        return (int) Math.min(energy, Integer.MAX_VALUE);
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) Math.min(capacity, Integer.MAX_VALUE);
    }

    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        return (int) receiveEnergyLong(amount, simulate);
    }

    @Override
    public int extractEnergy(int amount, boolean simulate) {
        return (int) extractEnergyLong(amount, simulate);
    }

    @Override
    public boolean canReceive() {
        return externalReceive && maxReceive > 0;
    }

    @Override
    public boolean canExtract() {
        return externalExtract && maxExtract > 0;
    }

    /**
     * Gate the external energy-net access without touching the buffer. Batteries use this for
     * their input/buffer/output/none modes; internal processing still uses the consume/receive
     * helpers above.
     */
    public void setExternalAccess(boolean receive, boolean extract) {
        this.externalReceive = receive;
        this.externalExtract = extract;
    }

    // --- net scheduling ---

    /** Fluent priority setter (receiver priority). */
    public EnergyStorage64 priority(EnergyPriority priority) {
        this.priority = priority;
        return this;
    }

    @Override
    public EnergyPriority getPriority() {
        return priority;
    }

    @Override
    public long getProviderSpeedLong() {
        return maxExtract;
    }

    @Override
    public long getReceiverSpeedLong() {
        return maxReceive;
    }
}
