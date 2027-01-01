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
import org.ffp.hbm1201machine.common.menu.RadioTorchLogicMenu;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityRadioTorchLogic}: compares an RTTY signal against 16 mapping entries with
 * numeric or string operators and emits the matching index as redstone (0–15).
 */
public class RadioTorchLogicBlockEntity extends BlockEntity implements MenuProvider {

    public static final int ROW_COUNT = 16;
    public static final int CHANNEL_LENGTH = 15;
    public static final int MAPPING_LENGTH = 15;

    private String channel = "";
    private boolean polling;
    private boolean descending;
    private final String[] mapping = new String[ROW_COUNT];
    private final int[] conditions = new int[ROW_COUNT];
    private int lastState;

    public RadioTorchLogicBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO_TORCH_LOGIC.get(), pos, state);
        for (int i = 0; i < ROW_COUNT; i++) mapping[i] = "";
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RadioTorchLogicBlockEntity be) {
        if (level.isClientSide) return;
        be.serverTick();
    }

    public String channel() { return channel; }
    public boolean polling() { return polling; }
    public boolean descending() { return descending; }
    public String mapping(int index) {
        return index >= 0 && index < ROW_COUNT ? mapping[index] : "";
    }
    public int condition(int index) {
        return index >= 0 && index < ROW_COUNT ? conditions[index] : 0;
    }
    public int lastState() { return lastState; }

    public void applyConfig(String channel, boolean polling, boolean descending,
                            String[] mapping, int[] conditions) {
        this.channel = trim(channel, CHANNEL_LENGTH);
        this.polling = polling;
        this.descending = descending;
        for (int i = 0; i < ROW_COUNT; i++) {
            this.mapping[i] = trim(mapping != null && i < mapping.length ? mapping[i] : "",
                MAPPING_LENGTH);
            int condition = conditions != null && i < conditions.length ? conditions[i] : 0;
            this.conditions[i] = Math.max(0, Math.min(9, condition));
        }
        setChanged();
        syncNow();
    }

    private static String trim(String value, int length) {
        if (value == null) return "";
        return value.substring(0, Math.min(length, value.length()));
    }

    public void serverTick() {
        if (level == null || level.isClientSide || channel.isEmpty()) return;
        RttySystem.Channel signal = RttySystem.listen(level, channel);
        boolean fresh = signal != null
            && signal.stamp() >= RttySystem.currentTick() - 1L;
        if (fresh) {
            evaluate(String.valueOf(signal.signal()));
        } else if (polling) {
            // Polling treats a missing/stale signal as "0" and still evaluates the table,
            // matching the old torch's inequality-friendly behaviour.
            evaluate("0");
        }
    }

    private void evaluate(String message) {
        int next = 0;
        if (descending) {
            for (int i = ROW_COUNT - 1; i >= 0; i--) {
                if (!mapping[i].isEmpty() && parseSignal(message, i)) {
                    next = i;
                    break;
                }
            }
        } else {
            for (int i = 0; i < ROW_COUNT; i++) {
                if (!mapping[i].isEmpty() && parseSignal(message, i)) {
                    next = i;
                    break;
                }
            }
        }
        setState(next);
    }

    /** Old {@code parseSignal}: 0–5 numeric operators, 6–9 string operators. */
    public boolean parseSignal(String signal, int index) {
        int condition = Math.max(0, Math.min(9, conditions[index]));
        if (condition <= 5) {
            long value;
            long map;
            try {
                value = Long.parseLong(signal);
                map = Long.parseLong(mapping[index]);
            } catch (NumberFormatException ex) {
                return false;
            }
            return switch (condition) {
                case 1 -> value <= map;
                case 2 -> value >= map;
                case 3 -> value > map;
                case 4 -> value == map;
                case 5 -> value != map;
                default -> value < map;
            };
        }
        return switch (condition) {
            case 7 -> !signal.equals(mapping[index]);
            case 8 -> signal.contains(mapping[index]);
            case 9 -> !signal.contains(mapping[index]);
            default -> signal.equals(mapping[index]);
        };
    }

    public static String conditionName(int condition) {
        return switch (condition) {
            case 0 -> "<";
            case 1 -> "<=";
            case 2 -> ">=";
            case 3 -> ">";
            case 4 -> "==";
            case 5 -> "!=";
            case 6 -> "equals";
            case 7 -> "!equals";
            case 8 -> "contains";
            case 9 -> "!contains";
            default -> "?";
        };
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
        tag.putBoolean("rttyDescending", descending);
        tag.putInt("rttyLast", lastState);
        for (int i = 0; i < ROW_COUNT; i++) {
            tag.putString("rttyMap" + i, mapping[i]);
            tag.putInt("rttyCond" + i, conditions[i]);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        channel = tag.getString("rttyChannel");
        polling = tag.getBoolean("rttyPolling");
        descending = tag.getBoolean("rttyDescending");
        lastState = tag.getInt("rttyLast");
        for (int i = 0; i < ROW_COUNT; i++) {
            mapping[i] = tag.getString("rttyMap" + i);
            conditions[i] = Math.max(0, Math.min(9, tag.getInt("rttyCond" + i)));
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
        return Component.translatable("container.hbm1201machine.radio_torch_logic");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadioTorchLogicMenu(id, inventory, this);
    }
}
