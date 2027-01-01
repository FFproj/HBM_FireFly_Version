package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.menu.RbmkTerminalMenu;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.ffp.hbm1201machine.common.ror.IRORInfo;
import org.ffp.hbm1201machine.common.ror.IRORInteractive;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityRBMKTerminal}: a 17-line RTTY command terminal. Commands:
 * {@code chan <ch>}, {@code send <cmd>}, {@code start <cmd>}, {@code stop}, {@code clear},
 * plus the old {@code horse} easter egg and {@code selfdestruct}.
 */
public class RbmkTerminalBlockEntity extends RbmkColumnBlockEntity
    implements MenuProvider, IRORInteractive {

    public static final int HISTORY_LINES = 17;
    private final String[] history = new String[HISTORY_LINES];
    private String channel = "";
    private String repeatCommand = "";

    public RbmkTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        java.util.Arrays.fill(history, "");
    }

    public String[] history() {
        return history;
    }

    public String channel() {
        return channel;
    }

    public String repeatCommand() {
        return repeatCommand;
    }

    public void push(String message) {
        for (int i = HISTORY_LINES - 2; i > 0; i--) history[i] = history[i - 1];
        history[0] = message == null ? "" : message;
        setChanged();
        syncNow();
    }

    public void eval(Level level, String raw) {
        if (level == null || level.isClientSide) return;
        String cmd = raw == null ? "" : raw.trim();
        if (cmd.isEmpty()) return;
        push(cmd);
        if (cmd.startsWith("chan ")) {
            channel = cmd.substring(5).trim();
            push("Set channel to " + (channel.isEmpty() ? "<none>" : channel));
            return;
        }
        if (cmd.equals("chan")) {
            channel = "";
            push("Set channel to <none>");
            return;
        }
        if (cmd.startsWith("start ")) {
            repeatCommand = cmd.substring(6).trim();
            push("Repeating signal on " + (channel.isEmpty() ? "<none>" : channel));
            return;
        }
        if (cmd.equals("stop")) {
            repeatCommand = "";
            push("Stopping repeat signal");
            return;
        }
        if (cmd.startsWith("send ")) {
            if (channel.isEmpty()) {
                push("Cannot send - no channel set");
                return;
            }
            RttySystem.broadcast(level, channel, cmd.substring(5));
            push("Sent signal on " + channel);
            return;
        }
        if (cmd.equals("clear")) {
            java.util.Arrays.fill(history, "");
            setChanged();
            syncNow();
            return;
        }
        if (cmd.equals("horse")) {
            push("Horse.");
            return;
        }
        if (cmd.equals("selfdestruct")) {
            push("Goodbye.");
            level.explode(null, worldPosition.getX() + 0.5D,
                worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D,
                5.0F, Level.ExplosionInteraction.TNT);
            level.removeBlock(worldPosition, false);
            return;
        }
        push("Unrecognized command!");
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RbmkTerminalBlockEntity be) {
        if (level.isClientSide) return;
        if (!be.channel.isEmpty() && !be.repeatCommand.isEmpty()) {
            RttySystem.broadcast(level, be.channel, be.repeatCommand);
        }
        if (level.getGameTime() % 20L == 0L) be.syncNow();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("rbmkTerminalChannel", channel);
        tag.putString("rbmkTerminalRepeat", repeatCommand);
        for (int i = 0; i < HISTORY_LINES; i++) {
            tag.putString("rbmkTerminalHistory" + i, history[i] == null ? "" : history[i]);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        channel = tag.getString("rbmkTerminalChannel");
        repeatCommand = tag.getString("rbmkTerminalRepeat");
        for (int i = 0; i < HISTORY_LINES; i++) {
            history[i] = tag.getString("rbmkTerminalHistory" + i);
        }
    }

    // --- ROR functions (old TileEntityRBMKTerminal) -------------------------------------------

    @Override
    public String[] getFunctionInfo() {
        return new String[] {
            IRORInfo.PREFIX_FUNCTION + "clear",
            IRORInfo.PREFIX_FUNCTION + "write" + IRORInteractive.NAME_SEPARATOR + "text",
            IRORInfo.PREFIX_FUNCTION + "set<line#>" + IRORInteractive.NAME_SEPARATOR + "text",
            IRORInfo.PREFIX_FUNCTION + "submit" + IRORInteractive.NAME_SEPARATOR + "command"
        };
    }

    @Override
    public @Nullable String runRORFunction(String name, String[] params) {
        if ((IRORInfo.PREFIX_FUNCTION + "clear").equals(name)) {
            java.util.Arrays.fill(history, "");
            setChanged();
            syncNow();
            return null;
        }
        String text = String.join(" ", params);
        if ((IRORInfo.PREFIX_FUNCTION + "write").equals(name)) {
            push(text);
            return null;
        }
        if (name.startsWith(IRORInfo.PREFIX_FUNCTION + "set")) {
            int line = IRORInteractive.parseInt(
                name.substring(IRORInfo.PREFIX_FUNCTION.length() + 3), 1, HISTORY_LINES) - 1;
            history[line] = text;
            setChanged();
            syncNow();
            return null;
        }
        if ((IRORInfo.PREFIX_FUNCTION + "submit").equals(name)) {
            eval(level, text);
            return null;
        }
        return null;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_terminal");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkTerminalMenu(id, inventory, this);
    }
}
