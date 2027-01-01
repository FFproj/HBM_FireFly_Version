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
import org.ffp.hbm1201machine.common.menu.RadioTorchControllerMenu;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityRadioTorchController}: listens on one channel and runs the received
 * {@code name!params} command on the attached {@link IRORInteractive}. Default mode is polling;
 * state-change mode only fires on a new signal. {@code selfdestruct} keeps the old easter egg.
 */
public class RadioTorchControllerBlockEntity extends BlockEntity implements MenuProvider {

    public static final int CHANNEL_LENGTH = 32;

    private String channel = "";
    private String previous = "";
    private boolean polling = true;
    private boolean receiving;
    private boolean firstTick = true;

    public RadioTorchControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO_TORCH_CONTROLLER.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RadioTorchControllerBlockEntity be) {
        if (level.isClientSide) return;
        be.serverTick();
    }

    public String channel() {
        return channel;
    }

    public boolean polling() {
        return polling;
    }

    public void applyConfig(boolean polling, String channel) {
        this.polling = polling;
        String next = channel == null ? "" : channel.substring(0,
            Math.min(CHANNEL_LENGTH, channel.length()));
        if (!next.equals(this.channel)) {
            this.channel = next;
            previous = "";
            receiving = false;
        }
        setChanged();
        syncNow();
    }

    /** Old updateEntity: execute fresh commands on the attached ROR component. */
    public void serverTick() {
        if (level == null || level.isClientSide) return;
        boolean nowReceiving = false;
        Direction facing = getBlockState().getValue(RadioTorchControllerBlock.FACING);
        BlockEntity support = level.getBlockEntity(
            worldPosition.relative(facing.getOpposite()));

        if (!channel.isEmpty() && support instanceof IRORInteractive ror) {
            RttySystem.Channel signal = RttySystem.listen(level, channel);
            if (signal != null) {
                String received = String.valueOf(signal.signal());
                if ("selfdestruct".equals(received)) {
                    selfDestruct();
                    return;
                }
                if (signal.stamp() >= RttySystem.currentTick() - 1L) {
                    nowReceiving = true;
                    boolean changed = !received.equals(previous);
                    if (polling || !receiving || changed) {
                        try {
                            ror.runRORFunction(
                                IRORInfo.PREFIX_FUNCTION
                                    + IRORInteractive.getCommand(received),
                                IRORInteractive.getParams(received));
                        } catch (RORFunctionException ignored) {
                            // Malformed commands are dropped, exactly like the old controller.
                        }
                    }
                    if (changed) {
                        previous = received;
                        setChanged();
                    }
                }
            }
        }

        if (!firstTick || nowReceiving) {
            if (receiving != nowReceiving) {
                receiving = nowReceiving;
                setChanged();
            }
        }
        firstTick = false;
    }

    private void selfDestruct() {
        BlockPos pos = worldPosition;
        level.removeBlock(pos, false);
        level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
            5.0F, Level.ExplosionInteraction.TNT);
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
        tag.putString("rttyPrev", previous);
        tag.putBoolean("rttyPolling", polling);
        tag.putBoolean("rttyReceiving", receiving);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        channel = tag.getString("rttyChannel");
        previous = tag.getString("rttyPrev");
        polling = !tag.contains("rttyPolling") || tag.getBoolean("rttyPolling");
        receiving = tag.contains("rttyReceiving")
            ? tag.getBoolean("rttyReceiving") : !previous.isEmpty();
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
        return Component.translatable("container.hbm1201machine.radio_torch_controller");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadioTorchControllerMenu(id, inventory, this);
    }
}
