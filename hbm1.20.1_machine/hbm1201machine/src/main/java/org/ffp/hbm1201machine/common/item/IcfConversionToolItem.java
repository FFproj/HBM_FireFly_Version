package org.ffp.hbm1201machine.common.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Old {@code IToolable} ICF conversions: the blowtorch welds a vessel shell, the rivet gun bolts a
 * structure element. The old multi-metadata block is split into separate blocks here.
 */
public class IcfConversionToolItem extends Item {

    public enum Mode {
        BLOWTORCH,
        BOLTGUN
    }

    private final Mode mode;

    public IcfConversionToolItem(Mode mode) {
        super(properties());
        this.mode = mode;
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Properties properties() {
        return new Item.Properties().stacksTo(1).durability(256);
    }

    public Mode mode() {
        return mode;
    }

    private static final String[] TORCH_PLATES = {
        "plate_cast_bbronze", "plate_cast_abronze"
    };
    private static final String BOLT_PLATE = "plate_cast_steel";
    private static final String BOLT = "bolt_dura";

    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm1201resource", id));
    }

    private static int count(Player player, Item item) {
        if (item == null) return 0;
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) count += stack.getCount();
        }
        if (player.getOffhandItem().is(item)) count += player.getOffhandItem().getCount();
        return count;
    }

    private static void consume(Player player, Item item, int amount) {
        if (item == null) return;
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(item)) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
        if (remaining > 0 && player.getOffhandItem().is(item)) {
            player.getOffhandItem().shrink(Math.min(remaining,
                player.getOffhandItem().getCount()));
        }
    }

    private boolean hasRequirements(Player player) {
        if (mode == Mode.BLOWTORCH) {
            return count(player, item(TORCH_PLATES[0])) >= 1
                || count(player, item(TORCH_PLATES[1])) >= 1;
        }
        return count(player, item(BOLT_PLATE)) >= 1 && count(player, item(BOLT)) >= 4;
    }

    private void pay(Player player) {
        if (mode == Mode.BLOWTORCH) {
            Item first = item(TORCH_PLATES[0]);
            if (count(player, first) >= 1) consume(player, first, 1);
            else consume(player, item(TORCH_PLATES[1]), 1);
        } else {
            consume(player, item(BOLT_PLATE), 1);
            consume(player, item(BOLT), 4);
        }
    }

    private Component requirementText() {
        if (mode == Mode.BLOWTORCH) {
            return Component.literal(new ItemStack(item(TORCH_PLATES[0])).getHoverName()
                .getString() + " x1 / "
                + new ItemStack(item(TORCH_PLATES[1])).getHoverName().getString() + " x1");
        }
        return Component.literal(new ItemStack(item(BOLT_PLATE)).getHoverName().getString()
            + " x1 + " + new ItemStack(item(BOLT)).getHoverName().getString() + " x4");
    }

    public boolean convert(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (mode == Mode.BLOWTORCH && state.is(ModBlocks.ICF_COMPONENT_VESSEL.get())) {
            level.setBlockAndUpdate(pos,
                ModBlocks.ICF_COMPONENT_VESSEL_WELDED.get().defaultBlockState());
            return true;
        }
        if (mode == Mode.BOLTGUN && state.is(ModBlocks.ICF_COMPONENT_STRUCTURE.get())) {
            level.setBlockAndUpdate(pos,
                ModBlocks.ICF_COMPONENT_STRUCTURE_BOLTED.get().defaultBlockState());
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player != null && !player.isCreative() && !hasRequirements(player)) {
            player.displayClientMessage(Component.translatable(
                "message.hbm1201machine.icf_tool.missing", requirementText()), true);
            return InteractionResult.FAIL;
        }
        if (!convert(level, context.getClickedPos())) return InteractionResult.PASS;
        if (player != null && !player.isCreative()) pay(player);
        level.playSound(null, context.getClickedPos(), mode == Mode.BLOWTORCH
            ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.ANVIL_USE,
            SoundSource.PLAYERS, 0.7F, 1.2F);
        if (player != null) {
            stack.hurtAndBreak(1, player,
                broken -> broken.broadcastBreakEvent(context.getHand()));
        }
        return InteractionResult.CONSUME;
    }
}
