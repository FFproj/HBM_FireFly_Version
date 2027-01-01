package org.ffp.hbm1201machine.common.ror;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.menu.RadioTorchReceiverMenu;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityRadioTorchReceiver}: turns a numeric (or custom-mapped) RTTY signal into
 * a 0–15 redstone output. In polling mode a missing signal drops the output to zero.
 */
public class RadioTorchReceiverBlockEntity extends BlockEntity implements MenuProvider {

    public static final int MAPPING_COUNT = 16;
    public static final int CHANNEL_LENGTH = 15;
    public static final int MAPPING_LENGTH = 32;

    private String channel = "";
    private boolean polling;
    private boolean customMap;
    private final String[] mapping = new String[MAPPING_COUNT];
    private int lastState;

    public RadioTorchReceiverBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO_TORCH_RECEIVER.get(), pos, state);
        for (int i = 0; i < MAPPING_COUNT; i++) mapping[i] = "";
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RadioTorchReceiverBlockEntity be) {
        if (level.isClientSide) return;
        be.serverTick();
    }

    public String channel() { return channel; }
    public boolean polling() { return polling; }
    public boolean customMap() { return customMap; }
    public String mapping(int index) {
        return index >= 0 && index < MAPPING_COUNT ? mapping[index] : "";
    }
    public int lastState() { return lastState; }

    public void applyConfig(String channel, boolean polling, boolean customMap,
                            String[] mapping) {
        this.channel = trim(channel, CHANNEL_LENGTH);
        this.polling = polling;
        this.customMap = customMap;
        for (int i = 0; i < MAPPING_COUNT; i++) {
            this.mapping[i] = trim(mapping != null && i < mapping.length ? mapping[i] : "",
                MAPPING_LENGTH);
        }
        setChanged();
        syncNow();
    }

    private static String trim(String value, int length) {
        if (value == null) return "";
        return value.substring(0, Math.min(length, value.length()));
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (channel.isEmpty() && !polling) return;

        RttySystem.Channel signal = channel.isEmpty() ? null
            : RttySystem.listen(level, channel);
        boolean fresh = signal != null
            && signal.stamp() >= RttySystem.currentTick() - 1L;
        if (fresh) {
            String message = String.valueOf(signal.signal());
            if ("selfdestruct".equals(message)) {
                selfDestruct();
                return;
            }
            int next = 0;
            if (customMap) {
                for (int i = 15; i >= 0; i--) {
                    if (message.equals(mapping[i])) {
                        next = i;
                        break;
                    }
                }
            } else {
                try {
                    next = Integer.parseInt(message);
                } catch (NumberFormatException ignored) {
                    next = 0;
                }
                next = Math.max(0, Math.min(15, next));
            }
            setState(next);
        } else if (polling && lastState != 0) {
            setState(0);
        }
    }

    private void selfDestruct() {
        BlockPos pos = worldPosition;
        level.removeBlock(pos, false);
        level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
            5.0F, Level.ExplosionInteraction.TNT);
    }

    private void setState(int next) {
        if (next == lastState) return;
        lastState = next;
        BlockState state = getBlockState();
        if (state.hasProperty(RadioTorchSignalBlock.LIT)) {
            level.setBlock(worldPosition,
                state.setValue(RadioTorchSignalBlock.LIT, next > 0), 3);
        }
        level.updateNeighborsAt(worldPosition, state.getBlock());
        setChanged();
    }

    private void syncNow() {
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("rttyChannel", channel);
        tag.putBoolean("rttyPolling", polling);
        tag.putBoolean("rttyMap", customMap);
        tag.putInt("rttyLast", lastState);
        for (int i = 0; i < MAPPING_COUNT; i++) tag.putString("rttyMap" + i, mapping[i]);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        channel = tag.getString("rttyChannel");
        polling = tag.getBoolean("rttyPolling");
        customMap = tag.getBoolean("rttyMap");
        lastState = tag.getInt("rttyLast");
        for (int i = 0; i < MAPPING_COUNT; i++) mapping[i] = tag.getString("rttyMap" + i);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.radio_torch_receiver");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadioTorchReceiverMenu(id, inventory, this);
    }
}
