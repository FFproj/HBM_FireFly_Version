package com.fireflytech.core.api.fluid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * A single-tank {@link HbmFluidStorage} in native Forge fluid units (mB).
 *
 * <p>The tank may be <em>typed</em> (a fixed {@link Fluid}, like the water pump/tank in P2) or
 * generic ({@code fixedType == null}); a generic tank adopts the fluid of its first fill and never
 * mixes. <strong>When a generic tank becomes empty its type is released</strong>, so an emptied
 * storage tank can accept a different fluid without a manual reset; typed tanks keep their fluid.
 * The Forge {@link IFluidHandler} view is what other mods' pipes interact with; the HBM
 * fluid net additionally uses {@link #getTier()} for its per-tick throughput.
 */
public class HbmFluidTank implements HbmFluidStorage, InternalFluidHandler {

    /** Which directions the external (capability/net) side may use. */
    public enum Mode {
        /** Only external fill (a pure sink, like a storage tank in input mode). */
        INPUT,
        /** Only external drain (a pure source, like the pump's tank). */
        OUTPUT,
        /** Both — the default buffer. */
        BOTH;

        /** Port role this tank mode implies for every port of the machine (分析/215 S2). */
        public FluidPortRole asPortRole() {
            return switch (this) {
                case INPUT -> FluidPortRole.INPUT;
                case OUTPUT -> FluidPortRole.OUTPUT;
                case BOTH -> FluidPortRole.BOTH;
            };
        }
    }

    private final int capacity;
    private final int tier;
    @Nullable
    private final Fluid fixedType;
    private final Mode mode;
    private FluidPriority priority;

    @Nullable
    private Fluid fluid;
    private int amount;
    /** Old HBM pressure 0..5; pressure is an independent storage dimension, not tied to amount. */
    private int pressure;

    /** Generic tank (accepts the first fluid it receives). */
    public HbmFluidTank(int capacity, int tier) {
        this(null, capacity, tier, Mode.BOTH);
    }

    /** Typed tank: only {@code fixedType} may be stored. */
    public HbmFluidTank(@Nullable Fluid fixedType, int capacity, int tier) {
        this(fixedType, capacity, tier, Mode.BOTH);
    }

    public HbmFluidTank(@Nullable Fluid fixedType, int capacity, int tier, Mode mode) {
        this(fixedType, capacity, tier, mode, FluidPriority.NORMAL);
    }

    public HbmFluidTank(@Nullable Fluid fixedType, int capacity, int tier, Mode mode,
                        FluidPriority priority) {
        this.fixedType = fixedType == null ? null : FluidIds.canonical(fixedType);
        this.capacity = Math.max(0, capacity);
        this.tier = FluidTier.clamp(tier);
        this.mode = mode;
        this.priority = priority == null ? FluidPriority.NORMAL : priority;
    }

    public Mode getMode() {
        return mode;
    }

    @Override
    public int getPressure() {
        return pressure;
    }

    /**
     * Old {@code FluidTank.withPressure}: changing pressure clears the contents so a tank never
     * silently reinterprets low-pressure fluid as high-pressure fluid.
     */
    public void setPressure(int pressure) {
        int clamped = Math.max(0, Math.min(5, pressure));
        if (clamped != this.pressure) {
            this.pressure = clamped;
            this.amount = 0;
        }
    }

    public HbmFluidTank withPressure(int pressure) {
        setPressure(pressure);
        return this;
    }

    @Override
    public boolean acceptsPressure(int pressure) {
        return this.pressure == pressure;
    }

    // --- state ---

    /** The displayed fluid (the selected type even when empty, otherwise the fixed type). */
    @Nullable
    public Fluid getFluid() {
        return fluid != null ? fluid : fixedType;
    }

    public int getAmount() {
        return amount;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isEmpty() {
        return amount <= 0;
    }

    public boolean isFull() {
        return amount >= capacity;
    }

    /** Fill ratio in [0,1] for GUIs. */
    public double fillRatio() {
        return capacity <= 0 ? 0.0 : (double) amount / (double) capacity;
    }

    public FluidStack getFluidStack() {
        Fluid displayed = getFluid();
        return displayed == null || amount <= 0 ? FluidStack.EMPTY : new FluidStack(displayed, amount);
    }

    /** Internal direct set (pump production, commands). Clamps to capacity. */
    public void setAmount(int amount) {
        this.amount = Math.max(0, Math.min(capacity, amount));
        releaseTypeWhenEmpty();
    }

    /** An emptied generic tank unbinds its fluid; typed tanks keep theirs. */
    private void releaseTypeWhenEmpty() {
        if (amount <= 0 && fixedType == null) fluid = null;
    }

    /** Directly sets the stored fluid type (does not change the amount). */
    public void setFluid(@Nullable Fluid fluid) {
        Fluid canonical = fluid == null ? null : FluidIds.canonical(fluid);
        // Fluids.EMPTY is what a defaulted registry returns for an unknown id. Storing it would
        // lock a generic tank to "empty" and reject every real fluid, so treat it as unset.
        if (canonical == Fluids.EMPTY) canonical = null;
        if (fixedType != null && canonical != fixedType) return;
        this.fluid = canonical;
    }

    /**
     * Internal production (the water pump), bypassing {@link Mode#OUTPUT}. Uses the stored or fixed
     * fluid type; returns the mB accepted.
     */
    public int addInternal(int mb) {
        if (mb <= 0) return 0;
        Fluid target = fluid != null ? fluid : fixedType;
        if (target == null) return 0;
        int accepted = Math.min(mb, capacity - amount);
        if (accepted <= 0) return 0;
        fluid = target;
        amount += accepted;
        return accepted;
    }

    @Override
    public int getTier() {
        return tier;
    }

    @Override
    public FluidPriority getPriority() {
        return priority;
    }

    /** Config hook for a future UI; settlement reads the value once per tick. */
    public void setPriority(FluidPriority priority) {
        this.priority = priority == null ? FluidPriority.NORMAL : priority;
    }

    /** Cycles LOWEST..HIGHEST (configurator item until the priority UI lands). */
    public FluidPriority cyclePriority() {
        priority = FluidPriority.values()[
            (priority.ordinal() + 1) % FluidPriority.values().length];
        return priority;
    }

    // --- IFluidHandler (Forge interop) ---

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return getFluidStack();
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        if (stack.isEmpty()) return false;
        Fluid incoming = FluidIds.canonical(stack.getFluid());
        if (fixedType != null && incoming != fixedType) return false;
        return fluid == null || incoming == fluid;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        // Forge/foreign containers see pressure 0 only. The HBM fluid net uses fillInternal.
        if (pressure != 0) return 0;
        return fillInternal(resource, action);
    }

    /** Internal fill used by the HBM fluid net; ignores the external pressure-0 gate. */
    public int fillInternal(FluidStack resource, FluidAction action) {
        if (mode == Mode.OUTPUT) return 0;
        if (resource.isEmpty()) return 0;
        Fluid incoming = FluidIds.canonical(resource.getFluid());
        if (fixedType != null && incoming != fixedType) return 0;
        if (fluid != null && incoming != fluid) return 0;
        int accepted = Math.min(resource.getAmount(), capacity - amount);
        if (accepted <= 0) return 0;
        if (action.execute()) {
            fluid = incoming;
            amount += accepted;
        }
        return accepted;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (pressure != 0) return FluidStack.EMPTY;
        return drainInternal(resource, action);
    }

    /** Internal drain used by the HBM fluid net; ignores the external pressure-0 gate. */
    public FluidStack drainInternal(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || amount <= 0 || fluid == null
            || FluidIds.canonical(resource.getFluid()) != fluid) {
            return FluidStack.EMPTY;
        }
        return drainInternal(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (pressure != 0) return FluidStack.EMPTY;
        return drainInternal(maxDrain, action);
    }

    /** Internal drain used by the HBM fluid net; ignores the external pressure-0 gate. */
    public FluidStack drainInternal(int maxDrain, FluidAction action) {
        if (mode == Mode.INPUT) return FluidStack.EMPTY;
        if (maxDrain <= 0 || amount <= 0 || fluid == null) return FluidStack.EMPTY;
        int drained = Math.min(maxDrain, amount);
        FluidStack out = new FluidStack(fluid, drained);
        if (action.execute()) {
            amount -= drained;
            releaseTypeWhenEmpty();
        }
        return out;
    }

    /**
     * Manual recovery drain used by a player's empty bucket/container. Unlike {@link #drain} it
     * ignores an INPUT-only port role and the pressure-0 gate, so fluid put into a machine tank
     * can always be taken out by hand. Pipes and the fluid net keep using the mode-aware path.
     */
    public FluidStack drainManual(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || amount <= 0 || fluid == null
            || FluidIds.canonical(resource.getFluid()) != fluid) {
            return FluidStack.EMPTY;
        }
        return drainManual(resource.getAmount(), action);
    }

    /** Manual recovery drain (see {@link #drainManual(FluidStack, FluidAction)}). */
    public FluidStack drainManual(int maxDrain, FluidAction action) {
        if (maxDrain <= 0 || amount <= 0 || fluid == null) return FluidStack.EMPTY;
        int drained = Math.min(maxDrain, amount);
        FluidStack out = new FluidStack(fluid, drained);
        if (action.execute()) {
            amount -= drained;
            releaseTypeWhenEmpty();
        }
        return out;
    }

    // --- NBT ---

    public void writeTo(CompoundTag tag, String key) {
        // Explicitly typed empty tanks (behaviour defaults, identifier) keep their type across loads.
        if (fluid != null) {
            tag.putString(key + "_type", FluidIds.nameOf(fluid));
        }
        tag.putShort(key + "_p", (short) pressure);
        if (amount > 0 && fluid != null) {
            tag.put(key, getFluidStack().writeToNBT(new CompoundTag()));
        }
    }

    public void readFrom(CompoundTag tag, String key) {
        pressure = tag.contains(key + "_p") ? Math.max(0, Math.min(5, tag.getShort(key + "_p"))) : 0;
        if (tag.contains(key + "_type")) {
            Fluid stored = FluidIds.byName(tag.getString(key + "_type"));
            // Older builds persisted "minecraft:empty" when a behaviour defaulted to an unknown
            // fluid id; load it as unset so the machine can recover instead of staying locked.
            this.fluid = stored == null || stored == Fluids.EMPTY ? null : FluidIds.canonical(stored);
        }
        if (tag.contains(key)) {
            FluidStack stack = FluidStack.loadFluidStackFromNBT(tag.getCompound(key));
            if (stack != null && !stack.isEmpty()) {
                this.fluid = FluidIds.canonical(stack.getFluid());
                this.amount = Math.min(capacity, stack.getAmount());
                return;
            }
        }
        this.amount = 0;
    }
}
