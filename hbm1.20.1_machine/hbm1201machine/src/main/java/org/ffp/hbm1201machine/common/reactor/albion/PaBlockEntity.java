package org.ffp.hbm1201machine.common.reactor.albion;

import com.fireflytech.core.api.energy.EnergyStorage64;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityCooledBase} plus the item/FE plumbing every accelerator component shares.
 * The perfluoromethyl loop is the same: 1 mB of cold PFM removes 0.5 K and is replaced by 1 mB of
 * hot PFM; the machine only runs below {@link #TEMPERATURE_TARGET}.
 */
public abstract class PaBlockEntity extends BlockEntity implements PaMachine, MenuProvider {

    public static final float KELVIN = 273.0F;
    public static final float TEMPERATURE_TARGET = KELVIN - 150.0F;
    public static final float TEMP_CHANGE_PER_MB = 0.5F;
    public static final float TEMP_PASSIVE_HEATING = 2.5F;
    public static final float TEMP_CHANGE_MAX = 5.0F + TEMP_PASSIVE_HEATING;
    public static final int COOLANT_CAPACITY = 4_000;

    private final EnergyStorage64 energy;
    private final LazyOptional<IEnergyStorage> energyCapability;
    private final HbmFluidTank coldTank;
    private final HbmFluidTank hotTank;
    private final IFluidHandler fluidHandler;
    private final LazyOptional<IFluidHandler> fluidCapability;
    private final ItemStackHandler inventory;
    private final LazyOptional<IItemHandler> itemCapability;

    protected float temperature = KELVIN + 20.0F;

    protected PaBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                            long capacity, int slots) {
        super(type, pos, state);
        this.energy = new EnergyStorage64(capacity, capacity, 0L);
        this.energyCapability = LazyOptional.of(() -> energy);
        this.coldTank = new HbmFluidTank(
            FluidIds.byNameOrWaterWithNamespace("perfluoromethyl_cold", "hbm1201resource"),
            COOLANT_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
        this.hotTank = new HbmFluidTank(
            FluidIds.byNameOrWaterWithNamespace("perfluoromethyl", "hbm1201resource"),
            COOLANT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
        this.fluidHandler = FluidHandlers.of(java.util.List.of(coldTank, hotTank));
        this.fluidCapability = LazyOptional.of(() -> fluidHandler);
        this.inventory = new ItemStackHandler(slots) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
        this.itemCapability = LazyOptional.of(() -> inventory);
    }

    // --- tick ----------------------------------------------------------------------------------

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (temperature > TEMPERATURE_TARGET) {
            temperature += TEMP_PASSIVE_HEATING;
            if (temperature > KELVIN + 20.0F) temperature = KELVIN + 20.0F;
            int cyclesTemp = (int) Math.ceil(
                Math.min(temperature - TEMPERATURE_TARGET, TEMP_CHANGE_MAX) / TEMP_CHANGE_PER_MB);
            int cycles = Math.min(cyclesTemp,
                Math.min(coldTank.getAmount(), hotTank.getCapacity() - hotTank.getAmount()));
            if (cycles > 0) {
                coldTank.setAmount(coldTank.getAmount() - cycles);
                hotTank.setAmount(hotTank.getAmount() + cycles);
                temperature -= TEMP_CHANGE_PER_MB * cycles;
            }
        }
        dischargeBattery();
        machineTick();
        if (level.getGameTime() % 20L == 0L) {
            setChanged();
        }
    }

    protected abstract void machineTick();

    private void dischargeBattery() {
        if (inventory.getSlots() == 0) return;
        long space = energy.getMaxEnergyStoredLong() - energy.getEnergyStoredLong();
        if (space <= 0) return;
        ItemStack stack = inventory.getStackInSlot(0);
        if (stack.isEmpty()) return;
        stack.getCapability(ForgeCapabilities.ENERGY).ifPresent(store -> {
            if (!store.canExtract()) return;
            int want = (int) Math.min(Integer.MAX_VALUE, space);
            int got = store.extractEnergy(want, false);
            if (got > 0) {
                energy.addEnergyInternal(got);
                setChanged();
            }
        });
    }

    // --- state ---------------------------------------------------------------------------------

    public boolean isCool() {
        return temperature <= TEMPERATURE_TARGET;
    }

    public long storedEnergy() {
        return energy.getEnergyStoredLong();
    }

    public long maxEnergy() {
        return energy.getMaxEnergyStoredLong();
    }

    public void consumeEnergy(long amount) {
        energy.consumeEnergyInternal(amount);
    }

    public float temperature() {
        return temperature;
    }

    public HbmFluidTank coldTank() {
        return coldTank;
    }

    public HbmFluidTank hotTank() {
        return hotTank;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    /** Beam direction: the particle travels out of the block's {@code facing} face. */
    public Direction beamDir() {
        return getBlockState().getValue(PaBlock.FACING);
    }

    /** Dev-command hook: fill the FE buffer directly. */
    public void debugCharge(long amount) {
        energy.addEnergyInternal(amount);
        setChanged();
    }

    /** Dev-command hook: ready the coolant loops for a test run. */
    public void debugCool() {
        temperature = TEMPERATURE_TARGET;
        coldTank.setAmount(Math.min(coldTank.getCapacity(), 1_000));
        hotTank.setAmount(0);
        setChanged();
    }

    @Nullable
    protected PaCoilItem.Type coilType() {
        if (inventory.getSlots() < 2) return null;
        ItemStack stack = inventory.getStackInSlot(1);
        if (stack.getItem() instanceof PaCoilItem coil) return coil.type();
        return null;
    }

    // --- menu ----------------------------------------------------------------------------------

    public abstract MenuType<?> menuType();

    @Override
    public Component getDisplayName() {
        net.minecraft.resources.ResourceLocation key =
            net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(getBlockState().getBlock());
        String path = key == null ? "pa_source" : key.getPath();
        return Component.translatable("container.hbm1201machine." + path);
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
        return new org.ffp.hbm1201machine.common.menu.PaMenu(
            menuType(), windowId, inventory, this);
    }

    // --- capabilities --------------------------------------------------------------------------

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) return energyCapability.cast();
        if (capability == ForgeCapabilities.FLUID_HANDLER) return fluidCapability.cast();
        if (capability == ForgeCapabilities.ITEM_HANDLER) return itemCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
        fluidCapability.invalidate();
        itemCapability.invalidate();
    }

    // --- persistence ---------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("paEnergy", energy.getEnergyStoredLong());
        tag.putFloat("paTemperature", temperature);
        coldTank.writeTo(tag, "paCold");
        hotTank.writeTo(tag, "paHot");
        tag.put("paItems", inventory.serializeNBT());
        saveMachine(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("paEnergy")) energy.addEnergyInternal(tag.getLong("paEnergy"));
        if (tag.contains("paTemperature")) {
            temperature = tag.getFloat("paTemperature");
        }
        coldTank.readFrom(tag, "paCold");
        hotTank.readFrom(tag, "paHot");
        if (tag.contains("paItems")) inventory.deserializeNBT(tag.getCompound("paItems"));
        loadMachine(tag);
    }

    protected void saveMachine(CompoundTag tag) {
    }

    protected void loadMachine(CompoundTag tag) {
    }

    /** Push a light client update so the (later) GUI/overlay can read state and temperature. */
    protected void sync() {
        if (level instanceof ServerLevel server && server.getGameTime() % 20L == 0L) {
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("paTemperature", temperature);
        tag.putLong("paEnergy", energy.getEnergyStoredLong());
        writeClientState(tag);
        return tag;
    }

    protected void writeClientState(CompoundTag tag) {
    }
}
