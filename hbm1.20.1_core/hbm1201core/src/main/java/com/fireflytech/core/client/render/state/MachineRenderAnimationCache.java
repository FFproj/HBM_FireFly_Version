package com.fireflytech.core.client.render.state;

import net.minecraft.core.BlockPos;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-only per-(machine, group) animation clocks. The state packet is low-frequency; this cache
 * advances continuous rotation and door/lid interpolation every frame so the BER does not snap.
 */
public final class MachineRenderAnimationCache {

    private record Key(BlockPos pos, String group) {}

    private static final class State {
        float angle;
        float lid;
        double lastTime;

        State(float angle, float lid, double lastTime) {
            this.angle = angle;
            this.lid = lid;
            this.lastTime = lastTime;
        }
    }

    private static final Map<Key, State> STATES = new ConcurrentHashMap<>();

    private MachineRenderAnimationCache() {}

    /** Continuous rotation in degrees; stops at the current angle when not working. */
    public static float continuousAngle(BlockPos pos, String group, double time, float speed,
                                        boolean working, float phase) {
        Key key = new Key(pos.immutable(), group);
        State state = STATES.computeIfAbsent(key, k -> new State(phase, 0.0F, time));
        double delta = time - state.lastTime;
        if (delta < 0.0D) {
            // Render time can move backwards by a fraction at a tick boundary because gameTime and
            // partialTick are sampled separately. Do not reset the angle: a reset here is visible
            // as the piston snapping back at the far end of its stroke.
            state.lastTime = time;
            return state.angle;
        }
        if (working) {
            state.angle += (float) (delta * 6.0D * speed);
        }
        state.lastTime = time;
        return state.angle;
    }

    /** Phase in radians for a sinusoidal translation; freezes when not working. */
    public static float oscillationPhase(BlockPos pos, String group, double time, float speed,
                                         boolean working, float phaseDegrees) {
        Key key = new Key(pos.immutable(), group + "#osc");
        float initial = (float) Math.toRadians(phaseDegrees);
        State state = STATES.computeIfAbsent(key, k -> new State(initial, 0.0F, time));
        double delta = time - state.lastTime;
        if (delta < 0.0D) {
            // Same tick-boundary caveat as continuousAngle: never reset the oscillation phase.
            state.lastTime = time;
            return state.angle;
        }
        if (working) {
            state.angle += (float) (delta * speed);
        }
        state.lastTime = time;
        return state.angle;
    }

    /** Interpolate a door lid toward the last received target (0..1) at the default rate. */
    public static float doorLid(BlockPos pos, String group, double time, float target) {
        return doorLid(pos, group, time, target, 0.12F);
    }

    /**
     * @param rate lid units per tick; lower is slower. The oven door uses 0.06 (about 17 ticks)
     *             because its sliding panel looks too fast at the firebox rate.
     */
    public static float doorLid(BlockPos pos, String group, double time, float target, float rate) {
        Key key = new Key(pos.immutable(), group);
        State state = STATES.computeIfAbsent(key, k -> new State(0.0F, target, time));
        double delta = Math.max(0.0D, time - state.lastTime);
        state.lastTime = time;
        float maxStep = (float) (delta * Math.max(0.01F, rate));
        float difference = target - state.lid;
        state.lid += Math.max(-maxStep, Math.min(maxStep, difference));
        return state.lid;
    }

    public static void clear() {
        STATES.clear();
    }

    public static int size() {
        return STATES.size();
    }
}
