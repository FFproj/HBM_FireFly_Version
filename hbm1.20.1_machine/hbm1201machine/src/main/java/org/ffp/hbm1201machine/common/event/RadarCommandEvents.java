package org.ffp.hbm1201machine.common.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import org.ffp.hbm1201machine.common.item.ability.AbilityTool;
import org.ffp.hbm1201machine.common.item.ability.AbilityToolLogic;
import org.ffp.hbm1201machine.common.item.ability.ToolAbilitySpec;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.entity.EntityMissilePrebuilt;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.item.ItemMissile;
import org.ffp.hbm1201machine.common.item.RadarLinkerItem;
import org.ffp.hbm1201machine.common.machine.behavior.RadarBehavior;

import java.util.List;

/**
 * Dev-only radar harness, so the RCON smoke can exercise detection/redstone without a connected
 * player (the server console cannot spawn one). Mirrors the existing {@code /hbm gui ...} commands.
 *
 * <pre>
 * /hbm radar probe &lt;pos&gt;
 * /hbm radar target &lt;pos&gt; &lt;x&gt; &lt;z&gt;
 * </pre>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RadarCommandEvents {

    private RadarCommandEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (FMLEnvironment.production) return;
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("radar")
                .then(Commands.literal("probe")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(RadarCommandEvents::probe)))
                .then(Commands.literal("target")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("x", IntegerArgumentType.integer())
                            .then(Commands.argument("z", IntegerArgumentType.integer())
                                .executes(RadarCommandEvents::target)))))
                .then(Commands.literal("jam")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("ticks", IntegerArgumentType.integer(1, 20_000))
                            .executes(RadarCommandEvents::jam))))
                .then(Commands.literal("entries")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(RadarCommandEvents::entries)))
                .then(Commands.literal("spawnblip")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("item", StringArgumentType.string())
                            .executes(RadarCommandEvents::spawnBlip))))
                .then(Commands.literal("linker")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("slot", IntegerArgumentType.integer(0, 8))
                            .then(Commands.argument("target", BlockPosArgument.blockPos())
                                .executes(RadarCommandEvents::linker)))))
                .then(Commands.literal("command")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("slot", IntegerArgumentType.integer(0, 7))
                            .executes(RadarCommandEvents::command))))
                .then(Commands.literal("abmprobe")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(RadarCommandEvents::abmProbe)))
                .then(Commands.literal("compact")
                    .then(Commands.literal("probe")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::compactProbe))))
                .then(Commands.literal("pad")
                    .then(Commands.literal("probe")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::padProbe)))
                    .then(Commands.literal("fill")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .then(Commands.argument("fluid",
                                    com.mojang.brigadier.arguments.StringArgumentType
                                        .string())
                                .then(Commands.argument("amount",
                                        IntegerArgumentType.integer(1, 1_000_000))
                                    .executes(RadarCommandEvents::padFill))))))
                .then(Commands.literal("largepad")
                    .then(Commands.literal("probe")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::largePadProbe))))
                .then(Commands.literal("launcher")
                    .then(Commands.literal("breakpart")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::launcherBreakPart))))
                .then(Commands.literal("rustedpad")
                    .then(Commands.literal("probe")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::rustedPadProbe)))
                    .then(Commands.literal("release")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::rustedPadRelease))))
                .then(Commands.literal("pa")
                    .then(Commands.literal("status")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::paStatus)))
                    .then(Commands.literal("charge")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .then(Commands.argument("fe", IntegerArgumentType.integer(1))
                                .executes(RadarCommandEvents::paCharge))))
                    .then(Commands.literal("cool")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::paCool)))
                    .then(Commands.literal("insert")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .then(Commands.argument("slot", IntegerArgumentType.integer(0, 8))
                                .then(Commands.argument("item",
                                        ResourceLocationArgument.id())
                                    .executes(RadarCommandEvents::paInsert)))))
                    .then(Commands.literal("slot")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .then(Commands.argument("slot", IntegerArgumentType.integer(0, 8))
                                .executes(RadarCommandEvents::paSlot))))
                    .then(Commands.literal("open")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::paOpen)))
                    .then(Commands.literal("window")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::paWindow))))
                .then(Commands.literal("recipe")
                    .then(Commands.argument("id", ResourceLocationArgument.id())
                        .executes(RadarCommandEvents::recipe)))
                .then(Commands.literal("rbmk_probe")
                    .executes(RadarCommandEvents::rbmkProbe))
                .then(Commands.literal("tesla_probe")
                    .executes(RadarCommandEvents::teslaProbe))
                .then(Commands.literal("fluid_bucket_probe")
                    .executes(RadarCommandEvents::fluidBucketProbe))
                .then(Commands.literal("machine_port_probe")
                    .executes(RadarCommandEvents::machinePortProbe))
                .then(Commands.literal("bedrock_probe")
                    .executes(RadarCommandEvents::bedrockProbe))
                .then(Commands.literal("survey_probe")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(RadarCommandEvents::surveyProbe)))
                .then(Commands.literal("foundry_cast_probe")
                    .executes(RadarCommandEvents::foundryCastProbe))
                .then(Commands.literal("food")
                    .then(Commands.argument("item", ResourceLocationArgument.id())
                        .executes(RadarCommandEvents::foodInfo)))
                .then(Commands.literal("medical")
                    .then(Commands.argument("item", ResourceLocationArgument.id())
                        .executes(RadarCommandEvents::medicalInfo)))
                .then(Commands.literal("mush")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(RadarCommandEvents::mushGrow)))
                .then(Commands.literal("crate")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("kind", StringArgumentType.word())
                            .executes(RadarCommandEvents::crateOpen))))
                .then(Commands.literal("tool")
                    .then(Commands.literal("preset")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                            .then(Commands.argument("preset", IntegerArgumentType.integer(0))
                                .executes(RadarCommandEvents::toolPreset))))
                    .then(Commands.literal("cycle")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                            .then(Commands.argument("count", IntegerArgumentType.integer(0, 99))
                                .executes(RadarCommandEvents::toolCycle))))
                    .then(Commands.literal("area")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                            .then(Commands.argument("preset", IntegerArgumentType.integer(0))
                                .then(Commands.argument("half", IntegerArgumentType.integer(1, 6))
                                    .executes(RadarCommandEvents::toolArea)
                                    .then(Commands.argument("block", ResourceLocationArgument.id())
                                        .executes(RadarCommandEvents::toolAreaBlock))))))
                    .then(Commands.literal("hit")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                            .then(Commands.literal("stun")
                                .executes(ctx -> toolHit(ctx, "stun")))
                            .then(Commands.literal("behead")
                                .executes(ctx -> toolHit(ctx, "behead")))
                            .then(Commands.literal("vampire")
                                .executes(ctx -> toolHit(ctx, "vampire")))
                            .then(Commands.literal("fire")
                                .executes(ctx -> toolHit(ctx, "fire")))
                            .then(Commands.literal("phosphorus")
                                .executes(ctx -> toolHit(ctx, "phosphorus")))))
                    .then(Commands.literal("smelt")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                            .then(Commands.argument("preset", IntegerArgumentType.integer(0))
                                .executes(RadarCommandEvents::toolSmelt))))
                    .then(Commands.literal("convert")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                            .then(Commands.argument("preset", IntegerArgumentType.integer(0))
                                .then(Commands.argument("block", ResourceLocationArgument.id())
                                    .executes(RadarCommandEvents::toolConvert)))))
                    .then(Commands.literal("power")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                            .then(Commands.argument("energy", IntegerArgumentType.integer(0, 1_000_000))
                                .executes(RadarCommandEvents::toolPower))))
                    .then(Commands.literal("fuel")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                            .then(Commands.argument("fuel", IntegerArgumentType.integer(0, 1_000_000))
                                .executes(RadarCommandEvents::toolFuel)))))
                .then(Commands.literal("turret")
                    .then(Commands.literal("probe")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(RadarCommandEvents::turretProbe)))
                    .then(Commands.literal("mode")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .then(Commands.argument("mode", IntegerArgumentType.integer(0, 2))
                                .executes(RadarCommandEvents::turretMode))))
                    .then(Commands.literal("enqueue")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("y", IntegerArgumentType.integer())
                                    .then(Commands.argument("z", IntegerArgumentType.integer())
                                        .executes(RadarCommandEvents::turretEnqueue)))))))
                .then(Commands.literal("blipat")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(RadarCommandEvents::blipAt)))
                .then(Commands.literal("rtty")
                    .then(Commands.literal("send")
                        .then(Commands.argument("channel", StringArgumentType.string())
                            .then(Commands.argument("message",
                                    StringArgumentType.greedyString())
                                .executes(RadarCommandEvents::rttySend))))
                    .then(Commands.literal("listen")
                        .then(Commands.argument("channel", StringArgumentType.string())
                            .executes(RadarCommandEvents::rttyListen))))
                .then(Commands.literal("detector")
                    .executes(RadarCommandEvents::detector))));
    }

    // --- particle accelerator harness ----------------------------------------------------------

    private static int paStatus(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.reactor.albion.PaBlockEntity pa)) {
            source.sendFailure(Component.literal("no PA machine at " + pos));
            return 0;
        }
        StringBuilder sb = new StringBuilder("pa=")
            .append(BuiltInRegistries.BLOCK.getKey(source.getLevel().getBlockState(pos).getBlock()))
            .append(" energy=").append(pa.storedEnergy()).append('/').append(pa.maxEnergy())
            .append(" temp=").append(pa.temperature());
        if (be instanceof org.ffp.hbm1201machine.common.reactor.albion.PaSourceBlockEntity src) {
            sb.append(" state=").append(src.state).append(" lastSpeed=").append(src.lastSpeed);
            if (src.particle != null) {
                sb.append(" particle=").append(src.particle.pos)
                    .append(" dir=").append(src.particle.dir)
                    .append(" momentum=").append(src.particle.momentum)
                    .append(" defocus=").append(src.particle.defocus)
                    .append(" dist=").append(src.particle.distanceTraveled);
            } else {
                sb.append(" particle=none");
            }
        }
        String text = sb.toString();
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int paCharge(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.reactor.albion.PaBlockEntity pa)) {
            source.sendFailure(Component.literal("no PA machine at " + pos));
            return 0;
        }
        int fe = IntegerArgumentType.getInteger(ctx, "fe");
        pa.debugCharge(fe);
        source.sendSuccess(() -> Component.literal("[pa] energy=" + pa.storedEnergy()), false);
        return 1;
    }

    private static int paCool(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.reactor.albion.PaBlockEntity pa)) {
            source.sendFailure(Component.literal("no PA machine at " + pos));
            return 0;
        }
        pa.debugCool();
        source.sendSuccess(() -> Component.literal("[pa] temp=" + pa.temperature()), false);
        return 1;
    }

    private static int paInsert(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.reactor.albion.PaBlockEntity pa)) {
            source.sendFailure(Component.literal("no PA machine at " + pos));
            return 0;
        }
        int slot = IntegerArgumentType.getInteger(ctx, "slot");
        if (slot >= pa.inventory().getSlots()) {
            source.sendFailure(Component.literal("slot out of range: " + slot));
            return 0;
        }
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "item");
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null) {
            source.sendFailure(Component.literal("unknown item: " + id));
            return 0;
        }
        pa.inventory().setStackInSlot(slot, new ItemStack(item, 1));
        source.sendSuccess(() -> Component.literal("[pa] slot " + slot + " <- " + id), false);
        return 1;
    }

    private static int paSlot(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.reactor.albion.PaBlockEntity pa)) {
            source.sendFailure(Component.literal("no PA machine at " + pos));
            return 0;
        }
        int slot = IntegerArgumentType.getInteger(ctx, "slot");
        if (slot >= pa.inventory().getSlots()) {
            source.sendFailure(Component.literal("slot out of range: " + slot));
            return 0;
        }
        ItemStack stack = pa.inventory().getStackInSlot(slot);
        String text;
        if (stack.isEmpty()) {
            text = "slot=" + slot + " empty";
        } else {
            text = "slot=" + slot + " item=" + BuiltInRegistries.ITEM.getKey(stack.getItem())
                + " count=" + stack.getCount();
        }
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int paOpen(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.reactor.albion.PaBlockEntity pa)) {
            source.sendFailure(Component.literal("no PA machine at " + pos));
            return 0;
        }
        net.minecraft.server.level.ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("run as a player"));
            return 0;
        }
        net.minecraftforge.network.NetworkHooks.openScreen(player, pa,
            buf -> buf.writeBlockPos(pos));
        source.sendSuccess(() -> Component.literal("[pa] opened " + pos), false);
        return 1;
    }

    private static int paWindow(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (!(be instanceof org.ffp.hbm1201machine.common.reactor.albion
            .PaBeamlineBlockEntity beamline)) {
            source.sendFailure(Component.literal("no beamline at " + pos));
            return 0;
        }
        beamline.window = !beamline.window;
        beamline.setChanged();
        source.getLevel().sendBlockUpdated(pos, beamline.getBlockState(),
            beamline.getBlockState(), 2);
        source.sendSuccess(() -> Component.literal("[pa] window=" + beamline.window), false);
        return 1;
    }

    /** Dev-only: force the jam state so the GUI noise can be checked without radiation. */
    private static int jam(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        RadarBehavior radar = radarAt(source, pos);
        if (radar == null) return 0;
        int ticks = IntegerArgumentType.getInteger(ctx, "ticks");
        radar.debugJam(ticks);
        source.sendSuccess(() -> Component.literal("[radar] jammed for " + ticks + " ticks"),
            false);
        return 1;
    }

    private static int probe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        RadarBehavior radar = radarAt(source, pos);
        if (radar == null) return 0;
        int signal = radar.redPower(pos);
        source.sendSuccess(() -> Component.literal("[radar] powered=" + radar.isPowered()
            + " range=" + radar.range() + " entries=" + radar.entries().size()
            + " redstone=" + signal + " jammed=" + radar.isJammed()), false);
        return 1;
    }

    private static int target(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        RadarBehavior radar = radarAt(source, pos);
        if (radar == null) return 0;
        BlockPos target = new BlockPos(IntegerArgumentType.getInteger(ctx, "x"), pos.getY(),
            IntegerArgumentType.getInteger(ctx, "z"));
        int signal = radar.debugAddTarget(pos, target);
        source.sendSuccess(() -> Component.literal("[radar] target entries="
            + radar.entries().size() + " redstone=" + signal), false);
        return 1;
    }

    private static int entries(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        RadarBehavior radar = radarAt(source, pos);
        if (radar == null) return 0;
        StringBuilder out = new StringBuilder("[radar] entries=" + radar.entries().size());
        for (var target : radar.entries()) {
            out.append(' ').append(target.name()).append('@')
                .append(target.x()).append(',').append(target.y()).append(',')
                .append(target.z()).append('#').append(target.entityId())
                .append(",lvl=").append(target.blipLevel())
                .append(",rs=").append(target.redstone() ? 1 : 0);
        }
        source.sendSuccess(() -> Component.literal(out.toString()), false);
        return 1;
    }

    /** Dev-only: spawn an ascending prebuilt missile above the radar so it becomes a blip. */
    private static int spawnBlip(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        String id = StringArgumentType.getString(ctx, "item");
        Item item;
        try {
            item = BuiltInRegistries.ITEM.get(new ResourceLocation(id));
        } catch (RuntimeException e) {
            item = net.minecraft.world.item.Items.AIR;
        }
        if (!(item instanceof ItemMissile)) {
            source.sendFailure(Component.literal("[radar] not a prebuilt missile: " + id));
            return 0;
        }
        ServerLevel level = source.getLevel();
        double x = pos.getX() + 16.5D;
        double y = pos.getY() + 100.0D;
        double z = pos.getZ() + 24.5D;
        EntityMissilePrebuilt missile = new EntityMissilePrebuilt(
            ModEntities.MISSILE_PREBUILT.get(), level);
        missile.launch(x, y, z, pos.getX() + 400, pos.getZ() + 400,
            new ItemStack(item));
        missile.velocity = 0.0D;
        // Strong upward motion keeps the blip ascending for ~250 ticks despite the 0.08 gravity.
        missile.setDeltaMovement(0.0D, 20.0D, 0.0D);
        level.addFreshEntity(missile);
        int entityId = missile.getId();
        source.sendSuccess(() -> Component.literal("[radar] spawned blip id=" + entityId
            + " at " + (int) x + "," + (int) y + "," + (int) z), false);
        return 1;
    }

    /** Dev-only: spawn a slow radar blip at an explicit position (turret link smoke). */
    private static int blipAt(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("[radar] bad position"));
            return 0;
        }
        Item item = BuiltInRegistries.ITEM.get(
            new ResourceLocation("hbm1201machine:missile_generic"));
        if (!(item instanceof ItemMissile)) {
            source.sendFailure(Component.literal("[radar] missile_generic missing"));
            return 0;
        }
        ServerLevel level = source.getLevel();
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        EntityMissilePrebuilt missile = new EntityMissilePrebuilt(
            ModEntities.MISSILE_PREBUILT.get(), level);
        missile.launch(x, y, z, pos.getX() + 200, pos.getZ() + 200,
            new ItemStack(item));
        missile.velocity = 0.0D;
        // The missile tick always applies gravity; a strong initial lift keeps the test blip
        // airborne for the turret-link window instead of exploding on the turret below.
        missile.setDeltaMovement(0.0D, 1.6D, 0.0D);
        level.addFreshEntity(missile);
        source.sendSuccess(() -> Component.literal("[radar] blip at "
            + pos.toShortString() + " id=" + missile.getId()), false);
        return 1;
    }

    private static int linker(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        BlockPos target;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
            target = BlockPosArgument.getLoadedBlockPos(ctx, "target");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        RadarBehavior radar = radarAt(source, pos);
        if (radar == null) return 0;
        int slot = IntegerArgumentType.getInteger(ctx, "slot");
        ItemStack stack = new ItemStack(ModItems.RADAR_LINKER.get());
        RadarLinkerItem.setPosition(stack, target);
        radar.inventory().setStackInSlot(slot, stack);
        source.sendSuccess(() -> Component.literal("[radar] linker slot " + slot
            + " -> " + target.toShortString()), false);
        return 1;
    }

    private static int command(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        RadarBehavior radar = radarAt(source, pos);
        if (radar == null) return 0;
        int slot = IntegerArgumentType.getInteger(ctx, "slot");
        var nearest = radar.nearestEntry(source.getLevel(), pos);
        if (nearest == null) {
            // Never fall back to the radar's own column: a linked launcher would fire at the radar.
            source.sendFailure(Component.literal("[radar] no live blip to command"));
            return 0;
        }
        int entityId = nearest.entityId();
        int x = nearest.x();
        int y = nearest.y();
        int z = nearest.z();
        boolean fired = radar.dispatchManualCommand(source.getLevel(), slot, x, y, z,
            entityId);
        source.sendSuccess(() -> Component.literal("[radar] fired=" + fired + " slot=" + slot
            + " entity=" + entityId + " target=" + x + "," + y + "," + z), false);
        return 1;
    }

    private static int abmProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        StringBuilder out = new StringBuilder("[radar] abms=");
        int count = 0;
        for (EntityMissilePrebuilt missile : source.getLevel().getEntitiesOfClass(
            EntityMissilePrebuilt.class, new AABB(pos).inflate(128.0D))) {
            if (!missile.isAntiBallistic()) continue;
            count++;
            out.append(missile.getId()).append(",y=").append((int) missile.getY())
                .append(",tracking=").append(missile.debugTrackingId()).append(' ');
        }
        int total = count;
        source.sendSuccess(() -> Component.literal(out + " count=" + total), false);
        return 1;
    }

    /** Dev-only compact-launcher state probe (placement/launch debugging). */
    private static int compactProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        if (!(source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.blockentity.CompactLauncherBlockEntity c)) {
            source.sendFailure(Component.literal("[compact] no compact launcher at "
                + pos.toShortString()));
            return 0;
        }
        int signal = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (source.getLevel().hasNeighborSignal(pos.offset(dx, 0, dz))) signal++;
            }
        }
        int ringSignal = signal;
        source.sendSuccess(() -> Component.literal("[compact] canLaunch=" + c.canLaunch()
            + " designator=" + c.hasDesignator() + " valid=" + c.isMissileValid()
            + " energy=" + c.getEnergyStored() + " solid=" + c.solid()
            + " pad=" + c.padSize() + " ringSignal=" + ringSignal), false);
        return 1;
    }

    /** Dev-only launch-pad state probe. */
    private static int padProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        if (!(source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.blockentity.LaunchPadBlockEntity pad)) {
            source.sendFailure(Component.literal("[launch-pad] no pad at "
                + pos.toShortString()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("[launch-pad] canLaunch=" + pad.canLaunch()
            + " valid=" + pad.isMissileValid() + " hasFuel=" + pad.hasFuel()
            + " designator=" + pad.hasDesignator() + " energy=" + pad.getEnergyStored()
            + " fuel=" + pad.fuelTank().getAmount()
            + " oxidizer=" + pad.oxidizerTank().getAmount()
            + " state=" + pad.state() + " delay=" + pad.delay()), false);
        return 1;
    }

    /** Dev-only: push fluid through the same capability pipes use, for fill-path tests. */
    /** Dev-only: break a launcher from one of its shell cells (simulates a player break). */
    private static int launcherBreakPart(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        var level = source.getLevel();
        var block = level.getBlockState(pos).getBlock();
        BlockPos master = null;
        if (block instanceof org.ffp.hbm1201machine.common.block.LaunchPadPartBlock part) {
            var be = part.findMaster(level, pos);
            if (be != null) master = be.getBlockPos();
        } else if (block instanceof
            org.ffp.hbm1201machine.common.block.LaunchPadRustedPartBlock) {
            var be = org.ffp.hbm1201machine.common.block.LaunchPadRustedPartBlock
                .findMaster(level, pos);
            if (be != null) master = be.getBlockPos();
        } else if (block instanceof
            org.ffp.hbm1201machine.common.block.LaunchTablePartBlock) {
            var be = org.ffp.hbm1201machine.common.block.LaunchTablePartBlock
                .findMaster(level, pos);
            if (be != null) master = be.getBlockPos();
        } else if (block instanceof
            org.ffp.hbm1201machine.common.block.CompactLauncherPartBlock) {
            var be = org.ffp.hbm1201machine.common.block.CompactLauncherPartBlock
                .findMaster(level, pos);
            if (be != null) master = be.getBlockPos();
        }
        if (master == null) {
            source.sendFailure(Component.literal("[launcher] no master for " + pos));
            return 0;
        }
        org.ffp.hbm1201machine.common.block.LauncherDismantle.breakFromPart(
            level, master, null);
        BlockPos masterPos = master;
        source.sendSuccess(() -> Component.literal("[launcher] dismantled from "
            + pos.toShortString() + " master=" + masterPos.toShortString()), false);
        return 1;
    }

    private static int padFill(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        if (!(source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.blockentity.LaunchPadBlockEntity pad)) {
            source.sendFailure(Component.literal("[launch-pad] no pad at "
                + pos.toShortString()));
            return 0;
        }
        String id = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "fluid");
        net.minecraft.world.level.material.Fluid fluid =
            com.fireflytech.core.api.fluid.FluidIds.byName(id);
        if (fluid == null) {
            source.sendFailure(Component.literal("[launch-pad] unknown fluid " + id));
            return 0;
        }
        int amount = IntegerArgumentType.getInteger(ctx, "amount");
        net.minecraftforge.fluids.capability.IFluidHandler handler = pad.getCapability(
                net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,
                net.minecraft.core.Direction.NORTH)
            .orElse(null);
        int filled = handler == null ? 0 : handler.fill(
            new net.minecraftforge.fluids.FluidStack(fluid, amount),
            net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        source.sendSuccess(() -> Component.literal("[launch-pad] filled=" + filled
            + " fuel=" + pad.fuelTank().getAmount()
            + " oxidizer=" + pad.oxidizerTank().getAmount()), false);
        return 1;
    }

    private static int largePadProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        if (!(source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.blockentity.LaunchPadLargeBlockEntity pad)) {
            source.sendFailure(Component.literal("[launch-pad-large] no pad at "
                + pos.toShortString()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("[launch-pad-large] canLaunch="
            + pad.canLaunch() + " valid=" + pad.isMissileValid()
            + " hasFuel=" + pad.hasFuel() + " energy=" + pad.getEnergyStored()
            + " formFactor=" + pad.formFactor()
            + " lift=" + pad.lift() + " erector=" + pad.erector()
            + " erected=" + pad.isErected() + " ready=" + pad.isReadyToLoad()
            + " state=" + pad.state() + " delay=" + pad.delay()), false);
        return 1;
    }

    private static int rustedPadProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        if (!(source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedBlockEntity pad)) {
            source.sendFailure(Component.literal("[launch-pad-rusted] no pad at "
                + pos.toShortString()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("[launch-pad-rusted] loaded="
            + pad.isMissileLoaded() + " code=" + pad.hasCode() + " key=" + pad.hasKey()
            + " designator=" + pad.hasDesignator() + " canLaunch=" + pad.canLaunch()
            + " output=" + !pad.inventory()
                .getStackInSlot(org.ffp.hbm1201machine.common.blockentity
                    .LaunchPadRustedBlockEntity.SLOT_MISSILE).isEmpty()), false);
        return 1;
    }

    private static int rustedPadRelease(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        if (!(source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedBlockEntity pad)) {
            source.sendFailure(Component.literal("[launch-pad-rusted] no pad at "
                + pos.toShortString()));
            return 0;
        }
        boolean released = pad.releaseMissile();
        source.sendSuccess(() -> Component.literal("[launch-pad-rusted] released=" + released),
            false);
        return 1;
    }

    /** Dev-only: resolve a recipe id so the smoke can prove datapack recipes loaded. */
    /** Huge-mushroom probe: grows the structure at a mush block. */
    private static int mushGrow(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        net.minecraft.core.BlockPos pos = BlockPosArgument.getBlockPos(ctx, "pos");
        if (!(source.getLevel().getBlockState(pos).getBlock()
                instanceof org.ffp.hbm1201machine.common.block.MushBlock)) {
            source.sendFailure(Component.literal("[mush] no mushroom at " + pos.toShortString()));
            return 0;
        }
        org.ffp.hbm1201machine.common.block.MushBlock.growHuge(source.getLevel(), pos);
        source.sendSuccess(() -> Component.literal("[mush] grown at " + pos.toShortString()), false);
        return 1;
    }

    /** Loot-crate probe (P2b): opens a can crate or generates the jungle crate loot. */
    private static int crateOpen(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        net.minecraft.core.BlockPos pos = BlockPosArgument.getBlockPos(ctx, "pos");
        String kind = StringArgumentType.getString(ctx, "kind");
        var block = source.getLevel().getBlockState(pos).getBlock();
        if (block instanceof org.ffp.hbm1201machine.common.block.CanCrateBlock crate) {
            int count = crate.open(source.getLevel(), pos);
            source.sendSuccess(() -> Component.literal("[crate] can dropped=" + count), false);
            return 1;
        }
        if (block instanceof org.ffp.hbm1201machine.common.block.JungleCrateBlock crate) {
            int stacks = crate.generate(source.getLevel(), pos);
            source.getLevel().removeBlock(pos, false);
            source.sendSuccess(() -> Component.literal("[crate] jungle stacks=" + stacks), false);
            return 1;
        }
        source.sendFailure(Component.literal("[crate] no loot crate at " + pos.toShortString()
            + " (kind=" + kind + ")"));
        return 0;
    }

    /** Food-property probe for the P0 food batch (RCON/test helper). */
    private static int foodInfo(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "item");
        var item = BuiltInRegistries.ITEM.get(id);
        net.minecraft.world.food.FoodProperties food = item.getFoodProperties();
        if (food == null) {
            source.sendFailure(Component.literal("[food] " + id + " is not food"));
            return 0;
        }
        String drink = drinkLabel(item);
        source.sendSuccess(() -> Component.literal("[food] " + id
            + " nutrition=" + food.getNutrition()
            + " saturation=" + food.getSaturationModifier()
            + " alwaysEat=" + food.canAlwaysEat()
            + " effects=" + food.getEffects().size() + drink), false);
        return 1;
    }

    private static String drinkLabel(net.minecraft.world.item.Item item) {
        if (item instanceof org.ffp.hbm1201resource.common.item.EnergyDrinkItem energy) {
            return " drink=" + energy.kind();
        }
        if (item instanceof org.ffp.hbm1201resource.common.item.CannedDrinkItem canned) {
            return " can=" + canned.kind();
        }
        if (item instanceof org.ffp.hbm1201resource.common.item.SpecialDrinkItem special) {
            return " drink=" + special.kind();
        }
        return "";
    }

    /** Medical-item probe for the P0c batch (RCON/test helper). */
    private static int medicalInfo(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "item");
        var item = BuiltInRegistries.ITEM.get(id);
        if (item instanceof org.ffp.hbm1201resource.common.item.MedicalItem medical) {
            source.sendSuccess(() -> Component.literal("[medical] " + id
                + " kind=" + medical.kind()), false);
            return 1;
        }
        source.sendFailure(Component.literal("[medical] " + id + " is not a medical item"));
        return 0;
    }

    private static int recipe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "id");
        return source.getServer().getRecipeManager().byKey(id)
            .map(recipe -> {
                ItemStack result = recipe.getResultItem(source.getServer().registryAccess());
                source.sendSuccess(() -> Component.literal("recipe=" + id + " result="
                    + BuiltInRegistries.ITEM.getKey(result.getItem()) + " count="
                    + result.getCount()), false);
                return 1;
            })
            .orElseGet(() -> {
                source.sendFailure(Component.literal("recipe missing: " + id));
                return 0;
            });
    }

    // --- 1092: RBMK disassembly / SILEX stage behavior probe -----------------------------------

    private static net.minecraft.world.inventory.TransientCraftingContainer craftGrid(ItemStack rod) {
        net.minecraft.core.NonNullList<ItemStack> items =
            net.minecraft.core.NonNullList.withSize(9, ItemStack.EMPTY);
        items.set(4, rod);
        return new net.minecraft.world.inventory.TransientCraftingContainer(null, 3, 3, items);
    }

    /** Dev-only behavioral check for the 1091 dynamic RBMK disassembly and staged SILEX rows. */
    private static int rbmkProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        var level = source.getLevel();
        var rules = source.getServer().getRecipeManager();
        var recipeOpt = rules.byKey(new ResourceLocation("hbm1201machine",
            "crafting_rbmk/disassemble_heu235"));
        if (!(recipeOpt.orElse(null) instanceof
            org.ffp.hbm1201machine.common.recipe.RbmkDisassemblyRecipe dis)) {
            source.sendFailure(Component.literal("[rbmk_probe] FAIL recipe missing"));
            return 0;
        }

        ItemStack fresh = new ItemStack(ModItems.RBMK_FUEL_HEU235.get());
        org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.ensureDefaults(fresh);
        boolean freshRejected = !dis.matches(craftGrid(fresh), level);

        ItemStack used = new ItemStack(ModItems.RBMK_FUEL_HEU235.get());
        org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.ensureDefaults(used);
        var tag = used.getOrCreateTag();
        tag.putDouble(org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.TAG_YIELD, 60_000_000D);
        tag.putDouble(org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.TAG_POISON, 50D);
        tag.putDouble(org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.TAG_CORE, 49D);
        tag.putDouble(org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.TAG_HULL, 49D);
        var usedGrid = craftGrid(used);
        boolean matchesUsed = dis.matches(usedGrid, level);
        ItemStack result = dis.assemble(usedGrid, source.getServer().registryAccess());
        var pelletItem = ModItems.RBMK_PELLETS.get("rbmk_pellet_heu235").get();
        boolean resultOk = result.is(pelletItem) && result.getCount() == 8
            && org.ffp.hbm1201machine.common.item.RbmkPelletItem.stage(result) == 7;

        var remaining = dis.getRemainingItems(usedGrid);
        boolean remainingOk = remaining.size() == 9
            && remaining.get(4).is(ModItems.RBMK_FUEL_EMPTY.get())
            && remaining.stream().filter(stack -> !stack.isEmpty()).count() == 1;

        ItemStack hot = used.copy();
        hot.getOrCreateTag().putDouble(
            org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.TAG_HULL, 50D);
        boolean hotRejected = !dis.matches(craftGrid(hot), level);

        ItemStack p7 = org.ffp.hbm1201machine.common.item.RbmkPelletItem.withStage(pelletItem, 7);
        ItemStack p0 = new ItemStack(pelletItem);
        int pelletRows = 0;
        boolean stage7Matched = false;
        boolean wrongStageRejected = true;
        boolean stage0Rejected = true;
        for (var silex : rules.getAllRecipesFor(
            org.ffp.hbm1201machine.common.init.ModRecipeTypes.SILEX.get())) {
            if (silex.pelletStage() < 0 || !silex.input().test(p7)) continue;
            pelletRows++;
            if (silex.pelletStage() == 7) {
                if (silex.matchesStack(p7)) stage7Matched = true;
                if (silex.matchesStack(p0)) stage0Rejected = false;
            } else if (silex.matchesStack(p7)) {
                wrongStageRejected = false;
            }
        }
        boolean ok = freshRejected && matchesUsed && resultOk && remainingOk && hotRejected
            && stage7Matched && wrongStageRejected && stage0Rejected && pelletRows == 10;
        String detail = " freshRejected=" + freshRejected + " matches=" + matchesUsed
            + " resultOk=" + resultOk + " remainingOk=" + remainingOk
            + " hotRejected=" + hotRejected + " stage7Matched=" + stage7Matched
            + " wrongStageRejected=" + wrongStageRejected + " stage0Rejected=" + stage0Rejected
            + " pelletRows=" + pelletRows;
        if (ok) {
            source.sendSuccess(() -> Component.literal("[rbmk_probe] PASS" + detail), false);
            return 1;
        }
        source.sendFailure(Component.literal("[rbmk_probe] FAIL" + detail));
        return 0;
    }

    // --- 1094: Tesla Faraday / back_tesla armor mod / sound probe ------------------------------

    private static int teslaProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        Item backTesla = BuiltInRegistries.ITEM.get(
            new ResourceLocation("hbm1201resource", "back_tesla"));
        boolean modOk = backTesla instanceof org.ffp.hbm1201nuclear.common.item.ArmorModItem mod
            && mod.type() == org.ffp.hbm1201nuclear.common.armor.ArmorModType.PLATE_ONLY
            && mod.fits(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE)
            && !mod.fits(net.minecraft.world.item.ArmorItem.Type.HELMET);

        var steelHelmet = BuiltInRegistries.ITEM.get(
            new ResourceLocation("hbm1201nuclear", "steel_helmet"));
        var hazmatHelmet = BuiltInRegistries.ITEM.get(
            new ResourceLocation("hbm1201nuclear", "hazmat_helmet"));
        boolean faradaySteel = org.ffp.hbm1201resource.common.blockentity.TeslaBlockEntity
            .isFaradayArmor(new ItemStack(steelHelmet));
        boolean faradayHazmat = org.ffp.hbm1201resource.common.blockentity.TeslaBlockEntity
            .isFaradayArmor(new ItemStack(hazmatHelmet));
        boolean faradayLeather = !org.ffp.hbm1201resource.common.blockentity.TeslaBlockEntity
            .isFaradayArmor(new ItemStack(Items.LEATHER_HELMET));
        ItemStack cladded = new ItemStack(Items.LEATHER_HELMET);
        com.fireflytech.core.api.hazard.HazmatRegistry.setCladding(cladded, 0.2D);
        boolean faradayClad = org.ffp.hbm1201resource.common.blockentity.TeslaBlockEntity
            .isFaradayArmor(cladded);
        boolean soundOk = BuiltInRegistries.SOUND_EVENT.containsKey(
            new ResourceLocation("hbm1201machine", "weapon.tesla"));
        boolean ok = modOk && faradaySteel && faradayHazmat && faradayLeather && faradayClad
            && soundOk;
        String detail = " modOk=" + modOk + " faradaySteel=" + faradaySteel
            + " faradayHazmat=" + faradayHazmat + " faradayLeather=" + faradayLeather
            + " faradayClad=" + faradayClad + " soundOk=" + soundOk;
        if (ok) {
            source.sendSuccess(() -> Component.literal("[tesla_probe] PASS" + detail), false);
            return 1;
        }
        source.sendFailure(Component.literal("[tesla_probe] FAIL" + detail));
        return 0;
    }

    // --- 1095: empty-bucket recovery from input-only machine tanks -----------------------------

    private static int fluidBucketProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        // 1. Crystallizer acid tank is INPUT-only: the normal handler refuses a bucket, the
        //    manual recovery source fills a water bucket and empties the tank.
        org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior crystallizer =
            new org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior();
        com.fireflytech.core.api.fluid.HbmFluidTank cystTank = crystallizer.tank();
        cystTank.setFluid(net.minecraft.world.level.material.Fluids.WATER);
        cystTank.addInternal(1000);
        boolean normalBlocked = cystTank.drain(1000,
                net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).isEmpty()
            && !net.minecraftforge.fluids.FluidUtil.tryFillContainer(new ItemStack(Items.BUCKET),
                crystallizer.fluidHandler(), Integer.MAX_VALUE, null, true).isSuccess();
        net.minecraftforge.fluids.FluidActionResult bucketResult =
            net.minecraftforge.fluids.FluidUtil.tryFillContainer(new ItemStack(Items.BUCKET),
                org.ffp.hbm1201machine.common.machine.ManualFluidExtraction.handler(crystallizer),
                Integer.MAX_VALUE, null, true);
        boolean bucketFilled = normalBlocked && bucketResult.isSuccess()
            && bucketResult.getResult().is(Items.WATER_BUCKET) && cystTank.isEmpty();

        // 2. Electrolyser composite drain only reaches the outputs; the manual source still
        //    reaches the INPUT-only acid tank.
        org.ffp.hbm1201machine.common.machine.behavior.ElectrolyserBehavior electrolyser =
            new org.ffp.hbm1201machine.common.machine.behavior.ElectrolyserBehavior();
        com.fireflytech.core.api.fluid.HbmFluidTank acidTank = electrolyser.acidTank();
        acidTank.addInternal(1000);
        boolean compositeBlocked = electrolyser.fluidHandler().drain(1000,
            net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).isEmpty();
        net.minecraftforge.fluids.FluidStack compositeDrained =
            org.ffp.hbm1201machine.common.machine.ManualFluidExtraction.handler(electrolyser)
                .drain(1000, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        boolean compositeManual = compositeBlocked && compositeDrained.getAmount() == 1000
            && acidTank.isEmpty();

        // 3. Barrel in its default input-only mode: normal view drains nothing, manual source
        //    still returns a full bucket of the stored fluid.
        org.ffp.hbm1201machine.common.machine.behavior.BarrelBehavior barrel =
            new org.ffp.hbm1201machine.common.machine.behavior.BarrelBehavior("machine_barrel");
        com.fireflytech.core.api.fluid.HbmFluidTank barrelTank = barrel.tank();
        barrelTank.setFluid(net.minecraft.world.level.material.Fluids.WATER);
        barrelTank.addInternal(1000);
        boolean barrelBlocked = barrel.fluidHandler().drain(1000,
            net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).isEmpty();
        net.minecraftforge.fluids.FluidActionResult barrelBucket =
            net.minecraftforge.fluids.FluidUtil.tryFillContainer(new ItemStack(Items.BUCKET),
                org.ffp.hbm1201machine.common.machine.ManualFluidExtraction.handler(barrel),
                Integer.MAX_VALUE, null, true);
        boolean barrelManual = barrelBlocked && barrelBucket.isSuccess()
            && barrelBucket.getResult().is(Items.WATER_BUCKET) && barrelTank.isEmpty();

        // 4. Partial fluid (under 1000 mB) goes into an HBM universal tank container.
        org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior partial =
            new org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior();
        com.fireflytech.core.api.fluid.HbmFluidTank partialTank = partial.tank();
        partialTank.setFluid(net.minecraft.world.level.material.Fluids.WATER);
        partialTank.addInternal(600);
        ItemStack emptyContainer = new ItemStack(
            org.ffp.hbm1201resource.common.init.ModItems.FLUID_TANK_EMPTY.get());
        net.minecraftforge.fluids.FluidActionResult partialResult =
            net.minecraftforge.fluids.FluidUtil.tryFillContainer(emptyContainer,
                org.ffp.hbm1201machine.common.machine.ManualFluidExtraction.handler(partial),
                Integer.MAX_VALUE, null, true);
        boolean partialContainer = partialResult.isSuccess()
            && partialResult.getResult().is(
                org.ffp.hbm1201resource.common.init.ModItems.FLUID_TANK_FULL.get())
            && org.ffp.hbm1201resource.common.item.ResourceFluidContainerItem
                .getAmount(partialResult.getResult()) == 600
            && partialTank.isEmpty();

        // 5. Ported HBM fluids resolve their own <id>_bucket for an empty vanilla bucket.
        org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior acidMachine =
            new org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior();
        net.minecraft.world.level.material.Fluid acidFluid =
            org.ffp.hbm1201resource.common.fluid.ResourceFluids.byId("sulfuric_acid");
        acidMachine.tank().setFluid(acidFluid);
        acidMachine.tank().addInternal(1000);
        net.minecraftforge.fluids.FluidActionResult acidResult =
            net.minecraftforge.fluids.FluidUtil.tryFillContainer(new ItemStack(Items.BUCKET),
                org.ffp.hbm1201machine.common.machine.ManualFluidExtraction.handler(acidMachine),
                Integer.MAX_VALUE, null, true);
        Item acidBucket = BuiltInRegistries.ITEM.get(
            new ResourceLocation("hbm1201resource", "sulfuric_acid_bucket"));
        boolean modFluidBucket = acidFluid != null && acidBucket != Items.AIR
            && acidResult.isSuccess() && acidResult.getResult().is(acidBucket)
            && acidMachine.tank().isEmpty();

        // 6. A machine without any tank gets no manual source.
        boolean noTank = org.ffp.hbm1201machine.common.machine.ManualFluidExtraction.handler(
            new org.ffp.hbm1201machine.common.machine.behavior.CentrifugeBehavior()) == null;

        boolean ok = bucketFilled && compositeManual && barrelManual && partialContainer
            && modFluidBucket && noTank;
        String detail = " bucketFilled=" + bucketFilled + " compositeManual=" + compositeManual
            + " barrelManual=" + barrelManual + " partialContainer=" + partialContainer
            + " modFluidBucket=" + modFluidBucket + " noTank=" + noTank;
        if (ok) {
            source.sendSuccess(() -> Component.literal("[fluid_bucket_probe] PASS" + detail), false);
            return 1;
        }
        source.sendFailure(Component.literal("[fluid_bucket_probe] FAIL" + detail));
        return 0;
    }

    // --- 1096: explicit port tables for supercomputer / bigasstank / excavator -----------------

    private static boolean portEntry(String machine, int[][] expectedCells, Direction... dirs) {
        List<BlockPos> ports = org.ffp.hbm1201machine.common.init.MachinePorts.of(machine);
        if (ports == null || ports.size() != expectedCells.length) return false;
        boolean ok = true;
        for (int i = 0; i < expectedCells.length; i++) {
            BlockPos cell = new BlockPos(expectedCells[i][0], expectedCells[i][1], expectedCells[i][2]);
            if (!ports.contains(cell)) {
                ok = false;
                continue;
            }
            if (org.ffp.hbm1201machine.common.init.ModBlocks.SLICED_PARTS.get(machine) == null) {
                ok = false;
            }
            List<Direction> dirList =
                org.ffp.hbm1201machine.common.init.MachinePortDirections.of(machine, cell);
            if (dirList == null || dirList.size() != 1 || dirList.get(0) != dirs[i]) ok = false;
            if (!org.ffp.hbm1201machine.common.init.MachinePortViews.allowsFace(
                machine, cell, org.ffp.hbm1201machine.common.init.MachinePortType.BOTH,
                dirs[i], Direction.SOUTH)) ok = false;
            if (org.ffp.hbm1201machine.common.init.MachinePortViews.allowsFace(
                machine, cell, org.ffp.hbm1201machine.common.init.MachinePortType.FLUID,
                dirs[i].getOpposite(), Direction.SOUTH)) ok = false;
        }
        // Explicit tables must reject shell cells that are not declared ports.
        BlockPos nonPort = new BlockPos(1, 0, 0);
        if (ports.contains(nonPort)) nonPort = new BlockPos(0, 1, 0);
        if (org.ffp.hbm1201machine.common.init.MachinePortViews.typeOrNull(machine, nonPort) != null) {
            ok = false;
        }
        return ok;
    }

    private static int machinePortProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        boolean supercomputer = portEntry("machine_supercomputer",
            new int[][]{{0, 0, 8}, {1, 0, 7}, {-1, 0, 7}, {1, 0, 5}, {-1, 0, 5}},
            Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.EAST, Direction.WEST);
        boolean bigasstank = portEntry("machine_bigasstank",
            new int[][]{{0, 0, 6}, {0, 0, -6}},
            Direction.SOUTH, Direction.NORTH);
        boolean excavator = portEntry("machine_excavator",
            new int[][]{{1, 4, 3}, {-1, 4, 3}, {3, 4, 0}, {-3, 4, 0}},
            Direction.SOUTH, Direction.SOUTH, Direction.EAST, Direction.WEST);
        boolean rockmill = portEntry("machine_rockmill",
            new int[][]{{2, 0, 1}, {2, 0, -1}, {-2, 0, 1}, {-2, 0, -1},
                {1, 0, 2}, {-1, 0, 2}, {1, 0, -2}, {-1, 0, -2}},
            Direction.EAST, Direction.EAST, Direction.WEST, Direction.WEST,
            Direction.SOUTH, Direction.SOUTH, Direction.NORTH, Direction.NORTH);
        // excavator old y=1 cells must no longer be accepted ports
        boolean excavatorOld = org.ffp.hbm1201machine.common.init.MachinePortViews
            .typeOrNull("machine_excavator", new BlockPos(3, 1, 0)) == null
            && org.ffp.hbm1201machine.common.init.MachinePortViews
            .typeOrNull("machine_excavator", new BlockPos(-3, 1, 0)) == null;
        // every declared port cell of these machines exists in the placed slice/extension set
        boolean cellsPresent = true;
        for (String machine : new String[]{"machine_supercomputer", "machine_bigasstank",
            "machine_excavator", "machine_rockmill"}) {
            List<BlockPos> placement =
                org.ffp.hbm1201machine.common.init.MachinePortViews.placementCells(machine);
            for (BlockPos port : org.ffp.hbm1201machine.common.init.MachinePorts.of(machine)) {
                if (!placement.contains(port)) cellsPresent = false;
            }
        }
        boolean ok = supercomputer && bigasstank && excavator && rockmill
            && excavatorOld && cellsPresent;
        String detail = " supercomputer=" + supercomputer + " bigasstank=" + bigasstank
            + " excavator=" + excavator + " rockmill=" + rockmill
            + " excavatorOld=" + excavatorOld + " cellsPresent=" + cellsPresent;
        if (ok) {
            source.sendSuccess(() -> Component.literal("[machine_port_probe] PASS" + detail), false);
            return 1;
        }
        source.sendFailure(Component.literal("[machine_port_probe] FAIL" + detail));
        return 0;
    }

    /** 1097: bedrock ore is derived from coordinates on any vanilla bedrock block. */
    private static int bedrockProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        boolean oreItemGone = !BuiltInRegistries.ITEM.containsKey(
            new ResourceLocation("hbm1201resource", "ore_bedrock"));

        org.ffp.hbm1201resource.common.ore.BedrockOreDeposit.Deposit ow =
            org.ffp.hbm1201resource.common.ore.BedrockOreDeposit.at(
                net.minecraft.world.level.Level.OVERWORLD, 0, 0);
        org.ffp.hbm1201resource.common.ore.BedrockOreDeposit.Deposit owChunk =
            org.ffp.hbm1201resource.common.ore.BedrockOreDeposit.at(
                net.minecraft.world.level.Level.OVERWORLD, 15, 15);
        double average = org.ffp.hbm1201resource.common.ore.BedrockOreDensity
            .averageOreLevel(0, 0);
        int expectedTier = org.ffp.hbm1201resource.common.ore.BedrockOreDensity
            .tierForDensity(average);
        org.ffp.hbm1201resource.common.ore.BedrockOreDensity.BoreFluid expectedBore =
            org.ffp.hbm1201resource.common.ore.BedrockOreDensity
                .boreFluidForDensity(average);
        boolean overworld = ow.resource().is(
                org.ffp.hbm1201resource.common.init.ModItems.BEDROCK_ORE_BASE.get())
            && ow.resource().getCount() == 1
            && ow.tier() == expectedTier
            && sameDeposit(ow, owChunk);
        var acid = ow.acidRequirement();
        if (expectedBore == null) {
            overworld &= acid == null;
        } else {
            overworld &= acid != null && acid.getFluid() == expectedBore.fluid()
                && acid.getAmount() == expectedBore.amount();
        }

        ItemStack sample = org.ffp.hbm1201resource.common.item.BedrockOreBaseItem
            .create(84, 4, 1.0D);
        boolean sampleDensity = org.ffp.hbm1201resource.common.item.BedrockOreBaseItem
            .getAmount(sample, org.ffp.hbm1201resource.common.ore.BedrockOreData.ALL.get(0))
            == org.ffp.hbm1201resource.common.ore.BedrockOreDensity.getOreLevel(84, 4,
                org.ffp.hbm1201resource.common.ore.BedrockOreData.ALL.get(0));

        var fire = org.ffp.hbm1201resource.common.init.ModItems.LEGACY_M2_ITEMS
            .get("powder_fire");
        Item phosphorus = fire == null ? Items.GLOWSTONE_DUST : fire.get();
        java.util.Set<Item> seen = new java.util.HashSet<>();
        boolean netherAllowed = true;
        for (int cx = 0; cx < 64; cx++) {
            var deposit = org.ffp.hbm1201resource.common.ore.BedrockOreDeposit
                .nether(cx * 16 + 3, 7);
            Item item = deposit.resource().getItem();
            if (!(item == Items.GLOWSTONE_DUST || item == Items.QUARTZ || item == phosphorus)
                || deposit.resource().getCount() != 4 || deposit.tier() != 1
                || deposit.acidRequirement() != null) {
                netherAllowed = false;
            }
            seen.add(item);
        }
        var ne = org.ffp.hbm1201resource.common.ore.BedrockOreDeposit.nether(0, 0);
        var neChunk = org.ffp.hbm1201resource.common.ore.BedrockOreDeposit.nether(15, 15);
        boolean nether = netherAllowed && seen.size() >= 2 && sameDeposit(ne, neChunk);

        boolean ok = oreItemGone && overworld && sampleDensity && nether;
        String detail = " oreItemGone=" + oreItemGone + " overworld=" + overworld
            + " sampleDensity=" + sampleDensity + " nether=" + nether
            + " tier=" + expectedTier + " netherKinds=" + seen.size();
        if (ok) {
            source.sendSuccess(() -> Component.literal("[bedrock_probe] PASS" + detail), false);
            return 1;
        }
        source.sendFailure(Component.literal("[bedrock_probe] FAIL" + detail));
        return 0;
    }

    private static boolean sameDeposit(
        org.ffp.hbm1201resource.common.ore.BedrockOreDeposit.Deposit a,
        org.ffp.hbm1201resource.common.ore.BedrockOreDeposit.Deposit b) {
        if (!ItemStack.isSameItemSameTags(a.resource(), b.resource())) return false;
        if (a.tier() != b.tier()) return false;
        var aa = a.acidRequirement();
        var bb = b.acidRequirement();
        if (aa == null || bb == null) return aa == bb;
        return aa.getFluid() == bb.getFluid() && aa.getAmount() == bb.getAmount();
    }

    /** 1099: JEI foundry casting listing (same source used by the synthetic JEI category). */
    private static int foundryCastProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        var entries = org.ffp.hbm1201machine.common.recipe.FoundryCastListing.build();
        boolean requested = org.ffp.hbm1201resource.common.init.ModItems.MATERIAL_ITEMS
            .containsKey("plate_cast_steel");
        Item plate = requested ? org.ffp.hbm1201resource.common.init.ModItems.MATERIAL_ITEMS
            .get("plate_cast_steel").get() : Items.AIR;
        boolean single = false;
        boolean triple = false;
        boolean valid = !entries.isEmpty();
        for (var entry : entries) {
            if (entry.moldStack().isEmpty() || entry.materialStack().isEmpty()
                || entry.output().isEmpty()) {
                valid = false;
            }
            if ("mold_plate_cast".equals(entry.moldId()) && "steel".equals(entry.material())
                && entry.cost() == 216 && !entry.large()
                && entry.output().getItem() == plate && entry.output().getCount() == 1) {
                single = true;
            }
            if ("mold_plates_cast".equals(entry.moldId()) && "steel".equals(entry.material())
                && entry.cost() == 648 && entry.large()
                && entry.output().getItem() == plate && entry.output().getCount() == 3) {
                triple = true;
            }
        }
        boolean ok = requested && valid && single && triple && entries.size() >= 100;
        String detail = " entries=" + entries.size() + " requested=" + requested
            + " valid=" + valid + " single=" + single + " triple=" + triple;
        if (ok) {
            source.sendSuccess(() -> Component.literal("[foundry_cast_probe] PASS" + detail), false);
            return 1;
        }
        source.sendFailure(Component.literal("[foundry_cast_probe] FAIL" + detail));
        return 0;
    }

    /** 1098: survey scanner detection grid/flags + marker packet round trip. */
    private static int surveyProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        var result = org.ffp.hbm1201resource.common.item.SurveyScannerItem.scan(
            source.getLevel(), pos);
        var oreBedrockOil = org.ffp.hbm1201resource.common.init.ModBlocks.ORES
            .get("ore_bedrock_oil").get();
        boolean markerOk = true;
        for (var marker : result.markers()) {
            markerOk &= source.getLevel().getBlockState(marker.pos()).is(oreBedrockOil)
                && marker.color() == 0 && marker.expiresMillis() == 15_000
                && marker.maxDist() == 300.0D && "Bedrock Oil".equals(marker.label());
        }
        boolean itemClass = BuiltInRegistries.ITEM.get(
                new ResourceLocation("hbm1201resource", "survey_scanner"))
            instanceof org.ffp.hbm1201resource.common.item.SurveyScannerItem;
        boolean packetOk;
        try {
            var buf = new net.minecraft.network.FriendlyByteBuf(
                io.netty.buffer.Unpooled.buffer());
            var sample = new org.ffp.hbm1201machine.common.network.SurveyMarkerPacket(
                new BlockPos(1, 2, 3), 0, 15_000, 300.0D, "Bedrock Oil");
            org.ffp.hbm1201machine.common.network.SurveyMarkerPacket.encode(sample, buf);
            packetOk = sample.equals(
                org.ffp.hbm1201machine.common.network.SurveyMarkerPacket.decode(buf));
        } catch (RuntimeException e) {
            packetOk = false;
        }
        boolean ok = markerOk && itemClass && packetOk;
        String detail = " oil=" + result.oil() + " bedrockOil=" + result.bedrockOil()
            + " coltan=" + result.coltan() + " depth=" + result.depth()
            + " schist=" + result.schist() + " aussie=" + result.australium()
            + " markers=" + result.markers().size() + " markerOk=" + markerOk
            + " itemClass=" + itemClass + " packetOk=" + packetOk;
        if (ok) {
            source.sendSuccess(() -> Component.literal("[survey_probe] PASS" + detail), false);
            return 1;
        }
        source.sendFailure(Component.literal("[survey_probe] FAIL" + detail));
        return 0;
    }

    // --- T2a tool-ability harness --------------------------------------------------------------

    private static AbilityTool getAbilityTool(CommandContext<CommandSourceStack> ctx) {
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "item");
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item instanceof AbilityTool tool) {
            return tool;
        }
        return null;
    }

    /** Applies a preset to a fresh stack and reports the resulting enchantments. */
    private static int toolPreset(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        AbilityTool tool = getAbilityTool(ctx);
        if (tool == null) {
            source.sendFailure(Component.literal("[tool] not an ability tool"));
            return 0;
        }
        int requested = IntegerArgumentType.getInteger(ctx, "preset");
        ItemStack stack = new ItemStack((Item) tool);
        ToolAbilitySpec spec = tool.abilitySpec();
        AbilityToolLogic.applyPreset(spec, stack, requested);
        int applied = spec.presetIndex(stack);
        ToolAbilitySpec.Preset preset = spec.presetAt(applied);
        String areaName;
        if (preset.area() == null) {
            areaName = "none";
        } else {
            areaName = preset.area().area().name();
        }
        String harvestName;
        if (preset.harvest() == null) {
            harvestName = "none";
        } else {
            harvestName = preset.harvest().harvest().name();
        }
        int silk = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, stack);
        int fortune = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack);
        source.sendSuccess(() -> Component.literal("[tool] preset=" + applied
            + " area=" + areaName + " harvest=" + harvestName
            + " silk=" + silk + " fortune=" + fortune), false);
        return 1;
    }

    /** Calls the item's right-click handler a few times and reports the resulting preset. */
    private static int toolCycle(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        AbilityTool tool = getAbilityTool(ctx);
        if (tool == null) {
            source.sendFailure(Component.literal("[tool] not an ability tool"));
            return 0;
        }
        int count = IntegerArgumentType.getInteger(ctx, "count");
        ItemStack stack = new ItemStack((Item) tool);
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        for (int i = 0; i < count; i++) {
            stack.getItem().use(level, player, InteractionHand.MAIN_HAND);
        }
        ToolAbilitySpec spec = tool.abilitySpec();
        int preset = spec.presetIndex(stack);
        int silk = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, stack);
        int fortune = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack);
        source.sendSuccess(() -> Component.literal("[tool] cycle count=" + count
            + " preset=" + preset + " silk=" + silk + " fortune=" + fortune), false);
        return 1;
    }

    /** Fills a stone cube, runs one ability break and reports how many extra blocks vanished. */
    private static int toolArea(CommandContext<CommandSourceStack> ctx) {
        return toolArea(ctx, Blocks.STONE);
    }

    private static int toolAreaBlock(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "block");
        net.minecraft.world.level.block.Block block = BuiltInRegistries.BLOCK.get(id);
        if (block == Blocks.AIR) {
            source.sendFailure(Component.literal("[tool] unknown block " + id));
            return 0;
        }
        return toolArea(ctx, block);
    }

    private static int toolArea(CommandContext<CommandSourceStack> ctx,
            net.minecraft.world.level.block.Block block) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        AbilityTool tool = getAbilityTool(ctx);
        if (tool == null) {
            source.sendFailure(Component.literal("[tool] not an ability tool"));
            return 0;
        }
        int requested = IntegerArgumentType.getInteger(ctx, "preset");
        int half = IntegerArgumentType.getInteger(ctx, "half");
        ItemStack stack = new ItemStack((Item) tool);
        ToolAbilitySpec spec = tool.abilitySpec();
        AbilityToolLogic.applyPreset(spec, stack, requested);

        BlockPos center = BlockPos.containing(source.getPosition()).offset(0, 16, 0);
        for (int dx = -half; dx <= half; dx++) {
            for (int dy = -half; dy <= half; dy++) {
                for (int dz = -half; dz <= half; dz++) {
                    level.setBlockAndUpdate(center.offset(dx, dy, dz),
                        block.defaultBlockState());
                }
            }
        }
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.moveTo(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D, 0.0F, 0.0F);
        BlockState state = level.getBlockState(center);
        stack.getItem().mineBlock(stack, level, state, center, player);

        int air = 0;
        for (int dx = -half; dx <= half; dx++) {
            for (int dy = -half; dy <= half; dy++) {
                for (int dz = -half; dz <= half; dz++) {
                    if (level.getBlockState(center.offset(dx, dy, dz)).isAir()) {
                        air++;
                    }
                }
            }
        }
        int volume = (2 * half + 1) * (2 * half + 1) * (2 * half + 1) - 1;
        int durability = stack.getMaxDamage() - stack.getDamageValue();
        int energy = AbilityToolLogic.storedEnergy(spec, stack);
        int fuel = AbilityToolLogic.storedFuel(spec, stack);

        for (int dx = -half; dx <= half; dx++) {
            for (int dy = -half; dy <= half; dy++) {
                for (int dz = -half; dz <= half; dz++) {
                    level.setBlockAndUpdate(center.offset(dx, dy, dz),
                        Blocks.AIR.defaultBlockState());
                }
            }
        }
        AABB cleanup = new AABB(center).inflate(half + 2.0D);
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, cleanup)) {
            entity.discard();
        }
        int broken = air;
        source.sendSuccess(() -> Component.literal("[tool] area preset=" + requested
            + " half=" + half + " broken=" + broken + " expected=" + volume
            + " durability=" + durability + " energy=" + energy + " fuel=" + fuel), false);
        return broken > 0 ? 1 : 0;
    }

    /** Spawns a zombie, hits it with the tool and checks the weapon modifiers. */
    private static int toolHit(CommandContext<CommandSourceStack> ctx, String mode) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        AbilityTool tool = getAbilityTool(ctx);
        if (tool == null) {
            source.sendFailure(Component.literal("[tool] not an ability tool"));
            return 0;
        }
        boolean behead = mode.equals("behead");
        boolean vampire = mode.equals("vampire");
        ItemStack stack = new ItemStack((Item) tool);
        BlockPos at = BlockPos.containing(source.getPosition()).offset(0, 1, 0);
        Zombie zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) {
            source.sendFailure(Component.literal("[tool] could not create zombie"));
            return 0;
        }
        zombie.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);
        level.addFreshEntity(zombie);
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        if (behead) {
            zombie.setHealth(0.5F);
        }
        player.setHealth(player.getMaxHealth());
        if (vampire) {
            player.setHealth(10.0F);
        }
        float damage;
        if (behead) {
            damage = 10.0F;
        } else {
            damage = 1.0F;
        }
        zombie.hurt(level.damageSources().playerAttack(player), damage);
        stack.getItem().hurtEnemy(stack, zombie, player);

        AABB box = zombie.getBoundingBox().inflate(4.0D);
        int heads = 0;
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (entity.getItem().is(Items.ZOMBIE_HEAD)) {
                heads++;
            }
        }
        boolean stunned = zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
        int duration = 0;
        MobEffectInstance effect = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (effect != null) {
            duration = effect.getDuration();
        }
        int fireTicks = zombie.getRemainingFireTicks();
        float playerHealth = player.getHealth();
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            entity.discard();
        }
        zombie.discard();
        int headCount = heads;
        boolean wasStunned = stunned;
        int effectDuration = duration;
        int fire = fireTicks;
        float health = playerHealth;
        source.sendSuccess(() -> Component.literal("[tool] hit mode=" + mode
            + " heads=" + headCount + " stunned=" + wasStunned
            + " duration=" + effectDuration + " fireTicks=" + fire
            + " health=" + health), false);
        if (behead) {
            return headCount > 0 ? 1 : 0;
        }
        if (vampire) {
            return health > 10.0F ? 1 : 0;
        }
        if (mode.equals("fire")) {
            return fire > 0 ? 1 : 0;
        }
        if (mode.equals("phosphorus")) {
            return fire >= 1200 ? 1 : 0;
        }
        return wasStunned && effectDuration > 0 ? 1 : 0;
    }

    /** Places iron ore, runs the conversion harvest and counts the smelted drops. */
    private static int toolSmelt(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        AbilityTool tool = getAbilityTool(ctx);
        if (tool == null) {
            source.sendFailure(Component.literal("[tool] not an ability tool"));
            return 0;
        }
        int preset = IntegerArgumentType.getInteger(ctx, "preset");
        ItemStack stack = new ItemStack((Item) tool);
        ToolAbilitySpec spec = tool.abilitySpec();
        AbilityToolLogic.applyPreset(spec, stack, preset);
        BlockPos at = BlockPos.containing(source.getPosition()).offset(0, 16, 0);
        level.setBlockAndUpdate(at, Blocks.IRON_ORE.defaultBlockState());
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().onBlockStartBreak(stack, at, player);

        AABB box = new AABB(at).inflate(2.0D);
        int ingots = 0;
        int raw = 0;
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (entity.getItem().is(Items.IRON_INGOT)) {
                ingots += entity.getItem().getCount();
            }
            if (entity.getItem().is(Items.RAW_IRON)) {
                raw += entity.getItem().getCount();
            }
        }
        boolean removed = level.getBlockState(at).isAir();
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            entity.discard();
        }
        level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        int smelted = ingots;
        int rawCount = raw;
        source.sendSuccess(() -> Component.literal("[tool] smelt preset=" + preset
            + " removed=" + removed + " ingots=" + smelted + " raw=" + rawCount), false);
        return smelted > 0 ? 1 : 0;
    }

    /** Places an arbitrary block and reports the drops produced by a conversion preset. */
    private static int toolConvert(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        AbilityTool tool = getAbilityTool(ctx);
        if (tool == null) {
            source.sendFailure(Component.literal("[tool] not an ability tool"));
            return 0;
        }
        int preset = IntegerArgumentType.getInteger(ctx, "preset");
        ResourceLocation blockId = ResourceLocationArgument.getId(ctx, "block");
        net.minecraft.world.level.block.Block block = BuiltInRegistries.BLOCK.get(blockId);
        if (block == net.minecraft.world.level.block.Blocks.AIR) {
            source.sendFailure(Component.literal("[tool] unknown block " + blockId));
            return 0;
        }
        ItemStack stack = new ItemStack((Item) tool);
        ToolAbilitySpec spec = tool.abilitySpec();
        AbilityToolLogic.applyPreset(spec, stack, preset);
        BlockPos at = BlockPos.containing(source.getPosition()).offset(0, 17, 0);
        level.setBlockAndUpdate(at, block.defaultBlockState());
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().onBlockStartBreak(stack, at, player);

        AABB box = new AABB(at).inflate(2.0D);
        java.util.TreeMap<String, Integer> drops = new java.util.TreeMap<>();
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            String id = BuiltInRegistries.ITEM.getKey(entity.getItem().getItem()).toString();
            drops.merge(id, entity.getItem().getCount(), Integer::sum);
            entity.discard();
        }
        boolean removed = level.getBlockState(at).isAir();
        level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        StringBuilder text = new StringBuilder();
        for (var entry : drops.entrySet()) {
            if (text.length() > 0) {
                text.append(',');
            }
            text.append(entry.getKey()).append('=').append(entry.getValue());
        }
        String dropText = text.toString();
        source.sendSuccess(() -> Component.literal("[tool] convert preset=" + preset
            + " block=" + blockId + " removed=" + removed + " drops=" + dropText), false);
        return removed ? 1 : 0;
    }

    /** Sets a powered tool's FE buffer and reports whether it can operate. */
    private static int toolPower(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        AbilityTool tool = getAbilityTool(ctx);
        if (tool == null) {
            source.sendFailure(Component.literal("[tool] not an ability tool"));
            return 0;
        }
        int requested = IntegerArgumentType.getInteger(ctx, "energy");
        ItemStack stack = new ItemStack((Item) tool);
        ToolAbilitySpec spec = tool.abilitySpec();
        AbilityToolLogic.setStoredEnergy(spec, stack, requested);
        int stored = AbilityToolLogic.storedEnergy(spec, stack);
        boolean canOperate = AbilityToolLogic.canOperate(spec, stack);
        source.sendSuccess(() -> Component.literal("[tool] power powered=" + spec.powered()
            + " energy=" + stored + " canOperate=" + canOperate), false);
        return 1;
    }

    /** Sets a fueled tool's tank and reports whether it can operate. */
    private static int toolFuel(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        AbilityTool tool = getAbilityTool(ctx);
        if (tool == null) {
            source.sendFailure(Component.literal("[tool] not an ability tool"));
            return 0;
        }
        int requested = IntegerArgumentType.getInteger(ctx, "fuel");
        ItemStack stack = new ItemStack((Item) tool);
        ToolAbilitySpec spec = tool.abilitySpec();
        AbilityToolLogic.setStoredFuel(spec, stack, requested);
        int stored = AbilityToolLogic.storedFuel(spec, stack);
        boolean canOperate = AbilityToolLogic.canOperate(spec, stack);
        source.sendSuccess(() -> Component.literal("[tool] fuel fueled=" + spec.fueled()
            + " fuel=" + stored + " canOperate=" + canOperate), false);
        return 1;
    }

    private static int turretProbe(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("[turret] bad position"));
            return 0;
        }
        if (!(source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.turret.AbstractTurretBlockEntity turret)) {
            source.sendFailure(Component.literal("[turret] no turret at " + pos.toShortString()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("[turret] " + turret.debug()), false);
        return 1;
    }

    /** Dev-only: switch a multi-mode turret (Arty artillery/cannon) without opening the GUI. */
    private static int turretMode(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("[turret] bad position"));
            return 0;
        }
        int mode = IntegerArgumentType.getInteger(ctx, "mode");
        if (source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.blockentity.TurretArtyBlockEntity arty) {
            arty.setMode(mode);
            source.sendSuccess(() -> Component.literal("[turret] mode=" + mode), false);
            return 1;
        }
        if (source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.blockentity.TurretHimarsBlockEntity himars) {
            himars.setMode(mode);
            source.sendSuccess(() -> Component.literal("[turret] mode=" + mode), false);
            return 1;
        }
        source.sendFailure(Component.literal("[turret] no multi-mode turret at "
            + pos.toShortString()));
        return 0;
    }

    /** Dev-only: feed the artillery coordinate queue (old ROR/OC {@code enqueue}). */
    private static int turretEnqueue(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos;
        try {
            pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("[turret] bad position"));
            return 0;
        }
        int x = IntegerArgumentType.getInteger(ctx, "x");
        int y = IntegerArgumentType.getInteger(ctx, "y");
        int z = IntegerArgumentType.getInteger(ctx, "z");
        if (!(source.getLevel().getBlockEntity(pos)
            instanceof org.ffp.hbm1201machine.common.turret
                .AbstractArtilleryTurretBlockEntity arty)) {
            source.sendFailure(Component.literal("[turret] no artillery turret at "
                + pos.toShortString()));
            return 0;
        }
        boolean queued = arty.sendCommandPosition(x, y, z);
        source.sendSuccess(() -> Component.literal(
            "[turret] enqueue " + x + " " + y + " " + z + " -> " + queued), false);
        return queued ? 1 : 0;
    }

    /** Dev-only: publish an RTTY signal so ROR controllers can be driven from a smoke test. */
    private static int rttySend(CommandContext<CommandSourceStack> ctx) {
        String channel = StringArgumentType.getString(ctx, "channel");
        String message = StringArgumentType.getString(ctx, "message");
        org.ffp.hbm1201machine.common.radio.RttySystem.broadcast(
            ctx.getSource().getLevel(), channel, message);
        ctx.getSource().sendSuccess(
            () -> Component.literal("[rtty] " + channel + " <- " + message), false);
        return 1;
    }

    /** Dev-only: print the current signal on a channel (for reader/value smoke tests). */
    private static int rttyListen(CommandContext<CommandSourceStack> ctx) {
        String channel = StringArgumentType.getString(ctx, "channel");
        org.ffp.hbm1201machine.common.radio.RttySystem.Channel signal =
            org.ffp.hbm1201machine.common.radio.RttySystem.listen(
                ctx.getSource().getLevel(), channel);
        if (signal == null) {
            ctx.getSource().sendSuccess(
                () -> Component.literal("[rtty] " + channel + " = <none>"), false);
            return 0;
        }
        ctx.getSource().sendSuccess(
            () -> Component.literal("[rtty] " + channel + " = " + signal.signal()), false);
        return 1;
    }

    /**
     * Dev-only: the bursts the UWB detector satellite currently sees. W9 shells report a LOW
     * burst (old {@code XFactoryCatapult.spawnMush}); the console gets the count and the
     * (blurred) coordinates so the smoke can assert the report happened.
     */
    private static int detector(CommandContext<CommandSourceStack> ctx) {
        var bursts = com.fireflytech.core.common.satellite.SatelliteDetection.active(
            ctx.getSource().getLevel());
        StringBuilder out = new StringBuilder("[detector] bursts=").append(bursts.size());
        for (var burst : bursts) {
            out.append(' ').append(burst.intensity()).append('@')
                .append(burst.x()).append(',').append(burst.z());
        }
        ctx.getSource().sendSuccess(() -> Component.literal(out.toString()), false);
        return bursts.size();
    }

    private static RadarBehavior radarAt(CommandSourceStack source, BlockPos pos) {
        BlockEntity be = source.getLevel().getBlockEntity(pos);
        if (be instanceof MachineBlockEntity machine
            && machine.behavior() instanceof RadarBehavior radar) {
            return radar;
        }
        source.sendFailure(Component.literal("[radar] no radar behaviour at "
            + pos.toShortString()));
        return null;
    }
}
