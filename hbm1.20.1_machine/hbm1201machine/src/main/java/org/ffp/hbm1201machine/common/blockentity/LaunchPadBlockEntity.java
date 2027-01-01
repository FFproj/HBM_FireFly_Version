package org.ffp.hbm1201machine.common.blockentity;

import com.fireflytech.core.api.fluid.FluidIds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.ffp.hbm1201machine.common.entity.EntityMissilePrebuilt;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.item.DesignatorItem;
import org.ffp.hbm1201machine.common.item.ItemMissile;
import org.ffp.hbm1201machine.common.item.ItemMissile.MissileFuel;
import org.ffp.hbm1201machine.common.menu.LaunchPadMenu;
import org.ffp.hbm1201machine.common.missile.MissileItems;
import org.ffp.hbm1201nuclear.common.block.IBomb.BombReturnCode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityLaunchPadBase}: the shared 7-slot launch pad used by the small silo pad
 * and the large erector pad.
 *
 * <p>Unlike the launch table, pads take only pre-built {@link ItemMissile} stacks (no size gate),
 * use two 24,000 mB tanks filled to the missile's {@code fuelCap}, and launch only after a short
 * loading delay. Energy/fluid attach on horizontal faces only; the core registers no EnergyNet
 * terminal so a cable on top cannot charge it.</p>
 */
public class LaunchPadBlockEntity extends LaunchTableBlockEntity {

    public static final SlotLayout PAD_SLOTS =
        new SlotLayout(7, 0, 1, 2, 3, 4, 5, 6, -1);
    public static final int TANK_CAPACITY = 24_000;

    public static final int PAD_SLOT_MISSILE = 0;
    public static final int PAD_SLOT_DESIGNATOR = 1;
    public static final int PAD_SLOT_BATTERY = 2;
    public static final int PAD_SLOT_FUEL_IN = 3;
    public static final int PAD_SLOT_FUEL_OUT = 4;
    public static final int PAD_SLOT_OXIDIZER_IN = 5;
    public static final int PAD_SLOT_OXIDIZER_OUT = 6;

    public static final int STATE_MISSING = 0;
    public static final int STATE_LOADING = 1;
    public static final int STATE_READY = 2;

    private static final Fluid ETHANOL = FluidIds.byName("hbm1201resource:ethanol");
    private static final Fluid PEROXIDE = FluidIds.byName("hbm1201resource:peroxide");
    private static final Fluid KEROSENE = FluidIds.byName("hbm1201resource:kerosene");
    private static final Fluid KEROSENE_REFORM = FluidIds.byName("hbm1201resource:kerosene_reform");
    private static final Fluid OXYGEN = FluidIds.byName("hbm1201resource:oxygen");

    protected int state = STATE_MISSING;
    protected int delay;
    private boolean prevRedstonePowered;
    /** First tick after placement/load seeds the latch instead of treating it as an edge. */
    private boolean redstoneInitialized;

