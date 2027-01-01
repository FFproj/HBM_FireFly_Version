package org.ffp.hbm1201nuclear.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

/** Old {@code TileEntityCargoElevator}: lifts entities as the platform extends/retracts. */
public class CargoElevatorBlockEntity extends BlockEntity {

    /** Old speed: 2 blocks per second. */
    public static final double SPEED = 0.1D;
    public static final int DEFAULT_HEIGHT = 4;

    private int height = DEFAULT_HEIGHT;
    private int targetExtension;
    private double extension;

    public CargoElevatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CARGO_ELEVATOR.get(), pos, state);
    }

    public int height() {
        return height;
    }

    public int targetExtension() {
        return targetExtension;
    }

    public double extension() {
        return extension;
    }

    public void setHeight(int height) {
        this.height = Math.max(0, Math.min(64, height));
        if (targetExtension > this.height) targetExtension = this.height;
        setChanged();
    }

    public void toggle() {
        targetExtension = targetExtension > 0 ? 0 : height;
        setChanged();
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            CargoElevatorBlockEntity be) {
        if (level.isClientSide) return;
        double previous = be.extension;
        if (be.extension < be.targetExtension) {
            be.extension = Math.min(be.targetExtension, be.extension + SPEED);
        } else if (be.extension > be.targetExtension) {
            be.extension = Math.max(be.targetExtension, be.extension - SPEED);
        }
        be.extension = Math.max(0.0D, Math.min(be.height, be.extension));
        if (be.extension != previous) {
            be.liftEntities(level, pos, be.extension - previous);
            be.setChanged();
            level.sendBlockUpdated(pos, state, state, 2);
        }
    }

    private void liftEntities(Level level, BlockPos pos, double delta) {
        double base = pos.getY() + 1.0D;
        double min = base + Math.min(extension, extension - delta) - 0.5D;
        double max = base + Math.max(extension, extension - delta) + 1.0D;
        AABB box = new AABB(
            pos.getX() + 0.05D, min, pos.getZ() + 0.05D,
            pos.getX() + 0.95D, max, pos.getZ() + 0.95D);
        for (Entity entity : level.getEntities(null, box)) {
            if (entity instanceof Player) continue;
            entity.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0D, delta, 0.0D));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("height", height);
        tag.putInt("target", targetExtension);
        tag.putDouble("extension", extension);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        height = Math.max(0, tag.getInt("height"));
        targetExtension = Math.max(0, Math.min(height, tag.getInt("target")));
        extension = Math.max(0.0D, Math.min(height, tag.getDouble("extension")));
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("height", height);
        tag.putInt("target", targetExtension);
        tag.putDouble("extension", extension);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
