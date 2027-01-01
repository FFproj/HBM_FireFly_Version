package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.hazard.HazardEntry;
import com.fireflytech.core.api.hazard.HazardRegistry;
import com.fireflytech.core.api.hazard.HazardType;
import com.fireflytech.core.api.hazard.HazmatRegistry;

/**
 * {@code /hbm hazard hand} — prints the resolved hazards of the held stack and the player's
 * hazmat rating. Test helper for the hazard table; no gameplay effect.
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HazardCommandEvents {

    private HazardCommandEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("hazard")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("hand")
                    .executes(HazardCommandEvents::hand))
                .then(Commands.literal("debug")
                    .then(Commands.literal("selftest")
                        .executes(HazardCommandEvents::selftest)))));
    }

    private static int hand(com.mojang.brigadier.context.CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        var player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Player only."));
            return 0;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            source.sendFailure(Component.literal("Empty hand."));
            return 0;
        }

        source.sendSuccess(() -> Component.literal(
            ForgeRegistries.ITEMS.getKey(stack.getItem()) + " x" + stack.getCount()), false);

        var entries = HazardRegistry.of(stack);
        if (entries.isEmpty()) {
            source.sendSuccess(() -> Component.literal("  no hazards"), false);
        }
        for (HazardEntry entry : entries) {
            float level = entry.level(stack, player);
            source.sendSuccess(() -> Component.literal(String.format("  %-11s %.4f%s",
                entry.type().id(), level, entry.modifiers().isEmpty() ? "" : " (modified)")), false);
        }

        double resistance = HazmatRegistry.resistance(player);
        source.sendSuccess(() -> Component.literal(String.format(
            "hazmat resistance %.3f -> %.1f%% blocked",
            resistance, HazmatRegistry.protectionPercent(player))), false);
        return entries.size();
    }

    /** RCON-friendly check of the tag table and the hazmat formula; prints PASS or FAIL lines. */
    private static int selftest(com.mojang.brigadier.context.CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        int checks = 0;
        int fails = 0;

        fails += expect(source, checks++, "hbm1201resource:ingot_uranium", HazardType.RADIATION, 0.35F);
        fails += expect(source, checks++, "hbm1201resource:powder_uranium", HazardType.RADIATION, 1.05F);
        fails += expect(source, checks++, "hbm1201resource:block_uranium", HazardType.RADIATION, 3.5F);
        fails += expect(source, checks++, "hbm1201resource:nugget_uranium", HazardType.RADIATION, 0.035F);
        fails += expect(source, checks++, "hbm1201resource:powder_coal", HazardType.COAL, 3.0F);
        fails += expect(source, checks++, "hbm1201resource:ore_uranium", HazardType.RADIATION, 0.0F);
        // ZIRNOX rods: fresh fuel uses the base value, spent fuel the depleted value.
        fails += expect(source, checks++, "hbm1201nuclear:rod_zirnox_uranium_fuel", HazardType.RADIATION, 0.5F);
        fails += expect(source, checks++, "hbm1201nuclear:rod_zirnox_les_fuel", HazardType.RADIATION, 5.85F);
        fails += expect(source, checks++,
            "hbm1201nuclear:rod_zirnox_natural_uranium_fuel_depleted", HazardType.RADIATION, 172.5F);

        checks += 1;
        ItemStack tnt = new ItemStack(Items.TNT);
        float explosive = HazardRegistry.level(tnt, HazardType.EXPLOSIVE);
        if (Math.abs(explosive - 4.0F) > 1e-4F) {
            source.sendFailure(Component.literal("[hazard] FAIL tnt explosive=" + explosive + " expected 4.0"));
            fails++;
        }

        double attenuation = HazmatRegistry.attenuation(1.0D);
        if (Math.abs(attenuation - 0.1D) > 1e-6D) {
            source.sendFailure(Component.literal("[hazard] FAIL attenuation(1.0)=" + attenuation + " expected 0.1"));
            fails++;
        }

        // Old aMatHaz: a full yellow suit sums to 0.6, the PaA battle suit to 1.7.
        checks += 2;
        fails += expectSet(source, "hazmat", 0.6D,
            org.ffp.hbm1201nuclear.common.init.ModItems.HAZMAT_HELMET.get(),
            org.ffp.hbm1201nuclear.common.init.ModItems.HAZMAT_PLATE.get(),
            org.ffp.hbm1201nuclear.common.init.ModItems.HAZMAT_LEGS.get(),
            org.ffp.hbm1201nuclear.common.init.ModItems.HAZMAT_BOOTS.get());
        fails += expectSet(source, "hazmat_paa", 1.7D,
            org.ffp.hbm1201nuclear.common.init.ModItems.HAZMAT_PAA_HELMET.get(),
            org.ffp.hbm1201nuclear.common.init.ModItems.HAZMAT_PAA_PLATE.get(),
            org.ffp.hbm1201nuclear.common.init.ModItems.HAZMAT_PAA_LEGS.get(),
            org.ffp.hbm1201nuclear.common.init.ModItems.HAZMAT_PAA_BOOTS.get());

        int total = checks;
        if (fails == 0) {
            source.sendSuccess(() -> Component.literal("[hazard] PASS checks=" + total), false);
        } else {
            source.sendFailure(Component.literal("[hazard] FAIL fails=" + fails + " checks=" + total));
        }
        return fails;
    }

    private static int expect(CommandSourceStack source, int index, String id, HazardType type, float wanted) {
        ResourceLocation key = new ResourceLocation(id);
        Item item = ForgeRegistries.ITEMS.getValue(key);
        if (item == null) {
            source.sendFailure(Component.literal("[hazard] FAIL missing item " + id));
            return 1;
        }
        float level = HazardRegistry.level(new ItemStack(item), type);
        if (Math.abs(level - wanted) > 1e-4F) {
            source.sendFailure(Component.literal(String.format(
                "[hazard] FAIL %s %s=%.4f expected %.4f", id, type.id(), level, wanted)));
            return 1;
        }
        return 0;
    }

    private static int expectSet(CommandSourceStack source, String name, double wanted, Item... pieces) {
        double total = 0.0D;
        for (Item piece : pieces) {
            total += HazmatRegistry.stackResistance(new ItemStack(piece));
        }
        if (Math.abs(total - wanted) > 1.0E-6D) {
            source.sendFailure(Component.literal(String.format(
                "[hazard] FAIL %s set resistance=%.4f expected %.4f", name, total, wanted)));
            return 1;
        }
        return 0;
    }
}
