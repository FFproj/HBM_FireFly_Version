package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;
import org.ffp.hbm1201nuclear.common.block.IBomb;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.item.DeadmanDetonatorItem;

/**
 * Old {@code ModEventHandler#onEntityDeathLast}: a linked dead man's switch fires the moment its
 * carrier dies, before the inventory is emptied.
 *
 * <p>The drop side (old {@code ItemDrop.onEntityItemUpdate}) lives on the items themselves, via
 * Forge's {@code IForgeItem#onEntityItemUpdate}.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201nuclear.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DetonatorDropEvents {

    private DetonatorDropEvents() {}

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.is(ModItems.DETONATOR_DEADMAN.get())) continue;
            BlockPos pos = DeadmanDetonatorItem.linkedPos(stack);
            if (pos == null) continue;
            if (player.level().isLoaded(pos)
                && player.level().getBlockState(pos).getBlock() instanceof IBomb bomb) {
                bomb.explode(player.level(), pos);
            }
            inventory.setItem(slot, ItemStack.EMPTY);
        }
    }
}
