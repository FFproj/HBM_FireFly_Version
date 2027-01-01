package org.ffp.hbm1201machine.common.ror;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import org.ffp.hbm1201machine.common.menu.RadioTorchReaderMenu;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Old {@code TileEntityRadioTorchReader}: reads up to eight named values from the block it is
 * attached to and broadcasts each one to an RTTY channel. Values are sent on change, or every
 * tick when polling is enabled. {@code forceUpdate} makes a freshly edited row publish once even
 * when the value has not changed yet.
 */
public class RadioTorchReaderBlockEntity extends BlockEntity implements MenuProvider {

    public static final int CHANNEL_COUNT = 8;
    public static final int CHANNEL_LENGTH = 32;
    public static final int NAME_LENGTH = 25;

    private final String[] channels = new String[CHANNEL_COUNT];
    private final String[] names = new String[CHANNEL_COUNT];
    private final String[] previous = new String[CHANNEL_COUNT];
    private final boolean[] forceUpdate = new boolean[CHANNEL_COUNT];
    private boolean polling;

    public RadioTorchReaderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO_TORCH_READER.get(), pos, state);
        for (int i = 0; i < CHANNEL_COUNT; i++) {
            channels[i] = "";
            names[i] = "";
            previous[i] = "";
            forceUpdate[i] = true;
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RadioTorchReaderBlockEntity be) {
        if (level.isClientSide) return;
        be.serverTick();
    }

    public boolean polling() {
        return polling;
    }

    public String channel(int index) {
        return index >= 0 && index < CHANNEL_COUNT ? channels[index] : "";
    }

    public String name(int index) {
        return index >= 0 && index < CHANNEL_COUNT ? names[index] : "";
    }

    public void applyConfig(boolean polling, String[] channels, String[] names) {
        this.polling = polling;
        for (int i = 0; i < CHANNEL_COUNT; i++) {
            setChannel(i, channels != null && i < channels.length ? channels[i] : "");
            setName(i, names != null && i < names.length ? names[i] : "");
        }
        setChanged();
        syncNow();
    }

    private void setChannel(int index, String value) {
        String next = trim(value, CHANNEL_LENGTH);
        if (next.equals(channels[index])) return;
        channels[index] = next;
        forceUpdate[index] = true;
    }

    private void setName(int index, String value) {
        String next = trim(value, NAME_LENGTH);
        if (next.equals(names[index])) return;
        names[index] = next;
        forceUpdate[index] = true;
    }

    private static String trim(String value, int length) {
        if (value == null) return "";
        return value.substring(0, Math.min(length, value.length()));
    }

    /** Old updateEntity: read the attached provider and publish changed values. */
    public void serverTick() {
        if (level == null || level.isClientSide) return;
        Direction facing = getBlockState().getValue(RadioTorchReaderBlock.FACING);
        BlockEntity support = level.getBlockEntity(
            worldPosition.relative(facing.getOpposite()));
        if (!(support instanceof IRORValueProvider provider)) return;

        for (int i = 0; i < CHANNEL_COUNT; i++) {
            String channel = channels[i];
            String name = names[i];
            if (channel.isEmpty() || name.isEmpty()) continue;
            String value = provider.provideRORValue(
                IRORInfo.PREFIX_VALUE + name.toLowerCase(Locale.US));
            if (value == null) continue;
            if (polling || forceUpdate[i] || !value.equals(previous[i])) {
                RttySystem.broadcast(level, channel, value);
                previous[i] = value;
                forceUpdate[i] = false;
            }
        }
    }

    private void syncNow() {
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("rttyPolling", polling);
        for (int i = 0; i < CHANNEL_COUNT; i++) {
            tag.putString("rttyChannel" + i, channels[i]);
            tag.putString("rttyName" + i, names[i]);
            tag.putString("rttyPrev" + i, previous[i]);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        polling = tag.getBoolean("rttyPolling");
        for (int i = 0; i < CHANNEL_COUNT; i++) {
            channels[i] = tag.getString("rttyChannel" + i);
            names[i] = tag.getString("rttyName" + i);
            previous[i] = tag.getString("rttyPrev" + i);
        }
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
        return Component.translatable("container.hbm1201machine.radio_torch_reader");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadioTorchReaderMenu(id, inventory, this);
    }
}
