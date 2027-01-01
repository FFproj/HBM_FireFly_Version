package com.fireflytech.core.api.hazard;

import com.mojang.logging.LogUtils;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Item/block/tag → hazard table plus the resolution rules; the 1.20.1 counterpart of the old
 * {@code com.hbm.hazard.HazardSystem}.
 *
 * <p>Resolution order for a stack: matching item tags (sorted by tag id so the result does not
 * depend on registration order), then the item's own data, then a {@link HazardProvider} on the
 * item. {@link HazardData#override()} and {@link HazardData#mutex(int)} are applied in that same
 * order.</p>
 *
 * <p>Ore-dictionary keys became item tags; the old dict blacklist maps to
 * {@link #blacklist(TagKey)}.</p>
 */
public final class HazardRegistry {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final Map<Item, HazardData> ITEMS = new HashMap<>();
    private static final Map<TagKey<Item>, HazardData> TAGS = new HashMap<>();
    private static final Set<Item> ITEM_BLACKLIST = new HashSet<>();
    private static final Set<TagKey<Item>> TAG_BLACKLIST = new HashSet<>();

    /** Sorted once per query; registration happens during init, queries on the server thread. */
    private static TagKey<Item>[] sortedTagCache;

    /**
     * Resolution depends only on the item (modifiers stay per-stack), so the resolved entry list
     * is cached per item; this keeps the once-per-second inventory pass cheap.
     */
    private static final Map<Item, List<HazardEntry>> RESOLVED_CACHE = new HashMap<>();

    private static HazardSink sink;

    private HazardRegistry() {}

    // ------------------------------------------------------------------ registration

    public static void register(Item item, HazardData data) {
        if (item == null || data == null) return;
        if (ITEMS.put(item, data) != null) {
            LOGGER.debug("[fireflytechcore][hazard] replacing hazards for {}", item);
        }
        invalidate();
    }

    public static void register(Item item, HazardType type, float amount) {
        register(item, HazardData.of(type, amount));
    }

    public static void register(Block block, HazardData data) {
        register(block.asItem(), data);
    }

    public static void register(Block block, HazardType type, float amount) {
        register(block, HazardData.of(type, amount));
    }

    public static void register(TagKey<Item> tag, HazardData data) {
        if (tag == null || data == null) return;
        TAGS.put(tag, data);
        sortedTagCache = null;
        invalidate();
    }

    public static void register(TagKey<Item> tag, HazardType type, float amount) {
        register(tag, HazardData.of(type, amount));
    }

    /** Marks an item as hazard-free; tag registrations and a provider on the item are ignored too. */
    public static void blacklist(Item item) {
        if (item != null) {
            ITEM_BLACKLIST.add(item);
            invalidate();
        }
    }

    public static void blacklist(TagKey<Item> tag) {
        if (tag != null) {
            TAG_BLACKLIST.add(tag);
            sortedTagCache = null;
            invalidate();
        }
    }

    /** Drops every registration; used by data reloads before re-registering. */
    public static void clear() {
        ITEMS.clear();
        TAGS.clear();
        ITEM_BLACKLIST.clear();
        TAG_BLACKLIST.clear();
        sortedTagCache = null;
        invalidate();
    }

    private static void invalidate() {
        RESOLVED_CACHE.clear();
    }

    /** Installs the effect handler. The default sink does nothing. */
    public static void installSink(HazardSink impl) {
        if (impl == null) {
            LOGGER.warn("[fireflytechcore][hazard] ignoring null sink install");
            return;
        }
        if (sink != null && sink != impl) {
            LOGGER.warn("[fireflytechcore][hazard] sink already installed; replacing the previous one");
        }
        sink = impl;
    }

    // ------------------------------------------------------------------ queries

    public static boolean isBlacklisted(ItemStack stack) {
        if (stack.isEmpty() || ITEM_BLACKLIST.contains(stack.getItem())) return true;
        for (TagKey<Item> tag : TAG_BLACKLIST) {
            if (stack.is(tag)) return true;
        }
        return false;
    }

    /**
     * Every resolved hazard of the stack, modifiers included but not yet evaluated.
     * Returns an empty list for air and blacklisted stacks. The returned list is read-only.
     */
    public static List<HazardEntry> of(ItemStack stack) {
        if (stack.isEmpty()) return List.of();
        Item item = stack.getItem();

        // Items that provide their own entries are resolved per stack; everything else depends on
        // the item only and is cached until the next registration.
        if (!(item instanceof HazardProvider)) {
            List<HazardEntry> cached = RESOLVED_CACHE.get(item);
            if (cached != null) return cached;
            List<HazardEntry> resolved = List.copyOf(resolve(stack));
            RESOLVED_CACHE.put(item, resolved);
            return resolved;
        }
        return resolve(stack);
    }

    private static List<HazardEntry> resolve(ItemStack stack) {
        List<HazardEntry> result = new ArrayList<>();
        if (isBlacklisted(stack)) return result;

        List<HazardData> chronological = new ArrayList<>();
        for (TagKey<Item> tag : sortedTags()) {
            if (!stack.is(tag)) continue;
            HazardData data = TAGS.get(tag);
            if (data != null) chronological.add(data);
        }
        HazardData itemData = ITEMS.get(stack.getItem());
        if (itemData != null) chronological.add(itemData);

        int mutex = 0;
        for (HazardData data : chronological) {
            if (data.doesOverride()) result.clear();
            if ((data.mutexBits() & mutex) != 0) continue;
            result.addAll(data.entries());
            mutex |= data.mutexBits();
        }

        Item item = stack.getItem();
        if (item instanceof HazardProvider provider) {
            List<HazardEntry> extra = provider.hazards(stack);
            if (extra != null) result.addAll(extra);
        }
        return result;
    }

    /** The evaluated level of one hazard type, or 0 when the stack does not carry it. */
    public static float level(ItemStack stack, HazardType type, @Nullable LivingEntity holder) {
        for (HazardEntry entry : of(stack)) {
            if (entry.type() == type) return entry.level(stack, holder);
        }
        return 0.0F;
    }

    public static float level(ItemStack stack, HazardType type) {
        return level(stack, type, null);
    }

    @SuppressWarnings("unchecked")
    private static TagKey<Item>[] sortedTags() {
        TagKey<Item>[] cached = sortedTagCache;
        if (cached != null) return cached;
        List<TagKey<Item>> tags = new ArrayList<>(TAGS.keySet());
        tags.sort(Comparator.comparing(tag -> tag.location().toString()));
        cached = tags.toArray(new TagKey[0]);
        sortedTagCache = cached;
        return cached;
    }

    // ------------------------------------------------------------------ application

    /** Applies every carried/hand/armor stack of a living entity (old {@code updateLivingInventory}). */
    public static void applyToHolder(LivingEntity holder) {
        if (sink == null || holder.level().isClientSide) return;
        for (ItemStack stack : holder.getHandSlots()) applyStack(holder, stack);
        for (ItemStack stack : holder.getArmorSlots()) applyStack(holder, stack);
    }

    /** Applies every inventory stack, incl. armor and offhand (old {@code updatePlayerInventory}). */
    public static void applyToInventory(Player player) {
        if (sink == null || player.level().isClientSide) return;
        for (ItemStack stack : player.getInventory().items) applyStack(player, stack);
        for (ItemStack stack : player.getInventory().armor) applyStack(player, stack);
        for (ItemStack stack : player.getInventory().offhand) applyStack(player, stack);
    }

    /** Applies one stack to a holder (old {@code applyHazards}). */
    public static void applyStack(LivingEntity holder, ItemStack stack) {
        if (sink == null || stack.isEmpty()) return;
        for (HazardEntry entry : of(stack)) {
            sink.onHolder(holder, stack, entry.type(), entry.level(stack, holder));
        }
    }

    /** Applies hazards of a dropped item to the world (old {@code updateDroppedItem}). */
    public static void applyToDrop(ItemEntity entity) {
        if (sink == null || entity.level().isClientSide || entity.isRemoved()) return;
        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) return;
        for (HazardEntry entry : of(stack)) {
            sink.onDrop(entity, stack, entry.type(), entry.level(stack, null));
        }
    }
}
