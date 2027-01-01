package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkInstrument;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.menu.RbmkNumitronMenu;
import org.jetbrains.annotations.Nullable;

/** RTTY seven-segment display panel: two independent channels. */
public class RbmkNumitronBlockEntity extends RbmkColumnBlockEntity
    implements RbmkInstrument, MenuProvider {

    public static final int UNIT_COUNT = 2;
    private final RbmkNumitronUnit[] displays = new RbmkNumitronUnit[UNIT_COUNT];

    public RbmkNumitronBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        for (int i = 0; i < UNIT_COUNT; i++) displays[i] = new RbmkNumitronUnit(i);
    }

    public RbmkNumitronUnit[] displays() {
        return displays;
    }

    @Override
    public void update(RbmkReactorView view) {
        for (RbmkNumitronUnit unit : displays) unit.update(level);
    }

    public void applyConfig(int activeMask, int pollingMask, int shortenMask,
                            int leadingZeroMask, String[] labels, String[] channels) {
        for (int i = 0; i < UNIT_COUNT; i++) {
            RbmkNumitronUnit unit = displays[i];
            unit.setActive((activeMask & (1 << i)) != 0);
            unit.setPolling((pollingMask & (1 << i)) != 0);
            unit.setShortenNumber((shortenMask & (1 << i)) != 0);
            unit.setLeadingZeroes((leadingZeroMask & (1 << i)) != 0);
            if (labels != null && i < labels.length) unit.setLabel(labels[i]);
            if (channels != null && i < channels.length) unit.setChannel(channels[i]);
        }
        setChanged();
        syncNow();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) displays[i].save(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) displays[i].load(tag, i);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_numitron");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkNumitronMenu(id, inventory, this);
    }
}
