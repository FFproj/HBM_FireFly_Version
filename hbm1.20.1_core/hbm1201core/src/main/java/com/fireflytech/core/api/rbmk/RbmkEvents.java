package com.fireflytech.core.api.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.BusBuilder;

/**
 * RBMK-specific event bus. Kept separate from {@code MinecraftForge.EVENT_BUS} so addons can
 * subscribe without filtering every Forge event; post/listen with {@link #BUS}.
 *
 * <pre>{@code
 * RbmkEvents.BUS.addListener(RbmkEvents.PreTick.class, event -> {
 *     if (event.view().totalHeat() > 10_000) event.setCanceled(true);
 * });
 * }</pre>
 */
public final class RbmkEvents {

    /** Dedicated bus; not a Forge mod bus, listeners may register at any time. */
    public static final IEventBus BUS = BusBuilder.builder().build();

    private RbmkEvents() {}

    /** Base class for both tick events. */
    public static class ReactorTick extends Event {

        private final RbmkReactorView view;
        private final RbmkTickContext context;

        public ReactorTick(RbmkReactorView view, RbmkTickContext context) {
            this.view = view;
            this.context = context;
        }

        public RbmkReactorView view() {
            return view;
        }

        public RbmkTickContext context() {
            return context;
        }
    }

    /** Fired before columns tick; cancelling skips the entire reactor tick. */
    @Cancelable
    public static final class PreTick extends ReactorTick {
        public PreTick(RbmkReactorView view, RbmkTickContext context) {
            super(view, context);
        }
    }

    /** Fired after columns, heat sinks and instruments have run. */
    public static final class PostTick extends ReactorTick {
        public PostTick(RbmkReactorView view, RbmkTickContext context) {
            super(view, context);
        }
    }

    /** Fired when a column is registered, replaced or removed. */
    public static final class ColumnChanged extends Event {

        public enum Change { ADDED, REMOVED, REPLACED }

        private final BlockPos pos;
        private final RbmkColumnKind oldKind;
        private final RbmkColumnKind newKind;
        private final Change change;

        public ColumnChanged(BlockPos pos, RbmkColumnKind oldKind, RbmkColumnKind newKind,
                             Change change) {
            this.pos = pos;
            this.oldKind = oldKind;
            this.newKind = newKind;
            this.change = change;
        }

        public BlockPos pos() {
            return pos;
        }

        public RbmkColumnKind oldKind() {
            return oldKind;
        }

        public RbmkColumnKind newKind() {
            return newKind;
        }

        public Change change() {
            return change;
        }
    }

    /** Fired before a meltdown; cancelling prevents the meltdown entirely. */
    @Cancelable
    public static final class Meltdown extends Event {

        private final RbmkReactorView view;
        private final RbmkMeltdownCause cause;

        public Meltdown(RbmkReactorView view, RbmkMeltdownCause cause) {
            this.view = view;
            this.cause = cause;
        }

        public RbmkReactorView view() {
            return view;
        }

        public RbmkMeltdownCause cause() {
            return cause;
        }
    }

    /**
     * Fired after the meltdown was accepted, the reactor status changed and every column's
     * {@code onMeltdown} hook ran. Content uses this to spawn the explosion/debris/radiation;
     * it cannot be cancelled.
     */
    public static final class MeltdownApplied extends Event {

        private final RbmkReactorView view;
        private final RbmkMeltdownCause cause;

        public MeltdownApplied(RbmkReactorView view, RbmkMeltdownCause cause) {
            this.view = view;
            this.cause = cause;
        }

        public RbmkReactorView view() {
            return view;
        }

        public RbmkMeltdownCause cause() {
            return cause;
        }
    }
}
