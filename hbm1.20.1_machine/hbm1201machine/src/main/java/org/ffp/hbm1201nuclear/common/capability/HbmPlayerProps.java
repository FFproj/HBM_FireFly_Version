package org.ffp.hbm1201nuclear.common.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.INBTSerializable;

/**
 * Old {@code HbmPlayerProps} (1.7.10 {@code IExtendedEntityProperties}) reduced to what the armour
 * batch needs: key states, the jetpack toggle, the bismuth dash stamina/cooldown and the plink
 * cooldown.
 *
 * <p>The old serialised sync carried shield/maxShield/enableHUD/reputation/isOnLadder/enableMagnet;
 * the armour-only port keeps the toggles and syncs them through {@code PlayerPropsPacket}. Shield,
 * reputation and the ladder hack belong to later batches and are not stored yet.</p>
 */
public final class HbmPlayerProps implements INBTSerializable<CompoundTag> {

    /** Old {@code EnumKeybind}, limited to the keys the armour port reacts to. */
    public enum Key {
        /** Held while the jump key is down (old {@code JETPACK}); not persisted. */
        JETPACK,
        /** Old {@code TOGGLE_JETPACK} (default {@code C}); press edge flips the backpack. */
        TOGGLE_JETPACK,
        /** Old {@code DASH} (default left shift, bismuth only); not persisted. */
        DASH,
        TOGGLE_MAGNET,
        TOGGLE_HUD
    }

    /** Old {@code HbmPlayerProps.dashCooldownLength}. */
    public static final int DASH_COOLDOWN_TICKS = 5;
    /** Old {@code perDash}: stamina cost of one bismuth dash. */
    public static final int DASH_STAMINA_COST = 30;

    private boolean enableHUD = true;
    private boolean enableBackpack = true;
    private boolean enableMagnet = true;

    /** Held-key bit mask; transient (never written to NBT). */
    private int keys;
    private int dashCooldown;
    private int stamina;
    private int dashCount;
    private int plinkCooldown;

    /** Old {@code HbmPlayerProps.shield} / {@code maxShield} / {@code lastDamage}. */
    private float shield;
    private float maxShield;
    private int lastDamage;

    // ------------------------------------------------------------------ keys

    public boolean keyDown(Key key) {
        return (keys & (1 << key.ordinal())) != 0;
    }

    public void setKeyDown(Key key, boolean down) {
        if (down) {
            keys |= 1 << key.ordinal();
        } else {
            keys &= ~(1 << key.ordinal());
        }
    }

    /** Old {@code isJetpackActive}: the backpack toggle gates the jump key. */
    public boolean isJetpackActive() {
        return enableBackpack && keyDown(Key.JETPACK);
    }

    // ------------------------------------------------------------------ toggles

    public boolean backpackEnabled() {
        return enableBackpack;
    }

    public void setBackpackEnabled(boolean enabled) {
        this.enableBackpack = enabled;
    }

    public boolean hudEnabled() {
        return enableHUD;
    }

    public void setHudEnabled(boolean enabled) {
        this.enableHUD = enabled;
    }

    public boolean magnetEnabled() {
        return enableMagnet;
    }

    public void setMagnetEnabled(boolean enabled) {
        this.enableMagnet = enabled;
    }

    // ------------------------------------------------------------------ dash

    public int dashCooldown() {
        return dashCooldown;
    }

    public void setDashCooldown(int cooldown) {
        this.dashCooldown = Math.max(0, cooldown);
    }

    public int stamina() {
        return stamina;
    }

    public void setStamina(int stamina) {
        this.stamina = Math.max(0, stamina);
    }

    /** Old {@code totalDashCount}: how many dashes the worn chestplate grants right now. */
    public int dashCount() {
        return dashCount;
    }

    public void setDashCount(int count) {
        this.dashCount = Math.max(0, count);
    }

    // ------------------------------------------------------------------ shield

    public float shield() {
        return shield;
    }

    public void setShield(float value) {
        this.shield = Math.max(0.0F, value);
    }

    /** Base shield cap; the kevlar shield mod adds to it per equipment query. */
    public float maxShield() {
        return maxShield;
    }

    public void setMaxShield(float value) {
        this.maxShield = Math.max(0.0F, value);
    }

    public int lastDamage() {
        return lastDamage;
    }

    public void setLastDamage(int tick) {
        this.lastDamage = tick;
    }

    // ------------------------------------------------------------------ plink

    public int plinkCooldown() {
        return plinkCooldown;
    }

    public void tickPlink() {
        if (plinkCooldown > 0) plinkCooldown--;
    }

    public void setPlinkCooldown(int cooldown) {
        this.plinkCooldown = Math.max(0, cooldown);
    }

    // ------------------------------------------------------------------ NBT

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("enableHUD", enableHUD);
        tag.putBoolean("enableBackpack", enableBackpack);
        tag.putBoolean("enableMagnet", enableMagnet);
        tag.putInt("stamina", stamina);
        tag.putFloat("shield", shield);
        tag.putFloat("maxShield", maxShield);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        if (tag.contains("enableHUD")) enableHUD = tag.getBoolean("enableHUD");
        if (tag.contains("enableBackpack")) enableBackpack = tag.getBoolean("enableBackpack");
        if (tag.contains("enableMagnet")) enableMagnet = tag.getBoolean("enableMagnet");
        if (tag.contains("stamina")) stamina = Math.max(0, tag.getInt("stamina"));
        if (tag.contains("shield")) shield = Math.max(0.0F, tag.getFloat("shield"));
        if (tag.contains("maxShield")) maxShield = Math.max(0.0F, tag.getFloat("maxShield"));
    }

    /** Server→client hand-off; the old {@code ExtPropPacket} sent the toggles every tick. */
    public CompoundTag toSyncTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("enableHUD", enableHUD);
        tag.putBoolean("enableBackpack", enableBackpack);
        tag.putBoolean("enableMagnet", enableMagnet);
        return tag;
    }

    public void readSyncTag(CompoundTag tag) {
        enableHUD = tag.getBoolean("enableHUD");
        enableBackpack = tag.getBoolean("enableBackpack");
        enableMagnet = tag.getBoolean("enableMagnet");
    }
}
