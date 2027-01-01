package com.fireflytech.core.api.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import com.fireflytech.core.api.fluid.FluidFilter;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Runtime per-face I/O overrides for one machine instance (分析/243 P2b).
 *
 * <p>Only faces the player has edited are stored; everything else falls back to the behaviour's
 * default (a barrel's global mode, a tank's per-face setting, ...). Keys are master-local
 * {@link BlockPos} offsets (single-block machines use {@link BlockPos#ZERO}) plus the world face.
 *
 * <p>NBT layout: {@code faceSettings: {"x,y,z|north": {fluid:"INPUT", item:"NONE"}}}. Existing
 * {@code portSettings} (offset-only) stays readable as the "all faces of that port" fallback.
 */
public final class MachineFaceConfig {

    /** NBT key inside the block entity tag. */
    public static final String TAG = "faceSettings";
    /** Per-face fluid filter + pressure range (分析/536 P2b). */
    public static final String RULES_TAG = "fluidFaceRules";

    public record Key(BlockPos offset, Direction face) {
        public Key {
            offset = offset.immutable();
        }
    }

    /**
     * Optional per-face fluid rules. {@code filter} restricts fills; {@code pressureMin/Max}
     * restrict which HBM pressure layers the face exposes. Either part may be absent
     * ({@code filter == null}, {@code pressureMin == -1}).
     */
    public record FluidRule(@Nullable FluidFilter filter, int pressureMin, int pressureMax) {
        public boolean hasFilter() {
            return filter != null && !filter.isEmpty();
        }

        public boolean hasPressure() {
            return pressureMin >= 0 && pressureMax >= 0;
        }

        public boolean isEmpty() {
            return !hasFilter() && !hasPressure();
        }
    }

    private final Map<Key, EnumMap<MachineCapability, MachineIoMode>> settings = new HashMap<>();
    private final Map<Key, FluidRule> fluidRules = new HashMap<>();
    /** Called after any mutation, so the block entity can invalidate cached capability views. */
    @Nullable
    private Runnable changeListener;

    /** Install a mutation callback (normally {@code AbstractMachineBlockEntity::refreshCapabilityViews}). */
    public void setChangeListener(@Nullable Runnable listener) {
        this.changeListener = listener;
    }

    private void changed() {
        if (changeListener != null) changeListener.run();
    }

    /** Stored override, or {@code null} when the behaviour default applies. */
    @Nullable
    public MachineIoMode mode(BlockPos offset, Direction face, MachineCapability capability) {
        EnumMap<MachineCapability, MachineIoMode> modes = settings.get(new Key(offset, face));
        return modes == null ? null : modes.get(capability);
    }

    public void set(BlockPos offset, Direction face, MachineCapability capability,
                    MachineIoMode mode) {
        if (mode == null) {
            clear(offset, face, capability);
            return;
        }
        settings.computeIfAbsent(new Key(offset, face),
            key -> new EnumMap<>(MachineCapability.class)).put(capability, mode);
        changed();
    }

    public void clear(BlockPos offset, Direction face, MachineCapability capability) {
        Key key = new Key(offset, face);
        EnumMap<MachineCapability, MachineIoMode> modes = settings.get(key);
        if (modes != null) {
            modes.remove(capability);
            if (modes.isEmpty()) settings.remove(key);
        }
        // Resetting the fluid capability also drops that face's fluid filter/pressure rule.
        if (capability == MachineCapability.FLUID) fluidRules.remove(key);
        changed();
    }

    public void clearAll() {
        settings.clear();
        fluidRules.clear();
        changed();
    }

    /** Drops every override of one cell (all six faces, all capabilities). */
    public void clearOffset(BlockPos offset) {
        settings.keySet().removeIf(key -> key.offset().equals(offset));
        fluidRules.keySet().removeIf(key -> key.offset().equals(offset));
        changed();
    }

    /** Drops the overrides of one capability on one cell (all six faces). */
    public void clearOffset(BlockPos offset, MachineCapability capability) {
        settings.entrySet().removeIf(entry -> {
            if (!entry.getKey().offset().equals(offset)) return false;
            entry.getValue().remove(capability);
            return entry.getValue().isEmpty();
        });
        if (capability == MachineCapability.FLUID) {
            fluidRules.keySet().removeIf(key -> key.offset().equals(offset));
        }
        changed();
    }

    // ---------------------------------------------------------------- per-face fluid rules

    /** Optional filter for fills through this exact face, or {@code null}. */
    @Nullable
    public FluidFilter fluidFilter(BlockPos offset, Direction face) {
        FluidRule rule = fluidRules.get(new Key(offset, face));
        return rule == null ? null : rule.filter();
    }

    public void setFluidFilter(BlockPos offset, Direction face, @Nullable FluidFilter filter) {
        Key key = new Key(offset, face);
        FluidRule old = fluidRules.get(key);
        int min = old == null ? -1 : old.pressureMin();
        int max = old == null ? -1 : old.pressureMax();
        setRule(key, new FluidRule(filter == null || filter.isEmpty() ? null : filter, min, max));
    }

    /** Pressure range for this face, or {@code null} when unset. */
    @Nullable
    public int[] pressureRange(BlockPos offset, Direction face) {
        FluidRule rule = fluidRules.get(new Key(offset, face));
        return rule == null || !rule.hasPressure()
            ? null : new int[] {rule.pressureMin(), rule.pressureMax()};
    }

    public void setPressureRange(BlockPos offset, Direction face, int min, int max) {
        Key key = new Key(offset, face);
        FluidRule old = fluidRules.get(key);
        FluidFilter filter = old == null ? null : old.filter();
        if (min < 0 || max < 0 || min > 5 || max > 5 || min > max) {
            setRule(key, new FluidRule(filter, -1, -1));
        } else {
            setRule(key, new FluidRule(filter, min, max));
        }
    }

    public void clearFluidRule(BlockPos offset, Direction face) {
        Key key = new Key(offset, face);
        fluidRules.remove(key);
        EnumMap<MachineCapability, MachineIoMode> modes = settings.get(key);
        if (modes != null && modes.isEmpty()) settings.remove(key);
        changed();
    }

    public boolean hasFluidRule(BlockPos offset, Direction face) {
        FluidRule rule = fluidRules.get(new Key(offset, face));
        return rule != null && !rule.isEmpty();
    }

    /**
     * Filter usable for an unsided (network) view of a cell. Only returned when every face has
     * the same non-empty filter; a mixed cell falls back to unrestricted because the network
     * terminal does not know which face a pipe will use.
     */
    @Nullable
    public FluidFilter aggregateFluidFilter(BlockPos offset, Direction[] faces) {
        FluidFilter first = null;
        for (Direction face : faces) {
            FluidFilter filter = fluidFilter(offset, face);
            if (filter == null || filter.isEmpty()) return null;
            if (first == null) {
                first = filter;
            } else if (first.kind() != filter.kind() || first.blacklist() != filter.blacklist()
                || !java.util.Objects.equals(first.id(), filter.id())) {
                return null;
            }
        }
        return first;
    }

    /**
     * Pressure window usable for an unsided (network) view: the intersection of every face's
     * explicit range (unset faces count as the full 0–5). {@code null} when no face has a range;
     * an empty window is represented as {@code {0,-1}}.
     */
    @Nullable
    public int[] aggregatePressureRange(BlockPos offset, Direction[] faces) {
        boolean any = false;
        int min = 0;
        int max = 5;
        for (Direction face : faces) {
            FluidRule rule = fluidRules.get(new Key(offset, face));
            if (rule == null || !rule.hasPressure()) continue;
            any = true;
            min = Math.max(min, rule.pressureMin());
            max = Math.min(max, rule.pressureMax());
        }
        return any ? new int[] {min, max} : null;
    }

    private void setRule(Key key, FluidRule rule) {
        if (rule == null || rule.isEmpty()) {
            fluidRules.remove(key);
            EnumMap<MachineCapability, MachineIoMode> modes = settings.get(key);
            if (modes != null && modes.isEmpty()) settings.remove(key);
            changed();
            return;
        }
        fluidRules.put(key, rule);
        // A rule is a fluid override even when the player never touched the mode; make the cell
        // count as configured so the network/neighbour refresh sees it.
        if (!settings.containsKey(key)) settings.put(key, new EnumMap<>(MachineCapability.class));
        changed();
    }

    /** Immutable copy of the rules, for change detection in the block entity load path. */
    public Map<Key, FluidRule> fluidRulesSnapshot() {
        return Map.copyOf(fluidRules);
    }

    public boolean isEmpty() {
        return settings.isEmpty() && fluidRules.isEmpty();
    }

    public int size() {
        return settings.size() + fluidRules.size();
    }

    /** True when any face of {@code offset} carries an override. */
    public boolean hasOffset(BlockPos offset) {
        for (Key key : settings.keySet()) {
            if (key.offset().equals(offset)) return true;
        }
        for (Key key : fluidRules.keySet()) {
            if (key.offset().equals(offset)) return true;
        }
        return false;
    }

    /** Master-local offsets that carry at least one override (used to nudge port-cell neighbours). */
    public Set<BlockPos> offsets() {
        Set<BlockPos> offsets = new LinkedHashSet<>();
        for (Key key : settings.keySet()) offsets.add(key.offset());
        for (Key key : fluidRules.keySet()) offsets.add(key.offset());
        return offsets;
    }

    /** Immutable copy of the whole map; lets a caller detect whether a load/merge changed anything. */
    public Map<Key, Map<MachineCapability, MachineIoMode>> snapshot() {
        Map<Key, Map<MachineCapability, MachineIoMode>> copy = new HashMap<>();
        for (Map.Entry<Key, EnumMap<MachineCapability, MachineIoMode>> entry : settings.entrySet()) {
            copy.put(entry.getKey(), Map.copyOf(entry.getValue()));
        }
        return copy;
    }

    /** Writes {@code faceSettings} and {@code fluidFaceRules}; an empty config writes nothing. */
    public void save(CompoundTag parent) {
        if (settings.isEmpty() && fluidRules.isEmpty()) return;
        if (!settings.isEmpty()) {
            CompoundTag faces = new CompoundTag();
            for (Map.Entry<Key, EnumMap<MachineCapability, MachineIoMode>> entry
                : settings.entrySet()) {
                CompoundTag modes = new CompoundTag();
                for (Map.Entry<MachineCapability, MachineIoMode> mode
                    : entry.getValue().entrySet()) {
                    modes.putString(mode.getKey().name().toLowerCase(Locale.ROOT),
                        mode.getValue().name());
                }
                faces.put(keyString(entry.getKey()), modes);
            }
            parent.put(TAG, faces);
        }
        if (!fluidRules.isEmpty()) {
            CompoundTag rules = new CompoundTag();
            for (Map.Entry<Key, FluidRule> entry : fluidRules.entrySet()) {
                FluidRule rule = entry.getValue();
                CompoundTag tag = new CompoundTag();
                if (rule.hasFilter()) tag.put("Filter", rule.filter().save());
                if (rule.hasPressure()) {
                    tag.putInt("PressureMin", rule.pressureMin());
                    tag.putInt("PressureMax", rule.pressureMax());
                }
                rules.put(keyString(entry.getKey()), tag);
            }
            parent.put(RULES_TAG, rules);
        }
    }

    /** Replaces the whole config from the block entity tag; unknown entries are skipped. */
    public void load(CompoundTag parent) {
        settings.clear();
        fluidRules.clear();
        if (parent.contains(TAG)) {
            CompoundTag faces = parent.getCompound(TAG);
            for (String rawKey : faces.getAllKeys()) {
                Key key = parseKey(rawKey);
                if (key == null) continue;
                CompoundTag modes = faces.getCompound(rawKey);
                for (String rawCapability : modes.getAllKeys()) {
                    MachineCapability capability = parseCapability(rawCapability);
                    MachineIoMode mode = parseMode(modes.getString(rawCapability));
                    if (capability != null && mode != null) {
                        set(key.offset(), key.face(), capability, mode);
                    }
                }
            }
        }
        if (parent.contains(RULES_TAG)) {
            CompoundTag rules = parent.getCompound(RULES_TAG);
            for (String rawKey : rules.getAllKeys()) {
                Key key = parseKey(rawKey);
                if (key == null) continue;
                CompoundTag tag = rules.getCompound(rawKey);
                FluidFilter filter = tag.contains("Filter")
                    ? FluidFilter.load(tag.getCompound("Filter")) : null;
                int min = tag.contains("PressureMin") ? tag.getInt("PressureMin") : -1;
                int max = tag.contains("PressureMax") ? tag.getInt("PressureMax") : -1;
                setRule(key, new FluidRule(
                    filter == null || filter.isEmpty() ? null : filter, min, max));
            }
        }
        changed();
    }

    private static String keyString(Key key) {
        BlockPos offset = key.offset();
        return offset.getX() + "," + offset.getY() + "," + offset.getZ() + "|"
            + key.face().getName();
    }

    @Nullable
    private static Key parseKey(String raw) {
        String[] parts = raw.split("\\|");
        if (parts.length != 2) return null;
        String[] xyz = parts[0].split(",");
        if (xyz.length != 3) return null;
        Direction face = Direction.byName(parts[1]);
        if (face == null) return null;
        try {
            return new Key(new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]),
                Integer.parseInt(xyz[2])), face);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    @Nullable
    private static MachineCapability parseCapability(String raw) {
        try {
            return MachineCapability.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @Nullable
    private static MachineIoMode parseMode(String raw) {
        String value = raw.toUpperCase(Locale.ROOT);
        // Accept the FluidSideMode-style names used in docs/hand-written NBT.
        if (value.equals("INPUT")) return MachineIoMode.IN;
        if (value.equals("OUTPUT")) return MachineIoMode.OUT;
        try {
            return MachineIoMode.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
