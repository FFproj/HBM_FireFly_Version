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
import org.ffp.hbm1201machine.common.menu.RbmkIndicatorMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Old 6-lamp RTTY indicator panel. Each lamp follows a configurable channel/range; the block also
 * emits redstone 15 while any active lamp is on (a port-side convenience, the old panel had no
 * redstone output of its own).
 */
public class RbmkIndicatorBlockEntity extends RbmkColumnBlockEntity
    implements RbmkInstrument, MenuProvider {

    public static final int UNIT_COUNT = 6;

    private final RbmkIndicatorUnit[] indicators = new RbmkIndicatorUnit[UNIT_COUNT];
    private int power;

    public RbmkIndicatorBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        for (int i = 0; i < UNIT_COUNT; i++) indicators[i] = new RbmkIndicatorUnit(i);
    }

    public RbmkIndicatorUnit[] indicators() {
        return indicators;
    }

    public int power() {
        return power;
    }

    @Override
    public void update(RbmkReactorView view) {
        for (RbmkIndicatorUnit unit : indicators) unit.update(level);
        boolean any = false;
        for (RbmkIndicatorUnit unit : indicators) any |= unit.light();
        int next = any ? 15 : 0;
        if (next != power && level != null) {
            power = next;
            setChanged();
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    public void applyConfig(int activeMask, int pollingMask, int[] colors,
                            String[] labels, String[] channels, long[] mins, long[] maxs) {
        for (int i = 0; i < UNIT_COUNT; i++) {
            RbmkIndicatorUnit unit = indicators[i];
            unit.setActive((activeMask & (1 << i)) != 0);
            unit.setPolling((pollingMask & (1 << i)) != 0);
            if (colors != null && i < colors.length) unit.setColor(colors[i]);
            if (labels != null && i < labels.length) unit.setLabel(labels[i]);
            if (channels != null && i < channels.length) unit.setChannel(channels[i]);
            if (mins != null && i < mins.length) unit.setMin(mins[i]);
            if (maxs != null && i < maxs.length) unit.setMax(maxs[i]);
        }
        setChanged();
        syncNow();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) indicators[i].save(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) indicators[i].load(tag, i);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_indicator");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkIndicatorMenu(id, inventory, this);
    }
}
