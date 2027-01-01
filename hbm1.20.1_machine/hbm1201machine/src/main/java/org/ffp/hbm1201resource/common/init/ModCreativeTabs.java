package org.ffp.hbm1201resource.common.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.common.config.FeatureConfig;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.common.fluid.FluidData;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.item.ResourceFluidContainerItem;

/** Creative tab registry for the resource module. */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Hbm1201resource.MODID);

    public static final RegistryObject<CreativeModeTab> RESOURCE = CREATIVE_MODE_TABS.register("resource",
        () -> CreativeModeTab.builder()
            .title(Component.literal("HBM Resource"))
            .icon(() -> new ItemStack(ModItems.INGOT_URANIUM.get()))
            .displayItems((params, rawOutput) -> {
                CreativeModeTab.Output output = FeatureConfig.filterCreative(rawOutput);
                output.accept(ModItems.URANIUM_ORE.get());
                output.accept(ModItems.THORIUM_ORE.get());
                output.accept(ModItems.STONE_GNEISS.get());
                output.accept(ModItems.STONE_DEPTH.get());
                output.accept(ModItems.STONE_DEPTH_NETHER.get());
                output.accept(ModItems.RAW_URANIUM.get());
                output.accept(ModItems.RAW_THORIUM.get());
                output.accept(ModItems.RAW_ALUMINIUM.get());
                output.accept(ModItems.RAW_BERYLLIUM.get());
                output.accept(ModItems.RAW_COBALT.get());
                output.accept(ModItems.RAW_LEAD.get());
                output.accept(ModItems.RAW_LITHIUM.get());
                output.accept(ModItems.RAW_PLUTONIUM.get());
                output.accept(ModItems.RAW_SCHRABIDIUM.get());
                output.accept(ModItems.RAW_TITANIUM.get());
                output.accept(ModItems.RAW_TUNGSTEN.get());
                output.accept(ModItems.DUST_URANIUM.get());
                output.accept(ModItems.DUST_THORIUM.get());
                output.accept(ModItems.INGOT_URANIUM.get());
                output.accept(ModItems.INGOT_THORIUM.get());
                output.accept(ModItems.LITHIUM.get());
                output.accept(ModItems.STEEL_INGOT.get());
                output.accept(ModItems.STEEL_PLATE.get());
                output.accept(ModItems.IRON_PLATE.get());
                output.accept(ModItems.COPPER_PLATE.get());
                output.accept(ModItems.COPPER_WIRE.get());
                output.accept(ModItems.SAWBLADE.get());
                output.accept(ModItems.BEDROCK_ORE_BASE.get());
                ModItems.BEDROCK_ORE_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.MATERIAL_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.MATERIAL_BLOCK_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LEGACY_BLOCK_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.FLUID_BUCKETS.values().forEach(item -> output.accept(item.get()));
                ModItems.ORE_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.DEEPSLATE_ORE_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.BRICK_FIRE.get());
                output.accept(ModItems.LIMESTONE.get());
                output.accept(ModItems.CLUSTER_IRON.get());
                output.accept(ModItems.CLUSTER_TITANIUM.get());
                output.accept(ModItems.CLUSTER_ALUMINIUM.get());
                output.accept(ModItems.CLUSTER_COPPER.get());
                output.accept(ModItems.CLUSTER_DEPTH_IRON.get());
                output.accept(ModItems.CLUSTER_DEPTH_TITANIUM.get());
                output.accept(ModItems.CLUSTER_DEPTH_TUNGSTEN.get());
                output.accept(ModItems.GEYSIR_CHLORINE.get());
                output.accept(ModItems.GEYSIR_NETHER.get());
                output.accept(ModItems.CONCRETE.get());
                output.accept(ModItems.CONCRETE_SMOOTH.get());
                output.accept(ModItems.STRUCT_LAUNCHER.get());
                output.accept(ModItems.STRUCT_SCAFFOLD.get());
                ModItems.LEGACY_MATERIAL_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LEGACY_M2_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.PLASTIC_SCRAP_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.BOBBLEHEAD_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.BALL_DYNAMITE.get());
                output.accept(ModItems.BALLISTITE.get());
                ModItems.WASTE_PLATES.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.EGG_GLYPHID.get());
                ModItems.FOODS.values().forEach(item -> output.accept(item.get()));
                ModItems.SPECIAL_FOODS.values().forEach(item -> output.accept(item.get()));
                ModItems.APPLES.values().forEach(item -> output.accept(item.get()));
                ModItems.CONSERVES.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.CAN_KEY.get());
                output.accept(ModItems.SYRINGE_EMPTY.get());
                output.accept(ModItems.SYRINGE_METAL_EMPTY.get());
                ModItems.MEDICAL.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.PILL_HERBAL.get());
                output.accept(ModItems.PILL_RED.get());
                output.accept(ModItems.BOTTLE_EMPTY.get());
                output.accept(ModItems.BOTTLE2_EMPTY.get());
                output.accept(ModItems.BOTTLE_OPENER.get());
                output.accept(ModItems.CAP_NUKA.get());
                output.accept(ModItems.CAP_QUANTUM.get());
                output.accept(ModItems.CAP_SPARKLE.get());
                output.accept(ModItems.CAP_KORL.get());
                output.accept(ModItems.CAP_FRITZ.get());
                ModItems.DRINKS.values().forEach(item -> output.accept(item.get()));
                ModItems.SPECIAL_DRINKS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.CAN_EMPTY.get());
                output.accept(ModItems.RING_PULL.get());
                ModItems.CANNED_DRINKS.values().forEach(item -> output.accept(item.get()));
                ModItems.LEGACY_M5_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LEGACY_UPGRADE_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LEGACY_BATTERY_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LEGACY_DRILL_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.LEGACY_STAMP_ITEMS.values().forEach(item -> output.accept(item.get()));
                ModItems.ARC_ELECTRODES.values().forEach(item -> output.accept(item.get()));
                ModItems.BURNT_ARC_ELECTRODES.values().forEach(item -> output.accept(item.get()));
                ModItems.MOLD_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(ModItems.SCRAPS.get());
                ModItems.BLADES_ITEMS.values().forEach(item -> output.accept(item.get()));

                // Stage 1: duct tape and the fluid barrel family (the tools live in the Tools tab).
                output.accept(ModItems.DUCTTAPE.get());
                output.accept(ModItems.FLUID_BARREL_EMPTY.get());
                output.accept(ModItems.FLUID_BARREL_INFINITE.get());

                output.accept(ModItems.CANISTER_EMPTY.get());
                output.accept(ModItems.GAS_EMPTY.get());
                output.accept(ModItems.FLUID_TANK_EMPTY.get());
                output.accept(ModItems.FLUID_TANK_LEAD_EMPTY.get());
                output.accept(ModItems.CELL_EMPTY.get());
                output.accept(ModItems.CANISTER_NAPALM.get());
                output.accept(ModItems.CELL_UF6.get());
                output.accept(ModItems.CELL_PUF6.get());
                output.accept(ModItems.CELL_DEUTERIUM.get());
                output.accept(ModItems.CELL_TRITIUM.get());
                output.accept(ModItems.CELL_SAS3.get());
                output.accept(ModItems.CELL_ANTIMATTER.get());
                output.accept(ModItems.CELL_ANTI_SCHRABIDIUM.get());
                output.accept(ModItems.CELL_BALEFIRE.get());
                output.accept(ModItems.FLUORITE.get());
                output.accept(ModItems.NITER.get());
                output.accept(ModItems.SULFUR.get());
                output.accept(ModItems.LIGNITE.get());
                output.accept(ModItems.CINNEBAR.get());
                output.accept(ModItems.OIL_TAR.get());
                output.accept(ModItems.COAL_INFERNAL.get());

                for (FluidInfo info : FluidData.ALL) {
                    if (info.hasCanister()) {
                        output.accept(ResourceFluidContainerItem.withFluid(ModItems.CANISTER_FULL.get(),
                            info.id(), ModItems.CONTAINER_CAPACITY));
                    }
                    if (info.hasGasTank()) {
                        output.accept(ResourceFluidContainerItem.withFluid(ModItems.GAS_FULL.get(),
                            info.id(), ModItems.CONTAINER_CAPACITY));
                    }
                    if (!info.hasUniversalTank()) continue;
                    output.accept(ResourceFluidContainerItem.withFluid(ModItems.FLUID_TANK_LEAD_FULL.get(),
                        info.id(), ModItems.CONTAINER_CAPACITY));
                    if (!info.has(FluidInfo.LEAD_CONTAINER)) {
                        output.accept(ResourceFluidContainerItem.withFluid(ModItems.FLUID_TANK_FULL.get(),
                            info.id(), ModItems.CONTAINER_CAPACITY));
                    }
                }
            })
            .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus bus) {
        CREATIVE_MODE_TABS.register(bus);
    }
}
