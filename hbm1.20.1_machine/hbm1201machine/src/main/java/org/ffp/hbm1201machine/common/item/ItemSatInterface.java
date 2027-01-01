package org.ffp.hbm1201machine.common.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.PacketDistributor;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.common.network.Network;
import com.fireflytech.core.common.satellite.SatelliteManager;
import org.ffp.hbm1201machine.client.screen.SatScreens;
import org.ffp.hbm1201machine.common.network.SatPanelPacket;

/**
 * Old {@code ItemSatInterface}: {@code sat_interface} opens the satellite panel, {@code sat_coord}
 * opens the coordinate screen. The server sends {@link SatPanelPacket} with the linked satellite.
 */
public class ItemSatInterface extends SatChipItem {

    private final boolean coordinator;

    public ItemSatInterface(Properties properties, boolean coordinator) {
        super(properties.stacksTo(1));
        this.coordinator = coordinator;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int freq = getFreq(stack);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> SatScreens.open(coordinator, freq));
        } else if (player instanceof ServerPlayer serverPlayer) {
            sendPanel(serverPlayer, freq);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /**
     * Old {@code ItemSatInterface#onUpdate}: while the item is held, re-send the panel every two
     * ticks so satellite state stays live instead of freezing at the moment of the right-click.
     * The old build only sent when a satellite existed (leaving a stale panel after it deorbited);
     * sending the empty panel as well lets the client drop back to "not linked".
     */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot,
                              boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) {
            return;
        }
        if (player.getMainHandItem() != stack && player.getOffhandItem() != stack) {
            return;
        }
        if (player.tickCount % 2 != 0) {
            return;
        }
        sendPanel(player, getFreq(stack));
    }

    private static void sendPanel(ServerPlayer player, int freq) {
        Satellite satellite = SatelliteManager.get(player.serverLevel(), freq);
        // Always answer: no satellite means "clear the panel", not "keep the last one".
        SatPanelPacket packet = satellite == null
            ? new SatPanelPacket(null, freq, SatelliteInterface.NONE, java.util.Set.of())
            : new SatPanelPacket(satellite.type().id(), freq, satellite.interfaceType(),
                satellite.actions());
        Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
