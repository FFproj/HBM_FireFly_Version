package org.ffp.hbm1201machine.common.ror;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.menu.RadioTelexMenu;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityRadioTelex}: a five-line RTTY terminal that sends one character per tick
 * and receives characters into an RX buffer. Control characters keep the old meanings.
 */
public class RadioTelexBlockEntity extends BlockEntity implements MenuProvider {

    public static final int LINE_COUNT = 5;
    public static final int LINE_WIDTH = 33;
    public static final int CHANNEL_LENGTH = 10;

    public static final char EOL = '\n';
    public static final char EOT = '\u0004';
    public static final char BELL = '\u0007';
    public static final char PRINT = '\u000c';
    public static final char PAUSE = '\u0016';
    public static final char CLEAR = '\u007f';

    private String txChannel = "";
    private String rxChannel = "";
    private final String[] txBuffer = new String[LINE_COUNT];
    private final String[] rxBuffer = new String[LINE_COUNT];
    private int sendingLine;
    private int sendingIndex;
    private boolean sending;
    private int sendingWait;
    private int writingLine;
    private boolean printAfterRx;
    private boolean deleteOnReceive = true;
    private char sendingChar = ' ';

    public RadioTelexBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO_TELEX.get(), pos, state);
        for (int i = 0; i < LINE_COUNT; i++) {
            txBuffer[i] = "";
            rxBuffer[i] = "";
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RadioTelexBlockEntity be) {
        if (level.isClientSide) return;
        be.serverTick();
    }

    public String txChannel() { return txChannel; }
    public String rxChannel() { return rxChannel; }
    public String txLine(int index) {
        return index >= 0 && index < LINE_COUNT ? txBuffer[index] : "";
    }
    public String rxLine(int index) {
        return index >= 0 && index < LINE_COUNT ? rxBuffer[index] : "";
    }
    public char sendingChar() { return sendingChar; }
    public boolean sending() { return sending; }

    public void applyConfig(String txChannel, String rxChannel, String[] txBuffer) {
        this.txChannel = trim(txChannel, CHANNEL_LENGTH);
        this.rxChannel = trim(rxChannel, CHANNEL_LENGTH);
        for (int i = 0; i < LINE_COUNT; i++) {
            String value = txBuffer != null && i < txBuffer.length && txBuffer[i] != null
                ? txBuffer[i] : "";
            this.txBuffer[i] = value.substring(0, Math.min(LINE_WIDTH, value.length()));
        }
        setChanged();
        syncNow();
    }

    private static String trim(String value, int length) {
        if (value == null) return "";
        return value.substring(0, Math.min(length, value.length()));
    }

    public void command(String command) {
        if (command == null) return;
        switch (command) {
            case "snd" -> {
                if (!sending) {
                    sending = true;
                    sendingLine = 0;
                    sendingIndex = 0;
                }
            }
            case "rxprt" -> print();
            case "rxcls" -> {
                for (int i = 0; i < LINE_COUNT; i++) rxBuffer[i] = "";
                writingLine = 0;
                setChanged();
            }
            default -> {
                // "sve" and unknown commands only persist the fields that arrived with them.
            }
        }
        setChanged();
        syncNow();
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        sendingChar = ' ';

        if (sending && txChannel.isEmpty()) sending = false;
        if (sending) {
            if (sendingWait > 0) {
                sendingWait--;
            } else {
                String line = txBuffer[sendingLine];
                if (sendingIndex < line.length()) {
                    char character = line.charAt(sendingIndex++);
                    if (character == PAUSE) {
                        sendingWait = 20;
                    } else {
                        RttySystem.broadcast(level, txChannel, character);
                        sendingChar = character;
                    }
                } else if (sendingLine >= LINE_COUNT - 1) {
                    sending = false;
                    RttySystem.broadcast(level, txChannel, EOT);
                    sendingLine = 0;
                    sendingIndex = 0;
                } else {
                    RttySystem.broadcast(level, txChannel, EOL);
                    sendingLine++;
                    sendingIndex = 0;
                }
            }
            setChanged();
        }

        if (rxChannel.isEmpty()) return;
        RttySystem.Channel signal = RttySystem.listen(level, rxChannel);
        if (signal == null || !(signal.signal() instanceof Character)
            || signal.stamp() < RttySystem.currentTick() - 2L) return;

        char character = (Character) signal.signal();
        if (deleteOnReceive) {
            deleteOnReceive = false;
            for (int i = 0; i < LINE_COUNT; i++) rxBuffer[i] = "";
            writingLine = 0;
        }
        if (character == EOT) {
            if (printAfterRx) {
                printAfterRx = false;
                print();
            }
            deleteOnReceive = true;
        } else if (character == EOL) {
            if (writingLine < LINE_COUNT - 1) writingLine++;
        } else if (character == BELL) {
            level.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.BLOCKS, 2.0F, 0.5F);
        } else if (character == PRINT) {
            printAfterRx = true;
        } else if (character == CLEAR) {
            for (int i = 0; i < LINE_COUNT; i++) rxBuffer[i] = "";
            writingLine = 0;
        } else {
            rxBuffer[writingLine] += character;
        }
        setChanged();
        syncNow();
    }

    public void print() {
        if (level == null) return;
        ItemStack paper = new ItemStack(Items.PAPER);
        paper.setHoverName(Component.literal("Message"));
        ListTag lore = new ListTag();
        for (String line : rxBuffer) {
            if (line.isEmpty()) continue;
            lore.add(StringTag.valueOf(Component.Serializer.toJson(
                Component.literal(line))));
        }
        if (!lore.isEmpty()) {
            paper.getOrCreateTagElement("display").put("Lore", lore);
        }
        ItemEntity entity = new ItemEntity(level, worldPosition.getX() + 0.5D,
            worldPosition.getY() + 1.1D, worldPosition.getZ() + 0.5D, paper);
        level.addFreshEntity(entity);
    }

    private void syncNow() {
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("rttyTxChannel", txChannel);
        tag.putString("rttyRxChannel", rxChannel);
        for (int i = 0; i < LINE_COUNT; i++) {
            tag.putString("rttyTx" + i, txBuffer[i]);
            tag.putString("rttyRx" + i, rxBuffer[i]);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        txChannel = tag.getString("rttyTxChannel");
        rxChannel = tag.getString("rttyRxChannel");
        for (int i = 0; i < LINE_COUNT; i++) {
            txBuffer[i] = tag.getString("rttyTx" + i);
            rxBuffer[i] = tag.getString("rttyRx" + i);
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
        return Component.translatable("container.hbm1201machine.radio_telex");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadioTelexMenu(id, inventory, this);
    }
}
