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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.menu.RadioTorchCounterMenu;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityRadioTorchCounter}: counts items in the adjacent inventory that match one
 * of three filter stacks and broadcasts each total. The old pattern matcher also supported NBT
 * and ore-dictionary modes; the port matches by item, which is the default mode.
 */
public class RadioTorchCounterBlockEntity extends BlockEntity implements MenuProvider {

    public static final int CHANNEL_COUNT = 3;
    public static final int CHANNEL_LENGTH = 10;

    private final String[] channels = new String[CHANNEL_COUNT];
    private final int[] lastCount = new int[CHANNEL_COUNT];
    private final boolean[] forceUpdate = new boolean[CHANNEL_COUNT];
    private boolean polling;

    private final ItemStackHandler inventory = new ItemStackHandler(CHANNEL_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            forceUpdate[slot] = true;
            setChanged();
            syncNow();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return true;
        }
    };

    public RadioTorchCounterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO_TORCH_COUNTER.get(), pos, state);
        for (int i = 0; i < CHANNEL_COUNT; i++) {
            channels[i] = "";
            forceUpdate[i] = true;
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RadioTorchCounterBlockEntity be) {
        if (level.isClientSide) return;
        be.serverTick();
    }

    public ItemStackHandler inventory() { return inventory; }
    public boolean polling() { return polling; }
    public String channel(int index) {
        return index >= 0 && index < CHANNEL_COUNT ? channels[index] : "";
    }
    public int lastCount(int index) {
        return index >= 0 && index < CHANNEL_COUNT ? lastCount[index] : 0;
    }
    public ItemStack filter(int index) {
        return index >= 0 && index < CHANNEL_COUNT ? inventory.getStackInSlot(index)
            : ItemStack.EMPTY;
    }

    public void applyConfig(String[] channels, boolean polling) {
        this.polling = polling;
        for (int i = 0; i < CHANNEL_COUNT; i++) {
            String next = channels != null && i < channels.length && channels[i] != null
                ? channels[i] : "";
            next = next.substring(0, Math.min(CHANNEL_LENGTH, next.length()));
            if (!next.equals(this.channels[i])) {
                this.channels[i] = next;
                forceUpdate[i] = true;
            }
        }
        setChanged();
        syncNow();
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        Direction facing = getBlockState().getValue(RadioTorchBlock.FACING);
        BlockPos support = worldPosition.relative(facing.getOpposite());
        BlockEntity be = level.getBlockEntity(support);
        if (be == null) return;
        IItemHandler handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, facing)
            .orElse(null);
        if (handler == null) return;

        for (int i = 0; i < CHANNEL_COUNT; i++) {
            if (channels[i].isEmpty()) continue;
            ItemStack filter = inventory.getStackInSlot(i);
            if (filter.isEmpty()) continue;
            int count = 0;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (!stack.isEmpty() && stack.getItem() == filter.getItem()) {
                    count += stack.getCount();
                }
            }
            if (polling || forceUpdate[i] || lastCount[i] != count) {
                RttySystem.broadcast(level, channels[i], count);
                forceUpdate[i] = false;
            }
            lastCount[i] = count;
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
        tag.put("rttyFilters", inventory.serializeNBT());
        for (int i = 0; i < CHANNEL_COUNT; i++) {
            tag.putString("rttyChannel" + i, channels[i]);
            tag.putInt("rttyCount" + i, lastCount[i]);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        polling = tag.getBoolean("rttyPolling");
        if (tag.contains("rttyFilters")) inventory.deserializeNBT(tag.getCompound("rttyFilters"));
        for (int i = 0; i < CHANNEL_COUNT; i++) {
            channels[i] = tag.getString("rttyChannel" + i);
            lastCount[i] = tag.getInt("rttyCount" + i);
            forceUpdate[i] = true;
        }
        setChanged();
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
        return Component.translatable("container.hbm1201machine.radio_torch_counter");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadioTorchCounterMenu(id, inventory, this);
    }
}
