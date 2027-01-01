package org.ffp.hbm1201nuclear.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201nuclear.common.entity.FireworksRocketEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

/**
 * Old {@code TileEntityFireworks}: the charge counter, colour and message of the launch pad.
 *
 * <p>While powered, one letter is launched every 30 ticks (with a 100-tick pause at the end of the
 * message) until the charges run out; the letters are laid out in a 3×3 grid offset, exactly like
 * the old tile.</p>
 */
public class FireworksBlockEntity extends BlockEntity {

    public static final String DEFAULT_MESSAGE = "NUCLEAR TECH";

    public int color = 0xFF0000;
    public String message = DEFAULT_MESSAGE;
    public int charges;

    private int index;
    private int delay;

    public FireworksBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FIREWORKS.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            FireworksBlockEntity be) {
        if (level.isClientSide) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered && be.charges > 0 && !be.message.isEmpty()) {
            if (be.delay > 0) be.delay--;
            if (be.delay <= 0) {
                be.delay = 30;
                int character = be.message.charAt(be.index);
                int mod = be.index % 9;
                double offX = (mod / 3 - 1) * 0.3125D;
                double offZ = (mod % 3 - 1) * 0.3125D;
                if (level instanceof ServerLevel server) {
                    FireworksRocketEntity.spawn(server,
                        pos.getX() + 0.5D + offX, pos.getY() + 1.5D, pos.getZ() + 0.5D + offZ,
                        be.color, character);
                }
                level.playSound(null, pos.getX() + 0.5D, pos.getY() + 1.125D,
                    pos.getZ() + 0.5D, SoundEvents.FIREWORK_ROCKET_LAUNCH,
                    SoundSource.BLOCKS, 3.0F, 1.0F);
                be.charges--;
                be.setChanged();
                be.index++;
                if (be.index >= be.message.length()) {
                    be.index = 0;
                    be.delay = 100;
                }
            }
        } else {
            be.delay = 0;
            be.index = 0;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("charges", charges);
        tag.putInt("color", color);
        tag.putString("message", message);
        tag.putInt("index", index);
        tag.putInt("delay", delay);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        charges = tag.getInt("charges");
        color = tag.getInt("color");
        if (tag.contains("message")) message = tag.getString("message");
        index = tag.getInt("index");
        delay = tag.getInt("delay");
    }
}
