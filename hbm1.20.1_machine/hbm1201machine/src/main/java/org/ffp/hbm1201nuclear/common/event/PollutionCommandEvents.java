package org.ffp.hbm1201nuclear.common.event;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.api.hazard.GasMask;
import com.fireflytech.core.api.hazard.ProtectionClass;
import com.fireflytech.core.api.hazard.ProtectionRegistry;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.pollution.PollutionDefaults;
import com.fireflytech.core.common.pollution.PollutionSavedData;
import com.fireflytech.core.api.pollution.PollutionType;
import org.ffp.hbm1201nuclear.common.init.ModEffects;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * {@code /hbm pollution ...} debug surface for the old PollutionHandler:
 * {@code get <pos>}, {@code cell [pos]}, {@code set <type> <amount> <pos>},
 * {@code clear}, {@code debug selftest}.
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PollutionCommandEvents {

    private static final BlockPos TEST_POS = new BlockPos(0, 200, 0);

    private PollutionCommandEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("pollution")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("get")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(PollutionCommandEvents::get)))
                .then(Commands.literal("cell")
                    .executes(PollutionCommandEvents::cellHere)
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(PollutionCommandEvents::cellAt)))
                .then(Commands.literal("set")
                    .then(Commands.argument("type", StringArgumentType.word())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.0D))
                            .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(PollutionCommandEvents::set)))))
                .then(Commands.literal("clear").executes(PollutionCommandEvents::clear))
                .then(Commands.literal("debug")
                    .then(Commands.literal("selftest")
                        .executes(PollutionCommandEvents::selftest))))
            // Test aid: jetpacks start empty (old behaviour), which makes acceptance awkward
            // without a kerosene chain. Fills the held (or worn) jetpack on demand.
            .then(Commands.literal("armor")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("filljetpack")
                    .executes(context -> fillJetpack(context, -1))
                    .then(Commands.argument("amount",
                            com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                        .executes(context -> fillJetpack(context,
                            com.mojang.brigadier.arguments.IntegerArgumentType
                                .getInteger(context, "amount")))))));
    }

    private static int fillJetpack(CommandContext<CommandSourceStack> context, int amount) {
        CommandSourceStack source = context.getSource();
        net.minecraft.world.entity.player.Player player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("[hbm] needs a player"));
            return 0;
        }
        net.minecraft.world.item.ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof org.ffp.hbm1201nuclear.common.item.JetpackItem jetpack)) {
            stack = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
        }
        if (!(stack.getItem() instanceof org.ffp.hbm1201nuclear.common.item.JetpackItem jetpack)) {
            source.sendFailure(Component.literal("[hbm] hold or wear a jetpack"));
            return 0;
        }
        int target = amount < 0 ? jetpack.maxFuel()
            : Math.min(amount, jetpack.maxFuel());
        jetpack.setFuel(stack, target);
        source.sendSuccess(() -> Component.literal("[hbm] jetpack fuel = "
            + target + " / " + jetpack.maxFuel()), false);
        return 1;
    }

    private static int get(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        source.sendSuccess(() -> describe(source.getLevel(), pos), false);
        return 1;
    }

    /** Shows the old 64×64 cell that contains the command source. */
    private static int cellHere(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPos.containing(source.getPosition());
        source.sendSuccess(() -> describeCell(source.getLevel(), pos), false);
        return 1;
    }

    private static int cellAt(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        source.sendSuccess(() -> describeCell(source.getLevel(), pos), false);
        return 1;
    }

    /**
     * Old pollution is stored per 64×64 block cell (4×4 chunks), Y ignored. Prints the cell index,
     * its block bounds and the four channel values.
     */
    private static Component describeCell(ServerLevel level, BlockPos pos) {
        int shift = PollutionSavedData.CELL_SHIFT;
        int size = 1 << shift;
        int cellX = pos.getX() >> shift;
        int cellZ = pos.getZ() >> shift;
        int minX = cellX << shift;
        int minZ = cellZ << shift;

        PollutionSavedData data = PollutionSavedData.peek(level);
        StringBuilder builder = new StringBuilder("[pollution] cell=(")
            .append(cellX).append(", ").append(cellZ)
            .append(") blocks=[").append(minX).append("..").append(minX + size - 1)
            .append(", ").append(minZ).append("..").append(minZ + size - 1)
            .append("] ");
        for (PollutionType type : PollutionType.VALUES) {
            float value = data == null ? 0.0F : data.get(pos, type);
            builder.append(type.name()).append('=')
                .append(((int) (value * 100.0F)) / 100.0F).append(' ');
        }
        return Component.literal(builder.toString().trim());
    }

    private static int set(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        PollutionType type = parseType(source, StringArgumentType.getString(context, "type"));
        if (type == null) return 0;
        float amount = (float) DoubleArgumentType.getDouble(context, "amount");
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");

        PollutionSystem.set(source.getLevel(), pos, type, amount);
        source.sendSuccess(() -> describe(source.getLevel(), pos), false);
        return 1;
    }

    private static int clear(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        PollutionSystem.clear(source.getLevel());
        source.sendSuccess(() -> Component.literal("[pollution] cleared"), false);
        return 1;
    }

    private static int selftest(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        int checks = 0;
        int fails = 0;

        // Core-owned engine: the default installation must be active without the nuclear module
        // installing anything, and the effect registry must be callable.
        checks++;
        if (!PollutionSystem.isInstalled()) {
            source.sendFailure(Component.literal("[pollution] FAIL core engine not installed"));
            fails++;
        }
        checks++;
        if (PollutionSystem.effects() == null) {
            source.sendFailure(Component.literal("[pollution] FAIL effect registry null"));
            fails++;
        }

        PollutionSystem.set(level, TEST_POS, PollutionType.SOOT, 123.5F);
        checks++;
        if (Math.abs(PollutionSystem.get(level, TEST_POS, PollutionType.SOOT) - 123.5F) > 0.01F) {
            source.sendFailure(Component.literal("[pollution] FAIL set/get roundtrip"));
            fails++;
        }

        PollutionSystem.add(level, TEST_POS, PollutionType.SOOT, 50_000.0F);
        checks++;
        if (PollutionSystem.get(level, TEST_POS, PollutionType.SOOT) < 9_999.0F) {
            source.sendFailure(Component.literal("[pollution] FAIL cap"));
            fails++;
        }

        PollutionSystem.clear(level);
        checks++;
        if (PollutionSystem.get(level, TEST_POS, PollutionType.SOOT) != 0.0F) {
            source.sendFailure(Component.literal("[pollution] FAIL clear"));
            fails++;
        }

        // Content emitters rely on the config multiplier and the master switch.
        PollutionSystem.set(level, TEST_POS, PollutionType.SOOT, 0.0F);
        PollutionSystem.add(level, TEST_POS, PollutionType.SOOT, 10.0F);
        float scaled = PollutionSystem.get(level, TEST_POS, PollutionType.SOOT);
        checks++;
        if (Math.abs(scaled - 10.0F * (float) Config.pollutionMultiplier) > 0.01F) {
            source.sendFailure(Component.literal("[pollution] FAIL multiplier scaled="
                + scaled + " mult=" + Config.pollutionMultiplier));
            fails++;
        }
        boolean savedEnabled = Config.pollutionEnabled;
        Config.pollutionEnabled = false;
        PollutionSystem.add(level, TEST_POS, PollutionType.SOOT, 100.0F);
        Config.pollutionEnabled = savedEnabled;
        float gated = PollutionSystem.get(level, TEST_POS, PollutionType.SOOT);
        checks++;
        if (Math.abs(gated - scaled) > 0.01F) {
            source.sendFailure(Component.literal("[pollution] FAIL disable gate scaled="
                + scaled + " gated=" + gated));
            fails++;
        }
        PollutionSystem.clear(level);

        // 4. Old destruction sample: grass becomes coarse dirt.
        checks++;
        level.setBlockAndUpdate(TEST_POS, net.minecraft.world.level.block.Blocks.GRASS_BLOCK
            .defaultBlockState());
        PollutionSavedData.destroyAt(level, TEST_POS);
        if (!level.getBlockState(TEST_POS).is(net.minecraft.world.level.block.Blocks.COARSE_DIRT)) {
            source.sendFailure(Component.literal("[pollution] FAIL destruction sample"));
            fails++;
        }
        level.setBlockAndUpdate(TEST_POS, net.minecraft.world.level.block.Blocks.AIR
            .defaultBlockState());

        // --- protection model (old ArmorRegistry): helmet only, item table + gas-mask filter ---
        checks++;
        if (PollutionSystem.leadEffect() == null) {
            source.sendFailure(Component.literal("[pollution] FAIL lead effect not installed"));
            fails++;
        }

        Set<ProtectionClass> hazmat = ProtectionRegistry.protectionOf(
            new ItemStack(ModItems.HAZMAT_HELMET.get()), null);
        checks++;
        if (!hazmat.contains(ProtectionClass.SAND)) {
            source.sendFailure(Component.literal("[pollution] FAIL hazmat helmet lacks SAND"));
            fails++;
        }
        checks++;
        if (hazmat.contains(ProtectionClass.PARTICLE_FINE)
            || hazmat.contains(ProtectionClass.GAS_BLISTERING)) {
            source.sendFailure(Component.literal(
                "[pollution] FAIL hazmat helmet must not stop gas/fine particles"));
            fails++;
        }

        ProtectionRegistry.register(Items.PAPER,
            ProtectionClass.PARTICLE_FINE, ProtectionClass.GAS_BLISTERING);
        ProtectionRegistry.FilterProvider previousProvider =
            ProtectionRegistry.filterProvider();
        ProtectionRegistry.installFilterProvider(new ProtectionRegistry.FilterProvider() {
            @Override
            public ItemStack filter(ItemStack helmet, LivingEntity entity) {
                return new ItemStack(Items.PAPER);
            }

            @Override
            public Set<ProtectionClass> blacklist(ItemStack helmet, LivingEntity entity) {
                return EnumSet.of(ProtectionClass.GAS_BLISTERING);
            }
        });
        Set<ProtectionClass> masked = ProtectionRegistry.protectionOf(
            new ItemStack(Items.LEATHER_HELMET), null);
        checks++;
        if (!masked.contains(ProtectionClass.PARTICLE_FINE)) {
            source.sendFailure(Component.literal("[pollution] FAIL filter did not grant PARTICLE_FINE"));
            fails++;
        }
        checks++;
        if (masked.contains(ProtectionClass.GAS_BLISTERING)) {
            source.sendFailure(Component.literal("[pollution] FAIL mask blacklist ignored"));
            fails++;
        }
        ProtectionRegistry.installFilterProvider(previousProvider);
        ProtectionRegistry.unregister(Items.PAPER);

        // --- gas masks / filters (old IGasMask + ItemFilter) ---
        ItemStack mask = new ItemStack(ModItems.GAS_MASK.get());
        ItemStack filter = new ItemStack(ModItems.GAS_MASK_FILTER.get());
        ((GasMask) mask.getItem()).installFilter(mask, filter);
        Set<ProtectionClass> maskedByFilter = ProtectionRegistry.protectionOf(mask, null);
        checks++;
        if (!maskedByFilter.contains(ProtectionClass.PARTICLE_FINE)) {
            source.sendFailure(Component.literal("[pollution] FAIL mask filter PARTICLE_FINE"));
            fails++;
        }
        checks++;
        if (maskedByFilter.contains(ProtectionClass.GAS_BLISTERING)) {
            source.sendFailure(Component.literal("[pollution] FAIL mask blacklist"));
            fails++;
        }
        ((GasMask) mask.getItem()).removeFilter(mask);
        checks++;
        Set<ProtectionClass> afterRemoval = ProtectionRegistry.protectionOf(mask, null);
        if (afterRemoval.contains(ProtectionClass.PARTICLE_FINE)) {
            source.sendFailure(Component.literal("[pollution] FAIL filter removal "
                + afterRemoval));
            fails++;
        }

        // Attachment mask (B2d-2): filter classes come through the content filter provider.
        ItemStack attachedHelmet = new ItemStack(ModItems.STEEL_SET.helmet().get());
        ItemStack attachment = new ItemStack(ModItems.ATTACHMENT_MASK.get());
        org.ffp.hbm1201nuclear.common.item.GasMaskItem.writeFilter(attachment,
            new ItemStack(ModItems.GAS_MASK_FILTER.get()));
        org.ffp.hbm1201nuclear.common.armor.ArmorModHandler.applyMod(attachedHelmet, attachment);
        Set<ProtectionClass> attached =
            ProtectionRegistry.protectionOf(attachedHelmet, null);
        checks++;
        if (!attached.contains(ProtectionClass.PARTICLE_FINE)
            || attached.contains(ProtectionClass.GAS_BLISTERING)) {
            source.sendFailure(Component.literal("[pollution] FAIL attachment mask filter "
                + attached));
            fails++;
        }
        org.ffp.hbm1201nuclear.common.armor.ArmorModHandler.removeMod(attachedHelmet,
            org.ffp.hbm1201nuclear.common.armor.ArmorModType.HELMET_ONLY.index());

        ItemStack hood = new ItemStack(ModItems.LIQUIDATOR_HELMET.get());
        ((GasMask) hood.getItem()).installFilter(hood,
            new ItemStack(ModItems.GAS_MASK_FILTER_COMBO.get()));
        Set<ProtectionClass> hoodProtection = ProtectionRegistry.protectionOf(hood, null);
        checks++;
        if (!hoodProtection.contains(ProtectionClass.PARTICLE_FINE)
            || !hoodProtection.contains(ProtectionClass.GAS_BLISTERING)
            || !hoodProtection.contains(ProtectionClass.GAS_MONOXIDE)) {
            source.sendFailure(Component.literal("[pollution] FAIL liquidator hood filter"));
            fails++;
        }

        checks++;
        if (!ProtectionRegistry.protectionOf(new ItemStack(ModItems.SCHRABIDIUM_SET.helmet().get()), null)
            .containsAll(EnumSet.allOf(ProtectionClass.class))) {
            source.sendFailure(Component.literal("[pollution] FAIL schrabidium helmet"));
            fails++;
        }

        Set<ProtectionClass> ragMask =
            ProtectionRegistry.protectionOf(new ItemStack(ModItems.MASK_RAG.get()), null);
        checks++;
        if (!ragMask.contains(ProtectionClass.PARTICLE_COARSE)
            || ragMask.contains(ProtectionClass.PARTICLE_FINE)) {
            source.sendFailure(Component.literal("[pollution] FAIL rag mask classes "
                + ragMask));
            fails++;
        }

        // Armor layer paths must be valid ResourceLocations (uppercase crashed the client once).
        checks++;
        StringBuilder invalidTextures = new StringBuilder();
        java.util.List<net.minecraft.world.item.Item> armorItems = new java.util.ArrayList<>(java.util.List.of(
            ModItems.GAS_MASK.get(), ModItems.GAS_MASK_M65.get(), ModItems.GAS_MASK_MONO.get(),
            ModItems.MASK_RAG.get(), ModItems.MASK_PISS.get(),
            ModItems.GOGGLES.get(), ModItems.ASHGLASSES.get(),
            ModItems.LIQUIDATOR_HELMET.get(),
            ModItems.NOSSY_HAT.get(), ModItems.NO9.get(),
            ModItems.JACKT.get(), ModItems.JACKT2.get(),
            ModItems.BJ_PLATE_JETPACK.get(), ModItems.JETPACK_FLY.get(),
            ModItems.JETPACK_VECTOR.get(), ModItems.JETPACK_BOOST.get(),
            ModItems.JETPACK_BREAK.get(),
            ModItems.HAZMAT_HELMET.get(), ModItems.HAZMAT_HELMET_RED.get(),
            ModItems.HAZMAT_HELMET_GREY.get(), ModItems.HAZMAT_PAA_HELMET.get()));
        for (ModItems.ArmorSet set : java.util.List.of(
            ModItems.STEEL_SET, ModItems.TITANIUM_SET, ModItems.ALLOY_SET,
            ModItems.SECURITY_SET, ModItems.COBALT_SET, ModItems.STARMETAL_SET,
            ModItems.ROBES_SET, ModItems.CMB_SET, ModItems.ASBESTOS_SET,
            ModItems.SCHRABIDIUM_SET, ModItems.EUPHEMIUM_SET, ModItems.DNT_SET,
            ModItems.PAA_SET, ModItems.T51_SET, ModItems.HEV_SET, ModItems.RPA_SET,
            ModItems.NCRPA_SET, ModItems.AJR_SET, ModItems.AJRO_SET, ModItems.DNS_SET,
            ModItems.ENVSUIT_SET, ModItems.FAU_SET, ModItems.TAURUN_SET,
            ModItems.TRENCHMASTER_SET, ModItems.STEAMSUIT_SET, ModItems.DIESELSUIT_SET,
            ModItems.BJ_SET, ModItems.BISMUTH_SET)) {
            if (set.helmet() != null) armorItems.add(set.helmet().get());
            armorItems.add(set.chest().get());
            armorItems.add(set.legs().get());
            armorItems.add(set.boots().get());
        }
        armorItems.add(ModItems.ZIRCONIUM_LEGS.get());

        for (net.minecraft.world.item.Item item : armorItems) {
            String texture = item.getArmorTexture(new ItemStack(item), null,
                EquipmentSlot.HEAD, null);
            if (texture != null && net.minecraft.resources.ResourceLocation.tryParse(texture) == null) {
                invalidTextures.append(' ').append(texture);
            }
        }
        if (invalidTextures.length() > 0) {
            source.sendFailure(Component.literal(
                "[pollution] FAIL invalid armor texture path" + invalidTextures));
            fails++;
        }

        // Armor mods: install an insert + cladding, check the NBT and the cladding side effect,
        // then remove both (batch B2d-1).
        checks++;
        {
            ItemStack testArmor = new ItemStack(ModItems.ALLOY_SET.chest().get());
            ItemStack insert = new ItemStack(ModItems.INSERT_KEVLAR.get());
            ItemStack cladding = new ItemStack(ModItems.CLADDING_LEAD.get());
            boolean ok = org.ffp.hbm1201nuclear.common.armor.ArmorModHandler
                .isApplicable(testArmor, insert);
            org.ffp.hbm1201nuclear.common.armor.ArmorModHandler.applyMod(testArmor, insert);
            org.ffp.hbm1201nuclear.common.armor.ArmorModHandler.applyMod(testArmor, cladding);
            ok &= org.ffp.hbm1201nuclear.common.armor.ArmorModHandler
                .pryMod(testArmor,
                    org.ffp.hbm1201nuclear.common.armor.ArmorModType.KEVLAR.index())
                .is(ModItems.INSERT_KEVLAR.get());
            ok &= Math.abs(com.fireflytech.core.api.hazard.HazmatRegistry
                .getCladding(testArmor) - 0.1D) < 1.0E-6D;
            org.ffp.hbm1201nuclear.common.armor.ArmorModHandler.removeMod(testArmor,
                org.ffp.hbm1201nuclear.common.armor.ArmorModType.KEVLAR.index());
            org.ffp.hbm1201nuclear.common.armor.ArmorModHandler.removeMod(testArmor,
                org.ffp.hbm1201nuclear.common.armor.ArmorModType.CLADDING.index());
            ok &= !org.ffp.hbm1201nuclear.common.armor.ArmorModHandler.hasMods(testArmor);
            ok &= com.fireflytech.core.api.hazard.HazmatRegistry.getCladding(testArmor)
                == 0.0D;
            if (!ok) {
                source.sendFailure(Component.literal("[pollution] FAIL armor mod install"));
                fails++;
            }
        }

        // --- effect pass on a detached cow (not added to the world; undead are poison-immune) ---
        Cow cow = EntityType.COW.create(level);
        if (cow == null) {
            source.sendFailure(Component.literal("[pollution] FAIL could not create test mob"));
            fails++;
        } else {
            cow.setPos(TEST_POS.getX() + 0.5D, TEST_POS.getY(), TEST_POS.getZ() + 0.5D);
            cow.tickCount = 60;

            PollutionSystem.clear(level);
            PollutionSystem.set(level, TEST_POS, PollutionType.POISON, 20.0F);
            PollutionDefaults.tickLiving(cow);
            checks++;
            if (!cow.hasEffect(MobEffects.POISON)) {
                source.sendFailure(Component.literal("[pollution] FAIL poison I not applied"));
                fails++;
            }
            cow.removeAllEffects();

            PollutionSystem.set(level, TEST_POS, PollutionType.POISON, 60.0F);
            PollutionDefaults.tickLiving(cow);
            checks++;
            if (!cow.hasEffect(MobEffects.WITHER)) {
                source.sendFailure(Component.literal("[pollution] FAIL wither not applied above 50"));
                fails++;
            }
            cow.removeAllEffects();
            PollutionSystem.set(level, TEST_POS, PollutionType.POISON, 0.0F);

            PollutionSystem.set(level, TEST_POS, PollutionType.HEAVYMETAL, 60.0F);
            PollutionDefaults.tickLiving(cow);
            MobEffectInstance lead = cow.getEffect(ModEffects.LEAD.get());
            checks++;
            if (lead == null) {
                source.sendFailure(Component.literal("[pollution] FAIL lead effect not applied"));
                fails++;
            } else {
                checks++;
                if (lead.getAmplifier() != 2) {
                    source.sendFailure(Component.literal(
                        "[pollution] FAIL lead amplifier=" + lead.getAmplifier()));
                    fails++;
                }
            }
            cow.removeAllEffects();

            // With the mask + filter equipped, lead is blocked but blistering is blacklisted.
            ItemStack wornMask = new ItemStack(ModItems.GAS_MASK.get());
            ((GasMask) wornMask.getItem()).installFilter(wornMask,
                new ItemStack(ModItems.GAS_MASK_FILTER.get()));
            cow.setItemSlot(EquipmentSlot.HEAD, wornMask);
            PollutionDefaults.tickLiving(cow);
            checks++;
            if (cow.hasEffect(ModEffects.LEAD.get())) {
                source.sendFailure(Component.literal("[pollution] FAIL lead ignored protection"));
                fails++;
            }
            PollutionSystem.set(level, TEST_POS, PollutionType.POISON, 20.0F);
            PollutionDefaults.tickLiving(cow);
            checks++;
            if (!cow.hasEffect(MobEffects.POISON)) {
                source.sendFailure(Component.literal(
                    "[pollution] FAIL blacklisted class still protected"));
                fails++;
            }
            cow.removeAllEffects();
        }
        PollutionSystem.clear(level);

        // --- soot cough cadence (old formula, no black-lung counters yet) ---
        checks++;
        if (PollutionDefaults.coughInterval(50.0F) != 525) {
            source.sendFailure(Component.literal("[pollution] FAIL cough freq at soot 50"));
            fails++;
        }
        checks++;
        if (PollutionDefaults.coughInterval(100.0F) != 50) {
            source.sendFailure(Component.literal("[pollution] FAIL cough freq at soot 100"));
            fails++;
        }
        checks++;
        if (PollutionDefaults.coughInterval(30.0F) != -1) {
            source.sendFailure(Component.literal("[pollution] FAIL cough at threshold"));
            fails++;
        }

        // --- fluid traits (old FT_Polluting) ---
        Fluid oil = ResourceFluids.byId("oil");
        checks++;
        if (oil == null) {
            source.sendFailure(Component.literal("[pollution] FAIL oil fluid missing"));
            fails++;
        } else {
            PollutionSystem.FluidProfile profile = PollutionSystem.fluidProfile(oil);
            checks++;
            if (Math.abs(profile.burn().getOrDefault(PollutionType.SOOT, 0.0F) - 0.004F) > 1.0E-6F) {
                source.sendFailure(Component.literal("[pollution] FAIL oil burn coefficient"));
                fails++;
            }

            PollutionSystem.clear(level);
            PollutionSystem.burnFluid(level, TEST_POS, oil, 10_000.0F);
            float burnSoot = PollutionSystem.get(level, TEST_POS, PollutionType.SOOT);
            checks++;
            if (Math.abs(burnSoot - 0.004F * 10_000.0F * (float) Config.pollutionMultiplier) > 0.01F) {
                source.sendFailure(Component.literal(
                    "[pollution] FAIL burnFluid soot=" + burnSoot));
                fails++;
            }

            PollutionSystem.clear(level);
            PollutionSystem.releaseFluid(level, TEST_POS, oil, 10_000.0F);
            float spillPoison = PollutionSystem.get(level, TEST_POS, PollutionType.POISON);
            checks++;
            if (Math.abs(spillPoison - 0.00005F * 10_000.0F * (float) Config.pollutionMultiplier) > 0.01F) {
                source.sendFailure(Component.literal(
                    "[pollution] FAIL releaseFluid poison=" + spillPoison));
                fails++;
            }
            PollutionSystem.clear(level);
        }

        if (fails == 0) {
            final int passed = checks;
            source.sendSuccess(() -> Component.literal(
                "[pollution] PASS checks=" + passed), false);
        } else {
            source.sendFailure(Component.literal("[pollution] FAIL fails=" + fails));
        }
        return fails;
    }

    private static PollutionType parseType(CommandSourceStack source, String name) {
        try {
            return PollutionType.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            source.sendFailure(Component.literal(
                "[pollution] unknown type '" + name + "' (SOOT/POISON/HEAVYMETAL/FALLOUT)"));
            return null;
        }
    }

    private static Component describe(ServerLevel level, BlockPos pos) {
        PollutionSavedData data = PollutionSavedData.peek(level);
        StringBuilder builder = new StringBuilder("[pollution] ");
        for (PollutionType type : PollutionType.VALUES) {
            float value = data == null ? 0.0F : data.get(pos, type);
            builder.append(type.name()).append('=')
                .append(((int) (value * 100.0F)) / 100.0F).append(' ');
        }
        return Component.literal(builder.toString().trim());
    }
}