    public LaunchPadBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.LAUNCH_PAD.get(), pos, state);
    }

    protected LaunchPadBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                                   BlockPos pos, BlockState state) {
        super(type, pos, state, 0, TANK_CAPACITY, PAD_SLOTS);
    }

    @Override
    protected boolean isMissileAllowedInSlot(ItemStack stack) {
        return stack.getItem() instanceof ItemMissile;
    }

    /** Old pads accepted any launchable pre-built missile; no size/form-factor gate. */
    public boolean isMissileValid(ItemStack stack) {
        return stack.getItem() instanceof ItemMissile missile && missile.launchable;
    }

    @Override
    public boolean isMissileValid() {
        return isMissileValid(inventory().getStackInSlot(PAD_SLOT_MISSILE));
    }

    @Nullable
    protected ItemMissile loadedMissile() {
        ItemStack stack = inventory().getStackInSlot(PAD_SLOT_MISSILE);
        return stack.getItem() instanceof ItemMissile missile ? missile : null;
    }

    protected boolean isSolidFueled() {
        ItemMissile missile = loadedMissile();
        return missile != null && missile.fuel == MissileFuel.SOLID;
    }

    @Override
    protected void updateTypes() {
        ItemMissile missile = loadedMissile();
        if (missile == null) return;
        Fluid fuel;
        Fluid oxidizer;
        switch (missile.fuel) {
            case SOLID -> {
                return;
            }
            case ETHANOL_PEROXIDE -> {
                fuel = ETHANOL;
                oxidizer = PEROXIDE;
            }
            case KEROSENE_PEROXIDE -> {
                fuel = KEROSENE;
                oxidizer = PEROXIDE;
            }
            case KEROSENE_LOXY -> {
                fuel = KEROSENE;
                oxidizer = OXYGEN;
            }
            case JETFUEL_LOXY -> {
                fuel = KEROSENE_REFORM;
                oxidizer = OXYGEN;
            }
            default -> {
                return;
            }
        }
        conform(fuelTank(), fuel);
        conform(oxidizerTank(), oxidizer);
    }

    public boolean hasFuel() {
        ItemMissile missile = loadedMissile();
        if (missile == null || getEnergyStored() < POWER_REQUIRED) return false;
        int cap = Math.max(0, missile.fuelCap);
        return fuelTank().getAmount() >= cap && oxidizerTank().getAmount() >= cap;
    }

    public boolean isReadyForLaunch() {
        return delay <= 0;
    }

    /** Old pad tanks follow the missile's fuel grade; solid missiles need no liquid. */
    @Override
    public boolean isLiquidFueled() {
        ItemMissile missile = loadedMissile();
        return missile != null && missile.fuel != MissileFuel.SOLID;
    }

    public int state() {
        return state;
    }

    public int delay() {
        return delay;
    }

    public float getLaunchOffset() {
        return 1.0F;
    }

    @Override
    public boolean canLaunch() {
        return isMissileValid() && hasFuel() && isReadyForLaunch();
    }

    @Override
    public int liquidState() {
        ItemMissile missile = loadedMissile();
        if (missile == null || missile.fuel == MissileFuel.SOLID) return 0;
        return fuelTank().getAmount() >= missile.fuelCap ? 1 : -1;
    }

    @Override
    public int oxidizerState() {
        ItemMissile missile = loadedMissile();
        if (missile == null || missile.fuel == MissileFuel.SOLID) return 0;
        return oxidizerTank().getAmount() >= missile.fuelCap ? 1 : -1;
    }

    @Override
    protected void tickPadState() {
        boolean ready = isMissileValid() && hasFuel();
        if (!ready) {
            delay = 100;
            state = STATE_MISSING;
            return;
        }
        if (delay > 0) delay--;
        state = delay > 0 ? STATE_LOADING : STATE_READY;
    }

    /** Old pads only fire on the redstone rising edge and track the previous state. */
    @Override
    protected void tickRedstone(Level level) {
        if (level.isClientSide) return;
        boolean powered = false;
        for (int dx = -1; dx <= 1 && !powered; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (level.hasNeighborSignal(worldPosition.offset(dx, 0, dz))) {
                    powered = true;
                    break;
                }
            }
        }
        if (!redstoneInitialized) {
            // A pad loaded next to a lever that was already on must not fire on its first tick.
            redstoneInitialized = true;
            prevRedstonePowered = powered;
            return;
        }
        if (powered && !prevRedstonePowered) {
            launchFromDesignatorCode();
        }
        prevRedstonePowered = powered;
    }

    /** Old finalizeLaunch: the pad needs a fresh loading delay after every shot. */
    @Override
    protected void onLaunched() {
        delay = 100;
        state = STATE_LOADING;
    }

    @Override
    public boolean launch(@Nullable Entity tracking) {
        if (level == null || level.isClientSide) return false;
        ItemStack stack = inventory().getStackInSlot(PAD_SLOT_MISSILE);
        ItemMissile missileItem = loadedMissile();
        if (missileItem == null || !canLaunch()) return false;

        if (energy != null) energy.extractEnergy(POWER_REQUIRED, false);
        int cap = Math.max(0, missileItem.fuelCap);
        if (cap > 0) {
            Fluid fuelType = fuelTank().getFluid();
            Fluid oxidizerType = oxidizerTank().getFluid();
            fuelTank().drainInternal(cap, IFluidHandler.FluidAction.EXECUTE);
            oxidizerTank().drainInternal(cap, IFluidHandler.FluidAction.EXECUTE);
            // Old tanks kept their type when emptied; the generic port tank unbinds on zero.
            if (fuelType != null) fuelTank().setFluid(fuelType);
            if (oxidizerType != null) oxidizerTank().setFluid(oxidizerType);
        }

        EntityMissilePrebuilt missile = new EntityMissilePrebuilt(
            ModEntities.MISSILE_PREBUILT.get(), level);
        missile.launch(worldPosition.getX() + 0.5D,
            worldPosition.getY() + getLaunchOffset(), worldPosition.getZ() + 0.5D,
            targetX(), targetZ(), stack);
        if (tracking != null && missile.isAntiBallistic()) {
            missile.setTracking(tracking);
        }
        level.addFreshEntity(missile);
        org.ffp.hbm1201machine.common.missile.LaunchEffects.playTakeoff(level, worldPosition);
        inventory().extractItem(PAD_SLOT_MISSILE, 1, false);
        onLaunched();
        setChanged();
        return true;
    }

    /** Old {@code launchFromDesignator} as a return code for the block/detonator. */
    public BombReturnCode launchFromDesignatorCode() {
        if (!canLaunch()) return BombReturnCode.ERROR_MISSING_COMPONENT;
        ItemStack missileStack = inventory().getStackInSlot(PAD_SLOT_MISSILE);
        boolean needsDesignator = !missileStack.is(MissileItems.MISSILE_ANTI_BALLISTIC.get());
        if (needsDesignator) {
            ItemStack designator = inventory().getStackInSlot(PAD_SLOT_DESIGNATOR);
            if (!DesignatorItem.isReady(designator)) {
                return BombReturnCode.ERROR_MISSING_COMPONENT;
            }
            net.minecraft.nbt.CompoundTag tag = designator.getTag();
            if (tag == null) return BombReturnCode.ERROR_MISSING_COMPONENT;
            setTarget(tag.getInt(DesignatorItem.X), tag.getInt(DesignatorItem.Z));
        } else {
            setTarget(worldPosition.getX(), worldPosition.getZ());
        }
        return launch() ? BombReturnCode.LAUNCHED : BombReturnCode.ERROR_MISSING_COMPONENT;
    }

    @Override
    public void launchFromDesignator() {
        launchFromDesignatorCode();
    }

    // ------------------------------------------------------------- capabilities

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        // Old pads only expose energy/fluid on horizontal faces; null/UP/DOWN stay empty so the
        // cable/pipe unsided fallback cannot bypass that.
        if (side == null || side == Direction.UP || side == Direction.DOWN) {
            return LazyOptional.empty();
        }
        return super.getCapability(cap, side);
    }

    @Override
    protected boolean isEnergySideAllowed(@Nullable Direction side) {
        return side != null && side != Direction.UP && side != Direction.DOWN;
    }

    @Override
    protected boolean shouldRegisterEnergyTerminal() {
        return false;
    }

    @Override
    public void syncToClients() {
        if (level == null || level.isClientSide) return;
        // Push the pre-built hull through the dedicated packet as well; the plain block update
        // alone did not clear the stale client-side missile after a launch.
        super.syncToClients();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(
            worldPosition.getX() - 2.0D, worldPosition.getY() - 1.0D,
            worldPosition.getZ() - 2.0D,
            worldPosition.getX() + 3.0D, worldPosition.getY() + 16.0D,
            worldPosition.getZ() + 3.0D);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.launch_pad");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new LaunchPadMenu(id, playerInventory, this);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("padState", state);
        tag.putInt("padDelay", delay);
        tag.putBoolean("padPrevRedstone", prevRedstonePowered);
        tag.putBoolean("padRedstoneInit", redstoneInitialized);
    }

    @Override
    public void load(net.minecraft.nbt.CompoundTag tag) {
        super.load(tag);
        state = tag.getInt("padState");
        delay = tag.getInt("padDelay");
        prevRedstonePowered = tag.getBoolean("padPrevRedstone");
        redstoneInitialized = tag.getBoolean("padRedstoneInit");
    }
}
