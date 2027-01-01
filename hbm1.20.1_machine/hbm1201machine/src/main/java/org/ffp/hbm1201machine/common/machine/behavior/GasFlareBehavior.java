package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.GasFlareMenu;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Gas flare, ported from {@code TileEntityMachineGasFlare}:
 * <ul>
 *   <li>64,000 mB fluid input tank (generic; identifier slot types it while empty);</li>
 *   <li>100,000 FE buffer; slot 0 charges FE items from it;</li>
 *   <li>valve on/off controls venting; ignition on/off controls burning;</li>
 *   <li>vent: gaseous fluids only, {@code 50 mB/t × (1+SPEED)};</li>
 *   <li>burn: flammable fluids, {@code 10 mB/t × (1+SPEED)}, FE =
 *       {@code flammableEnergy × mB / 1000 / penalty} (gas 5, liquid 10) + EFFECT bonus;</li>
 *   <li>slots 1/2 fill the tank from a container and return the empty container.</li>
 * </ul>
 */
public final class GasFlareBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_flare";

    public static final int BATTERY = 0;
    public static final int FLUID_IN = 1;
    public static final int FLUID_OUT = 2;
    public static final int IDENTIFIER = 3;
    public static final int UPGRADE_0 = 4;
    public static final int UPGRADE_1 = 5;
    public static final int SLOT_COUNT = 6;

    public static final int TANK_CAPACITY = 64_000;
    public static final long MAX_POWER = 100_000L;
    public static final int MAX_VENT = 50;
    public static final int MAX_BURN = 10;

    private final HbmFluidTank tank =
        new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT);

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case FLUID_IN -> stack.getCapability(
                    ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                case IDENTIFIER -> stack.getItem() instanceof FluidIdentifierItem;
                case UPGRADE_0, UPGRADE_1 -> stack.getItem() instanceof UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = buildSided(inventory);
    private final IFluidHandler handler = FluidHandlers.of(List.of(tank));

    private boolean isOn;
    private boolean doesBurn;
    private int fluidUsed;
    private int output;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank tank() {
        return tank;
    }

    public boolean isOn() {
        return isOn;
    }

    public boolean doesBurn() {
        return doesBurn;
    }

    public int fluidUsed() {
        return fluidUsed;
    }

    public int output() {
        return output;
    }

    public void toggleValve() {
        isOn = !isOn;
        dirty = true;
    }

    public void toggleIgnition() {
        doesBurn = !doesBurn;
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        applyIdentifier();
        loadFromContainer();
        fluidUsed = 0;
        output = 0;

        boolean burning = false;
        boolean venting = false;
        if (isOn && tank.getAmount() > 0) {
            int speed = upgradeLevel("SPEED");
            int effect = upgradeLevel("EFFECT");
            int maxVent = MAX_VENT + MAX_VENT * speed;
            int maxBurn = MAX_BURN + MAX_BURN * speed;
            FluidInfo info = fluidInfo(tank.getFluid());
            boolean gaseous = info != null
                && (info.has(FluidInfo.GASEOUS) || info.has(FluidInfo.GASEOUS_ART));
            boolean flammable = info != null && info.flammableEnergy() > 0;

            if (!doesBurn || !flammable) {
                if (gaseous) {
                    int eject = Math.min(maxVent, tank.getAmount());
                    tank.setAmount(tank.getAmount() - eject);
                    fluidUsed = eject;
                    // Old TileEntityMachineGasFlare: SPILL every 5 ticks, eject * 5.
                    if (level.getGameTime() % 5L == 0L) {
                        PollutionSystem.releaseFluid(level, be.getBlockPos(),
                            tank.getFluid(), eject * 5.0F);
                    }
                    venting = true;
                    dirty = true;
                }
            } else {
                int eject = Math.min(maxBurn, tank.getAmount());
                tank.setAmount(tank.getAmount() - eject);
                fluidUsed = eject;
                int penalty = gaseous ? 5 : 10;
                long powerProd = info.flammableEnergy() * (long) eject / 1000L / penalty;
                powerProd += powerProd * effect / 3L;
                output = (int) Math.min(Integer.MAX_VALUE, powerProd);
                be.addEnergyLong(powerProd);
                // Old TileEntityMachineGasFlare: BURN every 5 ticks, eject * 5.
                if (level.getGameTime() % 5L == 0L) {
                    PollutionSystem.burnFluid(level, be.getBlockPos(), tank.getFluid(),
                        eject * 5.0F);
                }
                burning = true;
                dirty = true;
            }
        }
        spawnEffects(level, be.getBlockPos(), burning, venting);
        chargeBattery(be);
    }

    /**
     * Old flare visuals: gas flame at y+11.75 while burning, smoke plume above it and a tower of
     * cloud while venting (server-side particles, visible to every player).
     */
    private void spawnEffects(Level level, BlockPos pos, boolean burning, boolean venting) {
        if (!(level instanceof ServerLevel server)) return;
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 11.75D;
        double z = pos.getZ() + 0.5D;
        long time = level.getGameTime();
        if (burning) {
            server.sendParticles(ParticleTypes.FLAME, x, y, z, 3, 0.15D, 0.2D, 0.15D, 0.01D);
            if (time % 5L == 0L) {
                server.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.6D, z, 5,
                    0.25D, 0.25D, 0.25D, 0.02D);
            }
            if (time % 20L == 0L) {
                level.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.8F, 0.8F);
            }
        } else if (venting) {
            if (time % 5L == 0L) {
                server.sendParticles(ParticleTypes.CLOUD, x, y, z, 3, 0.2D, 0.1D, 0.2D, 0.01D);
            }
            if (time % 20L == 0L) {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.2F);
            }
        }
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER);
        if (identifier.isEmpty() || tank.getAmount() > 0) return;
        if (!(identifier.getItem() instanceof FluidIdentifierItem item)) return;
        if (!item.hasExplicitFluid(identifier)) return;
        Fluid selected = FluidIds.canonical(item.selected(identifier));
        if (selected == null || selected == tank.getFluid()) return;
        tank.setFluid(selected);
        dirty = true;
    }

    /** Old {@code FluidTank.loadTank(1, 2, slots)}: drain a filled container into the tank. */
    private void loadFromContainer() {
        ItemStack input = inventory.getStackInSlot(FLUID_IN);
        if (input.isEmpty()) return;
        ItemStack single = input.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewFillTankFromContainer(single, tank, 1_000);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, FLUID_OUT, preview.container())) return;
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.fillTankFromContainer(single, tank, 1_000);
        if (!moved.moved()) return;
        if (!moved.container().isEmpty()) {
            ItemSlotUtil.insert(inventory, FLUID_OUT, moved.container());
        }
        input.shrink(1);
        inventory.setStackInSlot(FLUID_IN, input.isEmpty() ? ItemStack.EMPTY : input);
        dirty = true;
    }

    private void chargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY);
        if (stack.isEmpty()) return;
        IEnergyStorage storage = stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (storage == null || !storage.canReceive()) return;
        int moved = storage.receiveEnergy((int) Math.min(be.getEnergyStoredLong(), 10_000L), false);
        if (moved > 0) {
            be.extractEnergyLong(moved);
            inventory.setStackInSlot(BATTERY, stack);
            dirty = true;
        }
    }

    private int upgradeLevel(String type) {
        UpgradeType upgradeType = UpgradeType.byName(type);
        if (upgradeType == null) return 0;
        return MachineUpgrades.level(inventory, new int[]{UPGRADE_0, UPGRADE_1}, upgradeType);
    }

    @Nullable
    private static FluidInfo fluidInfo(@Nullable Fluid fluid) {
        String id = ResourceFluids.idOf(fluid);
        return id == null ? null : FluidTraits.get(id);
    }

    // --- ports ---------------------------------------------------------------------------------

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.INPUT;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(FluidPortRole.INPUT, List.of(tank), FluidIds.sourceFluids());
    }

    @Override
    public @Nullable IFluidHandler fluidHandler() {
        return handler;
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return handler;
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new GasFlareMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        tag.putBoolean("isOn", isOn);
        tag.putBoolean("doesBurn", doesBurn);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        isOn = tag.getBoolean("isOn");
        doesBurn = tag.getBoolean("doesBurn");
    }

    private static SidedItemHandler buildSided(ItemStackHandler inventory) {
        SidedItemHandler.Builder builder = SidedItemHandler.builder(inventory);
        for (Direction side : Direction.values()) {
            builder.insert(side, BATTERY, FLUID_IN, IDENTIFIER, UPGRADE_0, UPGRADE_1);
            builder.extract(side, FLUID_OUT);
        }
        return builder.build();
    }
}
