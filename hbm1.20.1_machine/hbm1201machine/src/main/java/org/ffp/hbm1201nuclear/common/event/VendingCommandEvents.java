package org.ffp.hbm1201nuclear.common.event;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.init.ModItems;

import java.util.List;

/** {@code /hbm vending selftest <pos>} — token use drops one drink/snack. */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class VendingCommandEvents {

    private VendingCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("vending")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("selftest")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(VendingCommandEvents::selftest)))));
    }

    private static int selftest(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        BlockState state = level.getBlockState(pos);

        var probe = FakePlayerFactory.getMinecraft(level);
        probe.moveTo(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        probe.setItemInHand(InteractionHand.MAIN_HAND,
            new ItemStack(ModItems.COIN_TOKEN.get(), 2));

        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        InteractionResult result = state.use(level, probe,
            InteractionHand.MAIN_HAND, hit);

        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class,
            new AABB(pos).inflate(3.0D));
        boolean prize = drops.stream().anyMatch(entity -> {
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(entity.getItem().getItem());
            return id != null && id.getNamespace().equals("hbm1201resource");
        });
        int coinsLeft = probe.getItemInHand(InteractionHand.MAIN_HAND).getCount();

        if (result.consumesAction() && prize && coinsLeft == 1) {
            source.sendSuccess(() -> Component.literal(
                "[vending] PASS token spent, prize dropped"), false);
            return 1;
        }
        source.sendFailure(Component.literal(
            "[vending] FAIL result=" + result + " prize=" + prize + " coins=" + coinsLeft));
        return 0;
    }
}
