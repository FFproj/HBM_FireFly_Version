package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.TurretFritzMenu;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlockEntity;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityTurretFritz}: the 2x2 diesel flamethrower turret. Reference numbers:
 * 10,000 FE buffer, 100 FE/tick, 48-block detector, 45 deg elevation, 2.25-block barrel, 15 deg
 * firing tolerance. It burns 2 mB of a flammable liquid per tick; damage comes from the fluid's
 * old {@code FT_Flammable} heat energy (diesel = 550,000 -> 1.1 damage per tick).
 */
public class TurretFritzBlockEntity extends AbstractTurretBlockEntity {

    public static final int ENERGY_CAPACITY = 10_000;
    public static final int ENERGY_RECEIVE = 1_000;
    public static final int ENERGY_PER_TICK = 100;
    public static final double RANGE = 48.0D;
    public static final float MIN_PITCH = -30.0F;
    public static final float MAX_PITCH = 45.0F;
    public static final int FIRE_DELAY = 1;
    public static final int TANK_CAPACITY = 16_000;
    public static final int FUEL_PER_TICK = 2;
    private static final double BARREL_LENGTH = 2.25D;

    public final FluidTank tank = new FluidTank(TANK_CAPACITY, this::isFuel);
    private final LazyOptional<IFluidHandler> tankCap = LazyOptional.of(() -> this.tank);

    public TurretFritzBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_FRITZ.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
    }

    // ------------------------------------------------------------------ fuel

    private boolean isFuel(FluidStack stack) {
        String id = fuelId(stack);
        return id != null && FluidTraits.has(id, FluidInfo.LIQUID)
            && FluidTraits.flammableEnergy(id) > 0L;
    }

    @Nullable
    private static String fuelId(FluidStack stack) {
        return stack.isEmpty() ? null : ResourceFluids.idOf(stack.getFluid());
    }

    @Nullable
    private String currentFuelId() {
        String id = fuelId(this.tank.getFluid());
        if (id == null || !FluidTraits.has(id, FluidInfo.LIQUID)
            || FluidTraits.flammableEnergy(id) <= 0L) {
            return null;
        }
        return id;
    }

    /** Old Fritz damage: {@code min(heatEnergy / 500_000, 20)} with base damage 1. */
    private float flameDamage() {
        String id = currentFuelId();
        if (id == null) return 0.0F;
        return Math.min(FluidTraits.flammableEnergy(id) / 500_000.0F, 20.0F);
    }

    // ------------------------------------------------------------------ stats

    @Override
    public boolean isAmmo(ItemStack stack) {
        return false;
    }

    @Override
    public float damageOf(ItemStack stack) {
        return 0.0F;
    }

    @Override
    protected int energyPerTick() {
        return ENERGY_PER_TICK;
    }

    @Override
    protected double range() {
        return RANGE;
    }

    @Override
    protected int fireDelay() {
        return FIRE_DELAY;
    }

    @Override
    protected double barrelLength() {
        return BARREL_LENGTH;
    }

    @Override
    protected float accuracy() {
        return 15.0F;
    }

    @Override
    protected float minPitch() {
        return MIN_PITCH;
    }

    @Override
    protected float maxPitch() {
        return MAX_PITCH;
    }

    @Override
    protected boolean readyToFire() {
        return currentFuelId() != null && this.tank.getFluidAmount() >= FUEL_PER_TICK;
    }

    @Override
    protected float consumeShot() {
        if (!readyToFire()) return -1.0F;
        float damage = flameDamage();
        this.tank.drain(FUEL_PER_TICK, IFluidHandler.FluidAction.EXECUTE);
        return damage;
    }

    @Override
    protected void onShot(Vec3 tip) {
        if (this.level instanceof ServerLevel server) {
            server.sendParticles(ModParticles.SOYUZ_FLAME.get(), tip.x, tip.y, tip.z,
                4, 0.08D, 0.08D, 0.08D, 0.01D);
            server.playSound(null, this.worldPosition, ModSounds.WEAPON_FLAMETHROWER_SHOOT.get(),
                SoundSource.BLOCKS, 2.0F, 1.0F);
        }
    }

    @Override
    public void handleButton(int id) {
        switch (id) {
            case 0 -> this.targetPlayers = !this.targetPlayers;
            case 1 -> this.targetAnimals = !this.targetAnimals;
            case 2 -> this.targetMobs = !this.targetMobs;
            case 3 -> this.targetMachines = !this.targetMachines;
            default -> {
                return;
            }
        }
        this.setChanged();
        sync();
    }

    @Override
    protected String containerKey() {
        return "container.hbm1201machine.turret_fritz";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretFritzMenu(id, inventory, this);
    }

    // ------------------------------------------------------------------ 2x2 pivot

    @Override
    protected Vec3 turretPos() {
        return new Vec3(this.worldPosition.getX() + 1.0D, this.worldPosition.getY() + 1.5D,
            this.worldPosition.getZ() + 1.0D);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(2.0D);
    }

    // ------------------------------------------------------------------ fluid capability

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) return this.tankCap.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.tankCap.invalidate();
    }

    // ------------------------------------------------------------------ nbt

    @Override
    protected void saveExtra(CompoundTag tag) {
        CompoundTag tankTag = new CompoundTag();
        this.tank.writeToNBT(tankTag);
        tag.put("tank", tankTag);
    }

    @Override
    protected void loadExtra(CompoundTag tag) {
        if (tag.contains("tank")) {
            this.tank.readFromNBT(tag.getCompound("tank"));
        }
    }
}
