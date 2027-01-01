package org.ffp.hbm1201machine.common.reactor.albion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/**
 * Old {@code TileEntityPABeamline}: a straight segment. It only accepts the particle from its
 * input face and passes it out the opposite one, adding three units of beamline length. The
 * window toggle is synced with the pass flash so the glass lights up along the beam.
 */
public class PaBeamlineBlockEntity extends BlockEntity implements PaMachine {

    public boolean window;
    public boolean didPass;
    public float light;
    public float prevLight;

    public PaBeamlineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PA_BEAMLINE.get(), pos, state);
    }

    public void clientTick() {
        this.prevLight = this.light;
        if (this.light > 0.0F) this.light -= 0.25F;
        if (this.light > this.prevLight) this.prevLight = this.light;
    }

    @Override
    public boolean canParticleEnter(PaParticle particle, Direction dir, BlockPos pos) {
        return dir == beamDir();
    }

    @Override
    public void onEnter(PaParticle particle, Direction dir) {
        particle.addDistance(3);
        this.didPass = true;
        this.light = 2.0F;
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    public BlockPos getExitPos(PaParticle particle) {
        return worldPosition.relative(particle.dir);
    }

    public Direction beamDir() {
        return getBlockState().getValue(PaBlock.FACING);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("paWindow", window);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        window = tag.getBoolean("paWindow");
        if (tag.getBoolean("paDidPass")) light = 2.0F;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("paWindow", window);
        tag.putBoolean("paDidPass", didPass);
        didPass = false;
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
