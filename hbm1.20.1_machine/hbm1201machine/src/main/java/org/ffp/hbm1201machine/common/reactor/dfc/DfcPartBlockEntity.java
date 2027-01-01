package org.ffp.hbm1201machine.common.reactor.dfc;

import com.fireflytech.core.api.energy.EnergyStorage64;
import com.fireflytech.core.api.fluid.FluidHandlers;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.DfcInjectorMenu;
import org.ffp.hbm1201machine.common.menu.DfcReceiverMenu;
import org.ffp.hbm1201machine.common.menu.DfcStabilizerMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Injector feeds D/T into the core, stabilizer sets the core field and wears the lens, receiver
 * turns laser joules into FE (and needs cryogel). Energy capability is deliberately narrow:
 * stabilizers cannot be drained by cables, injectors have none, receivers are providers only.
 */
public class DfcPartBlockEntity extends BlockEntity implements DfcLaserTarget, MenuProvider {

    public static final int TANK_CAPACITY = 128_000;
    public static final int RECEIVER_TANK_CAPACITY = 64_000;
    public static final int RANGE = 15;
    public static final int STABILIZER_WATTS = 50;
    public static final long STABILIZER_DEMAND = 50L * 50L * 50L * 50L;
    public static final long RECEIVER_CRYOGEL = 20;

