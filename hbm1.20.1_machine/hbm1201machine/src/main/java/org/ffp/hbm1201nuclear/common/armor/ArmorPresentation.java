package org.ffp.hbm1201nuclear.common.armor;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ArmorFSB} presentation flags: custom step/jump/fall sounds, hard landing and the
 * hidden player parts (HAT for most helmets, both legs for the FAU leggings).
 *
 * <p>Kept as a small item lookup instead of adding fields to every armour class; the mapping
 * mirrors the old {@code ModItemsArmor} registrations.</p>
 */
public final class ArmorPresentation {

    public record Sounds(@Nullable SoundEvent step, @Nullable SoundEvent jump,
                         @Nullable SoundEvent fall, boolean hardLanding) {}

    private ArmorPresentation() {}

    /** Old {@code setStep/setJump/setFall/setHasHardLanding}, read from the chestplate. */
    public static Sounds sounds(ItemStack chest) {
        Item item = chest.getItem();
        if (inSet(item, ModItems.T51_SET) || inSet(item, ModItems.AJR_SET)
            || inSet(item, ModItems.AJRO_SET) || inSet(item, ModItems.BJ_SET)
            || inSet(item, ModItems.FAU_SET) || inSet(item, ModItems.DNS_SET)) {
            return new Sounds(ModSounds.STEP_METAL.get(), ModSounds.STEP_IRON_JUMP.get(),
                ModSounds.STEP_IRON_LAND.get(), true);
        }
        if (inSet(item, ModItems.RPA_SET) || inSet(item, ModItems.NCRPA_SET)) {
            return new Sounds(ModSounds.STEP_POWERED.get(), ModSounds.STEP_POWERED.get(),
                ModSounds.STEP_POWERED.get(), true);
        }
        boolean hardLanding = inSet(item, ModItems.STEAMSUIT_SET);
        return new Sounds(null, null, null, hardLanding);
    }

    /** Old {@code hides(EnumPlayerPart.HAT)}. */
    public static boolean hidesHat(ItemStack helmet) {
        Item item = helmet.getItem();
        return inSet(item, ModItems.T51_SET) || inSet(item, ModItems.AJR_SET)
            || inSet(item, ModItems.AJRO_SET) || inSet(item, ModItems.RPA_SET)
            || inSet(item, ModItems.NCRPA_SET) || inSet(item, ModItems.ENVSUIT_SET)
            || inSet(item, ModItems.HEV_SET) || inSet(item, ModItems.FAU_SET)
            || inSet(item, ModItems.DNS_SET) || inSet(item, ModItems.TAURUN_SET);
    }

    /** Old {@code fau_legs.hides(LEFT_LEG, RIGHT_LEG).setFullSetForHide()}. */
    public static boolean hidesLegs(Player player) {
        if (player.getItemBySlot(EquipmentSlot.LEGS).getItem()
            != ModItems.FAU_SET.legs().get()) {
            return false;
        }
        return player.getItemBySlot(EquipmentSlot.HEAD).getItem()
                == ModItems.FAU_SET.helmet().get()
            && player.getItemBySlot(EquipmentSlot.CHEST).getItem()
                == ModItems.FAU_SET.chest().get()
            && player.getItemBySlot(EquipmentSlot.FEET).getItem()
                == ModItems.FAU_SET.boots().get();
    }

    public static boolean isFullSet(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem()
            instanceof org.ffp.hbm1201nuclear.common.item.SetBonusArmorItem set
            && set.hasFullSet(player);
    }

    private static boolean inSet(Item item, ModItems.ArmorSet set) {
        return item == set.helmet().get() || item == set.chest().get()
            || item == set.legs().get() || item == set.boots().get();
    }
}
