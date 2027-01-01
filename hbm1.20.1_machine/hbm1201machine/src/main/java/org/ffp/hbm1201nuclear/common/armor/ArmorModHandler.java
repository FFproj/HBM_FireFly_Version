package org.ffp.hbm1201nuclear.common.armor;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Old {@code ArmorModHandler}: nine mod slots stored in the armor stack's NBT under
 * {@code ntm_armor_mods/mod_slot_<index>}.
 *
 * <p>The stored value is the whole mod stack (old {@code writeToNBT}), so inserts keep their
 * durability. Attribute modifiers use the old per-armor-slot UUID table.</p>
 */
public final class ArmorModHandler {

    public static final String MOD_COMPOUND_KEY = "ntm_armor_mods";
    public static final String MOD_SLOT_KEY = "mod_slot_";

    /** Old {@code ArmorModHandler.UUIDs}, indexed by armor slot (0 helmet … 3 boots). */
    public static final UUID[] SLOT_UUIDS = {
        UUID.fromString("8d6e5c77-133e-4056-9c80-a9e42a1a0b65"),
        UUID.fromString("b1b7ee0e-1d14-4400-8037-f7f2e02f21ca"),
        UUID.fromString("30b50d2a-4858-4e5b-88d4-3e3612224238"),
        UUID.fromString("426ee0d0-7587-4697-aaef-4772ab202e78")
    };

    private ArmorModHandler() {}

    // ------------------------------------------------------------------ applicability

    /** Old {@code isApplicable}: an armor piece plus a mod whose placement flags match. */
    public static boolean isApplicable(ItemStack armor, ItemStack mod) {
        if (armor == null || armor.isEmpty() || mod == null || mod.isEmpty()) return false;
        if (!(armor.getItem() instanceof ArmorItem armorItem)) return false;
        if (!(mod.getItem() instanceof ArmorModItem modItem)) return false;
        return modItem.fits(armorItem.getType());
    }

    // ------------------------------------------------------------------ NBT access

    public static boolean hasMods(ItemStack armor) {
        return armor != null && armor.hasTag()
            && armor.getTag().contains(MOD_COMPOUND_KEY);
    }

    private static CompoundTag modsTag(ItemStack armor) {
        CompoundTag tag = armor.getOrCreateTag();
        if (!tag.contains(MOD_COMPOUND_KEY)) tag.put(MOD_COMPOUND_KEY, new CompoundTag());
        return tag.getCompound(MOD_COMPOUND_KEY);
    }

    public static void applyMod(ItemStack armor, ItemStack mod) {
        if (!(mod.getItem() instanceof ArmorModItem modItem)) return;
        CompoundTag saved = new CompoundTag();
        mod.copyWithCount(1).save(saved);
        modsTag(armor).put(MOD_SLOT_KEY + modItem.type().index(), saved);
        // Side effects (cladding NBT) follow the install; rewrites are idempotent.
        modItem.onInstalled(armor, mod);
    }

    public static void removeMod(ItemStack armor, int slot) {
        if (armor == null || armor.isEmpty() || !armor.hasTag()) return;
        CompoundTag tag = armor.getTag();
        if (!tag.contains(MOD_COMPOUND_KEY)) return;
        CompoundTag mods = tag.getCompound(MOD_COMPOUND_KEY);
        ItemStack removed = ItemStack.EMPTY;
        if (mods.contains(MOD_SLOT_KEY + slot)) {
            removed = ItemStack.of(mods.getCompound(MOD_SLOT_KEY + slot));
        }
        mods.remove(MOD_SLOT_KEY + slot);
        if (mods.isEmpty()) tag.remove(MOD_COMPOUND_KEY);
        if (tag.isEmpty()) armor.setTag(null);
        if (removed.getItem() instanceof ArmorModItem modItem) {
            modItem.onRemoved(armor, removed);
        }
    }

    public static void clearMods(ItemStack armor) {
        if (armor == null || !armor.hasTag()) return;
        CompoundTag tag = armor.getTag();
        tag.remove(MOD_COMPOUND_KEY);
        if (tag.isEmpty()) armor.setTag(null);
    }

    /** All nine slots; absent slots are {@link ItemStack#EMPTY}. Stale entries are dropped. */
    public static ItemStack[] pryMods(ItemStack armor) {
        ItemStack[] slots = new ItemStack[ArmorModType.MOD_SLOTS];
        for (int i = 0; i < slots.length; i++) slots[i] = ItemStack.EMPTY;
        if (!hasMods(armor)) return slots;

        CompoundTag mods = armor.getTag().getCompound(MOD_COMPOUND_KEY);
        for (int i = 0; i < slots.length; i++) {
            if (!mods.contains(MOD_SLOT_KEY + i)) continue;
            ItemStack stack = ItemStack.of(mods.getCompound(MOD_SLOT_KEY + i));
            if (stack.isEmpty()) {
                removeMod(armor, i);
            } else {
                slots[i] = stack;
            }
        }
        return slots;
    }

    @Nullable
    public static ItemStack pryMod(ItemStack armor, int slot) {
        if (!hasMods(armor)) return ItemStack.EMPTY;
        CompoundTag mods = armor.getTag().getCompound(MOD_COMPOUND_KEY);
        if (!mods.contains(MOD_SLOT_KEY + slot)) return ItemStack.EMPTY;
        ItemStack stack = ItemStack.of(mods.getCompound(MOD_SLOT_KEY + slot));
        if (stack.isEmpty()) removeMod(armor, slot);
        return stack;
    }

    public static ItemStack modOf(ItemStack armor, ArmorModType type) {
        return pryMod(armor, type.index());
    }

    // ------------------------------------------------------------------ attributes

    /** Old {@code getModifiers}: one modifier per armor slot UUID. */
    public static void addModifier(Player player, Attribute attribute, int armorSlot,
                                   String name, double amount,
                                   AttributeModifier.Operation operation) {
        if (armorSlot < 0 || armorSlot >= SLOT_UUIDS.length) return;
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        UUID id = SLOT_UUIDS[armorSlot];
        if (instance.getModifier(id) != null) instance.removeModifier(id);
        instance.addTransientModifier(
            new AttributeModifier(id, name, amount, operation));
    }

    /**
     * Old {@code ModEventHandler}: attributes are applied when the armor set changes. This port
     * refreshes them on a timer instead — the four slot UUIDs are dropped and rebuilt from what is
     * actually worn right now.
     */
    public static void refreshAttributes(Player player) {
        net.minecraft.world.entity.EquipmentSlot[] slots = {
            net.minecraft.world.entity.EquipmentSlot.HEAD,
            net.minecraft.world.entity.EquipmentSlot.CHEST,
            net.minecraft.world.entity.EquipmentSlot.LEGS,
            net.minecraft.world.entity.EquipmentSlot.FEET
        };
        net.minecraft.world.entity.ai.attributes.Attribute[] attributes = {
            net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
            net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,
            net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
            net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE
        };
        for (int slot = 0; slot < slots.length; slot++) {
            for (Attribute attribute : attributes) {
                AttributeInstance instance = player.getAttribute(attribute);
                if (instance != null) instance.removeModifier(SLOT_UUIDS[slot]);
            }
            ItemStack armor = player.getItemBySlot(slots[slot]);
            if (!hasMods(armor)) continue;
            for (ItemStack mod : pryMods(armor)) {
                if (mod.getItem() instanceof ArmorModItem modItem) {
                    modItem.applyAttributes(player, armor, slot);
                }
            }
        }
    }
}
