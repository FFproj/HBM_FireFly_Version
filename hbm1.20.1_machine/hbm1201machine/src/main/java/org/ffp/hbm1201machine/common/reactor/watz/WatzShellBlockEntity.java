package org.ffp.hbm1201machine.common.reactor.watz;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

/** Tracks the master of one Watz shell cell so breaking the shell can dismantle the plant. */
public class WatzShellBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos corePos;

    public WatzShellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WATZ_SHELL.get(), pos, state);
    }

    public void setCore(BlockPos core) {
        corePos = core;
        setChanged();
    }

    @Nullable
    public WatzBlockEntity controller() {
        if (level == null || corePos == null) return null;
        if (!(level.getBlockEntity(corePos) instanceof WatzBlockEntity watz)) return null;
        return watz;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (corePos != null) tag.putLong("watzCore", corePos.asLong());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("watzCore")) corePos = BlockPos.of(tag.getLong("watzCore"));
    }
}
