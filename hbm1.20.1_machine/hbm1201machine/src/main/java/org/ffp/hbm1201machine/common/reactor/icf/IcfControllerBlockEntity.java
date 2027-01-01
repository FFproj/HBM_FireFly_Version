package org.ffp.hbm1201machine.common.reactor.icf;

import com.fireflytech.core.api.energy.EnergyStorage64;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Old {@code TileEntityICFController}: the laser array behind the controller is flood-filled and
 * counted. Only the contiguous cell chain from the controller acts as cells; emitters must touch
 * a cell, capacitors an emitter and turbochargers a capacitor. Max power is
 * {@code sqrt(caps) x 2.5M + sqrt(min(turbos, caps)) x 5M}, capped at the old full-array 240M.
 */
public class IcfControllerBlockEntity extends BlockEntity {

    public static final long MAX_POWER = 240_000_000L;
    public static final int RANGE = 49;
    public static final int MAX_ARRAY = 1024;

    private final EnergyStorage64 energy = new EnergyStorage64(MAX_POWER, MAX_POWER, 0L);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energy);
    private int laserLength;
    private long fired;

    private int cellCount;
    private int emitterCount;
    private int capacitorCount;
    private int turbochargerCount;
    private long maxPower;
    private boolean assembled;
    private boolean validated;
    private boolean converted;
    private final List<BlockPos> proxies = new ArrayList<>();

    public IcfControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICF_CONTROLLER.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (assembled && !converted && (!validated || level.getGameTime() % 100L == 0L)) {
            assemble();
        }

        laserLength = 0;
        fired = 0L;
        long shot = Math.min(energy.getEnergyStoredLong(), maxPower);
        if (!assembled || shot <= 0L) {
            sync();
            if (level.getGameTime() % 20L == 0L) setChanged();
            return;
        }
        Direction facing = IcfControllerBlock.facing(getBlockState());
        for (int i = 1; i <= RANGE; i++) {
            BlockPos pos = worldPosition.relative(facing, i);
            if (!level.isLoaded(pos)) break;
            laserLength = i;
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            if (level.getBlockEntity(pos) instanceof IcfBlockEntity icf) {
                icf.addLaser(shot);
                break;
            }
            if (state.getBlock().getExplosionResistance() < 6000.0F) {
                level.destroyBlock(pos, false);
            }
            break;
        }
        damageBeamEntities(facing, laserLength);
        fired = shot;
        energy.consumeEnergyInternal(shot);
        sync();
        if (level.getGameTime() % 20L == 0L) setChanged();
    }

    private void sync() {
        if (level != null && !level.isClientSide && level.getGameTime() % 10L == 0L) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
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

    /** Flood-fills and recounts the laser array. Returns true when a contiguous cell exists. */
    public boolean assemble() {
        if (level == null || level.isClientSide) return false;
        if (assembled && converted) return true;
        Direction back = IcfControllerBlock.facing(getBlockState()).getOpposite();
        BlockPos start = worldPosition.relative(back);
        if (!isCore(start)) {
            clearArray();
            return false;
        }
        Set<BlockPos> cells = new HashSet<>();
        Set<BlockPos> emitters = new HashSet<>();
        Set<BlockPos> capacitors = new HashSet<>();
        Set<BlockPos> turbos = new HashSet<>();
        Set<BlockPos> components = new HashSet<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty() && visited.size() < MAX_ARRAY) {
            BlockPos pos = queue.poll();
            if (!visited.add(pos)) continue;
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();
            if (block == ModBlocks.ICF_LASER_COMPONENT.get()
                || block == ModBlocks.ICF_LASER_PORT.get()) {
                components.add(pos);
                continue; // casing/port close the flood
            }
            if (block == ModBlocks.ICF_LASER_CELL.get()) cells.add(pos);
            else if (block == ModBlocks.ICF_LASER_EMITTER.get()) emitters.add(pos);
            else if (block == ModBlocks.ICF_LASER_CAPACITOR.get()) capacitors.add(pos);
            else if (block == ModBlocks.ICF_LASER_TURBO.get()) turbos.add(pos);
            else continue;
            components.add(pos);
            for (Direction direction : Direction.values()) queue.add(pos.relative(direction));
        }

        Set<BlockPos> validCells = new HashSet<>();
        for (int i = 1; i <= MAX_ARRAY; i++) {
            BlockPos pos = worldPosition.relative(back, i);
            if (!cells.contains(pos)) break;
            validCells.add(pos);
        }
        Set<BlockPos> validEmitters = adjacentTo(emitters, validCells);
        Set<BlockPos> validCapacitors = adjacentTo(capacitors, validEmitters);
        Set<BlockPos> validTurbos = adjacentTo(turbos, validCapacitors);

        this.cellCount = validCells.size();
        this.emitterCount = validEmitters.size();
        this.capacitorCount = validCapacitors.size();
        this.turbochargerCount = validTurbos.size();
        double power = Math.sqrt(capacitorCount) * 2_500_000.0D
            + Math.sqrt(Math.min(turbochargerCount, capacitorCount)) * 5_000_000.0D;
        this.maxPower = Math.min(MAX_POWER, (long) power);
        this.assembled = cellCount > 0;
        this.validated = true;
        if (assembled) convertArray(components);
        else converted = false;
        setChanged();
        return assembled;
    }

    /** Old proxy conversion: every visited component becomes an {@code icf_block} proxy. */
    private void convertArray(Set<BlockPos> visited) {
        proxies.clear();
        for (BlockPos pos : visited) {
            BlockState original = level.getBlockState(pos);
            level.setBlock(pos, ModBlocks.ICF_BLOCK.get().defaultBlockState(), 3);
            if (level.getBlockEntity(pos) instanceof IcfProxyBlockEntity proxy) {
                proxy.configure(original, worldPosition);
            }
            proxies.add(pos.immutable());
        }
        converted = true;
    }

    /** Called when a proxy is broken: the array goes offline and every proxy restores itself. */
    public void disassemble() {
        if (!assembled && !converted) return;
        assembled = false;
        converted = false;
        validated = true;
        cellCount = 0;
        emitterCount = 0;
        capacitorCount = 0;
        turbochargerCount = 0;
        maxPower = 0L;
        setChanged();
    }

    /** Controller removal: restore every proxy immediately. */
    public void restoreProxies() {
        if (level == null || level.isClientSide) return;
        for (BlockPos pos : proxies) {
            if (level.getBlockEntity(pos) instanceof IcfProxyBlockEntity proxy) proxy.restore();
        }
        proxies.clear();
        converted = false;
        assembled = false;
        validated = true;
        cellCount = 0;
        emitterCount = 0;
        capacitorCount = 0;
        turbochargerCount = 0;
        maxPower = 0L;
        setChanged();
    }

    private boolean isCore(BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        return block == ModBlocks.ICF_LASER_CELL.get()
            || block == ModBlocks.ICF_LASER_EMITTER.get()
            || block == ModBlocks.ICF_LASER_CAPACITOR.get()
            || block == ModBlocks.ICF_LASER_TURBO.get();
    }

    private static Set<BlockPos> adjacentTo(Set<BlockPos> candidates, Set<BlockPos> attached) {
        Set<BlockPos> result = new HashSet<>();
        for (BlockPos pos : candidates) {
            for (Direction direction : Direction.values()) {
                if (attached.contains(pos.relative(direction))) {
                    result.add(pos);
                    break;
                }
            }
        }
        return result;
    }

    private void clearArray() {
        cellCount = 0;
        emitterCount = 0;
        capacitorCount = 0;
        turbochargerCount = 0;
        maxPower = 0L;
        assembled = false;
        validated = true;
        setChanged();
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
            entity.setSecondsOnFire(5);
        }
    }

    /** Port proxy hook: accepts FE without going through the controller's own capability. */
    public long receiveInternal(long amount) {
        if (level == null || level.isClientSide || amount <= 0L) return 0L;
        long received = energy.receiveEnergyLong(amount, false);
        if (received > 0L) setChanged();
        return received;
    }

    public long energyStored() {
        return energy.getEnergyStoredLong();
    }

    public int laserLength() {
        return laserLength;
    }

    public long fired() {
        return fired;
    }

    public long maxPower() {
        return maxPower;
    }

    public boolean assembled() {
        return assembled;
    }

    public boolean converted() {
        return converted;
    }

    public int cellCount() {
        return cellCount;
    }

    public int emitterCount() {
        return emitterCount;
    }

    public int capacitorCount() {
        return capacitorCount;
    }

    public int turbochargerCount() {
        return turbochargerCount;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) return energyCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("icfControllerPower", energy.getEnergyStoredLong());
        tag.putBoolean("icfControllerAssembled", assembled);
        tag.putLong("icfControllerMax", maxPower);
        tag.putInt("icfControllerCells", cellCount);
        tag.putInt("icfControllerEmitters", emitterCount);
        tag.putInt("icfControllerCaps", capacitorCount);
        tag.putInt("icfControllerTurbos", turbochargerCount);
        tag.putBoolean("icfControllerConverted", converted);
        tag.putLongArray("icfControllerProxies",
            proxies.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energy.addEnergyInternal(tag.getLong("icfControllerPower"));
        assembled = tag.getBoolean("icfControllerAssembled");
        maxPower = tag.getLong("icfControllerMax");
        cellCount = tag.getInt("icfControllerCells");
        emitterCount = tag.getInt("icfControllerEmitters");
        capacitorCount = tag.getInt("icfControllerCaps");
        turbochargerCount = tag.getInt("icfControllerTurbos");
        converted = tag.getBoolean("icfControllerConverted");
        proxies.clear();
        for (long packed : tag.getLongArray("icfControllerProxies")) {
            proxies.add(BlockPos.of(packed));
        }
        validated = false;
    }
}
