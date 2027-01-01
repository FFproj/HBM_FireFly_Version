package org.ffp.hbm1201nuclear.client.armor;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.init.ModItems;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Old armour renderers kept one OBJ per suit plus a per-slot part/texture table. This class is
 * that table: it maps item → suit → slot → {@link ObjArmorModel}.
 */
public final class ObjArmorLayers {

    /**
     * One old {@code Armor*}/{@code renderStandard} declaration. Full suits have every slot;
     * helmet-only items (hat/no9) leave the limb groups null and use an empty body array.
     */
    private record Suit(String obj, String helmetTexture, String chestTexture, String armTexture,
                        String legTexture, String[] headGroups, String[] bodyGroups,
                        String leftArmGroup, String rightArmGroup, String leftLegGroup,
                        String rightLegGroup, String leftFootGroup, String rightFootGroup,
                        Map<String, String> headOverrides, Map<String, String> bodyOverrides) {

        Suit(String obj, String helmetTexture, String chestTexture, String armTexture,
             String legTexture, String[] headGroups, String[] bodyGroups,
             String leftArmGroup, String rightArmGroup, String leftLegGroup,
             String rightLegGroup, String leftFootGroup, String rightFootGroup) {
            this(obj, helmetTexture, chestTexture, armTexture, legTexture, headGroups,
                bodyGroups, leftArmGroup, rightArmGroup, leftLegGroup, rightLegGroup,
                leftFootGroup, rightFootGroup, null, null);
        }

        Suit(String obj, String helmetTexture, String chestTexture, String armTexture,
             String legTexture, String[] headGroups, String[] bodyGroups,
             String leftArmGroup, String rightArmGroup, String leftLegGroup,
             String rightLegGroup, String leftFootGroup, String rightFootGroup,
             Map<String, String> headOverrides) {
            this(obj, helmetTexture, chestTexture, armTexture, legTexture, headGroups,
                bodyGroups, leftArmGroup, rightArmGroup, leftLegGroup, rightLegGroup,
                leftFootGroup, rightFootGroup, headOverrides, null);
        }

        String headTexture(String group) {
            return headOverrides == null ? helmetTexture
                : headOverrides.getOrDefault(group, helmetTexture);
        }

        String bodyTexture(String group) {
            return bodyOverrides == null ? chestTexture
                : bodyOverrides.getOrDefault(group, chestTexture);
        }
    }

