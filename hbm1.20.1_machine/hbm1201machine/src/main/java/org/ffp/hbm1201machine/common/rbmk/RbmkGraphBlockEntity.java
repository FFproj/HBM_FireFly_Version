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
import org.ffp.hbm1201machine.common.menu.RbmkGraphMenu;
import org.jetbrains.annotations.Nullable;

/** RTTY graph panel: two channels, 30 samples each, sampled every ten world ticks. */
public class RbmkGraphBlockEntity extends RbmkColumnBlockEntity
    implements RbmkInstrument, MenuProvider {

    public static final int UNIT_COUNT = 2;
    private final RbmkGraphUnit[] graphs = new RbmkGraphUnit[UNIT_COUNT];

    public RbmkGraphBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        for (int i = 0; i < UNIT_COUNT; i++) graphs[i] = new RbmkGraphUnit(i);
    }

    public RbmkGraphUnit[] graphs() {
        return graphs;
    }

    @Override
    public void update(RbmkReactorView view) {
        for (RbmkGraphUnit graph : graphs) graph.update(level);
    }

    public void applyConfig(int activeMask, int pollingMask, String[] labels,
                            String[] channels, int minBoundMask, long[] mins,
                            int maxBoundMask, long[] maxs) {
        for (int i = 0; i < UNIT_COUNT; i++) {
            RbmkGraphUnit graph = graphs[i];
            graph.setActive((activeMask & (1 << i)) != 0);
            graph.setPolling((pollingMask & (1 << i)) != 0);
            if (labels != null && i < labels.length) graph.setLabel(labels[i]);
            if (channels != null && i < channels.length) graph.setChannel(channels[i]);
            boolean hasMin = (minBoundMask & (1 << i)) != 0 && mins != null && i < mins.length;
            boolean hasMax = (maxBoundMask & (1 << i)) != 0 && maxs != null && i < maxs.length;
            long min = hasMin ? mins[i] : 0L;
            long max = hasMax ? maxs[i] : 0L;
            if (hasMin && hasMax && max < min) {
                long swap = max;
                max = min;
                min = swap;
            }
            graph.setMin(min, hasMin);
            graph.setMax(max, hasMax);
        }
        setChanged();
        syncNow();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) graphs[i].save(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) graphs[i].load(tag, i);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_graph");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkGraphMenu(id, inventory, this);
    }
}