    private final DfcPartBlock.Kind kind;
    private final HbmFluidTank first;
    private final HbmFluidTank second;
    private final IFluidHandler handler;
    private final LazyOptional<IFluidHandler> fluidCapability;
    private final EnergyStorage64 energy;
    private final LazyOptional<IEnergyStorage> energyCapability;
    private final ItemStackHandler inventory = new ItemStackHandler(4) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (kind == DfcPartBlock.Kind.STABILIZER) {
                return slot == 0 && stack.getItem() instanceof AmsLensItem;
            }
            if (kind == DfcPartBlock.Kind.INJECTOR) {
                return (slot == 0 || slot == 2)
                    && stack.getItem() instanceof FluidIdentifierItem;
            }
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> inventory);

    private long joules;
    private long power;
    private int watts = STABILIZER_WATTS;
    private int beam;

    public DfcPartBlockEntity(BlockPos pos, BlockState state, DfcPartBlock.Kind kind) {
        super(ModBlockEntities.DFC_PART.get(), pos, state);
        this.kind = kind;
        if (kind == DfcPartBlock.Kind.INJECTOR) {
            this.first = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.BOTH);
            this.second = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.BOTH);
            this.handler = FluidHandlers.of(List.of(first, second));
        } else if (kind == DfcPartBlock.Kind.RECEIVER) {
            this.first = new HbmFluidTank(cryogel(), RECEIVER_TANK_CAPACITY, 2,
                HbmFluidTank.Mode.INPUT);
            this.second = new HbmFluidTank(null, 0, 1, HbmFluidTank.Mode.BOTH);
            this.handler = FluidHandlers.of(List.of(first));
        } else {
            this.first = new HbmFluidTank(null, 0, 1, HbmFluidTank.Mode.BOTH);
            this.second = new HbmFluidTank(null, 0, 1, HbmFluidTank.Mode.BOTH);
            this.handler = FluidHandlers.of(List.of(first, second));
        }
        this.fluidCapability = LazyOptional.of(() -> handler);

        if (kind == DfcPartBlock.Kind.STABILIZER) {
            // Old maxPower 2.5e9; maxExtract 0 so the cable net cannot drain the stabilizer.
            this.energy = new EnergyStorage64(2_500_000_000L, 2_500_000_000L, 0L);
        } else if (kind == DfcPartBlock.Kind.RECEIVER) {
            // Old receiver had no buffer and exposed joules*5000 directly; a long buffer keeps the
            // large values without the int truncation.
            this.energy = new EnergyStorage64(1_000_000_000_000L, 0L, Integer.MAX_VALUE);
        } else {
            this.energy = new EnergyStorage64(0L, 0L, 0L);
        }
        this.energyCapability = LazyOptional.of(() -> energy);
    }

    private static Fluid cryogel() {
        return FluidIds.byNameOrWaterWithNamespace("cryogel", "hbm1201resource");
    }

    public DfcPartBlock.Kind kind() {
        return kind;
    }

    public HbmFluidTank firstTank() {
        return first;
    }

    public HbmFluidTank secondTank() {
        return second;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public long energyStored() {
        return energy.getEnergyStoredLong();
    }

    public long power() {
        return power;
    }

    public long joules() {
        return joules;
    }

    @Override
    public long receiveLaser(long value, Direction beamDirection) {
        if (kind != DfcPartBlock.Kind.RECEIVER) return 0L;
        // Old TileEntityCoreReceiver: only the front face accepts; any other face destroys the
        // receiver and makes a small explosion.
        Direction front = DfcPartBlock.facing(getBlockState());
        if (beamDirection != front.getOpposite()) {
            level.removeBlock(worldPosition, false);
            level.explode(null, worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                worldPosition.getZ() + 0.5D, 2.5F, net.minecraft.world.level.Level
                    .ExplosionInteraction.TNT);
            return 0L;
        }
        if (value > 0L) {
            joules += value;
            setChanged();
        }
        return 0L;
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        Direction facing = DfcPartBlock.facing(getBlockState());
        if (kind == DfcPartBlock.Kind.INJECTOR) {
            inject(facing);
        } else if (kind == DfcPartBlock.Kind.STABILIZER) {
            stabilize(facing);
        } else {
            receive();
        }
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

    @Nullable
    private DfcCoreBlockEntity findCore(Direction facing) {
        beam = 0;
        for (int i = 1; i <= RANGE; i++) {
            BlockPos pos = worldPosition.relative(facing, i);
            if (!level.isLoaded(pos)) return null;
            if (level.getBlockState(pos).isAir()) continue;
            if (level.getBlockEntity(pos) instanceof DfcCoreBlockEntity core) {
                beam = i;
                return core;
            }
            return null;
        }
        return null;
    }

    private void inject(Direction facing) {
        applyIdentifier(first, 0);
        applyIdentifier(second, 2);
        DfcCoreBlockEntity core = findCore(facing);
        if (core == null) return;
        transfer(first, core.deuteriumTank());
        transfer(second, core.tritiumTank());
        core.setChanged();
    }

    private void applyIdentifier(HbmFluidTank tank, int slot) {
        if (tank.getAmount() > 0) return;
        ItemStack identifier = inventory.getStackInSlot(slot);
        if (!(identifier.getItem() instanceof FluidIdentifierItem)) return;
        Fluid fluid = FluidIdentifierItem.selectedFluid(identifier);
        if (fluid != null) tank.setFluid(fluid);
    }

    private void transfer(HbmFluidTank from, HbmFluidTank to) {
        if (from.getFluid() == null || from.getAmount() <= 0) return;
        if (to.getFluid() != null && to.getAmount() > 0
            && !FluidIds.isSame(to.getFluid(), from.getFluid())) {
            return;
        }
        if (!FluidIds.isSame(to.getFluid(), from.getFluid())) to.setFluid(from.getFluid());
        int amount = Math.min(from.getAmount(), to.getCapacity() - to.getAmount());
        if (amount <= 0) return;
        from.setAmount(from.getAmount() - amount);
        to.setAmount(to.getAmount() + amount);
    }

    private void stabilize(Direction facing) {
        DfcCoreBlockEntity core = findCore(facing);
        if (core == null) return;
        long demand = stabilizerDemand();
        if (energy.getEnergyStoredLong() < demand) return;
        ItemStack lens = inventory.getStackInSlot(0);
        if (lens.isEmpty() || !(lens.getItem() instanceof AmsLensItem)) return;
        if (AmsLensItem.damage(lens) >= AmsLensItem.MAX_DAMAGE) return;
        energy.consumeEnergyInternal(demand);
        core.setField(watts);
        long damage = AmsLensItem.damage(lens) + watts;
        if (damage >= AmsLensItem.MAX_DAMAGE) inventory.setStackInSlot(0, ItemStack.EMPTY);
        else AmsLensItem.setDamage(lens, damage);
    }

    public long stabilizerDemand() {
        return (long) watts * watts * watts * watts;
    }

    public int watts() {
        return watts;
    }

    public void setWatts(int value) {
        watts = Math.max(1, Math.min(100, value));
        setChanged();
    }

    /** GUI cycle: +10 wraps 100 -> 10, -10 wraps 10 -> 100. */
    public void cycleWatts(int direction) {
        int next = watts + direction * 10;
        if (next > 100) next = 10;
        if (next < 10) next = 100;
        watts = next;
        setChanged();
    }

    private void receive() {
        if (joules > 0L) {
            if (first.getAmount() >= RECEIVER_CRYOGEL
                && FluidIds.isSame(first.getFluid(), cryogel())) {
                first.setAmount(first.getAmount() - (int) RECEIVER_CRYOGEL);
                power = joules * 5_000L;
                energy.addEnergyInternal(power);
            } else {
                level.setBlock(worldPosition, Blocks.LAVA.defaultBlockState(), 3);
            }
        }
        joules = 0L;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER
            && kind != DfcPartBlock.Kind.STABILIZER) {
            return fluidCapability.cast();
        }
        if (capability == ForgeCapabilities.ENERGY
            && kind != DfcPartBlock.Kind.INJECTOR) {
            return energyCapability.cast();
        }
        if (capability == ForgeCapabilities.ITEM_HANDLER
            && kind != DfcPartBlock.Kind.RECEIVER) {
            return itemCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidCapability.invalidate();
        energyCapability.invalidate();
        itemCapability.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        first.writeTo(tag, "dfcFirst");
        second.writeTo(tag, "dfcSecond");
        tag.putLong("dfcEnergy", energy.getEnergyStoredLong());
        tag.putLong("dfcJoules", joules);
        tag.putInt("dfcWatts", watts);
        tag.putInt("dfcBeam", beam);
        tag.put("dfcItems", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        first.readFrom(tag, "dfcFirst");
        second.readFrom(tag, "dfcSecond");
        energy.addEnergyInternal(tag.getLong("dfcEnergy"));
        joules = tag.getLong("dfcJoules");
        if (tag.contains("dfcWatts")) watts = tag.getInt("dfcWatts");
        beam = tag.getInt("dfcBeam");
        if (tag.contains("dfcItems")) inventory.deserializeNBT(tag.getCompound("dfcItems"));
    }

    @Override
    public Component getDisplayName() {
        if (kind == DfcPartBlock.Kind.INJECTOR) {
            return Component.translatable("container.hbm1201machine.dfc_injector");
        }
        if (kind == DfcPartBlock.Kind.STABILIZER) {
            return Component.translatable("container.hbm1201machine.dfc_stabilizer");
        }
        return Component.translatable("container.hbm1201machine.dfc_receiver");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (kind == DfcPartBlock.Kind.INJECTOR) {
            return new DfcInjectorMenu(id, inventory, this);
        }
        if (kind == DfcPartBlock.Kind.STABILIZER) {
            return new DfcStabilizerMenu(id, inventory, this);
        }
        return new DfcReceiverMenu(id, inventory, this);
    }
}