    private static final Suit T51 = new Suit("t51", "t51_helmet", "t51_chest", "t51_arm", "t51_leg",
        new String[]{"Helmet"}, new String[]{"Chest"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    private static final Suit HEV = new Suit("hev", "hev_helmet", "hev_chest", "hev_arm", "hev_leg",
        new String[]{"Head"}, new String[]{"Body"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftFoot", "RightFoot");

    private static final Suit RPA = new Suit("remnant", "rpa_helmet", "rpa_chest", "rpa_arm", "rpa_leg",
        new String[]{"Head"}, new String[]{"Body", "Fan", "Glow"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    private static final Suit NCRPA = new Suit("ncrpa", "ncrpa_helmet", "ncrpa_chest", "ncrpa_arm", "ncrpa_leg",
        new String[]{"Helmet", "Eyes"}, new String[]{"Chest"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    private static final Suit AJR = new Suit("ajr", "ajr_helmet", "ajr_chest", "ajr_arm", "ajr_leg",
        new String[]{"Head"}, new String[]{"Body"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    private static final Suit AJRO = new Suit("ajr", "ajro_helmet", "ajro_chest", "ajro_arm", "ajro_leg",
        new String[]{"Head"}, new String[]{"Body"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    private static final Suit DNS = new Suit("dnt", "dnt_helmet", "dnt_chest", "dnt_arm", "dnt_leg",
        new String[]{"Head"}, new String[]{"Body"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    private static final Suit ENVSUIT = new Suit("envsuit", "envsuit_helmet", "envsuit_chest",
        "envsuit_arm", "envsuit_leg", new String[]{"Helmet", "Lamps"}, new String[]{"Chest"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftFoot", "RightFoot");

    private static final Suit FAU = new Suit("fau", "fau_helmet", "fau_chest", "fau_arm", "fau_leg",
        new String[]{"Head"}, new String[]{"Body", "Cassette"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    private static final Suit TAURUN = new Suit("taurun", "taurun_helmet", "taurun_chest",
        "taurun_arm", "taurun_leg", new String[]{"Helmet"}, new String[]{"Chest"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    private static final Suit TRENCHMASTER = new Suit("trenchmaster", "trenchmaster_helmet",
        "trenchmaster_chest", "trenchmaster_arm", "trenchmaster_leg",
        new String[]{"Helmet", "Light"}, new String[]{"Chest"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    private static final Suit STEAMSUIT = new Suit("steamsuit", "steamsuit_helmet",
        "steamsuit_chest", "steamsuit_arm", "steamsuit_leg",
        new String[]{"Head"}, new String[]{"Body"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    /** Old {@code armor_dieselsuit} is {@code bnuuy.obj}; its textures are {@code bnuuy_*}. */
    private static final Suit DIESELSUIT = new Suit("bnuuy", "bnuuy_helmet", "bnuuy_chest",
        "bnuuy_arm", "bnuuy_leg", new String[]{"Head"}, new String[]{"Body"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftBoot", "RightBoot");

    /** Old {@code ModelHat}: the OBJ has one unnamed-ish group. */
    private static final Suit HAT = new Suit("hat", "hat", null, null, null,
        new String[]{"Cube_Cube.001"}, new String[0], null, null, null, null, null, null);

    /** Old {@code ModelNo9}: helmet + insignia (the flame lamp is only shown while toggled). */
    private static final Suit NO9 = new Suit("no9", "no9", null, null, null,
        new String[]{"Helmet", "Insignia"}, new String[0], null, null, null, null, null, null,
        Map.of("Insignia", "no9_insignia"));

    /**
     * Same model with the {@code Flame} lamp group; chosen when the helmet's {@code isOn} is set.
     * The lamp is drawn untextured in the old model, so it samples a 1×1 white texture and gets
     * the yellow-white emissive tint.
     */
    private static final Suit NO9_LIT = new Suit("no9", "no9", null, null, null,
        new String[]{"Helmet", "Insignia", "Flame"}, new String[0], null, null, null, null, null,
        null, Map.of("Insignia", "no9_insignia", "Flame", "white"));

    /** Old {@code ModelArmorBJ} type 0/1/2/3: eyepatch head, chest, arms, legs. */
    private static final Suit BJ = new Suit("bj", "bj_eyepatch", "bj_chest", "bj_arm", "bj_leg",
        new String[]{"Head"}, new String[]{"Body"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftFoot", "RightFoot");

    /** Old {@code ModelArmorBJ} type 5: the same chest plus the {@code Jetpack} group. */
    private static final Suit BJ_JETPACK = new Suit("bj", "bj_eyepatch", "bj_chest", "bj_arm",
        "bj_leg", new String[]{"Head"}, new String[]{"Body", "Jetpack"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftFoot", "RightFoot", null,
        Map.of("Jetpack", "bj_jetpack"));

    /** Old {@code ArmorBismuth}: one texture for every group. */
    private static final Suit BISMUTH = new Suit("bismuth", "bismuth", "bismuth", "bismuth",
        "bismuth", new String[]{"Head"}, new String[]{"Body"},
        "LeftArm", "RightArm", "LeftLeg", "RightLeg", "LeftFoot", "RightFoot");

    private static final List<Suit> ALL = List.of(T51, HEV, RPA, NCRPA, AJR, AJRO, DNS,
        ENVSUIT, FAU, TAURUN, TRENCHMASTER, STEAMSUIT, DIESELSUIT, HAT, NO9, NO9_LIT, BJ,
        BJ_JETPACK, BISMUTH);

    private static final Map<String, HumanoidModel<?>> CACHE = new HashMap<>();

    private ObjArmorLayers() {}

    /**
     * Parses every suit OBJ and checks that all groups its renderer asks for exist.
     *
     * @return {@code null} when every model is present, otherwise a short reason
     */
    public static String validate() {
        int quads = 0;
        for (Suit suit : ALL) {
            ArmorObj obj = ArmorObj.get(objLocation(suit));
            if (obj.groupCount() == 0) return "empty OBJ " + suit.obj();
            List<String> required = new ArrayList<>();
            required.addAll(List.of(suit.headGroups()));
            required.addAll(List.of(suit.bodyGroups()));
            addIfPresent(required, suit.leftArmGroup());
            addIfPresent(required, suit.rightArmGroup());
            addIfPresent(required, suit.leftLegGroup());
            addIfPresent(required, suit.rightLegGroup());
            addIfPresent(required, suit.leftFootGroup());
            addIfPresent(required, suit.rightFootGroup());
            for (String group : required) {
                if (!obj.hasGroup(group)) {
                    return "missing group " + group + " in " + suit.obj();
                }
            }
            quads += obj.quadCount();
        }
        org.ffp.hbm1201nuclear.Hbm1201nuclear.LOGGER.info(
            "[hbm-armor] OBJ check OK suits={} quads={}", ALL.size(), quads);
        return null;
    }

    private static void addIfPresent(List<String> list, String group) {
        if (group != null) list.add(group);
    }

    /** Returns the OBJ model for the stack, or {@code null} when it is not a power-armour piece. */
    public static HumanoidModel<?> modelFor(ItemStack stack, EquipmentSlot slot) {
        Suit suit = suitOf(stack.getItem());
        if (suit == null) return null;
        // Old ArmorNo9: the lamp renders only while the HUD toggle set the helmet's isOn flag.
        boolean lit = suit == NO9 && stack.hasTag()
            && stack.getTag().getBoolean(org.ffp.hbm1201nuclear.common.item.No9ArmorItem.NBT_ON);
        if (lit) suit = NO9_LIT;
        ArmorItem.Type type = ((ArmorItem) stack.getItem()).getType();
        // ajr/ajro share an OBJ and bj/bj_jetpack share one too, so key by the item id.
        String key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem())
            + ":" + type + (lit ? ":lit" : "");
        Suit chosen = suit;
        return CACHE.computeIfAbsent(key, k -> build(chosen, type));
    }

    private static HumanoidModel<?> build(Suit suit, ArmorItem.Type type) {
        return new ObjArmorModel(ArmorObj.get(objLocation(suit)), type, groups(suit, type));
    }

    private static ResourceLocation objLocation(Suit suit) {
        return new ResourceLocation("hbm1201nuclear", "models/armor/" + suit.obj() + ".obj");
    }

    private static List<ObjArmorModel.Group> groups(Suit suit, ArmorItem.Type type) {
        List<ObjArmorModel.Group> groups = new ArrayList<>();
        switch (type) {
            case HELMET -> {
                for (String name : suit.headGroups()) {
                    boolean emissive = suit == NO9_LIT && "Flame".equals(name);
                    groups.add(new ObjArmorModel.Group(name,
                        texture(suit.headTexture(name)), ObjArmorModel.Part.HEAD, emissive));
                }
            }
            case CHESTPLATE -> {
                for (String name : suit.bodyGroups()) {
                    groups.add(new ObjArmorModel.Group(name,
                        texture(suit.bodyTexture(name)), ObjArmorModel.Part.BODY));
                }
                if (suit.leftArmGroup() != null) {
                    groups.add(new ObjArmorModel.Group(suit.leftArmGroup(),
                        texture(suit.armTexture()), ObjArmorModel.Part.LEFT_ARM));
                }
                if (suit.rightArmGroup() != null) {
                    groups.add(new ObjArmorModel.Group(suit.rightArmGroup(),
                        texture(suit.armTexture()), ObjArmorModel.Part.RIGHT_ARM));
                }
            }
            case LEGGINGS -> {
                if (suit.leftLegGroup() != null) {
                    groups.add(new ObjArmorModel.Group(suit.leftLegGroup(),
                        texture(suit.legTexture()), ObjArmorModel.Part.LEFT_LEG));
                }
                if (suit.rightLegGroup() != null) {
                    groups.add(new ObjArmorModel.Group(suit.rightLegGroup(),
                        texture(suit.legTexture()), ObjArmorModel.Part.RIGHT_LEG));
                }
            }
            case BOOTS -> {
                if (suit.leftFootGroup() != null) {
                    groups.add(new ObjArmorModel.Group(suit.leftFootGroup(),
                        texture(suit.legTexture()), ObjArmorModel.Part.LEFT_LEG));
                }
                if (suit.rightFootGroup() != null) {
                    groups.add(new ObjArmorModel.Group(suit.rightFootGroup(),
                        texture(suit.legTexture()), ObjArmorModel.Part.RIGHT_LEG));
                }
            }
        }
        return groups;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("hbm1201nuclear", "textures/armor/" + name + ".png");
    }

    private static Suit suitOf(Item item) {
        if (inSet(item, ModItems.T51_SET)) return T51;
        if (inSet(item, ModItems.HEV_SET)) return HEV;
        if (inSet(item, ModItems.RPA_SET)) return RPA;
        if (inSet(item, ModItems.NCRPA_SET)) return NCRPA;
        if (inSet(item, ModItems.AJR_SET)) return AJR;
        if (inSet(item, ModItems.AJRO_SET)) return AJRO;
        if (inSet(item, ModItems.DNS_SET)) return DNS;
        if (inSet(item, ModItems.ENVSUIT_SET)) return ENVSUIT;
        if (inSet(item, ModItems.FAU_SET)) return FAU;
        if (inSet(item, ModItems.TAURUN_SET)) return TAURUN;
        if (inSet(item, ModItems.TRENCHMASTER_SET)) return TRENCHMASTER;
        if (inSet(item, ModItems.STEAMSUIT_SET)) return STEAMSUIT;
        if (inSet(item, ModItems.DIESELSUIT_SET)) return DIESELSUIT;
        if (item == ModItems.BJ_PLATE_JETPACK.get()) return BJ_JETPACK;
        if (inSet(item, ModItems.BJ_SET)) return BJ;
        if (inSet(item, ModItems.BISMUTH_SET)) return BISMUTH;
        if (item == ModItems.NOSSY_HAT.get()) return HAT;
        if (item == ModItems.NO9.get()) return NO9;
        return null;
    }

    private static boolean inSet(Item item, ModItems.ArmorSet set) {
        return item == set.helmet().get() || item == set.chest().get()
            || item == set.legs().get() || item == set.boots().get();
    }
}
