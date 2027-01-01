package org.ffp.hbm1201machine.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-port role/fluid overrides for a machine (分析/213, made public in 分析/215 S1).
 *
 * <p>An empty config means every port uses the machine's default split; only ports the player has
 * cycled or edited in the overview are stored here. Offsets are master-local {@link BlockPos},
 * which also makes the NBT portable between the old single-block machines and the multiblock
 * shells. The tag layout is the one 1.20.1 saves already use ({@code portSettings: {"x,y,z":
 * {role, fluid}}}), so 213 saves load unchanged.
 */
public final class FluidPortsConfig {

    /** NBT key of the whole override map inside the behaviour tag. */
    public static final String TAG = "portSettings";

    /** One configured port: which role it declares and which fluid it serves (null = untyped). */
    public record Setting(FluidPortRole role, @Nullable Fluid fluid) {

        public static final Setting BOTH = new Setting(FluidPortRole.BOTH, null);

        public Setting withRole(FluidPortRole newRole) {
            return new Setting(newRole, fluid);
        }
    }

    private final Map<BlockPos, Setting> settings = new HashMap<>();

    /** Stored override for {@code offset}, or null when the machine default applies. */
    @Nullable
    public Setting get(BlockPos offset) {
        return settings.get(offset);
    }

    /** Stored override for {@code offset}, else {@code fallback}. */
    public Setting setting(BlockPos offset, Setting fallback) {
        Setting setting = settings.get(offset);
        if (setting == null) return fallback;
        return setting;
    }

    public void set(BlockPos offset, FluidPortRole role, @Nullable Fluid fluid) {
        settings.put(offset.immutable(), new Setting(role, fluid));
    }

    public void clear(BlockPos offset) {
        settings.remove(offset);
    }

    public void clearAll() {
        settings.clear();
    }

    public boolean isEmpty() {
        return settings.isEmpty();
    }

    public int size() {
        return settings.size();
    }

    /** Read-only copy for status lines and diagnostics. */
    public Map<BlockPos, Setting> snapshot() {
        return Map.copyOf(settings);
    }

    /** Writes {@code portSettings} into the behaviour tag; an empty config writes nothing. */
    public void save(CompoundTag tag) {
        if (settings.isEmpty()) return;
        CompoundTag ports = new CompoundTag();
        for (Map.Entry<BlockPos, Setting> entry : settings.entrySet()) {
            CompoundTag setting = new CompoundTag();
            setting.putString("role", entry.getValue().role().name());
            Fluid fluid = entry.getValue().fluid();
            if (fluid != null) setting.putString("fluid", FluidIds.nameOf(fluid));
            BlockPos offset = entry.getKey();
            ports.put(offset.getX() + "," + offset.getY() + "," + offset.getZ(), setting);
        }
        tag.put(TAG, ports);
    }

    /** Replaces the whole config from the behaviour tag; missing/garbled entries fall back. */
    public void load(CompoundTag tag) {
        settings.clear();
        if (!tag.contains(TAG)) return;
        CompoundTag ports = tag.getCompound(TAG);
        for (String key : ports.getAllKeys()) {
            String[] xyz = key.split(",");
            if (xyz.length != 3) continue;
            try {
                BlockPos offset = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]),
                    Integer.parseInt(xyz[2]));
                CompoundTag setting = ports.getCompound(key);
                FluidPortRole role = FluidPortRole.valueOf(setting.getString("role"));
                Fluid fluid = null;
                if (setting.contains("fluid")) fluid = FluidIds.byName(setting.getString("fluid"));
                settings.put(offset, new Setting(role, fluid));
            } catch (RuntimeException ignored) {
                // Bad/legacy setting: leave the default split in place.
            }
        }
    }

    /** Cycle order used by the in-world configurator: BOTH → INPUT → OUTPUT → OFF → BOTH. */
    public static FluidPortRole next(FluidPortRole current) {
        return switch (current) {
            case BOTH -> FluidPortRole.INPUT;
            case INPUT -> FluidPortRole.OUTPUT;
            case OUTPUT -> FluidPortRole.UNSPECIFIED;
            case UNSPECIFIED -> FluidPortRole.BOTH;
        };
    }
}
