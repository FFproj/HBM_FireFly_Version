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
import org.ffp.hbm1201machine.common.menu.RbmkKeypadMenu;
import org.jetbrains.annotations.Nullable;

/** Four-key RTTY input panel; ticks independently of the reactor group. */
public class RbmkKeypadBlockEntity extends RbmkColumnBlockEntity
    implements MenuProvider {

    public static final int UNIT_COUNT = 4;
    private final RbmkKeypadUnit[] keys = new RbmkKeypadUnit[UNIT_COUNT];

    public RbmkKeypadBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        for (int i = 0; i < UNIT_COUNT; i++) keys[i] = new RbmkKeypadUnit(i);
    }

    public RbmkKeypadUnit[] keys() {
        return keys;
    }

    public void press(int index) {
        if (index >= 0 && index < UNIT_COUNT) keys[index].click(level);
        syncNow();
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RbmkKeypadBlockEntity be) {
        if (level.isClientSide) return;
        for (RbmkKeypadUnit key : be.keys) key.update(level);
        if (level.getGameTime() % 10L == 0L) be.syncNow();
    }

    public void applyConfig(int activeMask, int pollingMask, int[] colors,
                            String[] labels, String[] channels, String[] commands) {
        for (int i = 0; i < UNIT_COUNT; i++) {
            RbmkKeypadUnit key = keys[i];
            key.setActive((activeMask & (1 << i)) != 0);
            key.setPolling((pollingMask & (1 << i)) != 0);
            if (colors != null && i < colors.length) key.setColor(colors[i]);
            if (labels != null && i < labels.length) key.setLabel(labels[i]);
            if (channels != null && i < channels.length) key.setChannel(channels[i]);
            if (commands != null && i < commands.length) key.setCommand(commands[i]);
        }
        setChanged();
        syncNow();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) keys[i].save(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) keys[i].load(tag, i);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_keypad");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkKeypadMenu(id, inventory, this);
    }
}
