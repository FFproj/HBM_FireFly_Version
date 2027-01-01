package com.fireflytech.core.api.hazard;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The old {@code ArmorRegistry}: maps helmet items (and, for gas masks, their installed filter) to
 * the {@link ProtectionClass}es they block.
 *
 * <p>Old semantics, kept here on purpose:</p>
 * <ul>
 *   <li>only the <b>helmet</b> slot is queried — chest, legs and boots never contribute;</li>
 *   <li>a gas-mask filter contributes its own classes <em>minus</em> the mask's blacklist;</li>
 *   <li>hazmat suits only carry {@code SAND}/{@code LIGHT}, so they do <b>not</b> stop gas or
 *       fine particles.</li>
 * </ul>
 *
 * <p>Content modules register their helmets during common setup; addons may call the same
 * methods. The registry is read from the server thread only.</p>
 */
public final class ProtectionRegistry {

    /** Old {@code IGasMask}: supplies the filter item and the classes the mask never blocks. */
    public interface FilterProvider {
        @Nullable
        ItemStack filter(ItemStack helmet, @Nullable LivingEntity entity);

        /** Classes removed from the filter's set (old {@code IGasMask#getBlacklist}). */
        default Set<ProtectionClass> blacklist(ItemStack helmet, @Nullable LivingEntity entity) {
            return Collections.emptySet();
        }
    }

    private static final Map<Item, Set<ProtectionClass>> ITEMS = new ConcurrentHashMap<>();
    private static final Map<TagKey<Item>, Set<ProtectionClass>> TAGS = new ConcurrentHashMap<>();
    private static volatile FilterProvider filterProvider;

    private ProtectionRegistry() {}

    // ------------------------------------------------------------------ registration

    public static void register(Item item, ProtectionClass... classes) {
        ITEMS.put(item, toSet(classes));
    }

    public static void register(TagKey<Item> tag, ProtectionClass... classes) {
        TAGS.put(tag, toSet(classes));
    }

    public static void unregister(Item item) {
        ITEMS.remove(item);
    }

    public static void unregister(TagKey<Item> tag) {
        TAGS.remove(tag);
    }

    /** Installed by the content module that owns gas masks; one provider is enough. */
    public static void installFilterProvider(FilterProvider provider) {
        filterProvider = provider;
    }

    public static FilterProvider filterProvider() {
        return filterProvider;
    }

    /** Clears every registration; used by the debug self-test. */
    public static void clear() {
        ITEMS.clear();
        TAGS.clear();
        filterProvider = null;
    }

    // ------------------------------------------------------------------ queries

    /**
     * Every class the given stack blocks on its own, including an installed gas-mask filter.
     * The entity may be {@code null} for item-only queries.
     */
    public static Set<ProtectionClass> protectionOf(ItemStack stack, @Nullable LivingEntity entity) {
        if (stack.isEmpty()) return Collections.emptySet();

        EnumSet<ProtectionClass> result = EnumSet.noneOf(ProtectionClass.class);

        Set<ProtectionClass> direct = ITEMS.get(stack.getItem());
        if (direct != null) result.addAll(direct);

        for (Map.Entry<TagKey<Item>, Set<ProtectionClass>> entry : TAGS.entrySet()) {
            if (stack.is(entry.getKey())) result.addAll(entry.getValue());
        }

        // Old IGasMask: the helmet itself can contribute a filter's classes minus its blacklist.
        if (stack.getItem() instanceof GasMask mask) {
            ItemStack installed = mask.filter(stack, entity);
            if (installed != null && !installed.isEmpty()) {
                Set<ProtectionClass> filterClasses = protectionOfItemOnly(installed);
                filterClasses.removeAll(mask.blacklist(stack, entity));
                result.addAll(filterClasses);
            }
        }

        FilterProvider provider = filterProvider;
        if (provider != null) {
            ItemStack filter = provider.filter(stack, entity);
            if (filter != null && !filter.isEmpty()) {
                Set<ProtectionClass> filterClasses = protectionOfItemOnly(filter);
                filterClasses.removeAll(provider.blacklist(stack, entity));
                result.addAll(filterClasses);
            }
        }

        return result.isEmpty() ? Collections.emptySet()
            : Collections.unmodifiableSet(result);
    }

    /** Item + tag classes only; no filter recursion. */
    private static Set<ProtectionClass> protectionOfItemOnly(ItemStack stack) {
        EnumSet<ProtectionClass> result = EnumSet.noneOf(ProtectionClass.class);
        Set<ProtectionClass> direct = ITEMS.get(stack.getItem());
        if (direct != null) result.addAll(direct);
        for (Map.Entry<TagKey<Item>, Set<ProtectionClass>> entry : TAGS.entrySet()) {
            if (stack.is(entry.getKey())) result.addAll(entry.getValue());
        }
        return result;
    }

    /** Old {@code hasProtection(entity, 3, class)}: helmet slot only. */
    public static boolean hasProtection(LivingEntity entity, ProtectionClass clazz) {
        return protectionOf(entity.getItemBySlot(EquipmentSlot.HEAD), entity).contains(clazz);
    }

    /** Old {@code hasAnyProtection(entity, 3, classes...)}. */
    public static boolean hasAnyProtection(LivingEntity entity, ProtectionClass... classes) {
        Set<ProtectionClass> protection =
            protectionOf(entity.getItemBySlot(EquipmentSlot.HEAD), entity);
        if (protection.isEmpty()) return false;
        for (ProtectionClass clazz : classes) {
            if (protection.contains(clazz)) return true;
        }
        return false;
    }

    /** Diagnostics: the helmet's resolved set, in enum order. */
    public static Map<ProtectionClass, Boolean> describeHelmet(LivingEntity entity) {
        Set<ProtectionClass> protection =
            protectionOf(entity.getItemBySlot(EquipmentSlot.HEAD), entity);
        Map<ProtectionClass, Boolean> map = new EnumMap<>(ProtectionClass.class);
        for (ProtectionClass clazz : ProtectionClass.values()) {
            map.put(clazz, protection.contains(clazz));
        }
        return map;
    }

    /** Snapshot of the item registrations, for debug output. */
    public static Map<Item, Set<ProtectionClass>> items() {
        return Collections.unmodifiableMap(new HashMap<>(ITEMS));
    }

    private static Set<ProtectionClass> toSet(ProtectionClass... classes) {
        EnumSet<ProtectionClass> set = EnumSet.noneOf(ProtectionClass.class);
        Collections.addAll(set, classes);
        return Collections.unmodifiableSet(set);
    }
}
