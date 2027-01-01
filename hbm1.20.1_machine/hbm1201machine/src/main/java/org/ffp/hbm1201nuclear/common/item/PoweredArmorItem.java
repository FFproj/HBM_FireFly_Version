package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.capability.PlayerPropsCapability;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Old {@code ArmorFSBPowered}: the whole set only works while every worn piece still holds a
 * charge, and taking damage drains charge instead of durability.
 *
 * <p>Energy is exposed as Forge Energy on the item stack (receive only, {@code chargeRate} per
 * operation). The old {@code getCharge} initialised a fresh stack to full, which is kept here so
 * newly crafted or creative-given suits start charged.</p>
 */
public class PoweredArmorItem extends SetBonusArmorItem {

    public static final String NBT_CHARGE = "charge";

    /** Old per-suit {@code onArmorTick} extras (chestplate only). */
    public enum Behavior {
        NONE,
        /** Old {@code ArmorEnvsuit}: swim boost, night vision and air while in water. */
        ENVSUIT,
        /** Old {@code ArmorNCRPA}: sprint speed +0.1 and night vision. */
        NCRPA,
        /** Old {@code ArmorDNT}: sprint speed +0.25, jetpack and the glide/fast-fall modes. */
        DNS,
        /** Old {@code ArmorBJ}: no extra flight unless the jetpack chestplate is worn. */
        BJ
    }

    private static final UUID NCRPA_SPEED =
        UUID.fromString("3c1f8e2a-5a41-4c8e-9d2f-1a7b3c4d5e60");
    private static final UUID DNS_SPEED =
        UUID.fromString("8b6d2f14-7e35-4a90-b1c2-9f0e4d3a6b71");

    private final Behavior behavior;
    private final boolean jetpack;
    private final int maxPower;
    private final int chargeRate;
    private final int consumption;
    private final int drain;

    public PoweredArmorItem(ArmorMaterial material, Type type, boolean fallGuard, Behavior behavior,
                            int maxPower, int chargeRate, int consumption, int drain,
                            MobEffectInstance... effects) {
        this(material, type, fallGuard, behavior, false, maxPower, chargeRate, consumption, drain,
            effects);
    }

    public PoweredArmorItem(ArmorMaterial material, Type type, boolean fallGuard, Behavior behavior,
                            boolean jetpack, int maxPower, int chargeRate, int consumption,
                            int drain, MobEffectInstance... effects) {
        // The dev instrumenter starts its try block after the first INVOKESPECIAL <init>; a
        // `new Properties()` inside the super arguments would make it pick that constructor and
        // produce an illegal handler around uninitialized this. Build it in a static helper.
        super(material, type, single(), null, false, fallGuard, effects);
        this.behavior = behavior;
        this.jetpack = jetpack;
        this.maxPower = maxPower;
        this.chargeRate = chargeRate;
        this.consumption = consumption;
        this.drain = drain;
    }

    private static net.minecraft.world.item.Item.Properties single() {
        return new net.minecraft.world.item.Item.Properties().stacksTo(1);
    }

    public int maxPower() {
        return maxPower;
    }

    /** Old {@code ItemModBattery}: the installed battery multiplies this piece's capacity. */
    public int maxPowerFor(ItemStack stack) {
        ItemStack battery = org.ffp.hbm1201nuclear.common.armor.ArmorModHandler.modOf(stack,
            org.ffp.hbm1201nuclear.common.armor.ArmorModType.BATTERY);
        if (battery.getItem() instanceof org.ffp.hbm1201nuclear.common.item.mods.BatteryModItem
            mod) {
            return (int) Math.round(maxPower * mod.multiplier());
        }
        return maxPower;
    }

    /** Old {@code ArmorFSBPowered.drain}, exposed for the static-charge pads. */
    public int drain() {
        return drain;
    }

    /** Old {@code ArmorFSBPowered.consumption}, exposed for the static-charge pads. */
    public int consumption() {
        return consumption;
    }

    // ------------------------------------------------------------------ charge

