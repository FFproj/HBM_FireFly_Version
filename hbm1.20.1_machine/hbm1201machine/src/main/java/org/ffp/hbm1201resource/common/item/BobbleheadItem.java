package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ported legacy {@code BlockBobble} collectible figure, flattened into one item per type
 * (the 3D figure renderer / placeable block are not ported; the tooltip carries the old
 * right-click info screen text and the shredder turns each type into its plastic scrap).
 */
public class BobbleheadItem extends LegacyItem {

    public record Type(String id, String title, String contribution, String inscription, String scrap) {}

    private static final String BOB_INSCRIPTION =
        "I know where you live, " + System.getProperty("user.name", "player");

    /** Same order and data as CE {@code BlockBobble.BobbleType}, without the NONE placeholder. */
    public static final List<Type> ALL = List.of(
        new Type("strength", "Strength", null,
            "It's essential to give your arguments impact.", "bridge_bios"),
        new Type("perception", "Perception", null,
            "Only through observation will you perceive weakness.", "bridge_north"),
        new Type("endurance", "Endurance", null,
            "Always be ready to take one for the team.", "bridge_south"),
        new Type("charisma", "Charisma", null,
            "Nothing says pizzaz like a winning smile.", "bridge_io"),
        new Type("intelligence", "Intelligence", null,
            "It takes the smartest individuals to realize$there's always more to learn.", "bridge_bus"),
        new Type("agility", "Agility", null,
            "Never be afraid to dodge the sensitive issues.", "bridge_chipset"),
        new Type("luck", "Luck", null,
            "There's only one way to give 110%.", "bridge_cmos"),
        new Type("bob", "Robert \"The Bobcat\" Katzinsky",
            "HbMinecraft$Hbm's Nuclear Tech Mod", BOB_INSCRIPTION, "cpu_socket"),
        new Type("frizzle", "Frooz", "Weapon models", "BLOOD IS FUEL", "cpu_clock"),
        new Type("pu238", "Pu-238", "Improved Tom impact mechanics", null, "cpu_register"),
        new Type("vt", "VT-6/24", "Balefire warhead model and general texturework",
            "You cannot unfuck a horse.", "cpu_ext"),
        new Type("doc", "The Doctor", "Russian localization, lunar miner",
            "Perhaps the moon rocks were too expensive", "cpu_cache"),
        new Type("bluehat", "The Blue Hat", "Textures",
            "payday 2's deagle freeaim champ of the year 2022", "mem_16k_a"),
        new Type("pheo", "Pheo", "Deuterium machines, tantalium textures, Reliant Rocket",
            "RUN TO THE BEDROOM, ON THE SUITCASE ON THE LEFT,$YOU'LL FIND MY FAVORITE AXE", "mem_16k_b"),
        new Type("adam29", "Adam29", "Ethanol, liquid petroleum gas",
            "You know, nukes are really quite beatiful.$It's like watching a star be born for a split second.",
            "mem_16k_c"),
        new Type("uffr", "UFFR", "All sorts of things from his PR", "fried shrimp", "mem_socket"),
        new Type("vaer", "vaer", "ZIRNOX",
            "taken de family out to the weekend cigarette festival", "mem_16k_d"),
        new Type("nos", "Dr Nostalgia", "SSG and Vortex models",
            "Take a picture, I'ma pose, paparazzi$I've been drinking, moving like a zombie", "board_transistor"),
        new Type("drillgon", "Drillgon200", "1.12 Port", null, "cpu_logic"),
        new Type("cirno", "Cirno", "the only multi layered skin i had", "No brain. Head empty.", "board_blank"),
        new Type("microwave", "Microwave", "OC Compatibility and massive RBMK/packet optimizations",
            "they call me the food heater$john optimization", "board_converter"),
        new Type("peep", "Peep", "Coilgun, Leadburster and Congo Lake models, BDCL QC",
            "Fluffy ears can't hide in ash, nor snow.", "card_board"),
        new Type("mellow", "MELLOWARPEGGIATION", "NBT Structures, industrial lighting, animation tools",
            "Make something cool now, ask for permission later.", "card_processor"),
        new Type("abel", "Abel1502", "Abilities GUI, optimizations and many QoL improvements",
            "NANTO SUBARASHII", "cpu_register"),
        new Type("movblock", "movblock",
            "NTM NEXT, threaded nuke, threaded chunk radiation,$inventory hazards delta tracking,"
                + "$blockentity-less multiblock, nodegraph;$part of NTM CE and NTM-Continuum",
            "In three dimensions!", "cpu_logic"),
        new Type("leafia", "りー (Ri/Leafia)",
            "Custom Control Panel shenanigans$and porting (such as RoR panels) since 2026",
            "Control panel #1 sniffer$Also 1.12.2 sniffer$$This was the best I could model", "board_blank"),
        new Type("hacker6329", "Hacker6329", "Partially fillable fluid barrels and some fixes.",
            "\"movblock i told you my v2 system wasn't the issue.\"", "card_board"),
        new Type("eos", "EOS", "Ported some stuff. Refactor code", "string[0] = EOS;", "mem_16k_a"),
        new Type("golem", "TheOriginalGolem",
            "NTM: Continuum, Boxy, various other warfactory projects,$previously maintained the 1.12 reloaded port.",
            "mixin hell", "cpu_cache"),
        new Type("norwood", "MrNorwood",
            "NTM:CE, involved in both NTM: NEXT and NTM: Continuum,$and the Warfactory project as a whole.",
            "\"NTM sucks, Notch is fat, and Warfactory won.\"", "cpu_clock"),
        new Type("silentyeti", "SilentYeti",
            "Warfactory Media Manager, did some porting on NTM:CE,$rebalanced Glider Jetpack, #1 playtester",
            "\"My Shrine will stand in Memory of my Glory\"", "cpu_register"),
        new Type("clawd", "Clawd", "#1 Slop producer. Automated Testing.",
            "Unfortunately your request goes against our $terms of service.$$Model made by Claude.",
            "card_processor")
    );

    private final Type type;

    public BobbleheadItem(Properties properties, Type type) {
        super(properties, "bobblehead_" + type.id());
        this.type = type;
    }

    public Type type() {
        return type;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.literal(type.title()).withStyle(ChatFormatting.GOLD));
        if (type.contribution() != null) {
            for (String line : type.contribution().split("\\$", -1)) {
                tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
            }
        }
        if (type.inscription() != null) {
            for (String line : type.inscription().split("\\$", -1)) {
                tooltip.add(Component.literal(line).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            }
        }
    }
}
