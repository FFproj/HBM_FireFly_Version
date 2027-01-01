package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.SlicedMachinePartBlockEntity;
import org.ffp.hbm1201machine.common.item.FelCrystalItem;
import org.ffp.hbm1201machine.common.menu.FelMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * Free electron laser, ported from {@code TileEntityFEL}. Fires along its facing at y+1 up to 24
 * blocks; every SILEX on the beam whose axis matches gets the crystal's wavelength for that tick.
 *
 * <p>Deviation from 1.0.27: the old beam also set fire to opaque blocks and damaged entities, and
 * destroyed misaligned SILEX blocks. The port only propagates the wavelength; destructive beam
 * effects are left out until the laser weapon layer exists.
 */
public final class FelBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_fel";

    public static final int SLOT_COUNT = 2;
    public static final int BATTERY = 0;
    public static final int CRYSTAL = 1;

    public static final long MAX_POWER = 20_000_000L;
    public static final int POWER_REQ = 1_250;
    public static final int RANGE = 24;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot == CRYSTAL ? stack.getItem() instanceof FelCrystalItem
                : stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == CRYSTAL ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(BATTERY, CRYSTAL)
        .build();

    private boolean isOn;
    private boolean missingValidSilex = true;
    private boolean powerStarved;
    /** A SILEX is in the beam but rotated 90° (facing axis differs), so it cannot receive. */
    private boolean misalignedSilex;
    private int distance = RANGE;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public boolean isOn() { return isOn; }
    public boolean missingValidSilex() { return missingValidSilex; }
    public boolean powerStarved() { return powerStarved; }
    public boolean misalignedSilex() { return misalignedSilex; }
    public int distance() { return distance; }

    /** FE/t needed by the installed crystal (0 when off/no crystal). */
    public int requiredPower() {
        ItemStack crystal = inventory.getStackInSlot(CRYSTAL);
        return isOn && crystal.getItem() instanceof FelCrystalItem fel
            ? (int) (POWER_REQ * Math.pow(3.0D, fel.wavelength().ordinal())) : 0;
    }

    public void toggle() {
        isOn = !isOn;
        dirty = true;
    }

    // ---------------- tick ----------------

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        chargeFromBattery(be);

        ItemStack crystal = inventory.getStackInSlot(CRYSTAL);
        FelCrystalItem.Wavelength mode = isOn && crystal.getItem() instanceof FelCrystalItem fel
            ? fel.wavelength() : FelCrystalItem.Wavelength.NULL;

        int req = mode == FelCrystalItem.Wavelength.NULL
            ? 0 : (int) (POWER_REQ * Math.pow(3.0D, mode.ordinal()));
        powerStarved = false;
        if (isOn && mode != FelCrystalItem.Wavelength.NULL && be.getEnergyStoredLong() < req) {
            // Do not drain the whole buffer: leave it charging so a battery-only VISIBLE setup
            // starts firing as soon as it has enough instead of never crossing the threshold.
            powerStarved = true;
            mode = FelCrystalItem.Wavelength.NULL;
            missingValidSilex = true;
        }

        if (isOn && mode != FelCrystalItem.Wavelength.NULL && req > 0) {
            be.extractEnergyLong(req);
            fire(level, be, mode);
        } else {
            distance = RANGE;
            missingValidSilex = isOn;
            misalignedSilex = false;
        }
        be.setChanged();
    }

    private void chargeFromBattery(MachineHost be) {
        ItemStack battery = inventory.getStackInSlot(BATTERY);
        if (battery.isEmpty()) return;
        IEnergyStorage storage = battery.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (storage == null || !storage.canExtract()) return;
        long space = be.getMaxEnergyStoredLong() - be.getEnergyStoredLong();
        if (space <= 0) return;
        int moved = storage.extractEnergy((int) Math.min(10_000L, space), false);
        if (moved > 0) {
            be.addEnergyLong(moved);
            dirty = true;
        }
    }

    private void fire(Level level, MachineHost be, FelCrystalItem.Wavelength mode) {
        BlockState state = level.getBlockState(be.getBlockPos());
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
            : state.hasProperty(MachineBlock.FACING) ? state.getValue(MachineBlock.FACING)
            : Direction.SOUTH;
        BlockPos origin = be.getBlockPos();
        boolean found = false;
        boolean misaligned = false;
        int hitDistance = RANGE;

        for (int i = 3; i < RANGE; i++) {
            BlockPos cell = origin.offset(facing.getStepX() * i, 1, facing.getStepZ() * i);
            BlockPos silexMaster = silexMasterAt(level, cell);
            if (silexMaster != null) {
                if (level.getBlockEntity(silexMaster)
                    instanceof MachineBlockEntity silexBe
                    && silexBe.behavior() instanceof SilexBehavior silex) {
                    Direction silexFacing = level.getBlockState(silexMaster)
                        .hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                        ? level.getBlockState(silexMaster)
                            .getValue(BlockStateProperties.HORIZONTAL_FACING)
                        : Direction.SOUTH;
                    if (silexFacing.getAxis() == facing.getAxis()) {
                        silex.setLaser(mode);
                        found = true;
                        hitDistance = Math.min(hitDistance, i);
                        continue;
                    }
                    misaligned = true;
                }
            }
            if (!level.getBlockState(cell).isAir()) {
                hitDistance = i;
                break;
            }
        }

        missingValidSilex = !found;
        misalignedSilex = !found && misaligned;
        distance = found ? hitDistance : RANGE;
        if (found && level instanceof ServerLevel server) {
            spawnBeamParticles(server, origin, facing, distance, mode);
        }
        dirty = true;
    }

    /**
     * Visible beam for a firing FEL with at least one valid SILEX in the path. One coloured dust
     * call covers the whole line (gaussian spread along the facing axis), plus a spark burst where
     * the beam meets the target; the colour is the crystal's wavelength colour.
     */
    private static void spawnBeamParticles(ServerLevel level, BlockPos origin, Direction facing,
                                           int distance, FelCrystalItem.Wavelength mode) {
        int rgb = mode.beamColor();
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(
            ((rgb >> 16) & 0xFF) / 255.0F,
            ((rgb >> 8) & 0xFF) / 255.0F,
            (rgb & 0xFF) / 255.0F), 0.8F);

        double stepX = facing.getStepX();
        double stepZ = facing.getStepZ();
        double half = distance / 2.0D;
        double x = origin.getX() + 0.5D + stepX * half;
        double y = origin.getY() + 1.5D;
        double z = origin.getZ() + 0.5D + stepZ * half;
        double spreadX = stepX != 0.0D ? half : 0.06D;
        double spreadZ = stepZ != 0.0D ? half : 0.06D;
        level.sendParticles(dust, x, y, z, Math.max(4, distance * 2),
            spreadX, 0.05D, spreadZ, 0.0D);

        double hitX = origin.getX() + 0.5D + stepX * distance;
        double hitZ = origin.getZ() + 0.5D + stepZ * distance;
        level.sendParticles(dust, hitX, y, hitZ, 14, 0.28D, 0.28D, 0.28D, 0.01D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hitX, y, hitZ, 8,
            0.22D, 0.22D, 0.22D, 0.02D);
    }

    /** Master position when the cell is the SILEX master or one of its parts. */
    @Nullable
    private static BlockPos silexMasterAt(Level level, BlockPos cell) {
        BlockState state = level.getBlockState(cell);
        if (state.getBlock() instanceof MachineBlock machine) {
            return SilexBehavior.MACHINE.equals(machine.def().name()) ? cell : null;
        }
        if (state.getBlock() instanceof SlicedMachinePartBlock part) {
            if (!SilexBehavior.MACHINE.equals(part.machine())) return null;
            BlockEntity be = level.getBlockEntity(cell);
            return be instanceof SlicedMachinePartBlockEntity sliced ? sliced.getMasterPos() : null;
        }
        return null;
    }

    // ---------------- handlers ----------------

    @Override
    public ItemStackHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new FelMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7State: " + (isOn ? "§aFiring" : "§8Off"),
            "§7Beam: §f" + (misalignedSilex ? "§eSILEX rotated 90°"
                : missingValidSilex ? "no valid SILEX" : distance + " blocks"),
            "§7Power: §f" + (powerStarved
                ? "§cneed " + requiredPower() + " FE/t" : "§aok")
                + " §7buffer §f" + be.getEnergyStoredLong() + " / "
                + be.getMaxEnergyStoredLong());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(isOn ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putBoolean("isOn", isOn);
        tag.putInt("distance", distance);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        isOn = tag.getBoolean("isOn");
        distance = tag.contains("distance") ? tag.getInt("distance") : RANGE;
    }
}