    /** Old {@code getCharge}: a stack without NBT starts full. */
    public int getCharge(ItemStack stack) {
        int max = maxPowerFor(stack);
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(NBT_CHARGE)) {
            setCharge(stack, max);
            return max;
        }
        return Mth.clamp(tag.getInt(NBT_CHARGE), 0, max);
    }

    public void setCharge(ItemStack stack, int charge) {
        stack.getOrCreateTag().putInt(NBT_CHARGE,
            Mth.clamp(charge, 0, maxPowerFor(stack)));
    }

    public void discharge(ItemStack stack, int amount) {
        if (amount <= 0) return;
        setCharge(stack, getCharge(stack) - amount);
    }

    @Override
    protected boolean isPieceEnabled(ItemStack stack) {
        // Old ArmorFSB.isArmorEnabled: an empty suit disables the entire set bonus.
        return getCharge(stack) > 0;
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity,
                              int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!(entity instanceof Player player)) return;
        if (player.getItemBySlot(getEquipmentSlot()) != stack) return;

        if (level.isClientSide) {
            if (behavior == Behavior.ENVSUIT) envsuitClient(player);
            if (getType() == Type.CHESTPLATE && hasFullSet(player)) flight(player);
            return;
        }

        if (drain > 0 && !player.getAbilities().instabuild && hasFullSet(player)) {
            discharge(stack, drain);
        }

        if (getType() != Type.CHESTPLATE) return;
        if (!hasFullSet(player)) {
            clearSpeed(player, NCRPA_SPEED);
            clearSpeed(player, DNS_SPEED);
            return;
        }

        switch (behavior) {
            case ENVSUIT -> envsuitServer(player);
            case NCRPA -> {
                applySprintSpeed(player, NCRPA_SPEED, 0.1D);
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0,
                    true, false, false));
            }
            case DNS -> {
                applySprintSpeed(player, DNS_SPEED, 0.25D);
                flight(player);
            }
            case BJ -> flight(player);
            case NONE -> {
            }
        }
    }

    /**
     * Old {@code ArmorDNT}-style flight: DNS thrusts harder and glides on its own, the BJ chestplate
     * thrusts while the key is held and glides only while sneaking. Both sides apply the motion
     * (the old {@code onArmorTick} also ran client and server).
     */
    private void flight(Player player) {
        HbmPlayerProps props = PlayerPropsCapability.get(player);
        if (props == null) return;
        Vec3 motion = player.getDeltaMovement();
        boolean active = props.isJetpackActive();

        if (behavior == Behavior.DNS) {
            if (active) {
                double y = motion.y < 0.6D ? motion.y + 0.2D : motion.y;
                player.setDeltaMovement(motion.x, y, motion.z);
                player.fallDistance = 0.0F;
                thrustSound(player);
            } else if (!player.isShiftKeyDown() && !player.onGround()
                && props.backpackEnabled()) {
                double y = motion.y;
                if (y < -1.0D) {
                    y += 0.4D;
                } else if (y < -0.1D) {
                    y += 0.2D;
                } else if (y < 0.0D) {
                    y = 0.0D;
                }
                double vx = motion.x * 1.05D;
                double vz = motion.z * 1.05D;
                if (player.zza != 0.0F) {
                    Vec3 look = player.getLookAngle();
                    vx += look.x * 0.25D * player.zza;
                    vz += look.z * 0.25D * player.zza;
                }
                player.setDeltaMovement(vx, y, vz);
                player.fallDistance = 0.0F;
                thrustSound(player);
            }
            if (player.isShiftKeyDown() && !player.onGround()) {
                player.setDeltaMovement(player.getDeltaMovement().x,
                    player.getDeltaMovement().y - 0.1D,
                    player.getDeltaMovement().z);
            }
        } else if (behavior == Behavior.BJ && jetpack) {
            if (active) {
                double y = motion.y < 0.4D ? motion.y + 0.1D : motion.y;
                player.setDeltaMovement(motion.x, y, motion.z);
                player.fallDistance = 0.0F;
                thrustSound(player);
            } else if (player.isShiftKeyDown() && motion.y < -0.08D) {
                // Old ArmorBJJetpack glider: convert part of the fall into look-direction motion.
                double boost = motion.y * -0.4D;
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(motion.x + look.x * boost, motion.y + boost,
                    motion.z + look.z * boost);
            }
        }
    }

    private void thrustSound(Player player) {
        if (player.level().isClientSide) return;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
            org.ffp.hbm1201machine.common.init.ModSounds.WEAPON_IMMOLATOR_SHOOT.get(),
            net.minecraft.sounds.SoundSource.PLAYERS, 0.125F, 1.5F);
    }

    /** Old {@code ArmorEnvsuit}: swim along the look vector while moving forward. */
    private void envsuitClient(Player player) {
        if (!hasFullSet(player) || !player.isInWater() || player.zza == 0.0F) return;
        Vec3 look = player.getLookAngle();
        double boost = 0.1D * player.zza;
        player.setDeltaMovement(player.getDeltaMovement().add(look.scale(boost)));
    }

    /** Old {@code ArmorEnvsuit}: air refill plus night vision while submerged. */
    private void envsuitServer(Player player) {
        if (player.isInWater()) {
            player.setAirSupply(300);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0,
                true, false, false));
        } else {
            player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    private void applySprintSpeed(Player player, UUID id, double amount) {
        AttributeInstance attribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attribute == null) return;
        boolean wanted = player.isSprinting();
        AttributeModifier existing = attribute.getModifier(id);
        if (wanted && existing == null) {
            attribute.addTransientModifier(new AttributeModifier(id, "hbm_suit_speed",
                amount, AttributeModifier.Operation.ADDITION));
        } else if (!wanted && existing != null) {
            attribute.removeModifier(id);
        }
    }

    private void clearSpeed(Player player, UUID id) {
        AttributeInstance attribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attribute != null && attribute.getModifier(id) != null) {
            attribute.removeModifier(id);
        }
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity,
                                                   Consumer<T> onBroken) {
        // Old setDamage: durability damage becomes charge loss, the item itself never breaks.
        discharge(stack, amount * consumption);
        return 0;
    }

    // ------------------------------------------------------------------ energy capability

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new ICapabilityProvider() {
            private final LazyOptional<IEnergyStorage> energy =
                LazyOptional.of(() -> new Storage(stack));

            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> capability,
                                                     @Nullable net.minecraft.core.Direction side) {
                return capability == ForgeCapabilities.ENERGY ? energy.cast() : LazyOptional.empty();
            }
        };
    }

    private final class Storage implements IEnergyStorage {

        private final ItemStack stack;

        Storage(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            if (amount <= 0) return 0;
            int stored = getCharge(stack);
            int accepted = Math.min(Math.min(amount, chargeRate), maxPowerFor(stack) - stored);
            if (accepted <= 0) return 0;
            if (!simulate) setCharge(stack, stored + accepted);
            return accepted;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            // Old getDischargeRate returned 0: suits are charged externally, never by pipes.
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return getCharge(stack);
        }

        @Override
        public int getMaxEnergyStored() {
            return maxPowerFor(stack);
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }

    // ------------------------------------------------------------------ presentation

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getCharge(stack) < maxPowerFor(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getCharge(stack) / (float) maxPowerFor(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float fraction = getCharge(stack) / (float) maxPowerFor(stack);
        return Mth.hsvToRgb(fraction / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201nuclear.powered_armor.charge",
            shortNumber(getCharge(stack)), shortNumber(maxPowerFor(stack))).withStyle(ChatFormatting.GRAY));
    }

    /** Old {@code BobMathUtil.getShortNumber}: 1.2K / 3.4M / 5.6G. */
    public static String shortNumber(long value) {
        if (value < 1_000L) return Long.toString(value);
        if (value < 1_000_000L) return String.format("%.1fK", value / 1_000.0D);
        if (value < 1_000_000_000L) return String.format("%.1fM", value / 1_000_000.0D);
        return String.format("%.1fG", value / 1_000_000_000.0D);
    }
}
