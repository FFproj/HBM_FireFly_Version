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
import org.ffp.hbm1201machine.common.menu.RadioTorchSenderMenu;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityRadioTorchSender}: reads the redstone/comparator value of the block it is
 * mounted on and broadcasts it (or a custom mapping string) on an RTTY channel.
 */
public class RadioTorchSenderBlockEntity extends BlockEntity implements MenuProvider {

    public static final int MAPPING_COUNT = 16;
    public static final int CHANNEL_LENGTH = 15;
    public static final int MAPPING_LENGTH = 32;

    private String channel = "";
    private boolean polling;
    private boolean customMap;
    private final String[] mapping = new String[MAPPING_COUNT];
    private int lastState;

    public RadioTorchSenderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO_TORCH_SENDER.get(), pos, state);
        for (int i = 0; i < MAPPING_COUNT; i++) mapping[i] = "";
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RadioTorchSenderBlockEntity be) {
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
        Direction facing = getBlockState().getValue(RadioTorchBlock.FACING);
        BlockPos support = worldPosition.relative(facing.getOpposite());
        int input = Math.max(level.getSignal(support, facing),
            level.getBestNeighborSignal(support));
        BlockState supportState = level.getBlockState(support);
        if (supportState.hasAnalogOutputSignal()) {
            input = supportState.getAnalogOutputSignal(level, support);
        }

        boolean shouldSend = polling;
        if (input != lastState) {
            lastState = input;
            updateLit();
            shouldSend = true;
        }
        if (shouldSend && !channel.isEmpty()) {
            String value = customMap ? mapping[Math.max(0, Math.min(15, input))]
                : Integer.toString(input);
            if (!value.isEmpty()) RttySystem.broadcast(level, channel, value);
        }
    }

    private void updateLit() {
        BlockState state = getBlockState();
        if (state.getValue(RadioTorchSignalBlock.LIT) == (lastState > 0)) return;
        level.setBlock(worldPosition, state.setValue(RadioTorchSignalBlock.LIT, lastState > 0),
            3);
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
        return Component.translatable("container.hbm1201machine.radio_torch_sender");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadioTorchSenderMenu(id, inventory, this);
    }
}
