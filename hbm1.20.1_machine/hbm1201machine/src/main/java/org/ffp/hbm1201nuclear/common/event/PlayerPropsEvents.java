package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.capability.PlayerPropsCapability;
import org.ffp.hbm1201nuclear.common.item.BismuthArmorItem;
import org.ffp.hbm1201nuclear.common.network.PlayerPropsPacket;

/**
 * Old {@code HbmPlayerProps} plumbing plus the old {@code EntityEffectHandler.handleDash}.
 *
 * <ul>
 *   <li>the capability attaches to every player and survives death (old props were copied in
 *       {@code Clone});</li>
 *   <li>key changes and toggles arrive through {@code PlayerKeyPacket};</li>
 *   <li>the bismuth dash runs server-side: 30 stamina per dash, 5-tick cooldown, 1 stamina per
 *       tick with the old {@code techBoop} every full dash worth.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerPropsEvents {

    private static final ResourceLocation PROPS_ID =
        new ResourceLocation(org.ffp.hbm1201nuclear.Hbm1201nuclear.MODID, "player_props");

    private PlayerPropsEvents() {}

    // ------------------------------------------------------------------ attachment

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof Player)) return;
        PlayerPropsCapability.Provider provider = PlayerPropsCapability.createProvider();
        event.addCapability(PROPS_ID, provider);
        event.addListener(provider::invalidate);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        // Forge removes the old player (and invalidates its caps) before restoreFrom fires Clone.
        // Revive only for the copy, then invalidate again so the old player still disappears cleanly.
        try {
            event.getOriginal().reviveCaps();
            HbmPlayerProps old = PlayerPropsCapability.get(event.getOriginal());
            HbmPlayerProps now = PlayerPropsCapability.get(event.getEntity());
            if (old == null || now == null) return;
            // Held keys do not survive respawn; the toggles do (old copied the saved fields only).
            now.setBackpackEnabled(old.backpackEnabled());
            now.setHudEnabled(old.hudEnabled());
            now.setMagnetEnabled(old.magnetEnabled());
            now.setStamina(old.stamina());
            now.setShield(old.shield());
            now.setMaxShield(old.maxShield());
        } finally {
            event.getOriginal().invalidateCaps();
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            PlayerPropsPacket.send(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            PlayerPropsPacket.send(player);
        }
    }

    // ------------------------------------------------------------------ key + toggle

    /** Old {@code HbmPlayerProps.setKeyPressed} plus the toggles that used to live there. */
    public static void handleKey(Player player, HbmPlayerProps.Key key, boolean pressed) {
        HbmPlayerProps props = PlayerPropsCapability.get(player);
        if (props == null) return;
        boolean edge = !props.keyDown(key) && pressed;

        if (edge && key == HbmPlayerProps.Key.TOGGLE_JETPACK) {
            props.setBackpackEnabled(!props.backpackEnabled());
            inform(player, "hbm1201nuclear.info.jetpack", props.backpackEnabled());
            sync(player, props);
        } else if (edge && key == HbmPlayerProps.Key.TOGGLE_MAGNET) {
            props.setMagnetEnabled(!props.magnetEnabled());
            inform(player, "hbm1201nuclear.info.magnet", props.magnetEnabled());
            sync(player, props);
        } else if (edge && key == HbmPlayerProps.Key.TOGGLE_HUD) {
            props.setHudEnabled(!props.hudEnabled());
            inform(player, "hbm1201nuclear.info.hud", props.hudEnabled());
            sync(player, props);
        }

        props.setKeyDown(key, pressed);
    }

    private static void inform(Player player, String key, boolean on) {
        player.displayClientMessage(Component.translatable(key + (on ? "_on" : "_off"))
            .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED), true);
    }

    private static void sync(Player player, HbmPlayerProps props) {
        if (player instanceof net.minecraft.server.level.ServerPlayer server) {
            com.fireflytech.core.common.network.Network.CHANNEL.send(
                net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> server),
                PlayerPropsPacket.of(props));
        }
    }

    // ------------------------------------------------------------------ tick

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide) return;
        HbmPlayerProps props = PlayerPropsCapability.get(player);
        if (props == null) return;

        props.tickPlink();
        tickShield(player, props);
        tickDash(player, props);
    }

    // ------------------------------------------------------------------ shield

    /** Old {@code getEffectiveMaxShield}: the chestplate's kevlar shield mod adds to the cap. */
    public static float effectiveMaxShield(Player player) {
        HbmPlayerProps props = PlayerPropsCapability.get(player);
        float max = props == null ? 0.0F : props.maxShield();
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack mod = org.ffp.hbm1201nuclear.common.armor.ArmorModHandler.modOf(chest,
            org.ffp.hbm1201nuclear.common.armor.ArmorModType.KEVLAR);
        if (mod.getItem() instanceof org.ffp.hbm1201nuclear.common.item.mods.ShieldModItem
            shieldMod) {
            max += shieldMod.shield();
        }
        return max;
    }

    /** Old {@code EntityEffectHandler}: 0.005 shield per tick, 60 ticks after the last hit. */
    private static void tickShield(Player player, HbmPlayerProps props) {
        float max = effectiveMaxShield(player);
        if (props.shield() > max) props.setShield(max);
        if (props.shield() < max && player.tickCount > props.lastDamage() + 60) {
            int since = player.tickCount - (props.lastDamage() + 60);
            props.setShield(props.shield()
                + Math.min(max - props.shield(), 0.005F * since));
        }
    }

    /** Old {@code onEntityDamaged}: shield absorbs damage before armor mods run. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onShieldHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;
        HbmPlayerProps props = PlayerPropsCapability.get(player);
        if (props == null) return;
        if (props.shield() > 0.0F) {
            float reduce = Math.min(props.shield(), event.getAmount());
            props.setShield(props.shield() - reduce);
            event.setAmount(event.getAmount() - reduce);
        }
        props.setLastDamage(player.tickCount);
    }

    /** Old {@code EntityEffectHandler.handleDash}, server-side (the old ran on both sides). */
    private static void tickDash(Player player, HbmPlayerProps props) {
        props.setDashCount(0);

        int armorDashCount = 0;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof BismuthArmorItem bismuth && bismuth.hasFullSet(player)) {
            armorDashCount = bismuth.dashCount();
        }
        // Old IArmorModDash: cloud-in-a-bottle and friends add dashes without needing a set.
        int modDashCount = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = player.getItemBySlot(slot);
            if (!org.ffp.hbm1201nuclear.common.armor.ArmorModHandler.hasMods(armor)) continue;
            for (ItemStack mod : org.ffp.hbm1201nuclear.common.armor.ArmorModHandler
                .pryMods(armor)) {
                if (mod.getItem() instanceof org.ffp.hbm1201nuclear.common.item.ArmorModItem
                    armorMod) {
                    modDashCount += armorMod.dashes();
                }
            }
        }
        int totalDashCount = armorDashCount + modDashCount;

        if (totalDashCount * HbmPlayerProps.DASH_STAMINA_COST < props.stamina()) {
            props.setStamina(totalDashCount * HbmPlayerProps.DASH_STAMINA_COST);
        }
        if (totalDashCount <= 0) return;
        armorDashCount = totalDashCount;

        int perDash = HbmPlayerProps.DASH_STAMINA_COST;
        int stamina = props.stamina();
        props.setDashCount(armorDashCount);

        if (props.dashCooldown() <= 0) {
            if (props.keyDown(HbmPlayerProps.Key.DASH) && stamina >= perDash) {
                Vec3 look = player.getLookAngle();
                Vec3 strafe = look.yRot((float) (Math.PI / 2.0D));
                int forward = (int) Math.signum(player.zza);
                int sideways = (int) Math.signum(player.xxa);
                if (forward == 0 && sideways == 0) forward = 1;

                Vec3 motion = player.getDeltaMovement();
                Vec3 dash = new Vec3(look.x * forward + strafe.x * sideways, 0.0D,
                    look.z * forward + strafe.z * sideways);
                player.setDeltaMovement(motion.x + dash.x, 0.0D, motion.z + dash.z);
                player.fallDistance = 0.0F;
                // Server-side velocity changes need this to reach the client (old addVelocity).
                player.hurtMarked = true;
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    org.ffp.hbm1201machine.common.init.ModSounds.WEAPON_ROCKET_FLAME.get(),
                    SoundSource.PLAYERS, 1.0F, 1.0F);

                props.setDashCooldown(HbmPlayerProps.DASH_COOLDOWN_TICKS);
                stamina -= perDash;
            }
        } else {
            props.setDashCooldown(props.dashCooldown() - 1);
            // Old: a dash needs a fresh press; holding shift must not chain dashes.
            props.setKeyDown(HbmPlayerProps.Key.DASH, false);
        }

        if (stamina < props.dashCount() * perDash) {
            stamina++;
            if (stamina % perDash == perDash - 1) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    org.ffp.hbm1201machine.common.init.ModSounds.TECH_BOOP.get(),
                    SoundSource.PLAYERS, 1.0F,
                    1.0F + (1.0F / 12.0F) * (stamina / perDash));
                stamina++;
            }
        }
        props.setStamina(stamina);
    }
}
