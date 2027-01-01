package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.api.satellite.ISatChip;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.config.FeatureConfig;
import org.ffp.hbm1201machine.common.entity.EntitySoyuz;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.item.DesignatorItem;
import org.ffp.hbm1201machine.common.item.SoyuzItem;
import org.ffp.hbm1201machine.common.menu.SoyuzLauncherMenu;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code TileEntitySoyuzLauncher}: 27 slots, kerosene/oxygen tanks, 1M FE, a 600-tick
 * countdown and the satellite/cargo launch flow. Cargo-capsule delivery is implemented in the
 * entity; this class follows the old slot layout:
 *
 * <pre>0 rocket, 1 designator, 2 satellite, 3 orbital module, 4/5 kerosene in/out,
 * 6/7 oxygen in/out, 8 battery, 9..26 cargo payload</pre>
 */
public final class SoyuzLauncherBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "soyuz_launcher";
    public static final int SLOT_COUNT = 27;
    public static final int TANK_CAPACITY = 128_000;
    public static final int TANK_TIER = 2;
    public static final int MAX_COUNT = 600;
    public static final long MAX_POWER = 1_000_000L;
    public static final long POWER_REQUIRED = 750_000L;
    public static final int SATELLITE_FUEL = 128_000;

    public static final int SLOT_ROCKET = 0;
    public static final int SLOT_DESIGNATOR = 1;
    public static final int SLOT_SATELLITE = 2;
    public static final int SLOT_ORBITAL = 3;
    public static final int SLOT_KEROSENE_IN = 4;
    public static final int SLOT_KEROSENE_OUT = 5;
    public static final int SLOT_OXYGEN_IN = 6;
    public static final int SLOT_OXYGEN_OUT = 7;
    public static final int SLOT_BATTERY = 8;
    public static final int CARGO_START = 9;
    public static final int CARGO_END = 26;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case SLOT_ROCKET -> stack.getItem() instanceof SoyuzItem;
                case SLOT_ORBITAL -> stack.is(ModItems.MISSILE_SOYUZ_LANDER.get());
                case SLOT_KEROSENE_IN, SLOT_OXYGEN_IN ->
                    stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                case SLOT_BATTERY -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                default -> true;
            };
        }
    };

    private final HbmFluidTank kerosene = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("kerosene", "hbm1201resource"),
        TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank oxygen = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("oxygen", "hbm1201resource"),
        TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final IFluidHandler fluidHandler = FluidHandlers.of(List.of(kerosene, oxygen));

    private byte mode;
    private boolean starting;
    private int countdown = MAX_COUNT;
    private boolean dirty;
    /** Ticks of launch-pad smoke after lift-off (old pad shock cloud). */
    private int padSmokeTicks;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank kerosene() {
        return kerosene;
    }

    public HbmFluidTank oxygen() {
        return oxygen;
    }

    public byte mode() {
        return mode;
    }

    public boolean starting() {
        return starting;
    }

    public int countdown() {
        return countdown;
    }

    public void setMode(int newMode) {
        this.mode = (byte) (newMode == 1 ? 1 : 0);
        this.starting = false;
        this.countdown = MAX_COUNT;
        dirty = true;
    }

    public void startCountdown(MachineHost be) {
        // Feature gate (分析/1030).
        if (!FeatureConfig.soyuzEnabled()) return;
        if (canLaunch(be)) {
            this.starting = true;
            this.countdown = MAX_COUNT;
            dirty = true;
        }
    }

    @Override
    public void serverTick(MachineHost be) {
        if (!(be.getLevel() instanceof ServerLevel level)) {
            return;
        }
        // Feature gate (分析/1030): freeze the pad and cancel a running countdown instead of
        // launching. The tanks/inventory stay untouched so re-enabling resumes normally.
        if (!FeatureConfig.soyuzEnabled()) {
            if (starting || countdown != MAX_COUNT) {
                starting = false;
                countdown = MAX_COUNT;
                dirty = true;
            }
            if (dirty) {
                be.setChanged();
                dirty = false;
            }
            return;
        }
        loadTank(kerosene, SLOT_KEROSENE_IN, SLOT_KEROSENE_OUT);
        loadTank(oxygen, SLOT_OXYGEN_IN, SLOT_OXYGEN_OUT);
        dischargeBattery(be);
        tickPadSmoke(level, be);

        if (!starting || !canLaunch(be)) {
            if (starting || countdown != MAX_COUNT) dirty = true;
            starting = false;
            countdown = MAX_COUNT;
        } else if (countdown > 0) {
            countdown--;
            if (countdown > 0 && countdown % 100 == 0) {
                level.playSound(null, be.getBlockPos(), ModSounds.HATCH.get(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 4.0F, 1.1F);
            }
            if (countdown > 0 && countdown % 20 == 0) {
                // Old createAudioLoop(): "hbm:block.soyuzReady", volume 2, range 100, pitch 1.
                level.playSound(null, be.getBlockPos(), ModSounds.SOYUZ_READY.get(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 6.0F, 1.0F);
            }
        } else {
            liftOff(be, level);
        }

        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void loadTank(HbmFluidTank tank, int inputSlot, int outputSlot) {
        ItemStack input = inventory.getStackInSlot(inputSlot);
        if (input.isEmpty() || tank.getAmount() >= tank.getCapacity()) return;
        MachineItemInteractions.ContainerTransfer transfer =
            MachineItemInteractions.fillTankFromContainer(input, tank,
                tank.getCapacity() - tank.getAmount());
        if (transfer.amount() <= 0) return;
        ItemStack remaining = input.copy();
        remaining.shrink(1);
        if (remaining.isEmpty()) {
            ItemStack out = inventory.getStackInSlot(outputSlot);
            if (out.isEmpty()) {
                inventory.setStackInSlot(inputSlot, ItemStack.EMPTY);
                inventory.setStackInSlot(outputSlot, transfer.container());
            } else if (ItemStack.isSameItemSameTags(out, transfer.container())
                && out.getCount() < out.getMaxStackSize()) {
                out.grow(1);
                inventory.setStackInSlot(inputSlot, ItemStack.EMPTY);
                inventory.setStackInSlot(outputSlot, out);
            }
        }
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack battery = inventory.getStackInSlot(SLOT_BATTERY);
        if (battery.isEmpty()) return;
        MachineItemInteractions.dischargeItem(be, battery, 100_000);
    }

    public boolean canLaunch(MachineHost be) {
        return hasRocket() && hasFuel(be) && hasPower(be)
            && designator() != 1 && orbital() != 1 && satellite() != 1;
    }

    public boolean hasRocket() {
        return inventory.getStackInSlot(SLOT_ROCKET).getItem() instanceof SoyuzItem;
    }

    public boolean hasFuel(MachineHost be) {
        return kerosene.getAmount() >= fuelRequired(be);
    }

    public boolean hasOxy(MachineHost be) {
        return oxygen.getAmount() >= fuelRequired(be);
    }

    public boolean hasPower(MachineHost be) {
        return be.getEnergyStoredLong() >= POWER_REQUIRED;
    }

    public int fuelRequired(MachineHost be) {
        if (mode == 1) {
            return Math.min(5_000 + distance(be), SATELLITE_FUEL);
        }
        return SATELLITE_FUEL;
    }

    private int distance(MachineHost be) {
        ItemStack designator = inventory.getStackInSlot(SLOT_DESIGNATOR);
        if (designator.isEmpty() || designator.getTag() == null) return 0;
        if (!designator.getTag().contains("xCoord") || !designator.getTag().contains("zCoord")) {
            return 0;
        }
        int x = designator.getTag().getInt("xCoord");
        int z = designator.getTag().getInt("zCoord");
        double dx = be.getBlockPos().getX() - x;
        double dz = be.getBlockPos().getZ() - z;
        return (int) Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * 0 = not required, 1 = required but missing/not ready, 2 = present.
     * Old {@code TileEntitySoyuzLauncher#designator()} accepts any {@code IDesignatorItem} that
     * {@code isReady}; the port's only one is {@code ItemDesingator} (the {@code designator} item),
     * which stores {@code xCoord}/{@code zCoord} on right-click.
     */
    public int designator() {
        if (mode == 0) return 0;
        ItemStack stack = inventory.getStackInSlot(SLOT_DESIGNATOR);
        return DesignatorItem.isReady(stack) ? 2 : 1;
    }

    /** 0 = not required, 1 = required but missing, 2 = present. */
    public int satellite() {
        if (mode == 1) return 0;
        return inventory.getStackInSlot(SLOT_SATELLITE).isEmpty() ? 1 : 2;
    }

    /** 0 = not required, 1 = module missing, 2 = present (Gerald / lunar miner). */
    public int orbital() {
        if (mode == 1) return 0;
        ItemStack payload = inventory.getStackInSlot(SLOT_SATELLITE);
        boolean special = payload.is(ModItems.SAT_GERALD.get())
            || payload.is(ModItems.SAT_LUNAR_MINER.get());
        if (!special) return 0;
        return inventory.getStackInSlot(SLOT_ORBITAL).is(ModItems.MISSILE_SOYUZ_LANDER.get()) ? 2 : 1;
    }

    /**
     * Old launcher pad effect: harmless smoke while fuelled/igniting, then the
     * {@code shockRand} cloud for a few seconds after lift-off.
     */
    private void tickPadSmoke(ServerLevel level, MachineHost be) {
        if (padSmokeTicks > 0) {
            padSmokeTicks--;
            spawnPadSmoke(level, be, 1, 0.6D);
            return;
        }
        if (!starting || countdown <= 0 || !canLaunch(be)) return;
        if (countdown <= 20) {
            spawnPadSmoke(level, be, 1, 0.6D);
        } else if (countdown % 10 == 0) {
            spawnPadSmoke(level, be, 1, 0.45D);
        }
    }

    private static void spawnPadSmoke(ServerLevel level, MachineHost be, int count, double speed) {
        BlockPos pos = be.getBlockPos();
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        level.sendParticles(ModParticles.SOYUZ_SMOKE.get(), x, y, z, count,
            2.5D, 0.3D, 2.5D, speed);
        level.sendParticles(ModParticles.SOYUZ_FLAME.get(), x, y, z,
            Math.max(1, count / 4), 1.5D, 0.2D, 1.5D, 0.18D);
    }

    /**
     * Old {@code SoyuzLauncher.breakBlock}: besides the 27-slot inventory (dropped by
     * MachineBlock.playerDestroy), the pad scatters its structure materials.
     */
    @Override
    public void onBroken(MachineHost be, Level level, BlockPos pos) {
        if (level.isClientSide) return;
        dropBlock(level, pos, org.ffp.hbm1201resource.common.init.ModBlocks.STRUCT_LAUNCHER.get(), 414);
        dropBlock(level, pos, org.ffp.hbm1201resource.common.init.ModBlocks.CONCRETE_SMOOTH.get(), 294);
        dropBlock(level, pos, org.ffp.hbm1201resource.common.init.ModBlocks.STRUCT_SCAFFOLD.get(), 447);
        dropBlock(level, pos, ModBlocks.MACHINES.get("struct_soyuz_core").get(), 1);
    }

    private static void dropBlock(Level level, BlockPos pos, Block block, int count) {
        while (count > 0) {
            int n = Math.min(64, count);
            Block.popResource(level, pos, new ItemStack(block, n));
            count -= n;
        }
    }

    private void liftOff(MachineHost be, ServerLevel level) {
        starting = false;
        int fuel = fuelRequired(be);
        long power = Math.min(POWER_REQUIRED, be.getEnergyStoredLong());

        EntitySoyuz soyuz = new EntitySoyuz(ModEntities.SOYUZ.get(), level);
        int skin = inventory.getStackInSlot(SLOT_ROCKET).getItem() instanceof SoyuzItem item
            ? SoyuzItem.getSkin(inventory.getStackInSlot(SLOT_ROCKET)) : 0;
        soyuz.setSkin(skin);
        soyuz.setMode(mode);
        soyuz.moveTo(be.getBlockPos().getX() + 0.5D, be.getBlockPos().getY() + 1.0D,
            be.getBlockPos().getZ() + 0.5D, 0.0F, 0.0F);
        level.addFreshEntity(soyuz);
        // Old pad shockRand cloud: a 50-particle burst, then a short smoke wash.
        // Keep a visible pad wake + flame for ~10 s after the rocket leaves.
        padSmokeTicks = 200;
        spawnPadSmoke(level, be, 12, 0.6D);
        level.playSound(null, be.getBlockPos(), ModSounds.SOYUZ_TAKEOFF.get(),
            net.minecraft.sounds.SoundSource.NEUTRAL, 100.0F, 1.1F);

        kerosene.setAmount(kerosene.getAmount() - fuel);
        oxygen.setAmount(oxygen.getAmount() - fuel);
        be.extractEnergyLong(power);

        if (mode == 0) {
            ItemStack payload = inventory.getStackInSlot(SLOT_SATELLITE);
            soyuz.setSat(payload.copy());
            if (orbital() == 2) {
                inventory.setStackInSlot(SLOT_ORBITAL, ItemStack.EMPTY);
            }
            inventory.setStackInSlot(SLOT_SATELLITE, ItemStack.EMPTY);
        } else {
            List<ItemStack> payload = new ArrayList<>();
            for (int i = CARGO_START; i <= CARGO_END; i++) {
                payload.add(inventory.getStackInSlot(i));
                inventory.setStackInSlot(i, ItemStack.EMPTY);
            }
            ItemStack designator = inventory.getStackInSlot(SLOT_DESIGNATOR);
            if (designator.getTag() != null) {
                soyuz.setTarget(designator.getTag().getInt("xCoord"),
                    designator.getTag().getInt("zCoord"));
            }
            soyuz.setPayload(payload);
        }
        inventory.setStackInSlot(SLOT_ROCKET, ItemStack.EMPTY);
        dirty = true;
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return inventory;
    }

    @Override
    public @Nullable IFluidHandler fluidHandler() {
        return fluidHandler;
    }

    @Override
    public @Nullable IFluidHandler fluidHandler(Direction side) {
        return fluidHandler;
    }

    @Override
    public List<Fluid> fluidTypes() {
        List<Fluid> fluids = new ArrayList<>(2);
        if (kerosene.getFluid() != null) fluids.add(kerosene.getFluid());
        if (oxygen.getFluid() != null) fluids.add(oxygen.getFluid());
        return fluids;
    }

    // --- MachineRenderStateSource: old RenderSoyuzLauncher / SoyuzLauncherPronter --------------

    @Override
    public boolean renderWorking() {
        return starting;
    }

    @Override
    public int renderProgress() {
        return MAX_COUNT - countdown;
    }

    @Override
    public int renderDuration() {
        return MAX_COUNT;
    }

    /**
     * Old launcher: {@code rot = 45} when no rocket is loaded, {@code 0} with a loaded rocket, and
     * {@code (20 - countdown) * 45 / 20} during the last 20 ticks of the countdown. The controller
     * maps lid 0..1 to 0..45 degrees.
     */
    @Override
    public float renderLid() {
        ItemStack rocket = inventory.getStackInSlot(SLOT_ROCKET);
        if (rocket.isEmpty()) return 1.0F;
        if (starting && countdown < 20) return (20 - countdown) / 20.0F;
        return 0.0F;
    }

    /**
     * The rocket standing on the pad is the same hidden 3D item model the soyuz entity uses; the
     * descriptor's {@code display_item} places it at the old {@code (0,5,0)} offset.
     */
    @Override
    public ItemStack renderDisplayItem() {
        ItemStack rocket = inventory.getStackInSlot(SLOT_ROCKET);
        if (rocket.isEmpty()) return ItemStack.EMPTY;
        ItemStack display = new ItemStack(ModItems.SOYUZ_ROCKET_MODEL.get());
        display.getOrCreateTag().putInt("CustomModelData", SoyuzItem.getSkin(rocket));
        return display;
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new SoyuzLauncherMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        kerosene.writeTo(tag, "kerosene");
        oxygen.writeTo(tag, "oxygen");
        tag.putByte("mode", mode);
        tag.putBoolean("starting", starting);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        kerosene.readFrom(tag, "kerosene");
        oxygen.readFrom(tag, "oxygen");
        mode = tag.getByte("mode");
        starting = tag.getBoolean("starting");
        countdown = MAX_COUNT;
    }

    /** Menu slot -> inventory slot mapping (the old container exposes slots 0..8). */
    public static final int[] MENU_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    public static boolean isMenuSlot(int inventorySlot) {
        for (int slot : MENU_SLOTS) {
            if (slot == inventorySlot) return true;
        }
        return false;
    }

    public ItemStack displayStack(int inventorySlot) {
        return inventory.getStackInSlot(inventorySlot);
    }
}
