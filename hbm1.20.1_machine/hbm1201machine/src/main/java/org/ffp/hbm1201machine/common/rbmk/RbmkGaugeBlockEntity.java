package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkInstrument;
import com.fireflytech.core.api.rbmk.RbmkReactor;
import com.fireflytech.core.api.rbmk.RbmkReactorSnapshot;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.menu.RbmkGaugeMenu;
import org.jetbrains.annotations.Nullable;

/** Gauge column: caches a five-tick reactor snapshot for its compact readout. */
public class RbmkGaugeBlockEntity extends RbmkColumnBlockEntity
    implements RbmkInstrument, MenuProvider {

    public static final int UNIT_COUNT = 4;

    @Nullable
    private RbmkReactorSnapshot snapshot;
    private int updateTicks;
    private final RbmkGaugeUnit[] gauges = new RbmkGaugeUnit[UNIT_COUNT];

    public RbmkGaugeBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        for (int i = 0; i < UNIT_COUNT; i++) gauges[i] = new RbmkGaugeUnit(i);
    }

    public RbmkGaugeUnit[] gauges() {
        return gauges;
    }

    @Override
    public void update(RbmkReactorView view) {
        for (RbmkGaugeUnit gauge : gauges) gauge.update(level);
        if (++updateTicks % 5 == 0 && view instanceof RbmkReactor reactor) {
            snapshot = reactor.snapshot();
        }
    }

    public @Nullable RbmkReactorSnapshot snapshot() {
        return snapshot;
    }

    /** Applies the GUI save payload; all arrays are fixed at {@link #UNIT_COUNT}. */
    public void applyConfig(int activeMask, int pollingMask, int[] colors,
                            String[] labels, String[] channels, long[] mins, long[] maxs) {
        for (int i = 0; i < UNIT_COUNT; i++) {
            RbmkGaugeUnit gauge = gauges[i];
            gauge.setActive((activeMask & (1 << i)) != 0);
            gauge.setPolling((pollingMask & (1 << i)) != 0);
            if (colors != null && i < colors.length) gauge.setColor(colors[i]);
            if (labels != null && i < labels.length) gauge.setLabel(labels[i]);
            if (channels != null && i < channels.length) gauge.setChannel(channels[i]);
            if (mins != null && i < mins.length) gauge.setMin(mins[i]);
            if (maxs != null && i < maxs.length) gauge.setMax(maxs[i]);
        }
        setChanged();
        syncNow();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) gauges[i].save(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) gauges[i].load(tag, i);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_gauge");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkGaugeMenu(id, inventory, this);
    }
}
