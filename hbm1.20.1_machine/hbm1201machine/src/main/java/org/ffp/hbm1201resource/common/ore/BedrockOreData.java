package org.ffp.hbm1201resource.common.ore;

import java.util.List;

/**
 * 1.7.10 NTM 1.0.27 bedrock-ore data (CE {@code BedrockOreType} / {@code ItemBedrockOreNew} tables):
 * six ore types, each with two primary outputs and three byproduct groups (acid / solvent /
 * high-performance solvent), plus the 26 processing grades and their overlay traits.
 *
 * <p>Material ids are {@code MaterialData} ids; the port's {@code fragment_<material>} items are
 * the terminal material outputs.
 */
public final class BedrockOreData {

    public record Output(String material, int amount) {}

    public enum Trait {
        ROASTED, ARC, WASHED, CENTRIFUGED, SULFURIC, SOLVENT, RAD
    }

    /** One processing grade; {@code id} is also the item-id infix ({@code bedrock_ore_<id>_<type>}). */
    public record Grade(String id, String prefix, int tint, List<Trait> traits) {
        public String translationKey() {
            return "item.hbm1201resource.bedrock_ore.grade." + id;
        }
    }

    public record Type(String id, String display, String suffix, int color, int light, int dark,
                       Output primary1, Output primary2,
                       Output byproductAcid1, Output byproductAcid2, Output byproductAcid3,
                       Output byproductSolvent1, Output byproductSolvent2, Output byproductSolvent3,
                       Output byproductRad1, Output byproductRad2, Output byproductRad3) {
        public String translationKey() {
            return "item.hbm1201resource.bedrock_ore.type." + id;
        }

        public List<Output> outputs() {
            return List.of(primary1, primary2,
                byproductAcid1, byproductAcid2, byproductAcid3,
                byproductSolvent1, byproductSolvent2, byproductSolvent3,
                byproductRad1, byproductRad2, byproductRad3);
        }
    }

    private static Output o(String material, int amount) {
        return new Output(material, amount);
    }

    public static final List<Type> ALL = List.of(
        new Type("light", "Light Metal", "light", 0xFFFFFF, 0xFFFFFF, 0x353535,
            o("iron", 9), o("copper", 9),
            o("ilmenite", 6), o("bauxite", 9), o("cryolite", 3),
            o("chlorocalcite", 5), o("lithium", 5), o("sodium", 3),
            o("chlorocalcite", 6), o("lithium", 6), o("sodium", 6)),
        new Type("heavy", "Heavy Metal", "heavy", 0x868686, 0x868686, 0x000000,
            o("tungsten", 9), o("lead", 9),
            o("gold", 2), o("gold", 2), o("beryllium", 3),
            o("tungsten", 9), o("lead", 9), o("gold", 5),
            o("bismuth", 2), o("tantalium", 2), o("gold", 6)),
        new Type("rare", "Rare Earth", "rare", 0xE6E6B6, 0xE6E6B6, 0x1C1C00,
            o("cobalt", 5), o("rareearth", 5),
            o("boron", 5), o("lanthanium", 3), o("niobium", 4),
            o("neodymium", 3), o("strontium", 3), o("zirconium", 3),
            o("niobium", 5), o("neodymium", 5), o("strontium", 3)),
        new Type("actinide", "Actinide", "actinide", 0xC1C7BD, 0xC1C7BD, 0x2B3227,
            o("uranium", 4), o("thorium", 4),
            o("radium", 2), o("radium", 2), o("polonium", 2),
            o("radium", 2), o("radium", 2), o("polonium", 2),
            o("technetium", 1), o("technetium", 1), o("u238", 1)),
        new Type("nonmetal", "Non-Metal", "nonmetal", 0xAFAFAF, 0xAFAFAF, 0x0F0F0F,
            o("coal", 9), o("sulfur", 9),
            o("lignite", 9), o("kno", 6), o("fluorite", 6),
            o("phosphorus", 5), o("fluorite", 6), o("sulfur", 6),
            o("chlorocalcite", 6), o("silicon", 2), o("silicon", 2)),
        new Type("crystal", "Crystalline", "crystal", 0xE2FFFA, 0xE2FFFA, 0x1E8A77,
            o("redstone", 9), o("cinnabar", 4),
            o("sodalite", 9), o("asbestos", 6), o("diamond", 3),
            o("cinnabar", 3), o("asbestos", 5), o("emerald", 3),
            o("borax", 3), o("molysite", 3), o("sodalite", 9))
    );

