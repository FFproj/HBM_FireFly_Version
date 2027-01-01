package org.ffp.hbm1201machine.common.init;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.item.BatteryItem;
import org.ffp.hbm1201machine.common.item.BreedingRod;
import org.ffp.hbm1201machine.common.item.DriveItem;
import org.ffp.hbm1201machine.common.item.ReactorSensorItem;
import org.ffp.hbm1201machine.common.item.DriveType;
import org.ffp.hbm1201machine.common.item.RbmkBlockItem;
import org.ffp.hbm1201machine.common.item.DesignatorItem;
import org.ffp.hbm1201machine.common.item.FluidConfiguratorItem;
import org.ffp.hbm1201machine.common.item.AnchorRemoteItem;
import org.ffp.hbm1201machine.common.item.FelCrystalItem;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.item.GuideBookItem;
import org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod;
import org.ffp.hbm1201machine.common.item.ItemRttyDesignator;
import org.ffp.hbm1201machine.common.item.ItemRttyPager;
import org.ffp.hbm1201machine.common.item.LaunchPadItem;
import org.ffp.hbm1201machine.common.ror.RadioTorchItem;
import org.ffp.hbm1201machine.common.item.ItemRbmkLid;
import org.ffp.hbm1201machine.common.item.ItemRbmkTool;
import org.ffp.hbm1201machine.common.item.KeyPinItem;
import org.ffp.hbm1201machine.common.rbmk.RbmkContent;
import org.ffp.hbm1201machine.common.item.LinkerItem;
import org.ffp.hbm1201machine.common.item.MachineBlockItem;
import org.ffp.hbm1201machine.common.item.MirrorToolItem;
import org.ffp.hbm1201machine.common.item.NetworkAnalyzerItem;
import org.ffp.hbm1201machine.common.item.RadarLinkerItem;
import org.ffp.hbm1201machine.common.item.RtgPelletItem;
import org.ffp.hbm1201machine.common.item.WasteItem;
import org.ffp.hbm1201machine.common.item.SatChipItem;
import org.ffp.hbm1201machine.common.item.ItemSatInterface;
import org.ffp.hbm1201machine.common.item.ItemSatDesignator;
import org.ffp.hbm1201machine.common.item.ToolTier;
import org.ffp.hbm1201machine.common.item.ability.AbilityAxeItem;
import org.ffp.hbm1201machine.common.item.ability.AbilityPickaxeItem;
import org.ffp.hbm1201machine.common.item.ability.AbilityShovelItem;
import org.ffp.hbm1201machine.common.item.ability.ToolAbilitySpec;
import org.ffp.hbm1201machine.common.item.ability.ToolAbilitySpecs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Item registry for the machine module. */
public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, Hbm1201machine.MODID);

    private static Item.Properties basic() {
        return new Item.Properties();
    }

    /** Opens the Patchouli guide book ({@code hbm1201machine:guide}) when Patchouli is present. */
    public static final RegistryObject<Item> GUIDE_BOOK = ITEMS.register("guide_book",
        () -> new GuideBookItem(new Item.Properties()));

    // --- block items (same registry id as the block, different registry) ---
    public static final RegistryObject<BlockItem> GENERATOR = ITEMS.register("generator",
        () -> new BlockItem(ModBlocks.GENERATOR.get(), basic()));
    public static final RegistryObject<BlockItem> ELECTRIC_FURNACE = ITEMS.register("electric_furnace",
        () -> new BlockItem(ModBlocks.ELECTRIC_FURNACE.get(), basic()));
    public static final RegistryObject<BlockItem> CABLE = ITEMS.register("cable",
        () -> new BlockItem(ModBlocks.CABLE.get(), basic()));
    public static final RegistryObject<BlockItem> CABLE_MV = ITEMS.register("cable_mv",
        () -> new BlockItem(ModBlocks.CABLE_MV.get(), basic()));
    public static final RegistryObject<BlockItem> CABLE_HV = ITEMS.register("cable_hv",
        () -> new BlockItem(ModBlocks.CABLE_HV.get(), basic()));
    public static final RegistryObject<BlockItem> CABLE_EV = ITEMS.register("cable_ev",
        () -> new BlockItem(ModBlocks.CABLE_EV.get(), basic()));
    public static final RegistryObject<BlockItem> CABLE_CLASSIC = ITEMS.register("red_cable_classic",
        () -> new BlockItem(ModBlocks.CABLE_CLASSIC.get(), basic()));
    @SuppressWarnings("unchecked")
    public static final RegistryObject<BlockItem>[] CABLE_BOXES = new RegistryObject[5];
    static {
        for (int size = 0; size < 5; size++) {
            final int s = size;
            CABLE_BOXES[s] = ITEMS.register("red_cable_box_" + s,
                () -> new BlockItem(ModBlocks.CABLE_BOXES[s].get(), basic()));
        }
    }
    public static final RegistryObject<BlockItem> CRUSHER = ITEMS.register("crusher",
        () -> new BlockItem(ModBlocks.CRUSHER.get(), basic()));
    public static final RegistryObject<BlockItem> FLUID_PIPE = ITEMS.register("fluid_pipe",
        () -> new BlockItem(ModBlocks.FLUID_PIPE.get(), basic()));

    /** Old box duct items, indexed [material][size]. */
    @SuppressWarnings("unchecked")
    public static final RegistryObject<BlockItem>[][] BOX_DUCTS =
        new RegistryObject[3][5];

    static {
        String[] materials = {"silver", "copper", "white"};
        for (int material = 0; material < materials.length; material++) {
            for (int size = 0; size < 5; size++) {
                final int m = material;
                final int s = size;
                BOX_DUCTS[m][s] = ITEMS.register(
                    "fluid_duct_box_" + materials[m] + "_" + s,
                    () -> new BlockItem(ModBlocks.BOX_DUCTS[m][s].get(), basic()));
            }
        }
    }

    /** Old exhaust box duct items, indexed by size. */
    @SuppressWarnings("unchecked")
    public static final RegistryObject<BlockItem>[] EXHAUST_DUCTS =
        new RegistryObject[5];

    static {
        for (int size = 0; size < 5; size++) {
            final int s = size;
            EXHAUST_DUCTS[s] = ITEMS.register("fluid_duct_exhaust_" + s,
                () -> new BlockItem(ModBlocks.EXHAUST_DUCTS[s].get(), basic()));
        }
    }

    public static final RegistryObject<BlockItem> PIPE_ANCHOR = ITEMS.register("pipe_anchor",
        () -> new BlockItem(ModBlocks.PIPE_ANCHOR.get(), basic()));
    public static final RegistryObject<BlockItem> EXHAUST_PIPE_ANCHOR = ITEMS.register("exhaust_pipe_anchor",
        () -> new BlockItem(ModBlocks.EXHAUST_PIPE_ANCHOR.get(), basic()));
    public static final RegistryObject<BlockItem> GAUGE_DUCT = ITEMS.register("fluid_duct_gauge",
        () -> new BlockItem(ModBlocks.GAUGE_DUCT.get(), basic()));
    public static final RegistryObject<BlockItem> PAINTABLE_DUCT = ITEMS.register("fluid_duct_paintable",
        () -> new BlockItem(ModBlocks.PAINTABLE_DUCT.get(), basic()));
    public static final RegistryObject<BlockItem> GAUGE_CABLE = ITEMS.register("red_cable_gauge",
        () -> new BlockItem(ModBlocks.GAUGE_CABLE.get(), basic()));
    public static final RegistryObject<BlockItem> PAINTABLE_CABLE = ITEMS.register("red_cable_paintable",
        () -> new BlockItem(ModBlocks.PAINTABLE_CABLE.get(), basic()));
    public static final RegistryObject<BlockItem> FLOW_CONTROL_PUMP = ITEMS.register("flow_control_pump",
        () -> new BlockItem(ModBlocks.FLOW_CONTROL_PUMP.get(), basic()));
    public static final RegistryObject<BlockItem> ITEM_PIPE = ITEMS.register("item_pipe",
        () -> new BlockItem(ModBlocks.ITEM_PIPE.get(), basic()));
    public static final RegistryObject<BlockItem> ITEM_ENDPOINT = ITEMS.register("item_endpoint",
        () -> new BlockItem(ModBlocks.ITEM_ENDPOINT.get(), basic()));
    public static final RegistryObject<BlockItem> PRESS_PREHEATER = ITEMS.register("press_preheater",
        () -> new BlockItem(ModBlocks.PRESS_PREHEATER.get(), basic()));

    // --- RBMK R1 blocks + fuel rods -----------------------------------------------------------
    public static final RegistryObject<BlockItem> RBMK_BLANK = ITEMS.register("rbmk_blank",
        () -> new RbmkBlockItem(ModBlocks.RBMK_BLANK.get(), basic()));
    public static final RegistryObject<BlockItem> PRIBRIS = ITEMS.register("pribris",
        () -> new BlockItem(ModBlocks.PRIBRIS.get(), basic()));
    public static final RegistryObject<BlockItem> PRIBRIS_BURNING = ITEMS.register("pribris_burning",
        () -> new BlockItem(ModBlocks.PRIBRIS_BURNING.get(), basic()));
    public static final RegistryObject<BlockItem> PRIBRIS_RADIATING =
        ITEMS.register("pribris_radiating",
            () -> new BlockItem(ModBlocks.PRIBRIS_RADIATING.get(), basic()));
    public static final RegistryObject<BlockItem> PRIBRIS_DIGAMMA = ITEMS.register("pribris_digamma",
        () -> new BlockItem(ModBlocks.PRIBRIS_DIGAMMA.get(), basic()));
    public static final RegistryObject<BlockItem> BLOCK_FOAM = ITEMS.register("block_foam",
        () -> new BlockItem(ModBlocks.BLOCK_FOAM.get(), basic()));
    public static final RegistryObject<BlockItem> FOAM_LAYER = ITEMS.register("foam_layer",
        () -> new BlockItem(ModBlocks.FOAM_LAYER.get(), basic()));
    public static final RegistryObject<BlockItem> SAND_BORON_LAYER =
        ITEMS.register("sand_boron_layer",
            () -> new BlockItem(ModBlocks.SAND_BORON_LAYER.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_MODERATOR = ITEMS.register("rbmk_moderator",
        () -> new RbmkBlockItem(ModBlocks.RBMK_MODERATOR.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_REFLECTOR = ITEMS.register("rbmk_reflector",
        () -> new RbmkBlockItem(ModBlocks.RBMK_REFLECTOR.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_ABSORBER = ITEMS.register("rbmk_absorber",
        () -> new RbmkBlockItem(ModBlocks.RBMK_ABSORBER.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_ROD = ITEMS.register("rbmk_rod",
        () -> new RbmkBlockItem(ModBlocks.RBMK_ROD.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_ROD_MOD =
        ITEMS.register("rbmk_rod_mod",
            () -> new RbmkBlockItem(ModBlocks.RBMK_ROD_MOD.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_ROD_REASIM =
        ITEMS.register("rbmk_rod_reasim",
            () -> new RbmkBlockItem(ModBlocks.RBMK_ROD_REASIM.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_ROD_REASIM_MOD =
        ITEMS.register("rbmk_rod_reasim_mod",
            () -> new RbmkBlockItem(ModBlocks.RBMK_ROD_REASIM_MOD.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_CONTROL = ITEMS.register("rbmk_control",
        () -> new RbmkBlockItem(ModBlocks.RBMK_CONTROL.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_CONTROL_MOD =
        ITEMS.register("rbmk_control_mod",
            () -> new RbmkBlockItem(ModBlocks.RBMK_CONTROL_MOD.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_CONTROL_REASIM =
        ITEMS.register("rbmk_control_reasim",
            () -> new RbmkBlockItem(ModBlocks.RBMK_CONTROL_REASIM.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_CONTROL_REASIM_AUTO =
        ITEMS.register("rbmk_control_reasim_auto",
            () -> new RbmkBlockItem(ModBlocks.RBMK_CONTROL_REASIM_AUTO.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_CONSOLE = ITEMS.register("rbmk_console",
        () -> new RbmkBlockItem(ModBlocks.RBMK_CONSOLE.get(), basic()));
    public static final RegistryObject<BlockItem> MISSILE_ASSEMBLY =
        ITEMS.register("machine_missile_assembly",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.MISSILE_ASSEMBLY.get(),
                basic()));
    public static final RegistryObject<BlockItem> LAUNCH_TABLE =
        ITEMS.register("launch_table",
            () -> new LaunchPadItem(ModBlocks.LAUNCH_TABLE.get(), basic()));
    public static final RegistryObject<BlockItem> COMPACT_LAUNCHER =
        ITEMS.register("compact_launcher",
            () -> new LaunchPadItem(ModBlocks.COMPACT_LAUNCHER.get(), basic()));
    public static final RegistryObject<BlockItem> LAUNCH_PAD =
        ITEMS.register("launch_pad",
            () -> new LaunchPadItem(ModBlocks.LAUNCH_PAD.get(), basic()));
    public static final RegistryObject<BlockItem> LAUNCH_PAD_LARGE =
        ITEMS.register("launch_pad_large",
            () -> new LaunchPadItem(ModBlocks.LAUNCH_PAD_LARGE.get(), basic()));
    public static final RegistryObject<BlockItem> LAUNCH_PAD_RUSTED =
        ITEMS.register("launch_pad_rusted",
            () -> new LaunchPadItem(ModBlocks.LAUNCH_PAD_RUSTED.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_CHEKHOV =
        ITEMS.register("turret_chekhov",
            () -> new org.ffp.hbm1201machine.common.item.TurretChekhovItem(
                ModBlocks.TURRET_CHEKHOV.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_SENTRY =
        ITEMS.register("turret_sentry",
            () -> new org.ffp.hbm1201machine.common.item.TurretSentryItem(
                ModBlocks.TURRET_SENTRY.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_FRITZ =
        ITEMS.register("turret_fritz",
            () -> new org.ffp.hbm1201machine.common.item.TurretFritzItem(
                ModBlocks.TURRET_FRITZ.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_RICHARD =
        ITEMS.register("turret_richard",
            () -> new org.ffp.hbm1201machine.common.item.TurretRichardItem(
                ModBlocks.TURRET_RICHARD.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_JEREMY =
        ITEMS.register("turret_jeremy",
            () -> new org.ffp.hbm1201machine.common.item.TurretJeremyItem(
                ModBlocks.TURRET_JEREMY.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_FRIENDLY =
        ITEMS.register("turret_friendly",
            () -> new org.ffp.hbm1201machine.common.item.TurretFriendlyItem(
                ModBlocks.TURRET_FRIENDLY.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_HOWARD =
        ITEMS.register("turret_howard",
            () -> new org.ffp.hbm1201machine.common.item.TurretHowardItem(
                ModBlocks.TURRET_HOWARD.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_MAXWELL =
        ITEMS.register("turret_maxwell",
            () -> new org.ffp.hbm1201machine.common.item.TurretMaxwellItem(
                ModBlocks.TURRET_MAXWELL.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_TAUON =
        ITEMS.register("turret_tauon",
            () -> new org.ffp.hbm1201machine.common.item.TurretTauonItem(
                ModBlocks.TURRET_TAUON.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_HIMARS =
        ITEMS.register("turret_himars",
            () -> new org.ffp.hbm1201machine.common.item.TurretHimarsItem(
                ModBlocks.TURRET_HIMARS.get(), basic()));
    public static final RegistryObject<BlockItem> TURRET_ARTY =
        ITEMS.register("turret_arty",
            () -> new org.ffp.hbm1201machine.common.item.TurretArtyItem(
                ModBlocks.TURRET_ARTY.get(), basic()));
    /** Old {@code ItemTurretBiometry}: whitelists player names on a turret. */
    public static final RegistryObject<Item> TURRET_CHIP =
        ITEMS.register("turret_chip",
            () -> new org.ffp.hbm1201machine.common.item.ItemTurretChip(
                new Item.Properties().stacksTo(1)));

    public static boolean isTurretChip(ItemStack stack) {
        return stack.is(TURRET_CHIP.get());
    }
    /** First turret ammo slice: one .50 BMG round burns per Chekhov shot. */
    public static final RegistryObject<Item> AMMO_BMG50 =
        ITEMS.register("ammo_bmg50", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_BMG50_SP =
        ITEMS.register("ammo_bmg50_sp", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_BMG50_JHP =
        ITEMS.register("ammo_bmg50_jhp", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_BMG50_AP =
        ITEMS.register("ammo_bmg50_ap", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_BMG50_DU =
        ITEMS.register("ammo_bmg50_du", () -> new Item(basic()));

    /** The .50 BMG family accepted by the Chekhov turret. */
    public static boolean isBmg50Ammo(ItemStack stack) {
        return stack.is(AMMO_BMG50.get())
            || stack.is(AMMO_BMG50_SP.get())
            || stack.is(AMMO_BMG50_JHP.get())
            || stack.is(AMMO_BMG50_AP.get())
            || stack.is(AMMO_BMG50_DU.get());
    }

    /** Old XFactory50 damage spread: SP < FMJ < JHP < AP < DU. */
    public static float bmg50Damage(ItemStack stack) {
        if (stack.is(AMMO_BMG50_DU.get())) return 16.0F;
        if (stack.is(AMMO_BMG50_AP.get())) return 14.0F;
        if (stack.is(AMMO_BMG50_JHP.get())) return 12.0F;
        if (stack.is(AMMO_BMG50_SP.get())) return 8.0F;
        return 10.0F;
    }

    /** 9mm family used by the Sentry turret (old {@code EnumAmmo.P9_*}). */
    public static final RegistryObject<Item> AMMO_9MM_SP =
        ITEMS.register("ammo_9mm_sp", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_9MM_FMJ =
        ITEMS.register("ammo_9mm_fmj", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_9MM_JHP =
        ITEMS.register("ammo_9mm_jhp", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_9MM_AP =
        ITEMS.register("ammo_9mm_ap", () -> new Item(basic()));

    public static boolean is9mmAmmo(ItemStack stack) {
        return stack.is(AMMO_9MM_SP.get())
            || stack.is(AMMO_9MM_FMJ.get())
            || stack.is(AMMO_9MM_JHP.get())
            || stack.is(AMMO_9MM_AP.get());
    }

    /** 5.56mm family used by the Friendly turret (old {@code XFactory556mm}). */
    public static final RegistryObject<Item> AMMO_556_SP =
        ITEMS.register("ammo_556_sp", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_556_FMJ =
        ITEMS.register("ammo_556_fmj", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_556_JHP =
        ITEMS.register("ammo_556_jhp", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_556_AP =
        ITEMS.register("ammo_556_ap", () -> new Item(basic()));

    public static boolean is556Ammo(ItemStack stack) {
        return stack.is(AMMO_556_SP.get())
            || stack.is(AMMO_556_FMJ.get())
            || stack.is(AMMO_556_JHP.get())
            || stack.is(AMMO_556_AP.get());
    }

    /** Old XFactory556mm multipliers on the Friendly's 5 base damage. */
    public static float ammo556Damage(ItemStack stack) {
        if (stack.is(AMMO_556_JHP.get())) return 7.5F;
        if (stack.is(AMMO_556_AP.get())) return 6.25F;
        if (stack.is(AMMO_556_FMJ.get())) return 4.0F;
        return 5.0F;
    }

    /** Arty emplacement shells (old {@code ammo_arty}; first slice has classic + HE). */
    public static final RegistryObject<Item> AMMO_ARTY_CLASSIC =
        ITEMS.register("ammo_arty_classic", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_ARTY_HE =
        ITEMS.register("ammo_arty_he", () -> new Item(basic()));

    public static boolean isArtyAmmo(ItemStack stack) {
        return stack.is(AMMO_ARTY_CLASSIC.get()) || stack.is(AMMO_ARTY_HE.get());
    }

    public static float artyDamage(ItemStack stack) {
        return stack.is(AMMO_ARTY_HE.get()) ? 75.0F : 50.0F;
    }

    public static float artyRadius(ItemStack stack) {
        return stack.is(AMMO_ARTY_HE.get()) ? 12.0F : 10.0F;
    }

    /** Old Arty CLASSIC explosion passed {@code breaksBlocks=false}; only HE carves terrain. */
    public static boolean artyBreaksBlocks(ItemStack stack) {
        return stack.is(AMMO_ARTY_HE.get());
    }

    /** Tauon accelerator rounds (old {@code EnumAmmo.TAU_URANIUM}). */
    public static final RegistryObject<Item> AMMO_TAU_URANIUM =
        ITEMS.register("ammo_tau_uranium", () -> new Item(basic()));

    public static boolean isTauAmmo(ItemStack stack) {
        return stack.is(AMMO_TAU_URANIUM.get());
    }

    /** Old {@code TURRET_TAUON_DAMAGE} default; the turret rolls {@code *(1..1.33)} per shot. */
    public static float tauDamage(ItemStack stack) {
        return 30.0F;
    }

    /** HIMARS pods (old {@code ItemAmmoHIMARS.itemTypes}); order matches the old subtype ids. */
    public static final int HIMARS_STANDARD = 0;
    public static final int HIMARS_SINGLE = 1;
    public static final int HIMARS_HE = 2;
    public static final int HIMARS_WP = 3;
    public static final int HIMARS_TB = 4;
    public static final int HIMARS_SINGLE_TB = 5;
    public static final int HIMARS_MINI_NUKE = 6;
    public static final int HIMARS_LAVA = 7;
    public static final int HIMARS_TYPES = 8;

    public static final RegistryObject<Item> AMMO_HIMARS_STANDARD =
        ITEMS.register("ammo_himars_standard", () -> new Item(basic().stacksTo(1)));
    public static final RegistryObject<Item> AMMO_HIMARS_SINGLE =
        ITEMS.register("ammo_himars_single", () -> new Item(basic().stacksTo(1)));
    public static final RegistryObject<Item> AMMO_HIMARS_HE =
        ITEMS.register("ammo_himars_he", () -> new Item(basic().stacksTo(1)));
    public static final RegistryObject<Item> AMMO_HIMARS_WP =
        ITEMS.register("ammo_himars_wp", () -> new Item(basic().stacksTo(1)));
    public static final RegistryObject<Item> AMMO_HIMARS_TB =
        ITEMS.register("ammo_himars_tb", () -> new Item(basic().stacksTo(1)));
    public static final RegistryObject<Item> AMMO_HIMARS_SINGLE_TB =
        ITEMS.register("ammo_himars_single_tb", () -> new Item(basic().stacksTo(1)));
    public static final RegistryObject<Item> AMMO_HIMARS_MINI_NUKE =
        ITEMS.register("ammo_himars_mini_nuke", () -> new Item(basic().stacksTo(1)));
    public static final RegistryObject<Item> AMMO_HIMARS_LAVA =
        ITEMS.register("ammo_himars_lava", () -> new Item(basic().stacksTo(1)));

    public static boolean isHimarsAmmo(ItemStack stack) {
        return himarsType(stack) >= 0;
    }

    /** Old subtype id of a HIMARS pod, or -1. */
    public static int himarsType(ItemStack stack) {
        if (stack.is(AMMO_HIMARS_STANDARD.get())) return HIMARS_STANDARD;
        if (stack.is(AMMO_HIMARS_SINGLE.get())) return HIMARS_SINGLE;
        if (stack.is(AMMO_HIMARS_HE.get())) return HIMARS_HE;
        if (stack.is(AMMO_HIMARS_WP.get())) return HIMARS_WP;
        if (stack.is(AMMO_HIMARS_TB.get())) return HIMARS_TB;
        if (stack.is(AMMO_HIMARS_SINGLE_TB.get())) return HIMARS_SINGLE_TB;
        if (stack.is(AMMO_HIMARS_MINI_NUKE.get())) return HIMARS_MINI_NUKE;
        if (stack.is(AMMO_HIMARS_LAVA.get())) return HIMARS_LAVA;
        return -1;
    }

    /** Old {@code HIMARSRocket.amount}: six rockets per standard pod, one per 610 mm pod. */
    public static int himarsAmount(int type) {
        return type == HIMARS_SINGLE || type == HIMARS_SINGLE_TB ? 1 : 6;
    }

    /** Explosion radius of a HIMARS warhead (old VNT sizes 20 / 50). */
    public static float himarsRadius(int type) {
        return switch (type) {
            case HIMARS_SINGLE -> 30.0F;
            case HIMARS_SINGLE_TB -> 35.0F;
            // Old ExplosionNukeSmall.PARAMS_MEDIUM: blastRadius 20, killRadius 55.
            case HIMARS_MINI_NUKE -> 20.0F;
            case HIMARS_TB -> 20.0F;
            default -> 15.0F;
        };
    }

    /**
     * Old {@code breaksBlocks} flag: standard and WP pods only damage entities. The mini nuke runs
     * through {@code ExplosionNukeSmall}'s {@code ExplosionNT} (NODROP, but not NODESTROY), so it
     * does carve terrain.
     */
    public static boolean himarsBreaksBlocks(int type) {
        return type != HIMARS_STANDARD && type != HIMARS_WP;
    }

    /**
     * WP, thermobaric and lava warheads set the impact area on fire. The mini nuke's fire comes
     * from {@code SmallNukeBlast.explodeBlocks} (old {@code ExAttrib.FIRE} over the crater).
     */
    public static boolean himarsIgnites(int type) {
        return type == HIMARS_WP || type == HIMARS_TB || type == HIMARS_SINGLE_TB
            || type == HIMARS_LAVA;
    }

    /** Howard CIWS 30mm ammunition (old {@code ammo_dgk}). */
    public static final RegistryObject<Item> AMMO_DGK =
        ITEMS.register("ammo_dgk", () -> new Item(basic()));

    public static boolean isDgkAmmo(ItemStack stack) {
        return stack.is(AMMO_DGK.get());
    }

    /** Richard turret rockets (old {@code XFactoryRocket.rocket_ml}). */
    public static final RegistryObject<Item> AMMO_ROCKET_HE =
        ITEMS.register("ammo_rocket_he", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_ROCKET_HEAT =
        ITEMS.register("ammo_rocket_heat", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_ROCKET_DEMO =
        ITEMS.register("ammo_rocket_demo", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_ROCKET_INC =
        ITEMS.register("ammo_rocket_inc", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_ROCKET_PHOSPHORUS =
        ITEMS.register("ammo_rocket_phosphorus", () -> new Item(basic()));

    public static boolean isRocketAmmo(ItemStack stack) {
        return stack.is(AMMO_ROCKET_HE.get())
            || stack.is(AMMO_ROCKET_HEAT.get())
            || stack.is(AMMO_ROCKET_DEMO.get())
            || stack.is(AMMO_ROCKET_INC.get())
            || stack.is(AMMO_ROCKET_PHOSPHORUS.get());
    }

    /** Old rocket damage multipliers on the Richard's 30 base damage. */
    public static float rocketDamage(ItemStack stack) {
        if (stack.is(AMMO_ROCKET_HEAT.get())) return 15.0F;
        if (stack.is(AMMO_ROCKET_DEMO.get()) || stack.is(AMMO_ROCKET_INC.get())
            || stack.is(AMMO_ROCKET_PHOSPHORUS.get())) return 22.5F;
        return 30.0F;
    }

    /** Explosion radius / fire flag of a Richard rocket. */
    public static float rocketRadius(ItemStack stack) {
        if (stack.is(AMMO_ROCKET_HEAT.get())) return 3.5F;
        if (stack.is(AMMO_ROCKET_DEMO.get())) return 3.0F;
        if (stack.is(AMMO_ROCKET_INC.get()) || stack.is(AMMO_ROCKET_PHOSPHORUS.get())) return 3.0F;
        return 5.0F;
    }

    public static boolean rocketIgnites(ItemStack stack) {
        return stack.is(AMMO_ROCKET_INC.get()) || stack.is(AMMO_ROCKET_PHOSPHORUS.get());
    }

    /** Jeremy 240mm shells (old {@code Ammo240Shell}). */
    public static final RegistryObject<Item> AMMO_SHELL_STOCK =
        ITEMS.register("ammo_shell_stock", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_SHELL_EXPLOSIVE =
        ITEMS.register("ammo_shell_explosive", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_SHELL_AP =
        ITEMS.register("ammo_shell_ap", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_SHELL_DU =
        ITEMS.register("ammo_shell_du", () -> new Item(basic()));
    public static final RegistryObject<Item> AMMO_SHELL_W9 =
        ITEMS.register("ammo_shell_w9", () -> new Item(basic()));

    public static boolean isShellAmmo(ItemStack stack) {
        return stack.is(AMMO_SHELL_STOCK.get())
            || stack.is(AMMO_SHELL_EXPLOSIVE.get())
            || stack.is(AMMO_SHELL_AP.get())
            || stack.is(AMMO_SHELL_DU.get())
            || stack.is(AMMO_SHELL_W9.get());
    }

    /** Old shell damage multipliers on Jeremy's 50 base damage. */
    public static float shellDamage(ItemStack stack) {
        if (stack.is(AMMO_SHELL_W9.get())) return 125.0F;
        if (stack.is(AMMO_SHELL_DU.get())) return 125.0F;
        if (stack.is(AMMO_SHELL_AP.get())) return 100.0F;
        if (stack.is(AMMO_SHELL_EXPLOSIVE.get())) return 75.0F;
        return 50.0F;
    }

    /** Blast radius; APFSDS rounds have none. W9 keeps the old radius-10 VNT sphere. */
    public static float shellRadius(ItemStack stack) {
        if (stack.is(AMMO_SHELL_AP.get()) || stack.is(AMMO_SHELL_DU.get())) return 0.0F;
        // Old W9: ExplosionVNT radius 10 with no block allocator (LAMBDA_NUKE_STANDARD).
        if (stack.is(AMMO_SHELL_W9.get())) return 10.0F;
        return 10.0F;
    }

    /** Old 240 mm: STOCK used {@code Lego.standardExplode} (no blocks); EXPLOSIVE carved. */
    public static boolean shellBreaksBlocks(ItemStack stack) {
        return stack.is(AMMO_SHELL_EXPLOSIVE.get());
    }

    /** Old {@code LAMBDA_NUKE_STANDARD}: W9 adds radiation and a small mushroom cloud. */
    public static boolean shellIsNuke(ItemStack stack) {
        return stack.is(AMMO_SHELL_W9.get());
    }

    /**
     * Old XFactory9mm multipliers applied to the Sentry's 5 base damage:
     * SP 1.0, FMJ 0.8, JHP 1.5, AP 1.25.
     */
    public static float ammo9mmDamage(ItemStack stack) {
        if (stack.is(AMMO_9MM_JHP.get())) return 7.5F;
        if (stack.is(AMMO_9MM_AP.get())) return 6.25F;
        if (stack.is(AMMO_9MM_FMJ.get())) return 4.0F;
        return 5.0F;
    }
    public static final RegistryObject<BlockItem> RBMK_BOILER = ITEMS.register("rbmk_boiler",
        () -> new RbmkBlockItem(ModBlocks.RBMK_BOILER.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_COOLER = ITEMS.register("rbmk_cooler",
        () -> new RbmkBlockItem(ModBlocks.RBMK_COOLER.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_HEATER = ITEMS.register("rbmk_heater",
        () -> new RbmkBlockItem(ModBlocks.RBMK_HEATER.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_CONTROL_AUTO =
        ITEMS.register("rbmk_control_auto",
            () -> new RbmkBlockItem(ModBlocks.RBMK_CONTROL_AUTO.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_STEAM_INLET =
        ITEMS.register("rbmk_steam_inlet",
            () -> new BlockItem(ModBlocks.RBMK_STEAM_INLET.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_STEAM_OUTLET =
        ITEMS.register("rbmk_steam_outlet",
            () -> new BlockItem(ModBlocks.RBMK_STEAM_OUTLET.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_CRANE_CONSOLE =
        ITEMS.register("rbmk_crane_console",
            () -> new RbmkBlockItem(ModBlocks.RBMK_CRANE_CONSOLE.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_LOADER =
        ITEMS.register("rbmk_loader",
            () -> new BlockItem(ModBlocks.RBMK_LOADER.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_STORAGE = ITEMS.register("rbmk_storage",
        () -> new RbmkBlockItem(ModBlocks.RBMK_STORAGE.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_OUTGASSER =
        ITEMS.register("rbmk_outgasser",
            () -> new RbmkBlockItem(ModBlocks.RBMK_OUTGASSER.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_GAUGE =
        ITEMS.register("rbmk_gauge", () -> new RbmkBlockItem(ModBlocks.RBMK_GAUGE.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_INDICATOR =
        ITEMS.register("rbmk_indicator",
            () -> new RbmkBlockItem(ModBlocks.RBMK_INDICATOR.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_NUMITRON =
        ITEMS.register("rbmk_numitron",
            () -> new RbmkBlockItem(ModBlocks.RBMK_NUMITRON.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_GRAPH =
        ITEMS.register("rbmk_graph",
            () -> new RbmkBlockItem(ModBlocks.RBMK_GRAPH.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_KEYPAD =
        ITEMS.register("rbmk_key_pad",
            () -> new RbmkBlockItem(ModBlocks.RBMK_KEYPAD.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_LEVER =
        ITEMS.register("rbmk_lever",
            () -> new RbmkBlockItem(ModBlocks.RBMK_LEVER.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_DISPLAY =
        ITEMS.register("rbmk_display",
            () -> new RbmkBlockItem(ModBlocks.RBMK_DISPLAY.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_TERMINAL =
        ITEMS.register("rbmk_terminal",
            () -> new RbmkBlockItem(ModBlocks.RBMK_TERMINAL.get(), basic()));
    public static final RegistryObject<BlockItem> RBMK_AUTOLOADER =
        ITEMS.register("rbmk_autoloader",
            () -> new RbmkBlockItem(ModBlocks.RBMK_AUTOLOADER.get(), basic()));

    public static final RegistryObject<BlockItem> RADIO_TORCH_READER =
        ITEMS.register("radio_torch_reader",
            () -> new RadioTorchItem(ModBlocks.RADIO_TORCH_READER.get(), basic()));
    public static final RegistryObject<BlockItem> RADIO_TORCH_CONTROLLER =
        ITEMS.register("radio_torch_controller",
            () -> new RadioTorchItem(ModBlocks.RADIO_TORCH_CONTROLLER.get(), basic()));
    public static final RegistryObject<BlockItem> RADIO_TORCH_SENDER =
        ITEMS.register("radio_torch_sender",
            () -> new RadioTorchItem(ModBlocks.RADIO_TORCH_SENDER.get(), basic()));
    public static final RegistryObject<BlockItem> RADIO_TORCH_RECEIVER =
        ITEMS.register("radio_torch_receiver",
            () -> new RadioTorchItem(ModBlocks.RADIO_TORCH_RECEIVER.get(), basic()));
    public static final RegistryObject<BlockItem> RADIO_TORCH_COUNTER =
        ITEMS.register("radio_torch_counter",
            () -> new RadioTorchItem(ModBlocks.RADIO_TORCH_COUNTER.get(), basic()));
    public static final RegistryObject<BlockItem> RADIO_TORCH_LOGIC =
        ITEMS.register("radio_torch_logic",
            () -> new RadioTorchItem(ModBlocks.RADIO_TORCH_LOGIC.get(), basic()));
    public static final RegistryObject<BlockItem> RADIO_TELEX =
        ITEMS.register("radio_telex",
            () -> new RadioTorchItem(ModBlocks.RADIO_TELEX.get(), basic()));

    public static final RegistryObject<ItemRttyPager> RTTY_PAGER =
        ITEMS.register("rtty_pager", () -> new ItemRttyPager(new Item.Properties()));
    public static final RegistryObject<ItemRttyDesignator> RTTY_DESIGNATOR =
        ITEMS.register("rtty_designator",
            () -> new ItemRttyDesignator(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<ItemRbmkFuelRod> RBMK_FUEL_UEU =
        ITEMS.register("rbmk_fuel_ueu", () -> new ItemRbmkFuelRod(
            RbmkContent.UEU_DEFINITION, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ItemRbmkFuelRod> RBMK_FUEL_MEU =
        ITEMS.register("rbmk_fuel_meu", () -> new ItemRbmkFuelRod(
            RbmkContent.MEU_DEFINITION, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ItemRbmkFuelRod> RBMK_FUEL_HEU235 =
        ITEMS.register("rbmk_fuel_heu235", () -> new ItemRbmkFuelRod(
            RbmkContent.HEU235_DEFINITION, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ItemRbmkFuelRod> RBMK_FUEL_PO210BE =
        ITEMS.register("rbmk_fuel_po210be", () -> new ItemRbmkFuelRod(
            RbmkContent.PO210BE_DEFINITION, new Item.Properties().stacksTo(1)));

    /** Old {@code ItemRBMKLid}: closes an uncovered column and stops its radiation leak. */
    public static final RegistryObject<ItemRbmkLid> RBMK_LID =
        ITEMS.register("rbmk_lid", () -> new ItemRbmkLid(new Item.Properties()));
    public static final RegistryObject<ItemRbmkLid> RBMK_LID_GLASS =
        ITEMS.register("rbmk_lid_glass",
            () -> new ItemRbmkLid(new Item.Properties(), true));
    /** Old {@code ItemRBMKTool}: bind a console's 15x15 grid to an RBMK column. */
    public static final RegistryObject<ItemRbmkTool> RBMK_TOOL =
        ITEMS.register("rbmk_tool",
            () -> new ItemRbmkTool(new Item.Properties().stacksTo(1)));

    /** Remaining old RBMK fuels (R4a), keyed by registry path. */
    public static final Map<String, RegistryObject<ItemRbmkFuelRod>> RBMK_FUEL_RODS =
        registerExtraRbmkFuels();

    private static Map<String, RegistryObject<ItemRbmkFuelRod>> registerExtraRbmkFuels() {
        Map<String, RegistryObject<ItemRbmkFuelRod>> map = new LinkedHashMap<>();
        for (org.ffp.hbm1201machine.common.rbmk.RbmkFuelCatalog.Spec spec
            : org.ffp.hbm1201machine.common.rbmk.RbmkFuelCatalog.extra()) {
            map.put(spec.id(), ITEMS.register(spec.id(),
                () -> new ItemRbmkFuelRod(spec.definition(),
                    new Item.Properties().stacksTo(1))));
        }
        return map;
    }

    /** Item battery for machine battery slots (100k FE, 1k FE/t in and out). */
    public static final RegistryObject<Item> BATTERY = ITEMS.register("battery",
        () -> new BatteryItem(new Item.Properties(), 100_000, 1_000, 1_000));

    /** Fluid identifier (N2a): cycles Water/Lava and sets an empty tank's type. */
    public static final RegistryObject<Item> FLUID_IDENTIFIER = ITEMS.register("fluid_identifier",
        () -> new FluidIdentifierItem(new Item.Properties()));

    /** Per-face fluid side configurator (NONE/INPUT/OUTPUT/BOTH). */
    public static final RegistryObject<Item> FLUID_CONFIGURATOR = ITEMS.register("fluid_configurator",
        () -> new FluidConfiguratorItem(new Item.Properties()));

    /** Old {@code ItemMirrorTool}: link a solar boiler, then aim heliostat mirrors at it. */
    public static final RegistryObject<Item> MIRROR_TOOL = ITEMS.register("mirror_tool",
        () -> new MirrorToolItem(new Item.Properties().stacksTo(1)));

    /** Portable network analyzer (N3): right-click a node to print its network stats. */
    public static final RegistryObject<Item> NETWORK_ANALYZER = ITEMS.register("network_analyzer",
        () -> new NetworkAnalyzerItem(new Item.Properties()));

    // --- FEL laser crystals (old ItemFELCrystal; wavelength = SILEX laser strength) -----------
    public static final RegistryObject<Item> LASER_CRYSTAL_CO2 = ITEMS.register("laser_crystal_co2",
        () -> new FelCrystalItem(FelCrystalItem.Wavelength.IR));
    public static final RegistryObject<Item> LASER_CRYSTAL_BISMUTH =
        ITEMS.register("laser_crystal_bismuth",
            () -> new FelCrystalItem(FelCrystalItem.Wavelength.VISIBLE));
    public static final RegistryObject<Item> LASER_CRYSTAL_CMB = ITEMS.register("laser_crystal_cmb",
        () -> new FelCrystalItem(FelCrystalItem.Wavelength.UV));
    public static final RegistryObject<Item> LASER_CRYSTAL_DNT = ITEMS.register("laser_crystal_dnt",
        () -> new FelCrystalItem(FelCrystalItem.Wavelength.GAMMA));
    public static final RegistryObject<Item> LASER_CRYSTAL_DIGAMMA =
        ITEMS.register("laser_crystal_digamma",
            () -> new FelCrystalItem(FelCrystalItem.Wavelength.DRX));

    // --- reactor sensor (old ItemReactorSensor) ------------------------------------------------
    public static final RegistryObject<Item> REACTOR_SENSOR = ITEMS.register("reactor_sensor",
        ReactorSensorItem::new);

    // --- breeding rods (old ItemBreedingRod): 17 types x 3 sizes ------------------------------
    public static final String[] BREEDING_ROD_TYPES = {
        "lithium", "tritium", "co", "co60", "th232", "thf", "u235", "np237", "u238",
        "pu238", "pu239", "rgp", "waste", "lead", "uranium", "ra226", "ac227"
    };

    public static final Map<String, RegistryObject<Item>> BREEDING_RODS = registerBreedingRods();

    private static Map<String, RegistryObject<Item>> registerBreedingRods() {
        Map<String, RegistryObject<Item>> map = new java.util.LinkedHashMap<>();
        for (BreedingRod.Size size : BreedingRod.Size.values()) {
            for (String type : BREEDING_ROD_TYPES) {
                String id = size.prefix() + type;
                map.put(id, ITEMS.register(id, () -> new BreedingRod(type, size)));
            }
        }
        return map;
    }

    public static Item breedingRod(String id) {
        RegistryObject<Item> item = BREEDING_RODS.get(id);
        return item == null ? null : item.get();
    }

    // --- data drives (old ItemDrive.EnumDriveType): one item per subtype ----------------------
    public static final Map<DriveType, RegistryObject<Item>> DRIVES = registerDrives();

    private static Map<DriveType, RegistryObject<Item>> registerDrives() {
        Map<DriveType, RegistryObject<Item>> map = new java.util.EnumMap<>(DriveType.class);
        for (DriveType type : DriveType.values()) {
            map.put(type, ITEMS.register(type.itemId(), () -> new DriveItem(type)));
        }
        return map;
    }

    public static Item drive(DriveType type) {
        RegistryObject<Item> item = DRIVES.get(type);
        return item == null ? null : item.get();
    }

    // --- RTG pellets (old ItemRTGPellet; heat feeds the radiolysis chamber) -------------------
    public static final RegistryObject<Item> PELLET_RTG_RADIUM = ITEMS.register("pellet_rtg_radium",
        () -> new RtgPelletItem(3));
    public static final RegistryObject<Item> PELLET_RTG_WEAK = ITEMS.register("pellet_rtg_weak",
        () -> new RtgPelletItem(5));
    public static final RegistryObject<Item> PELLET_RTG = ITEMS.register("pellet_rtg",
        () -> new RtgPelletItem(10));
    public static final RegistryObject<Item> PELLET_RTG_STRONTIUM =
        ITEMS.register("pellet_rtg_strontium", () -> new RtgPelletItem(15));
    public static final RegistryObject<Item> PELLET_RTG_COBALT =
        ITEMS.register("pellet_rtg_cobalt", () -> new RtgPelletItem(15));
    public static final RegistryObject<Item> PELLET_RTG_ACTINIUM =
        ITEMS.register("pellet_rtg_actinium", () -> new RtgPelletItem(20));
    public static final RegistryObject<Item> PELLET_RTG_AMERICIUM =
        ITEMS.register("pellet_rtg_americium", () -> new RtgPelletItem(20));
    public static final RegistryObject<Item> PELLET_RTG_POLONIUM =
        ITEMS.register("pellet_rtg_polonium", () -> new RtgPelletItem(50));
    public static final RegistryObject<Item> PELLET_RTG_GOLD = ITEMS.register("pellet_rtg_gold",
        () -> new RtgPelletItem(100));
    public static final RegistryObject<Item> PELLET_RTG_LEAD = ITEMS.register("pellet_rtg_lead",
        () -> new RtgPelletItem(200));

    // --- nuclear waste (old ItemWasteLong/ItemWasteShort; class stored in NBT) ----------------
    public static final RegistryObject<Item> NUCLEAR_WASTE_LONG =
        ITEMS.register("nuclear_waste_long",
            () -> new WasteItem(WasteItem.Family.LONG, false, false));
    public static final RegistryObject<Item> NUCLEAR_WASTE_LONG_TINY =
        ITEMS.register("nuclear_waste_long_tiny",
            () -> new WasteItem(WasteItem.Family.LONG, true, false));
    public static final RegistryObject<Item> NUCLEAR_WASTE_LONG_DEPLETED =
        ITEMS.register("nuclear_waste_long_depleted",
            () -> new WasteItem(WasteItem.Family.LONG, false, true));
    public static final RegistryObject<Item> NUCLEAR_WASTE_LONG_DEPLETED_TINY =
        ITEMS.register("nuclear_waste_long_depleted_tiny",
            () -> new WasteItem(WasteItem.Family.LONG, true, true));
    public static final RegistryObject<Item> NUCLEAR_WASTE_SHORT =
        ITEMS.register("nuclear_waste_short",
            () -> new WasteItem(WasteItem.Family.SHORT, false, false));
    public static final RegistryObject<Item> NUCLEAR_WASTE_SHORT_TINY =
        ITEMS.register("nuclear_waste_short_tiny",
            () -> new WasteItem(WasteItem.Family.SHORT, true, false));
    public static final RegistryObject<Item> NUCLEAR_WASTE_SHORT_DEPLETED =
        ITEMS.register("nuclear_waste_short_depleted",
            () -> new WasteItem(WasteItem.Family.SHORT, false, true));
    public static final RegistryObject<Item> NUCLEAR_WASTE_SHORT_DEPLETED_TINY =
        ITEMS.register("nuclear_waste_short_depleted_tiny",
            () -> new WasteItem(WasteItem.Family.SHORT, true, true));
    // Stable encapsulation of waste (old ItemWasteVitrified family): does not decay further.
    public static final RegistryObject<Item> NUCLEAR_WASTE_VITRIFIED =
        ITEMS.register("nuclear_waste_vitrified", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> NUCLEAR_WASTE_VITRIFIED_TINY =
        ITEMS.register("nuclear_waste_vitrified_tiny", () -> new Item(new Item.Properties()));

    // --- T1a dependency items: cyclotron parts, exposure capsules, keys -----------------------
    public static final RegistryObject<Item> PART_LITHIUM =
        ITEMS.register("part_lithium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PART_BERYLLIUM =
        ITEMS.register("part_beryllium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PART_CARBON =
        ITEMS.register("part_carbon", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PART_COPPER =
        ITEMS.register("part_copper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PART_PLUTONIUM =
        ITEMS.register("part_plutonium", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> PARTICLE_EMPTY =
        ITEMS.register("particle_empty", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PARTICLE_HIGGS =
        ITEMS.register("particle_higgs",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_DARK =
        ITEMS.register("particle_dark",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_SPARKTICLE =
        ITEMS.register("particle_sparkticle",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    /** Old {@code particle_muon}: the ICF press consumes one capsule for 16 muon pellets. */
    public static final RegistryObject<Item> PARTICLE_MUON =
        ITEMS.register("particle_muon",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_DIGAMMA =
        ITEMS.register("particle_digamma",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_HYDROGEN =
        ITEMS.register("particle_hydrogen",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_COPPER =
        ITEMS.register("particle_copper",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_LEAD =
        ITEMS.register("particle_lead",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_AMAT =
        ITEMS.register("particle_amat",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_ASCHRAB =
        ITEMS.register("particle_aschrab",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_TACHYON =
        ITEMS.register("particle_tachyon",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_STRANGE =
        ITEMS.register("particle_strange",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());
    public static final RegistryObject<Item> PARTICLE_LUTECE =
        ITEMS.register("particle_lutece",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaParticleItem());

    public static final RegistryObject<Item> KEY =
        ITEMS.register("key", () -> new KeyPinItem(new Item.Properties(), true));
    public static final RegistryObject<Item> KEY_FAKE =
        ITEMS.register("key_fake", () -> new KeyPinItem(new Item.Properties(), false));
    public static final RegistryObject<Item> KEY_RED =
        ITEMS.register("key_red", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> KEY_RED_CRACKED =
        ITEMS.register("key_red_cracked", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> KEY_KIT =
        ITEMS.register("key_kit", () -> new Item(new Item.Properties().stacksTo(1)));
    /** Old silo launch code / key items for the rusted launch pad. */
    public static final RegistryObject<Item> LAUNCH_CODE_PIECE =
        ITEMS.register("launch_code_piece", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> LAUNCH_CODE =
        ITEMS.register("launch_code", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> LAUNCH_KEY =
        ITEMS.register("launch_key", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PADLOCK =
        ITEMS.register("padlock", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PADLOCK_RUSTY =
        ITEMS.register("padlock_rusty", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PADLOCK_REINFORCED =
        ITEMS.register("padlock_reinforced", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PADLOCK_UNBREAKABLE =
        ITEMS.register("padlock_unbreakable", () -> new Item(new Item.Properties().stacksTo(1)));

    /** Old ItemTeleLink ({@code linker}): stores a teleporter exit position. */
    public static final RegistryObject<Item> LINKER = ITEMS.register("linker",
        () -> new LinkerItem(new Item.Properties().stacksTo(1)));

    /** Old ItemRadarLinker ({@code radar_linker}): stores a radar-screen / receiver position. */
    public static final RegistryObject<Item> RADAR_LINKER = ITEMS.register("radar_linker",
        () -> new RadarLinkerItem(new Item.Properties().stacksTo(1)));

    /** Old ItemAnchorRemote ({@code anchor_remote}): bind a teleanchor, teleport back (10k FE). */
    public static final RegistryObject<Item> ANCHOR_REMOTE = ITEMS.register("anchor_remote",
        () -> new AnchorRemoteItem(new Item.Properties().stacksTo(1)));

    /**
     * Old {@code ItemDesingator} ({@code designator}): right-click a block to store the Soyuz cargo
     * drop target in {@code xCoord}/{@code zCoord}.
     */
    public static final RegistryObject<Item> DESIGNATOR = ITEMS.register("designator",
        () -> new DesignatorItem(new Item.Properties().stacksTo(1)));

    /** Old ItemSatChip ({@code sat_chip}): satellite ID chip storing a frequency in NBT. */
    public static final RegistryObject<Item> SAT_CHIP = ITEMS.register("sat_chip",
        () -> new SatChipItem(new Item.Properties()));

    /** Old {@code sat_miner}: asteroid mining satellite item (registers the miner type). */
    public static final RegistryObject<Item> SAT_MINER = ITEMS.register("sat_miner",
        () -> new SatChipItem(new Item.Properties().stacksTo(1)));

    // --- S4: the remaining satellite items, components and control tools ---------------------
    public static final RegistryObject<Item> SAT_MAPPER = satellite("sat_mapper");
    public static final RegistryObject<Item> SAT_SCANNER = satellite("sat_scanner");
    public static final RegistryObject<Item> SAT_RADAR = satellite("sat_radar");
    /** Old 1.7.10 {@code ItemSatellite.EnumSatType.DETECTOR} (dropped by the 1.12.2 CE). */
    public static final RegistryObject<Item> SAT_DETECTOR = satellite("sat_detector");
    public static final RegistryObject<Item> SAT_LASER = satellite("sat_laser");
    public static final RegistryObject<Item> SAT_RESONATOR = satellite("sat_resonator");
    public static final RegistryObject<Item> SAT_FOEQ = satellite("sat_foeq");
    public static final RegistryObject<Item> SAT_LUNAR_MINER = satellite("sat_lunar_miner");
    public static final RegistryObject<Item> SAT_GERALD = satellite("sat_gerald");
    /** Old science probe: produces raw flight data for the drive enclosure. */
    public static final RegistryObject<Item> SAT_SCIENCE = satellite("sat_science");

    public static final RegistryObject<Item> SAT_INTERFACE = ITEMS.register("sat_interface",
        () -> new ItemSatInterface(new Item.Properties(), false));
    public static final RegistryObject<Item> SAT_COORD = ITEMS.register("sat_coord",
        () -> new ItemSatInterface(new Item.Properties(), true));
    public static final RegistryObject<Item> SAT_DESIGNATOR = ITEMS.register("sat_designator",
        () -> new ItemSatDesignator(new Item.Properties()));

    public static final RegistryObject<Item> SAT_BASE = satellite("sat_base");
    public static final RegistryObject<Item> SAT_RELAY = satellite("sat_relay");
    public static final RegistryObject<Item> SAT_HEAD_LASER = satellite("sat_head_laser");
    public static final RegistryObject<Item> SAT_HEAD_MAPPER = satellite("sat_head_mapper");
    public static final RegistryObject<Item> SAT_HEAD_RADAR = satellite("sat_head_radar");
    public static final RegistryObject<Item> SAT_HEAD_RESONATOR = satellite("sat_head_resonator");
    public static final RegistryObject<Item> SAT_HEAD_SCANNER = satellite("sat_head_scanner");

    private static RegistryObject<Item> satellite(String id) {
        return ITEMS.register(id, () -> new SatChipItem(new Item.Properties().stacksTo(1)));
    }

    // --- T1/T2a tool sets (pickaxe / axe / shovel / hoe; swords are weapons) -----------------
    /**
     * Old {@code steel_*} ... {@code schrabidium_*} pickaxes, axes, shovels and hoes (T1), plus
     * the cobalt / decorated cobalt / starmetal sets with the old ability presets (T2a). Each
     * item keeps the old registry id so its texture and English name line up with 1.7.10.
     */
    public static final Map<String, RegistryObject<Item>> TOOLS = registerTools();

    private static Map<String, RegistryObject<Item>> registerTools() {
        Map<String, RegistryObject<Item>> tools = new LinkedHashMap<>();
        registerToolSet(tools, "steel", ToolTier.STEEL);
        registerToolSet(tools, "titanium", ToolTier.TITANIUM);
        registerToolSet(tools, "cmb", ToolTier.CMB);
        registerToolSet(tools, "desh", ToolTier.DESH);
        registerToolSet(tools, "schrabidium", ToolTier.SCHRABIDIUM);
        // Old EnumToolType: cobalt pickaxe is a plain PICKAXE, decorated/starmetal are MINER
        // (pickaxe + shovel), approximated with the miner flag.
        registerAbilityToolSet(tools, "cobalt", ToolTier.COBALT, 4.0F, 6.0F, 3.5F, false,
            ToolAbilitySpecs.COBALT_PICKAXE, ToolAbilitySpecs.COBALT_AXE,
            ToolAbilitySpecs.COBALT_SHOVEL);
        registerAbilityToolSet(tools, "cobalt_decorated", ToolTier.COBALT_DECORATED,
            6.0F, 8.0F, 5.0F, true,
            ToolAbilitySpecs.COBALT_DECORATED_PICKAXE, ToolAbilitySpecs.COBALT_DECORATED_AXE,
            ToolAbilitySpecs.COBALT_DECORATED_SHOVEL);
        registerAbilityToolSet(tools, "starmetal", ToolTier.STARMETAL, 8.0F, 12.0F, 7.0F, true,
            ToolAbilitySpecs.STARMETAL_PICKAXE, ToolAbilitySpecs.STARMETAL_AXE,
            ToolAbilitySpecs.STARMETAL_SHOVEL);
        // T2b: the old endgame pairs only ship pickaxes and axes.
        registerAbilityPair(tools, "bismuth", ToolTier.BISMUTH, 15.0F, 25.0F, true,
            ToolAbilitySpecs.BISMUTH_PICKAXE, ToolAbilitySpecs.BISMUTH_AXE);
        registerAbilityPair(tools, "volcanic", ToolTier.VOLCANIC, 15.0F, 25.0F, true,
            ToolAbilitySpecs.VOLCANIC_PICKAXE, ToolAbilitySpecs.VOLCANIC_AXE);
        registerAbilityPair(tools, "chlorophyte", ToolTier.CHLOROPHYTE, 20.0F, 50.0F, true,
            ToolAbilitySpecs.CHLOROPHYTE_PICKAXE, ToolAbilitySpecs.CHLOROPHYTE_AXE);
        registerAbilityPair(tools, "mese", ToolTier.MESE, 35.0F, 75.0F, true,
            ToolAbilitySpecs.MESE_PICKAXE, ToolAbilitySpecs.MESE_AXE);
        // T2c: the electric trio uses FE, the other three are regular durability tools.
        tools.put("elec_pickaxe", ITEMS.register("elec_pickaxe",
            () -> new AbilityPickaxeItem(ToolTier.ELEC, 6.0F, false,
                ToolAbilitySpecs.ELEC_PICKAXE, toolProperties())));
        tools.put("elec_axe", ITEMS.register("elec_axe",
            () -> new AbilityAxeItem(ToolTier.ELEC, 10.0F,
                ToolAbilitySpecs.ELEC_AXE, toolProperties())));
        tools.put("elec_shovel", ITEMS.register("elec_shovel",
            () -> new AbilityShovelItem(ToolTier.ELEC, 5.0F,
                ToolAbilitySpecs.ELEC_SHOVEL, toolProperties())));
        tools.put("dwarven_pickaxe", ITEMS.register("dwarven_pickaxe",
            () -> new AbilityPickaxeItem(ToolTier.DWARVEN, 5.0F, true,
                ToolAbilitySpecs.DWARVEN_PICKAXE, durableToolProperties(250))));
        tools.put("centri_stick", ITEMS.register("centri_stick",
            () -> new AbilityPickaxeItem(ToolTier.ELEC, 3.0F, true,
                ToolAbilitySpecs.CENTRI_STICK, durableToolProperties(50))));
        tools.put("smashing_hammer", ITEMS.register("smashing_hammer",
            () -> new AbilityPickaxeItem(ToolTier.STEEL, 12.0F, true,
                ToolAbilitySpecs.SMASHING_HAMMER, durableToolProperties(2500))));
        tools.put("chainsaw", ITEMS.register("chainsaw",
            () -> new AbilityAxeItem(ToolTier.CHAINSAW, 25.0F,
                ToolAbilitySpecs.CHAINSAW, toolProperties())));
        return tools;
    }

    private static void registerAbilityPair(Map<String, RegistryObject<Item>> tools,
                                            String material, ToolTier tier,
                                            float pickaxeDamage, float axeDamage, boolean miner,
                                            ToolAbilitySpec pickaxeSpec,
                                            ToolAbilitySpec axeSpec) {
        tools.put(material + "_pickaxe", ITEMS.register(material + "_pickaxe",
            () -> new AbilityPickaxeItem(tier, pickaxeDamage, miner, pickaxeSpec,
                toolProperties())));
        tools.put(material + "_axe", ITEMS.register(material + "_axe",
            () -> new AbilityAxeItem(tier, axeDamage, axeSpec, toolProperties())));
    }

    private static void registerAbilityToolSet(Map<String, RegistryObject<Item>> tools,
                                               String material, ToolTier tier,
                                               float pickaxeDamage, float axeDamage,
                                               float shovelDamage, boolean miner,
                                               ToolAbilitySpec pickaxeSpec,
                                               ToolAbilitySpec axeSpec,
                                               ToolAbilitySpec shovelSpec) {
        tools.put(material + "_pickaxe", ITEMS.register(material + "_pickaxe",
            () -> new AbilityPickaxeItem(tier, pickaxeDamage, miner, pickaxeSpec,
                toolProperties())));
        tools.put(material + "_axe", ITEMS.register(material + "_axe",
            () -> new AbilityAxeItem(tier, axeDamage, axeSpec, toolProperties())));
        tools.put(material + "_shovel", ITEMS.register(material + "_shovel",
            () -> new AbilityShovelItem(tier, shovelDamage, shovelSpec, toolProperties())));
        tools.put(material + "_hoe", ITEMS.register(material + "_hoe",
            () -> new HoeItem(tier, 0, -3.0F, toolProperties())));
    }

    private static void registerToolSet(Map<String, RegistryObject<Item>> tools, String material,
                                        ToolTier tier) {
        tools.put(material + "_pickaxe", ITEMS.register(material + "_pickaxe",
            () -> new PickaxeItem(tier, 1, -2.8F, toolProperties())));
        tools.put(material + "_axe", ITEMS.register(material + "_axe",
            () -> new AxeItem(tier, 6.0F, -3.1F, toolProperties())));
        tools.put(material + "_shovel", ITEMS.register(material + "_shovel",
            () -> new ShovelItem(tier, 1.5F, -3.0F, toolProperties())));
        tools.put(material + "_hoe", ITEMS.register(material + "_hoe",
            () -> new HoeItem(tier, 0, -3.0F, toolProperties())));
    }

    /** Separate helper so no {@code new} appears in an item constructor's super call. */
    private static Item.Properties toolProperties() {
        return new Item.Properties();
    }

    private static Item.Properties durableToolProperties(int durability) {
        return new Item.Properties().durability(durability);
    }

    /** Classic straight conveyor belt. */
    public static final RegistryObject<BlockItem> CONVEYOR = ITEMS.register("conveyor",
        () -> new BlockItem(ModBlocks.CONVEYOR.get(), basic()));

    /** Decorative UF6/PUF6 storage tanks (old block had no item; creative-only here). */
    public static final RegistryObject<BlockItem> UF6_TANK = ITEMS.register("machine_uf6_tank",
        () -> new BlockItem(ModBlocks.UF6_TANK.get(), basic()));
    public static final RegistryObject<BlockItem> PUF6_TANK = ITEMS.register("machine_puf6_tank",
        () -> new BlockItem(ModBlocks.PUF6_TANK.get(), basic()));

    /** Decorative satellite dish. */
    public static final RegistryObject<BlockItem> POLE_SATELLITE_RECEIVER =
        ITEMS.register("pole_satellite_receiver",
            () -> new BlockItem(ModBlocks.POLE_SATELLITE_RECEIVER.get(), basic()));

    // --- PWR (R1): ten shell/interior block items + three fuel stages --------------------------
    public static final RegistryObject<BlockItem> PWR_CONTROLLER =
        ITEMS.register("pwr_controller",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(ModBlocks.PWR_CONTROLLER.get(), basic()));
    public static final RegistryObject<BlockItem> PWR_CASING =
        ITEMS.register("pwr_casing", () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(ModBlocks.PWR_CASING.get(), basic()));
    public static final RegistryObject<BlockItem> PWR_REFLECTOR =
        ITEMS.register("pwr_reflector",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(ModBlocks.PWR_REFLECTOR.get(), basic()));
    public static final RegistryObject<BlockItem> PWR_PORT =
        ITEMS.register("pwr_port", () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(ModBlocks.PWR_PORT.get(), basic()));
    public static final RegistryObject<BlockItem> PWR_FUEL_BLOCK =
        ITEMS.register("pwr_fuel", () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(ModBlocks.PWR_FUEL.get(), basic()));
    public static final RegistryObject<BlockItem> PWR_CONTROL =
        ITEMS.register("pwr_control",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(ModBlocks.PWR_CONTROL.get(), basic()));
    public static final RegistryObject<BlockItem> PWR_CHANNEL =
        ITEMS.register("pwr_channel",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(ModBlocks.PWR_CHANNEL.get(), basic()));
    public static final RegistryObject<BlockItem> PWR_HEATEX =
        ITEMS.register("pwr_heatex", () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(ModBlocks.PWR_HEATEX.get(), basic()));
    public static final RegistryObject<BlockItem> PWR_HEATSINK =
        ITEMS.register("pwr_heatsink",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(ModBlocks.PWR_HEATSINK.get(), basic()));
    public static final RegistryObject<BlockItem> PWR_NEUTRON_SOURCE =
        ITEMS.register("pwr_neutron_source",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(ModBlocks.PWR_NEUTRON_SOURCE.get(), basic()));

    public static final Map<String, RegistryObject<Item>> PWR_FUELS =
        registerPwrFuels("pwr_fuel_", org.ffp.hbm1201machine.common.reactor.pwr.PwrFuelItem
            .Stage.FRESH);
    public static final Map<String, RegistryObject<Item>> PWR_FUEL_HOT =
        registerPwrFuels("pwr_fuel_hot_", org.ffp.hbm1201machine.common.reactor.pwr.PwrFuelItem
            .Stage.HOT);
    public static final Map<String, RegistryObject<Item>> PWR_FUEL_DEPLETED =
        registerPwrFuels("pwr_fuel_depleted_", org.ffp.hbm1201machine.common.reactor.pwr
            .PwrFuelItem.Stage.DEPLETED);

    /** Old {@code pwr_printer}; the screenshot tool itself is a later fidelity item. */
    public static final RegistryObject<Item> PWR_PRINTER =
        ITEMS.register("pwr_printer", () -> new Item(new Item.Properties().stacksTo(1)));

    // --- Fusion (R2a) --------------------------------------------------------------------------
    public static final RegistryObject<BlockItem> FUSION_COMPONENT =
        ITEMS.register("fusion_component",
            () -> new BlockItem(ModBlocks.FUSION_COMPONENT.get(), basic()));
    public static final RegistryObject<BlockItem> FUSION_STRUCT =
        ITEMS.register("struct_torus_core",
            () -> new BlockItem(ModBlocks.FUSION_STRUCT.get(), basic()));
    public static final RegistryObject<BlockItem> FUSION_KLYSTRON =
        ITEMS.register("fusion_klystron",
            () -> new BlockItem(ModBlocks.FUSION_KLYSTRON.get(), basic()));
    public static final RegistryObject<BlockItem> FUSION_KLYSTRON_CREATIVE =
        ITEMS.register("fusion_klystron_creative",
            () -> new BlockItem(ModBlocks.FUSION_KLYSTRON_CREATIVE.get(), basic()));
    public static final RegistryObject<BlockItem> FUSION_COLLECTOR =
        ITEMS.register("fusion_collector",
            () -> new BlockItem(ModBlocks.FUSION_COLLECTOR.get(), basic()));
    public static final RegistryObject<BlockItem> FUSION_COUPLER =
        ITEMS.register("fusion_coupler",
            () -> new BlockItem(ModBlocks.FUSION_COUPLER.get(), basic()));
    public static final RegistryObject<BlockItem> FUSION_BREEDER =
        ITEMS.register("fusion_breeder",
            () -> new BlockItem(ModBlocks.FUSION_BREEDER.get(), basic()));
    public static final RegistryObject<BlockItem> FUSION_BOILER =
        ITEMS.register("fusion_boiler",
            () -> new BlockItem(ModBlocks.FUSION_BOILER.get(), basic()));
    public static final RegistryObject<BlockItem> FUSION_MHDT =
        ITEMS.register("fusion_mhdt",
            () -> new BlockItem(ModBlocks.FUSION_MHDT.get(), basic()));

    public static final RegistryObject<Item> FUSION_CORE =
        ITEMS.register("fusion_core", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FUSION_CORE_INFINITE =
        ITEMS.register("fusion_core_infinite",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FUSION_SHIELD_TUNGSTEN =
        ITEMS.register("fusion_shield_tungsten", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FUSION_SHIELD_DESH =
        ITEMS.register("fusion_shield_desh", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FUSION_SHIELD_CHLOROPHYTE =
        ITEMS.register("fusion_shield_chlorophyte",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FUSION_SHIELD_VAPORWAVE =
        ITEMS.register("fusion_shield_vaporwave",
            () -> new Item(new Item.Properties().stacksTo(1)));

    // --- Albion particle accelerator -----------------------------------------------------------
    public static final RegistryObject<BlockItem> PA_SOURCE =
        ITEMS.register("pa_source",
            () -> new BlockItem(ModBlocks.PA_SOURCE.get(), basic()));
    public static final RegistryObject<BlockItem> PA_BEAMLINE =
        ITEMS.register("pa_beamline",
            () -> new BlockItem(ModBlocks.PA_BEAMLINE.get(), basic()));
    public static final RegistryObject<BlockItem> PA_RFC =
        ITEMS.register("pa_rfc",
            () -> new BlockItem(ModBlocks.PA_RFC.get(), basic()));
    public static final RegistryObject<BlockItem> PA_QUADRUPOLE =
        ITEMS.register("pa_quadrupole",
            () -> new BlockItem(ModBlocks.PA_QUADRUPOLE.get(), basic()));
    public static final RegistryObject<BlockItem> PA_DIPOLE =
        ITEMS.register("pa_dipole",
            () -> new BlockItem(ModBlocks.PA_DIPOLE.get(), basic()));
    public static final RegistryObject<BlockItem> PA_DETECTOR =
        ITEMS.register("pa_detector",
            () -> new BlockItem(ModBlocks.PA_DETECTOR.get(), basic()));
    public static final RegistryObject<Item> PA_COIL_GOLD =
        ITEMS.register("pa_coil_gold",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaCoilItem(
                org.ffp.hbm1201machine.common.reactor.albion.PaCoilItem.Type.GOLD));
    public static final RegistryObject<Item> PA_COIL_NIOBIUM =
        ITEMS.register("pa_coil_niobium",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaCoilItem(
                org.ffp.hbm1201machine.common.reactor.albion.PaCoilItem.Type.NIOBIUM));
    public static final RegistryObject<Item> PA_COIL_BSCCO =
        ITEMS.register("pa_coil_bscco",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaCoilItem(
                org.ffp.hbm1201machine.common.reactor.albion.PaCoilItem.Type.BSCCO));
    public static final RegistryObject<Item> PA_COIL_CHLOROPHYTE =
        ITEMS.register("pa_coil_chlorophyte",
            () -> new org.ffp.hbm1201machine.common.reactor.albion.PaCoilItem(
                org.ffp.hbm1201machine.common.reactor.albion.PaCoilItem.Type.CHLOROPHYTE));

    // --- Watz (R3) -----------------------------------------------------------------------------
    public static final RegistryObject<BlockItem> WATZ_STRUCT =
        ITEMS.register("struct_watz_core",
            () -> new BlockItem(ModBlocks.WATZ_STRUCT.get(), basic()));
    public static final RegistryObject<BlockItem> WATZ_ELEMENT =
        ITEMS.register("watz_element",
            () -> new BlockItem(ModBlocks.WATZ_ELEMENT.get(), basic()));
    public static final RegistryObject<BlockItem> WATZ_COOLER =
        ITEMS.register("watz_cooler",
            () -> new BlockItem(ModBlocks.WATZ_COOLER.get(), basic()));
    public static final RegistryObject<BlockItem> WATZ_END =
        ITEMS.register("watz_end",
            () -> new BlockItem(ModBlocks.WATZ_END.get(), basic()));
    public static final RegistryObject<BlockItem> WATZ_PUMP =
        ITEMS.register("watz_pump",
            () -> new BlockItem(ModBlocks.WATZ_PUMP.get(), basic()));

    public static final Map<String, RegistryObject<Item>> WATZ_PELLETS =
        registerWatzPellets(false);
    public static final Map<String, RegistryObject<Item>> WATZ_PELLETS_DEPLETED =
        registerWatzPellets(true);

    // --- Legacy Chicago Pile (graphite) --------------------------------------------------------
    public static final Map<String, RegistryObject<BlockItem>> GRAPHITE_BLOCKS =
        registerGraphiteBlocks();
    public static final Map<String, RegistryObject<Item>> PILE_RODS = registerPileRods();

    private static Map<String, RegistryObject<BlockItem>> registerGraphiteBlocks() {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        map.put("block_graphite", ITEMS.register("block_graphite",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(
                ModBlocks.GRAPHITE.get(), basic())));
        map.put("block_graphite_drilled", ITEMS.register("block_graphite_drilled",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(
                ModBlocks.GRAPHITE_DRILLED.get(), basic())));
        map.put("block_graphite_fuel", ITEMS.register("block_graphite_fuel",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(
                ModBlocks.GRAPHITE_FUEL.get(), basic())));
        map.put("block_graphite_plutonium", ITEMS.register("block_graphite_plutonium",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(
                ModBlocks.GRAPHITE_PLUTONIUM.get(), basic())));
        map.put("block_graphite_source", ITEMS.register("block_graphite_source",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(
                ModBlocks.GRAPHITE_SOURCE.get(), basic())));
        map.put("block_graphite_rod", ITEMS.register("block_graphite_rod",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(
                ModBlocks.GRAPHITE_ROD.get(), basic())));
        map.put("block_graphite_lithium", ITEMS.register("block_graphite_lithium",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(
                ModBlocks.GRAPHITE_LITHIUM.get(), basic())));
        map.put("block_graphite_tritium", ITEMS.register("block_graphite_tritium",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(
                ModBlocks.GRAPHITE_TRITIUM.get(), basic())));
        map.put("block_graphite_detector", ITEMS.register("block_graphite_detector",
            () -> new org.ffp.hbm1201machine.common.item.LegacyBlockItem(
                ModBlocks.GRAPHITE_DETECTOR.get(), basic())));
        return map;
    }

    private static Item.Properties legacyRod() {
        return new Item.Properties().stacksTo(1);
    }

    private static Map<String, RegistryObject<Item>> registerPileRods() {
        Map<String, RegistryObject<Item>> map = new LinkedHashMap<>();
        for (String id : new String[]{"uranium", "pu239", "plutonium", "source", "boron",
            "lithium", "detector"}) {
            map.put("pile_rod_" + id, ITEMS.register("pile_rod_" + id,
                () -> new org.ffp.hbm1201machine.common.item.LegacyItem(legacyRod())));
        }
        return map;
    }

    // --- DFC (R5) ------------------------------------------------------------------------------
    public static final RegistryObject<BlockItem> DFC_CORE =
        ITEMS.register("dfc_core", () -> new BlockItem(ModBlocks.DFC_CORE.get(), basic()));
    public static final RegistryObject<BlockItem> DFC_EMITTER =
        ITEMS.register("dfc_emitter", () -> new BlockItem(ModBlocks.DFC_EMITTER.get(), basic()));
    public static final RegistryObject<BlockItem> DFC_INJECTOR =
        ITEMS.register("dfc_injector", () -> new BlockItem(ModBlocks.DFC_INJECTOR.get(), basic()));
    public static final RegistryObject<BlockItem> DFC_STABILIZER =
        ITEMS.register("dfc_stabilizer",
            () -> new BlockItem(ModBlocks.DFC_STABILIZER.get(), basic()));
    public static final RegistryObject<BlockItem> DFC_RECEIVER =
        ITEMS.register("dfc_receiver", () -> new BlockItem(ModBlocks.DFC_RECEIVER.get(), basic()));
    public static final RegistryObject<Item> AMS_LENS =
        ITEMS.register("ams_lens",
            () -> new org.ffp.hbm1201machine.common.reactor.dfc.AmsLensItem());

    /** Old {@code ams_core_*}: DFC core multiplier 500/650/800/2500. */
    public static final Map<String, RegistryObject<Item>> AMS_CORES = registerAmsCores();
    /** Old {@code ams_catalyst_*}: 16 items (blank + 15 elements). */
    public static final Map<String, RegistryObject<Item>> AMS_CATALYSTS = registerAmsCatalysts();

    private static Map<String, RegistryObject<Item>> registerAmsCores() {
        Map<String, RegistryObject<Item>> map = new LinkedHashMap<>();
        map.put("sing", ITEMS.register("ams_core_sing",
            () -> new org.ffp.hbm1201machine.common.reactor.dfc.AmsCoreItem(
                500, 1_000_000_000L, 200, 10)));
        map.put("wormhole", ITEMS.register("ams_core_wormhole",
            () -> new org.ffp.hbm1201machine.common.reactor.dfc.AmsCoreItem(
                650, 1_500_000_000L, 200, 15)));
        map.put("eyeofharmony", ITEMS.register("ams_core_eyeofharmony",
            () -> new org.ffp.hbm1201machine.common.reactor.dfc.AmsCoreItem(
                800, 2_500_000_000L, 300, 10)));
        map.put("thingy", ITEMS.register("ams_core_thingy",
            () -> new org.ffp.hbm1201machine.common.reactor.dfc.AmsCoreItem(
                2500, 5_000_000_000L, 250, 5)));
        return map;
    }

    private static Map<String, RegistryObject<Item>> registerAmsCatalysts() {
        Map<String, RegistryObject<Item>> map = new LinkedHashMap<>();
        map.put("blank", ITEMS.register("ams_catalyst_blank",
            () -> new Item(new Item.Properties().stacksTo(1))));
        catalyst(map, "aluminium", 0xCCCCCC, 1_000_000L, 1.15F, 0.85F, 1.15F);
        catalyst(map, "beryllium", 0x97978B, 0L, 1.25F, 0.95F, 1.05F);
        catalyst(map, "caesium", 0x6400FF, 2_500_000L, 1.00F, 0.85F, 1.15F);
        catalyst(map, "cerium", 0x1D3FFF, 1_000_000L, 1.15F, 1.15F, 0.85F);
        catalyst(map, "cobalt", 0x789BBE, 0L, 1.25F, 1.05F, 0.95F);
        catalyst(map, "copper", 0xAADE29, 0L, 1.25F, 1.00F, 1.00F);
        catalyst(map, "dineutronium", 0x334077, 2_500_000L, 1.00F, 1.15F, 0.85F);
        catalyst(map, "euphemium", 0xFF9CD2, 2_500_000L, 1.00F, 1.00F, 1.00F);
        catalyst(map, "iron", 0xFF7E22, 1_000_000L, 1.15F, 0.95F, 1.05F);
        catalyst(map, "lithium", 0xFF2727, 0L, 1.25F, 0.85F, 1.15F);
        catalyst(map, "niobium", 0x3BF1B6, 1_000_000L, 1.15F, 1.05F, 0.95F);
        catalyst(map, "schrabidium", 0x32FFFF, 2_500_000L, 1.00F, 1.05F, 0.95F);
        catalyst(map, "strontium", 0xDD0D35, 1_000_000L, 1.15F, 1.00F, 1.00F);
        catalyst(map, "thorium", 0x653B22, 2_500_000L, 1.00F, 0.95F, 1.05F);
        catalyst(map, "tungsten", 0xF5FF48, 0L, 1.25F, 1.15F, 0.85F);
        return map;
    }

    private static void catalyst(Map<String, RegistryObject<Item>> map, String id, int color,
                                 long powerAbs, float powerMod, float heatMod, float fuelMod) {
        map.put(id, ITEMS.register("ams_catalyst_" + id,
            () -> new org.ffp.hbm1201machine.common.reactor.dfc.AmsCatalystItem(
                color, powerAbs, powerMod, heatMod, fuelMod)));
    }

    // --- ICF (R4) ------------------------------------------------------------------------------
    public static final RegistryObject<BlockItem> ICF = ITEMS.register("icf",
        () -> new BlockItem(ModBlocks.ICF.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_CONTROLLER =
        ITEMS.register("icf_controller", () -> new BlockItem(ModBlocks.ICF_CONTROLLER.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_PRESS =
        ITEMS.register("machine_icf_press", () -> new BlockItem(ModBlocks.ICF_PRESS.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_COMPONENT =
        ITEMS.register("icf_component", () -> new BlockItem(ModBlocks.ICF_COMPONENT.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_COMPONENT_VESSEL =
        ITEMS.register("icf_component_vessel",
            () -> new BlockItem(ModBlocks.ICF_COMPONENT_VESSEL.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_COMPONENT_VESSEL_WELDED =
        ITEMS.register("icf_component_vessel_welded",
            () -> new BlockItem(ModBlocks.ICF_COMPONENT_VESSEL_WELDED.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_COMPONENT_STRUCTURE =
        ITEMS.register("icf_component_structure",
            () -> new BlockItem(ModBlocks.ICF_COMPONENT_STRUCTURE.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_COMPONENT_STRUCTURE_BOLTED =
        ITEMS.register("icf_component_structure_bolted",
            () -> new BlockItem(ModBlocks.ICF_COMPONENT_STRUCTURE_BOLTED.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_LASER_COMPONENT =
        ITEMS.register("icf_laser_component",
            () -> new BlockItem(ModBlocks.ICF_LASER_COMPONENT.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_LASER_PORT =
        ITEMS.register("icf_laser_port",
            () -> new BlockItem(ModBlocks.ICF_LASER_PORT.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_LASER_CELL =
        ITEMS.register("icf_laser_cell",
            () -> new BlockItem(ModBlocks.ICF_LASER_CELL.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_LASER_EMITTER =
        ITEMS.register("icf_laser_emitter",
            () -> new BlockItem(ModBlocks.ICF_LASER_EMITTER.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_LASER_CAPACITOR =
        ITEMS.register("icf_laser_capacitor",
            () -> new BlockItem(ModBlocks.ICF_LASER_CAPACITOR.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_LASER_TURBO =
        ITEMS.register("icf_laser_turbo",
            () -> new BlockItem(ModBlocks.ICF_LASER_TURBO.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_BLOCK =
        ITEMS.register("icf_block", () -> new BlockItem(ModBlocks.ICF_BLOCK.get(), basic()));
    public static final RegistryObject<BlockItem> ICF_STRUCT =
        ITEMS.register("struct_icf_core",
            () -> new BlockItem(ModBlocks.ICF_STRUCT.get(), basic()));

    public static final RegistryObject<Item> ICF_PELLET_EMPTY =
        ITEMS.register("icf_pellet_empty", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ICF_PELLET =
        ITEMS.register("icf_pellet",
            () -> new org.ffp.hbm1201machine.common.reactor.icf.IcfPelletItem());
    public static final RegistryObject<Item> ICF_PELLET_DEPLETED =
        ITEMS.register("icf_pellet_depleted",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BLOWTORCH = ITEMS.register("blowtorch",
        () -> new org.ffp.hbm1201machine.common.item.IcfConversionToolItem(
            org.ffp.hbm1201machine.common.item.IcfConversionToolItem.Mode.BLOWTORCH));
    public static final RegistryObject<Item> BOLTGUN = ITEMS.register("boltgun",
        () -> new org.ffp.hbm1201machine.common.item.IcfConversionToolItem(
            org.ffp.hbm1201machine.common.item.IcfConversionToolItem.Mode.BOLTGUN));

    private static Map<String, RegistryObject<Item>> registerWatzPellets(boolean depleted) {
        Map<String, RegistryObject<Item>> map = new LinkedHashMap<>();
        for (org.ffp.hbm1201machine.common.reactor.watz.WatzPelletType type
            : org.ffp.hbm1201machine.common.reactor.watz.WatzPelletType.values()) {
            String name = (depleted ? "watz_pellet_depleted_" : "watz_pellet_") + type.id();
            map.put(type.id(), ITEMS.register(name,
                () -> new org.ffp.hbm1201machine.common.reactor.watz.WatzPelletItem(
                    type, depleted)));
        }
        return map;
    }

    private static Map<String, RegistryObject<Item>> registerPwrFuels(String prefix,
            org.ffp.hbm1201machine.common.reactor.pwr.PwrFuelItem.Stage stage) {
        Map<String, RegistryObject<Item>> map = new LinkedHashMap<>();
        for (org.ffp.hbm1201machine.common.reactor.pwr.PwrFuel fuel
            : org.ffp.hbm1201machine.common.reactor.pwr.PwrFuel.values()) {
            map.put(fuel.id(), ITEMS.register(prefix + fuel.id(),
                () -> new org.ffp.hbm1201machine.common.reactor.pwr.PwrFuelItem(fuel, stage)));
        }
        return map;
    }

    /** Old {@code missile_soyuz}: the Soyuz-FG launch vehicle (three skins in NBT). */
    public static final RegistryObject<Item> MISSILE_SOYUZ = ITEMS.register("missile_soyuz",
        () -> new org.ffp.hbm1201machine.common.item.SoyuzItem(new Item.Properties()));
    /** Old {@code missile_soyuz_lander}: orbital module for Gerald / lunar miner payloads. */
    public static final RegistryObject<Item> MISSILE_SOYUZ_LANDER =
        ITEMS.register("missile_soyuz_lander",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** Hidden item used only by {@code SoyuzRenderer} to pull the 3 skin OBJ models. */
    public static final RegistryObject<Item> SOYUZ_ROCKET_MODEL =
        ITEMS.register("soyuz_rocket_model", () -> new Item(new Item.Properties()));
    /** Hidden item used only by {@code MinerRocketRenderer} for the old minerRocket.obj. */
    public static final RegistryObject<Item> MINER_ROCKET_MODEL =
        ITEMS.register("miner_rocket_model", () -> new Item(new Item.Properties()));
    /** Hidden items used only by {@code SoyuzCapsuleRenderer} for soyuz_lander.obj's two parts. */
    public static final RegistryObject<Item> SOYUZ_LANDER_CAPSULE_MODEL =
        ITEMS.register("soyuz_lander_capsule_model", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SOYUZ_LANDER_CHUTE_MODEL =
        ITEMS.register("soyuz_lander_chute_model", () -> new Item(new Item.Properties()));

    public static final RegistryObject<BlockItem> CRATE_CAN_ITEM = ITEMS.register("crate_can",
        () -> new BlockItem(ModBlocks.CRATE_CAN.get(), basic()));
    public static final RegistryObject<BlockItem> CRATE_JUNGLE_ITEM = ITEMS.register("crate_jungle",
        () -> new BlockItem(ModBlocks.CRATE_JUNGLE.get(), basic()));
    public static final RegistryObject<Item> CROWBAR = ITEMS.register("crowbar",
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<BlockItem> DOOR_METAL_ITEM = ITEMS.register("door_metal",
        () -> new BlockItem(ModBlocks.DOOR_METAL.get(), basic()));
    public static final RegistryObject<BlockItem> DOOR_OFFICE_ITEM = ITEMS.register("door_office",
        () -> new BlockItem(ModBlocks.DOOR_OFFICE.get(), basic()));
    public static final RegistryObject<BlockItem> DOOR_BUNKER_ITEM = ITEMS.register("door_bunker",
        () -> new BlockItem(ModBlocks.DOOR_BUNKER.get(), basic()));
    public static final RegistryObject<BlockItem> DOOR_RED_ITEM = ITEMS.register("door_red",
        () -> new BlockItem(ModBlocks.DOOR_RED.get(), basic()));

    public static final RegistryObject<BlockItem> DECO_COMPUTER_ITEM = ITEMS.register(
        "deco_computer", () -> new BlockItem(ModBlocks.DECO_COMPUTER.get(), basic()));
    public static final RegistryObject<BlockItem> TAPE_RECORDER_ITEM = ITEMS.register(
        "tape_recorder", () -> new BlockItem(ModBlocks.TAPE_RECORDER.get(), basic()));

    public static final RegistryObject<BlockItem> DECO_ASBESTOS_ITEM = ITEMS.register(
        "deco_asbestos", () -> new BlockItem(ModBlocks.DECO_ASBESTOS.get(), basic()));
    public static final RegistryObject<BlockItem> DECO_RBMK_ITEM = ITEMS.register(
        "deco_rbmk", () -> new BlockItem(ModBlocks.DECO_RBMK.get(), basic()));
    public static final RegistryObject<BlockItem> DECO_RBMK_SMOOTH_ITEM = ITEMS.register(
        "deco_rbmk_smooth", () -> new BlockItem(ModBlocks.DECO_RBMK_SMOOTH.get(), basic()));
    public static final RegistryObject<BlockItem> TRAPDOOR_STEEL_ITEM = ITEMS.register(
        "trapdoor_steel", () -> new BlockItem(ModBlocks.TRAPDOOR_STEEL.get(), basic()));

    public static final RegistryObject<BlockItem> POLE_TOP_ITEM = ITEMS.register(
        "pole_top", () -> new BlockItem(ModBlocks.POLE_TOP.get(), basic()));

    public static final Map<String, RegistryObject<BlockItem>> LARGE_DOOR_ITEMS =
        registerVariantItems(ModBlocks.LARGE_DOORS);
    public static final Map<String, RegistryObject<BlockItem>> LARGE_HATCH_ITEMS =
        registerVariantItems(ModBlocks.LARGE_HATCHES);
    public static final RegistryObject<BlockItem> SEAL_FRAME_ITEM = ITEMS.register(
        "seal_frame", () -> new BlockItem(ModBlocks.SEAL_FRAME.get(), basic()));
    public static final RegistryObject<BlockItem> SEAL_CONTROLLER_ITEM = ITEMS.register(
        "seal_controller", () -> new BlockItem(ModBlocks.SEAL_CONTROLLER.get(), basic()));

    public static final Map<String, RegistryObject<BlockItem>> LADDER_ITEMS =
        registerVariantItems(ModBlocks.LADDERS);

    public static final RegistryObject<BlockItem> MUSH_ITEM = ITEMS.register(
        "mush", () -> new BlockItem(ModBlocks.MUSH.get(), basic()));
    public static final RegistryObject<BlockItem> MUSH_BLOCK_ITEM = ITEMS.register(
        "mush_block", () -> new BlockItem(ModBlocks.MUSH_BLOCK.get(), basic()));
    public static final RegistryObject<BlockItem> MUSH_BLOCK_STEM_ITEM = ITEMS.register(
        "mush_block_stem", () -> new BlockItem(ModBlocks.MUSH_BLOCK_STEM.get(), basic()));

    public static final Map<String, RegistryObject<BlockItem>> SPOTLIGHT_ITEMS =
        registerVariantItems(ModBlocks.SPOTLIGHTS);

    public static final RegistryObject<BlockItem> BRICK_FORGOTTEN_ITEM = ITEMS.register(
        "brick_forgotten", () -> new BlockItem(ModBlocks.BRICK_FORGOTTEN.get(), basic()));
    public static final RegistryObject<BlockItem> BRICK_FORGOTTEN_LOCK_ITEM = ITEMS.register(
        "brick_forgotten_lock", () -> new BlockItem(ModBlocks.BRICK_FORGOTTEN_LOCK.get(), basic()));

    public static final Map<String, RegistryObject<BlockItem>> METEOR_ITEMS =
        registerVariantItems(ModBlocks.METEOR_BLOCKS);
    public static final RegistryObject<BlockItem> METEOR_PILLAR_ITEM = ITEMS.register(
        "meteor_pillar", () -> new BlockItem(ModBlocks.METEOR_PILLAR.get(), basic()));
    public static final RegistryObject<BlockItem> METEOR_BATTERY_ITEM = ITEMS.register(
        "meteor_battery", () -> new BlockItem(ModBlocks.METEOR_BATTERY.get(), basic()));
    public static final RegistryObject<BlockItem> FENCE_METAL_ITEM = ITEMS.register(
        "fence_metal", () -> new BlockItem(ModBlocks.FENCE_METAL.get(), basic()));

    public static final RegistryObject<BlockItem> STEEL_GRATE_ITEM = ITEMS.register(
        "steel_grate", () -> new BlockItem(ModBlocks.STEEL_GRATE.get(), basic()));
    public static final RegistryObject<BlockItem> STEEL_GRATE_WIDE_ITEM = ITEMS.register(
        "steel_grate_wide", () -> new BlockItem(ModBlocks.STEEL_GRATE_WIDE.get(), basic()));

    public static final RegistryObject<BlockItem> REINFORCED_GLASS_ITEM = ITEMS.register(
        "reinforced_glass", () -> new BlockItem(ModBlocks.REINFORCED_GLASS.get(), basic()));
    public static final RegistryObject<BlockItem> REINFORCED_GLASS_PANE_ITEM = ITEMS.register(
        "reinforced_glass_pane", () -> new BlockItem(ModBlocks.REINFORCED_GLASS_PANE.get(), basic()));

    public static final Map<String, RegistryObject<BlockItem>> LIGHTSTONE_ITEMS =
        registerVariantItems(ModBlocks.LIGHTSTONE_BLOCKS);
    public static final Map<String, RegistryObject<BlockItem>> LIGHTSTONE_SLAB_ITEMS =
        registerVariantItems(ModBlocks.LIGHTSTONE_SLABS);
    public static final Map<String, RegistryObject<BlockItem>> LIGHTSTONE_STAIR_ITEMS =
        registerVariantItems(ModBlocks.LIGHTSTONE_STAIRS);

    public static final Map<String, RegistryObject<BlockItem>> SCAFFOLD_ITEMS =
        registerVariantItems(ModBlocks.SCAFFOLDS);
    public static final RegistryObject<BlockItem> STEEL_POLES_ITEM = ITEMS.register(
        "steel_poles", () -> new BlockItem(ModBlocks.STEEL_POLES.get(), basic()));

    public static final RegistryObject<BlockItem> BRICK_FIRE_SLAB_ITEM = ITEMS.register(
        "brick_fire_slab", () -> new BlockItem(ModBlocks.BRICK_FIRE_SLAB.get(), basic()));
    public static final RegistryObject<BlockItem> BRICK_FIRE_STAIRS_ITEM = ITEMS.register(
        "brick_fire_stairs", () -> new BlockItem(ModBlocks.BRICK_FIRE_STAIRS.get(), basic()));

    public static final Map<String, RegistryObject<BlockItem>> BRICK_ITEMS =
        registerVariantItems(ModBlocks.BRICK_BLOCKS);
    public static final Map<String, RegistryObject<BlockItem>> BRICK_SLAB_ITEMS =
        registerVariantItems(ModBlocks.BRICK_SLABS);
    public static final Map<String, RegistryObject<BlockItem>> BRICK_STAIR_ITEMS =
        registerVariantItems(ModBlocks.BRICK_STAIRS);

    public static final Map<String, RegistryObject<BlockItem>> COLORED_CONCRETE_ITEMS =
        registerVariantItems(ModBlocks.COLORED_CONCRETE);
    public static final Map<String, RegistryObject<BlockItem>> COLORED_CONCRETE_EXT_ITEMS =
        registerVariantItems(ModBlocks.COLORED_CONCRETE_EXT);
    public static final Map<String, RegistryObject<BlockItem>> PLATEMETAL_ITEMS =
        registerVariantItems(ModBlocks.PLATEMETAL);
    public static final RegistryObject<BlockItem> BRICK_RED_ITEM = ITEMS.register("brick_red",
        () -> new BlockItem(ModBlocks.BRICK_RED.get(), basic()));
    public static final Map<String, RegistryObject<BlockItem>> VINYL_TILE_ITEMS =
        registerVariantItems(ModBlocks.VINYL_TILES);
    public static final RegistryObject<BlockItem> LANTERN_ITEM = ITEMS.register("lantern",
        () -> new org.ffp.hbm1201machine.common.item.LanternItem(
            ModBlocks.LANTERN.get(), basic()));

    public static final Map<String, RegistryObject<BlockItem>> CONCRETE_BRICK_SLAB_ITEMS =
        registerVariantItems(ModBlocks.CONCRETE_BRICK_SLABS);
    public static final Map<String, RegistryObject<BlockItem>> CONCRETE_BRICK_STAIR_ITEMS =
        registerVariantItems(ModBlocks.CONCRETE_BRICK_STAIRS);

    public static final Map<String, RegistryObject<BlockItem>> CONCRETE_SLAB_ITEMS =
        registerVariantItems(ModBlocks.CONCRETE_SLABS);
    public static final Map<String, RegistryObject<BlockItem>> CONCRETE_STAIR_ITEMS =
        registerVariantItems(ModBlocks.CONCRETE_STAIRS);

    private static Map<String, RegistryObject<BlockItem>> registerVariantItems(
        Map<String, RegistryObject<Block>> blocks) {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        for (String id : blocks.keySet()) {
            map.put(id, ITEMS.register(id, () -> new BlockItem(blocks.get(id).get(), basic())));
        }
        return map;
    }

    public static final Map<String, RegistryObject<BlockItem>> STEEL_ITEMS = registerSteelItems();
    public static final RegistryObject<BlockItem> BLOCK_FIBERGLASS_ITEM = ITEMS.register(
        "block_fiberglass", () -> new BlockItem(ModBlocks.BLOCK_FIBERGLASS.get(), basic()));

    private static Map<String, RegistryObject<BlockItem>> registerSteelItems() {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        for (String id : ModBlocks.STEEL_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.STEEL_BLOCKS.get(id).get(), basic())));
        }
        return map;
    }

    public static final Map<String, RegistryObject<BlockItem>> CONCRETE_ITEMS =
        registerConcreteItems();
    public static final RegistryObject<BlockItem> CONCRETE_PILLAR_ITEM = ITEMS.register(
        "concrete_pillar", () -> new BlockItem(ModBlocks.CONCRETE_PILLAR.get(), basic()));

    private static Map<String, RegistryObject<BlockItem>> registerConcreteItems() {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        for (String id : ModBlocks.CONCRETE_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.CONCRETE_BLOCKS.get(id).get(), basic())));
        }
        return map;
    }

    public static final Map<String, RegistryObject<BlockItem>> DECO_VARIANT_ITEMS =
        registerDecoVariantItems();

    private static Map<String, RegistryObject<BlockItem>> registerDecoVariantItems() {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        for (String id : ModBlocks.DECO_VARIANTS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.DECO_VARIANTS.get(id).get(), basic())));
        }
        return map;
    }

    public static final Map<String, RegistryObject<BlockItem>> GLASS_ITEMS = registerGlassItems();

    private static Map<String, RegistryObject<BlockItem>> registerGlassItems() {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        for (String id : ModBlocks.GLASS_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.GLASS_BLOCKS.get(id).get(), basic())));
        }
        return map;
    }

    public static final Map<String, RegistryObject<BlockItem>> DECO_ITEMS = registerDecoItems();

    private static Map<String, RegistryObject<BlockItem>> registerDecoItems() {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        for (String id : ModBlocks.DECO_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.DECO_BLOCKS.get(id).get(), basic())));
        }
        return map;
    }

    /** Block items for the gneiss / lab-tile / tritium-lamp decoration batch. */
    public static final Map<String, RegistryObject<BlockItem>> DECO_STONE_ITEMS =
        registerDecoStoneItems();

    private static Map<String, RegistryObject<BlockItem>> registerDecoStoneItems() {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        for (String id : ModBlocks.DECO_STONE_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.DECO_STONE_BLOCKS.get(id).get(), basic())));
        }
        return map;
    }

    /** Block items for the basalt and reinforced decoration families. */
    public static final Map<String, RegistryObject<BlockItem>> DECO_EXTRA_ITEMS =
        registerDecoExtraItems();

    private static Map<String, RegistryObject<BlockItem>> registerDecoExtraItems() {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        for (String id : ModBlocks.BASALT_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.BASALT_BLOCKS.get(id).get(), basic())));
        }
        for (String id : ModBlocks.REINFORCED_DECO_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.REINFORCED_DECO_BLOCKS.get(id).get(), basic())));
        }
        for (String id : ModBlocks.BARBED_WIRE_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.BARBED_WIRE_BLOCKS.get(id).get(), basic())));
        }
        for (String id : ModBlocks.DEPTH_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.DEPTH_BLOCKS.get(id).get(), basic())));
        }
        for (String id : ModBlocks.JUNGLE_BRICK_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.JUNGLE_BRICK_BLOCKS.get(id).get(), basic())));
        }
        return map;
    }

    /** Block items for the old gas clouds (creative/testing; they drop nothing). */
    public static final Map<String, RegistryObject<BlockItem>> GAS_ITEMS = registerGasItems();
    public static final Map<String, RegistryObject<BlockItem>> VENT_ITEMS = registerVentItems();

    private static Map<String, RegistryObject<BlockItem>> registerGasItems() {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        for (String id : ModBlocks.GAS_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.GAS_BLOCKS.get(id).get(), basic())));
        }
        return map;
    }

    private static Map<String, RegistryObject<BlockItem>> registerVentItems() {
        Map<String, RegistryObject<BlockItem>> map = new LinkedHashMap<>();
        for (String id : ModBlocks.VENT_BLOCKS.keySet()) {
            map.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.VENT_BLOCKS.get(id).get(), basic())));
        }
        return map;
    }

    /** Block items for the skeleton machine batch, in {@link MachineRegistry} order. */
    public static final List<RegistryObject<BlockItem>> MACHINES = registerMachineItems();

    /** Block items for the sliced large-machine part blocks: machine id -> item. */
    public static final Map<String, RegistryObject<BlockItem>> SLICED_PARTS = registerSlicedPartItems();

    // mass_storage has four material variants (old meta 0..3), so it registers four items.
    public static final RegistryObject<BlockItem> MASS_STORAGE_WOOD =
        massStorageItem("wood", org.ffp.hbm1201machine.common.block.MassStorageBlock.Variant.WOOD);
    public static final RegistryObject<BlockItem> MASS_STORAGE_IRON =
        massStorageItem("iron", org.ffp.hbm1201machine.common.block.MassStorageBlock.Variant.IRON);
    public static final RegistryObject<BlockItem> MASS_STORAGE_STEEL =
        massStorageItem("steel", org.ffp.hbm1201machine.common.block.MassStorageBlock.Variant.STEEL);
    public static final RegistryObject<BlockItem> MASS_STORAGE_DESH =
        massStorageItem("desh", org.ffp.hbm1201machine.common.block.MassStorageBlock.Variant.DESH);

    private static RegistryObject<BlockItem> massStorageItem(String id,
            org.ffp.hbm1201machine.common.block.MassStorageBlock.Variant variant) {
        return ITEMS.register("mass_storage_" + id,
            () -> new org.ffp.hbm1201machine.common.item.MassStorageItem(
                ModBlocks.MACHINES.get("mass_storage").get(), basic(), variant));
    }

    private static List<RegistryObject<BlockItem>> registerMachineItems() {
        List<RegistryObject<BlockItem>> items = new ArrayList<>();
        for (MachineDef def : MachineRegistry.ALL) {
            if (ModBlocks.RAILS.containsKey(def.name())) continue; // rails are not machine blocks
            if (def.name().equals("mass_storage")) continue; // four variant items above
            items.add(ITEMS.register(def.name(),
                () -> new MachineBlockItem(ModBlocks.MACHINES.get(def.name()).get(), basic())));
        }
        // Old rail family: plain BlockItems (vanilla placement), appended after the machines.
        for (var entry : ModBlocks.RAILS.entrySet()) {
            items.add(ITEMS.register(entry.getKey(),
                () -> new BlockItem(entry.getValue().get(), basic())));
        }
        return items;
    }

    private static Map<String, RegistryObject<BlockItem>> registerSlicedPartItems() {
        Map<String, RegistryObject<BlockItem>> items = new LinkedHashMap<>();
        for (String machine : SliceManifests.CELLS.keySet().stream().sorted().toList()) {
            items.put(machine, ITEMS.register("machine_part_" + machine,
                () -> new org.ffp.hbm1201machine.common.item.SlicedMachinePartItem(
                    ModBlocks.SLICED_PARTS.get(machine).get(), basic())));
        }
        return items;
    }

    // --- RBMK pellets and the empty rod (R4 content) ------------------------------------------
    private static final String[] RBMK_PELLET_IDS = {
        "balefire", "balefire_gold", "drx", "flashlead", "hea241", "hea242", "heaus", "hen",
        "hep239", "hep241", "hes", "heu233", "heu235", "lea", "leaus", "lep", "les", "mea",
        "men", "mep", "mes", "meu", "mox", "po210be", "pu238be", "ra226be", "thmeu", "ueu",
        "uzh", "zfb_am_mix", "zfb_bismuth", "zfb_pu241"
    };

    public static final Map<String, RegistryObject<Item>> RBMK_PELLETS = registerRbmkPellets();

    public static final RegistryObject<Item> RBMK_FUEL_EMPTY =
        ITEMS.register("rbmk_fuel_empty", () -> new Item(new Item.Properties().stacksTo(1)));

    private static Map<String, RegistryObject<Item>> registerRbmkPellets() {
        Map<String, RegistryObject<Item>> pellets = new LinkedHashMap<>();
        for (String id : RBMK_PELLET_IDS) {
            String name = "rbmk_pellet_" + id;
            pellets.put(name, ITEMS.register(name,
                () -> new org.ffp.hbm1201machine.common.item.RbmkPelletItem(
                    new Item.Properties())));
        }
        return pellets;
    }

    private ModItems() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
