package org.ffp.hbm1201machine.common.event;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.ffp.hbm1201machine.Hbm1201machine;

import java.util.Map;

/**
 * Old {@code com.hbm.handler.FuelHandler} burn times, restored as a Forge fuel event.
 *
 * <p>1.20.1 has no {@code IFuelHandler}; {@link net.minecraftforge.common.ForgeHooks#getBurnTime}
 * is the single entry point used by HBM furnaces, fireboxes, generators, presses and the rotary
 * furnace. Mapping the old item ids here keeps those machines working without touching every
 * consumer. Items that were never ported (biomass, briquette, block_coke, ...) are simply absent.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FuelBurnEvents {

    private static final int SINGLE = 200;

    private static final Map<ResourceLocation, Integer> BURN_TIMES = Map.ofEntries(
        // solid fuel family (machine namespace: missile feedstock)
        entry("hbm1201machine", "solid_fuel", SINGLE * 16),
        entry("hbm1201machine", "rocket_fuel", SINGLE * 32),
        entry("hbm1201machine", "solid_fuel_bf", SINGLE * 160),
        entry("hbm1201machine", "solid_fuel_presto", SINGLE * 40),
        entry("hbm1201machine", "solid_fuel_presto_triplet", SINGLE * 200),
        entry("hbm1201machine", "solid_fuel_presto_bf", SINGLE * 400),
        entry("hbm1201machine", "solid_fuel_presto_triplet_bf", SINGLE * 2000),

        // resource-module legacy fuels
        entry("hbm1201resource", "briquette_coal", SINGLE * 10),
        entry("hbm1201resource", "briquette_lignite", SINGLE * 8),
        entry("hbm1201resource", "briquette_wood", SINGLE * 2),
        entry("hbm1201resource", "lignite", 1_200),
        entry("hbm1201resource", "powder_lignite", 1_200),
        entry("hbm1201resource", "powder_coal", SINGLE * 8),
        entry("hbm1201resource", "crystal_coal", 6_400),
        entry("hbm1201resource", "coal_infernal", 4_800),
        entry("hbm1201resource", "powder_fire", 6_400),
        entry("hbm1201resource", "powder_sawdust", SINGLE / 2),
        entry("hbm1201resource", "scrap", SINGLE / 4),
        entry("hbm1201resource", "dust", SINGLE / 8),

        // coke family (old single "coke" split into material variants in the port)
        entry("hbm1201resource", "coke_coal", SINGLE * 16),
        entry("hbm1201resource", "coke_lignite", SINGLE * 16),
        entry("hbm1201resource", "coke_petroleum", SINGLE * 16),

        // ash variants: old powder_ash metadata 0..4 was 100/200/100/200/100
        entry("hbm1201resource", "powder_ash_wood", SINGLE / 2),
        entry("hbm1201resource", "powder_ash_coal", SINGLE),
        entry("hbm1201resource", "powder_ash_misc", SINGLE / 2),
        entry("hbm1201resource", "powder_ash_fly", SINGLE),
        entry("hbm1201resource", "powder_ash_soot", SINGLE / 2)
    );

    private static Map.Entry<ResourceLocation, Integer> entry(String namespace, String path,
                                                              int burnTime) {
        return Map.entry(new ResourceLocation(namespace, path), burnTime);
    }

    private FuelBurnEvents() {
    }

    @SubscribeEvent
    public static void onFurnaceFuel(FurnaceFuelBurnTimeEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        Integer burn = BURN_TIMES.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        if (burn != null) event.setBurnTime(burn);
    }
}
