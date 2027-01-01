package org.ffp.hbm1201machine.common.door;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

/** Invisible shell cell of a legacy door; remembers the master position and cell offset. */
public class LegacyDoorPartBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos masterPos;
    private BlockPos offset = BlockPos.ZERO;

    public LegacyDoorPartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LEGACY_DOOR_PART.get(), pos, state);
    }

    public void setMaster(BlockPos master, BlockPos offset) {
        this.masterPos = master.immutable();
        this.offset = offset.immutable();
        setChanged();
    }

    @Nullable
    public BlockPos getMasterPos() {
        return masterPos;
    }

    public BlockPos getOffset() {
        return offset;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (masterPos != null) {
            tag.putLong("Master", masterPos.asLong());
            tag.putLong("Offset", offset.asLong());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Master")) {
            masterPos = BlockPos.of(tag.getLong("Master"));
            offset = BlockPos.of(tag.getLong("Offset"));
        }
    }
}
