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
import org.ffp.hbm1201machine.common.menu.RbmkLeverMenu;
import org.jetbrains.annotations.Nullable;

/** Two-lever RTTY input panel; ticks independently of the reactor group. */
public class RbmkLeverBlockEntity extends RbmkColumnBlockEntity
    implements MenuProvider {

    public static final int UNIT_COUNT = 2;
    private final RbmkLeverUnit[] levers = new RbmkLeverUnit[UNIT_COUNT];

    public RbmkLeverBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        for (int i = 0; i < UNIT_COUNT; i++) levers[i] = new RbmkLeverUnit(i);
    }

    public RbmkLeverUnit[] levers() {
        return levers;
    }

    public void flip(int index) {
        if (index >= 0 && index < UNIT_COUNT) levers[index].click(level, worldPosition);
        syncNow();
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RbmkLeverBlockEntity be) {
        if (level.isClientSide) return;
        for (RbmkLeverUnit lever : be.levers) lever.update(level, pos);
        if (level.getGameTime() % 10L == 0L) be.syncNow();
    }

    public void applyConfig(int activeMask, int pollingMask, String[] labels,
                            String[] channels, String[] commandsOn, String[] commandsOff) {
        for (int i = 0; i < UNIT_COUNT; i++) {
            RbmkLeverUnit lever = levers[i];
            lever.setActive((activeMask & (1 << i)) != 0);
            lever.setPolling((pollingMask & (1 << i)) != 0);
            if (labels != null && i < labels.length) lever.setLabel(labels[i]);
            if (channels != null && i < channels.length) lever.setChannel(channels[i]);
            if (commandsOn != null && i < commandsOn.length) lever.setCommandOn(commandsOn[i]);
            if (commandsOff != null && i < commandsOff.length) lever.setCommandOff(commandsOff[i]);
        }
        setChanged();
        syncNow();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) levers[i].save(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) levers[i].load(tag, i);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_lever");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkLeverMenu(id, inventory, this);
    }
}