    public static final List<Grade> GRADES = List.of(
        new Grade("base", "base", 0xFFFFFF, List.of()),
        new Grade("base_roasted", "base", 0xCFCFCF, List.of(Trait.ROASTED)),
        new Grade("base_washed", "base", 0xDBE2CB, List.of(Trait.WASHED)),
        new Grade("primary", "primary", 0xFFFFFF, List.of(Trait.CENTRIFUGED)),
        new Grade("primary_roasted", "primary", 0xCFCFCF, List.of(Trait.ROASTED)),
        new Grade("primary_sulfuric", "primary", 0xFFFFD3, List.of(Trait.SULFURIC)),
        new Grade("primary_nosulfuric", "primary", 0xD3D4FF, List.of(Trait.CENTRIFUGED, Trait.SULFURIC)),
        new Grade("primary_solvent", "primary", 0xD3F0FF, List.of(Trait.SOLVENT)),
        new Grade("primary_nosolvent", "primary", 0xFFDED3, List.of(Trait.CENTRIFUGED, Trait.SOLVENT)),
        new Grade("primary_rad", "primary", 0xECFFD3, List.of(Trait.RAD)),
        new Grade("primary_norad", "primary", 0xEBD3FF, List.of(Trait.CENTRIFUGED, Trait.RAD)),
        new Grade("primary_first", "primary", 0xFFD3D4, List.of(Trait.CENTRIFUGED)),
        new Grade("primary_second", "primary", 0xD3FFEB, List.of(Trait.CENTRIFUGED)),
        new Grade("crumbs", "crumbs", 0xFFFFFF, List.of(Trait.CENTRIFUGED)),
        new Grade("sulfuric_byproduct", "sulfuric", 0xFFFFFF, List.of(Trait.CENTRIFUGED, Trait.SULFURIC)),
        new Grade("sulfuric_roasted", "sulfuric", 0xCFCFCF, List.of(Trait.ROASTED, Trait.SULFURIC)),
        new Grade("sulfuric_arc", "sulfuric", 0xC3A2A2, List.of(Trait.ARC, Trait.SULFURIC)),
        new Grade("sulfuric_washed", "sulfuric", 0xDBE2CB, List.of(Trait.WASHED, Trait.SULFURIC)),
        new Grade("solvent_byproduct", "solvent", 0xFFFFFF, List.of(Trait.CENTRIFUGED, Trait.SOLVENT)),
        new Grade("solvent_roasted", "solvent", 0xCFCFCF, List.of(Trait.ROASTED, Trait.SOLVENT)),
        new Grade("solvent_arc", "solvent", 0xC3A2A2, List.of(Trait.ARC, Trait.SOLVENT)),
        new Grade("solvent_washed", "solvent", 0xDBE2CB, List.of(Trait.WASHED, Trait.SOLVENT)),
        new Grade("rad_byproduct", "rad", 0xFFFFFF, List.of(Trait.CENTRIFUGED, Trait.RAD)),
        new Grade("rad_roasted", "rad", 0xCFCFCF, List.of(Trait.ROASTED, Trait.RAD)),
        new Grade("rad_arc", "rad", 0xC3A2A2, List.of(Trait.ARC, Trait.RAD)),
        new Grade("rad_washed", "rad", 0xDBE2CB, List.of(Trait.WASHED, Trait.RAD))
    );

    public static final String DEFAULT_ID = "light";

    private BedrockOreData() {}

    public static Type byId(String id) {
        for (Type type : ALL) {
            if (type.id().equals(id)) return type;
        }
        return ALL.get(0);
    }

    public static Type bySuffix(String suffix) {
        for (Type type : ALL) {
            if (type.suffix().equals(suffix)) return type;
        }
        return ALL.get(0);
    }

    public static Type byMaterial(String material) {
        for (Type type : ALL) {
            if (type.primary1().material().equals(material)) return type;
        }
        return ALL.get(0);
    }

    public static Grade grade(String id) {
        for (Grade grade : GRADES) {
            if (grade.id().equals(id)) return grade;
        }
        return GRADES.get(0);
    }

    public static int gradeIndex(String id) {
        for (int i = 0; i < GRADES.size(); i++) {
            if (GRADES.get(i).id().equals(id)) return i;
        }
        return 0;
    }

    /** Flattened 1.20 id: {@code bedrock_ore_<grade>_<type>} (BASE is {@code bedrock_ore_base_<type>}). */
    public static String gradedItemId(Grade grade, Type type) {
        return "bedrock_ore_" + grade.id() + "_" + type.suffix();
    }
}
