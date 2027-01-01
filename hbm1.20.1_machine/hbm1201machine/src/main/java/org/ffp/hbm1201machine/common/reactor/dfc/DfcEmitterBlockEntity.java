package org.ffp.hbm1201machine.common.reactor.dfc;

import com.fireflytech.core.api.energy.SimpleEnergyStorage;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.menu.DfcEmitterMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityCoreEmitter}: configurable 1-100 W (default 100 here), on/off toggle,
 * 20 mB cryogel and {@code 1e9 x watts / 2000} FE per tick; emits {@code watts x 100 x 95%} joules.
 */
public class DfcEmitterBlockEntity extends BlockEntity implements MenuProvider {

    public static final long MAX_POWER = 1_000_000_000L;
    public static final int RANGE = 50;
    public static final int CRYOGEL_USE = 20;
    public static final int MIN_WATTS = 1;
    public static final int MAX_WATTS = 100;

    private final SimpleEnergyStorage energy = new SimpleEnergyStorage((int) MAX_POWER,
        (int) MAX_POWER, 0);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energy);
    private final HbmFluidTank cryogel = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("cryogel", "hbm1201resource"),
        64_000, 2, HbmFluidTank.Mode.INPUT);
    private final LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> cryogel);

    private int watts = 100;
    private boolean isOn = true;
    private int beam;

    public DfcEmitterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DFC_EMITTER.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        beam = 0;
        if (watts < MIN_WATTS) watts = MIN_WATTS;
        if (watts > MAX_WATTS) watts = MAX_WATTS;
        if (!isOn) {
            sync();
            if (level.getGameTime() % 20L == 0L) setChanged();
            return;
        }
        long demand = MAX_POWER * watts / 2_000L;
        if (energy.getEnergyStoredLong() < demand) {
            sync();
            return;
        }
        if (cryogel.getAmount() < CRYOGEL_USE) {
            // Old emitter: running dry turns the machine into flowing lava.
            level.setBlockAndUpdate(worldPosition, Blocks.LAVA.defaultBlockState());
            return;
        }
        energy.consumeEnergyInternal(demand);
        cryogel.setAmount(cryogel.getAmount() - CRYOGEL_USE);
        // Old TileEntityCoreEmitter: 5% beam loss, then the core returns amplified joules and the
        // beam keeps travelling; a receiver absorbs the rest.
        long out = (long) watts * 100L * 95L / 100L;
        Direction facing = DfcEmitterBlock.facing(getBlockState());
        for (int i = 1; i <= RANGE; i++) {
            BlockPos pos = worldPosition.relative(facing, i);
            if (!level.isLoaded(pos)) break;
            beam = i;
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof DfcCoreBlockEntity core) {
                out = core.receiveLaser(out, facing);
                if (out <= 0L) break;
                continue;
            }
            if (be instanceof DfcLaserTarget target) {
                target.receiveLaser(out, facing);
                break;
            }
            if (!state.getFluidState().isEmpty()) {
                level.removeBlock(pos, false);
                break;
            }
            if (state.getBlock().getExplosionResistance() < 6000.0F
                && level.random.nextInt(20) == 0) {
                level.destroyBlock(pos, false);
            }
            break;
        }
        damageBeamEntities(facing, beam);
        sync();
        if (level.getGameTime() % 20L == 0L) setChanged();
    }

    private void sync() {
        if (level != null && !level.isClientSide && level.getGameTime() % 10L == 0L) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public int beam() {
        return beam;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game
        .ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    private void damageBeamEntities(Direction facing, int beam) {
        if (beam <= 0) return;
        double x = worldPosition.getX() + 0.5D;
        double y = worldPosition.getY() + 0.5D;
        double z = worldPosition.getZ() + 0.5D;
        double ex = x + facing.getStepX() * beam;
        double ey = y + facing.getStepY() * beam;
        double ez = z + facing.getStepZ() * beam;
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(
            Math.min(x, ex) - 0.3D, Math.min(y, ey) - 0.3D, Math.min(z, ez) - 0.3D,
            Math.max(x, ex) + 0.3D, Math.max(y, ey) + 0.3D, Math.max(z, ez) + 0.3D);
        for (net.minecraft.world.entity.Entity entity
            : level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, box)) {
            entity.hurt(level.damageSources().onFire(), 50.0F);
            entity.setSecondsOnFire(10);
        }
    }

    public long energyStored() {
        return energy.getEnergyStoredLong();
    }

    public HbmFluidTank cryogelTank() {
        return cryogel;
    }

    public int watts() {
        return watts;
    }

    public boolean isOn() {
        return isOn;
    }

    public void toggleOn() {
        isOn = !isOn;
        setChanged();
    }

    public void setWatts(int value) {
        watts = Math.max(MIN_WATTS, Math.min(MAX_WATTS, value));
        setChanged();
    }

    /** GUI cycle: +10 wraps 100 -> 10, -10 wraps 10 -> 100. */
    public void cycleWatts(int direction) {
        int next = watts + direction * 10;
        if (next > MAX_WATTS) next = 10;
        if (next < 10) next = MAX_WATTS;
        watts = next;
        setChanged();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) return energyCapability.cast();
        if (capability == ForgeCapabilities.FLUID_HANDLER) return fluidCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
        fluidCapability.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("dfcEmitterPower", energy.getEnergyStoredLong());
        tag.putInt("dfcEmitterWatts", watts);
        tag.putBoolean("dfcEmitterOn", isOn);
        tag.putInt("dfcEmitterBeam", beam);
        cryogel.writeTo(tag, "dfcEmitterCryogel");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energy.addEnergyInternal(tag.getLong("dfcEmitterPower"));
        watts = tag.contains("dfcEmitterWatts") ? tag.getInt("dfcEmitterWatts") : 100;
        isOn = !tag.contains("dfcEmitterOn") || tag.getBoolean("dfcEmitterOn");
        beam = tag.getInt("dfcEmitterBeam");
        cryogel.readFrom(tag, "dfcEmitterCryogel");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.dfc_emitter");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DfcEmitterMenu(id, inventory, this);
    }
}
