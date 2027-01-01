package org.ffp.hbm1201nuclear.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.RegistryObject;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.entity.EntityZirnoxDebris;
import org.ffp.hbm1201nuclear.common.explosion.WasteConversion;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.item.ZirnoxRodItem;
import org.ffp.hbm1201nuclear.common.menu.ZirnoxMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ZIRNOX gas-cooled reactor, ported from {@code TileEntityReactorZirnox} (analysis/350).
 *
 * <p>24 fuel slots form the old 3×8 rod lattice: each burning rod adds its own heat plus one for
 * every lattice neighbour, and breeding rods only get the neighbour heat. CO₂ is the coolant and
 * transfer medium — with water present the core boils it into superhot steam, the pressure formula
 * is the old {@code CO2*2 + heat*CO2fill} one. Heat above {@link #MAX_HEAT} (or pressure above
 * {@link #MAX_PRESSURE}) melts the reactor down through the shared {@code ExplosionEngine}.</p>
 *
 * <p>GUI is the old {@code ContainerReactorZirnox} layout: 24 rods, CO₂/water container slots with
 * take-only returns, the ON/OFF and vent buttons, and the five gauges. A redstone signal forces
 * the reactor on (and blocks the GUI toggle); losing the signal switches it off.</p>
 */
public final class ZirnoxBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_zirnox";

    public static final int ROD_SLOTS = 24;

    /** Fluid-container slots, old container indices 24..27: CO₂/water in, empty container out. */
    public static final int CO2_IN = 24;
    public static final int WATER_IN = 25;
    public static final int CO2_OUT = 26;
    public static final int WATER_OUT = 27;
    public static final int SLOT_COUNT = 28;

    /** Old GUI's vent button: dump 1,000 mB of CO₂ to drop the pressure. */
    public static final int VENT_AMOUNT = 1_000;

    public static final int MAX_HEAT = 100_000;
    public static final int MAX_PRESSURE = 100_000;
    public static final int STEAM_CAPACITY = 8_000;
    public static final int CO2_CAPACITY = 16_000;
    public static final int WATER_CAPACITY = 32_000;

    /** Below this heat no steam is produced (old generateSteam). */
    private static final int STEAM_THRESHOLD = 10_256;
    private static final float STEAM_MULT = 7.5F;

    /** Old {@code getNeighbouringSlots}: the rod lattice adjacency, copied verbatim. */
    private static final int[][] NEIGHBOURS = {
        {1, 7}, {0, 2, 8}, {1, 9},
        {4, 10}, {3, 5, 11}, {4, 6, 12},
        {5, 13}, {0, 8, 14}, {1, 7, 9, 15},
        {2, 8, 16}, {3, 11, 17}, {4, 10, 12, 18},
        {5, 11, 13, 19}, {6, 12, 20}, {7, 15, 21},
        {8, 14, 16, 22}, {9, 15, 23}, {10, 18},
        {11, 17, 19}, {12, 18, 20}, {13, 19},
        {14, 22}, {15, 21, 23}, {16, 22},
    };

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot < ROD_SLOTS) {
                return stack.getItem() instanceof ZirnoxRodItem rod && !rod.depleted();
            }
            if (slot == CO2_IN || slot == WATER_IN) {
                return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
            }
            return false; // old SlotTakeOnly: the two return slots never accept items
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < ROD_SLOTS ? 1 : 64;
        }
    };

    private final HbmFluidTank carbonDioxide;
    private final HbmFluidTank water;
    private final HbmFluidTank steam;
    private final Tanks tanks = new Tanks();

    private int heat;
    private int pressure;
    private int output;
    private boolean isOn;
    /** Old {@code setRedstonePowered}: a signal forces the reactor on, losing it turns it off. */
    private boolean redstonePowered;
    private boolean dirty;

    public ZirnoxBehavior() {
        Fluid co2 = FluidIds.byNameOrWaterWithNamespace("carbondioxide", "hbm1201resource");
        Fluid superhot = FluidIds.byNameOrWaterWithNamespace("superhotsteam", "hbm1201resource");
        this.carbonDioxide = new HbmFluidTank(co2, CO2_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
        this.water = new HbmFluidTank(Fluids.WATER, WATER_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
        this.steam = new HbmFluidTank(superhot, STEAM_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    }

    // ------------------------------------------------------------------ state for GUIs/tests

    public HbmFluidTank co2Tank() { return carbonDioxide; }
    public HbmFluidTank waterTank() { return water; }
    public HbmFluidTank steamTank() { return steam; }
    public int heat() { return heat; }
    public int pressure() { return pressure; }
    public int output() { return output; }
    public boolean isOn() { return isOn; }
    public boolean redstonePowered() { return redstonePowered; }
    public IItemHandler inventory() { return inventory; }

    // ------------------------------------------------------------------ tick

    @Override
    public void serverTick(MachineHost be) {
        if (be.getLevel().isClientSide()) return;

        // Old ReactorZirnox.onNeighborBlockChange: scan the multiblock SURFACE for power. Checking
        // only the master cell is wrong here — the master is buried inside the 5x5 shell, so
        // redstone is always attached to a shell cell instead.
        boolean powered = shellPowered(be.getLevel(), be.getBlockPos());
        if (powered != redstonePowered) {
            if (!powered) isOn = false;
            redstonePowered = powered;
            dirty = true;
        }
        if (redstonePowered) isOn = true;

        if (isOn) {
            for (int i = 0; i < ROD_SLOTS; i++) {
                decay(i);
            }
        }

        // Old carbonDioxide.loadTank(24, 26, slots) / water.loadTank(25, 27, slots).
        loadTank(carbonDioxide, CO2_IN, CO2_OUT);
        loadTank(water, WATER_IN, WATER_OUT);

        pressure = carbonDioxide.getAmount() * 2
            + (int) ((float) heat * ((float) carbonDioxide.getAmount() / (float) CO2_CAPACITY));

        if (heat > 0 && heat < MAX_HEAT) {
            if (water.getAmount() > 0 && carbonDioxide.getAmount() > 0
                && steam.getAmount() < steam.getCapacity()) {
                generateSteam();
                heat -= (int) ((float) heat * (float) pressure / 1_000_000F);
            } else {
                heat = Math.max(heat - 10, 0);
            }
        }

        if (checkMeltdown(be)) return;
        if (dirty) {
            dirty = false;
            be.setChanged();
        }
    }

    /** The reactor shell in master-local coordinates: 5x2x5 body + 3x3 tower above it. */
    private static boolean isShellCell(int dx, int dy, int dz) {
        if (dy < 0 || dy > 4) return false;
        int limit = dy <= 1 ? 2 : 1;
        return Math.abs(dx) <= limit && Math.abs(dz) <= limit;
    }

    /** Old surface-only scan: only cells with a face outside the shell can be powered. */
    private static boolean isShellSurface(int dx, int dy, int dz) {
        if (!isShellCell(dx, dy, dz)) return false;
        return !isShellCell(dx + 1, dy, dz) || !isShellCell(dx - 1, dy, dz)
            || !isShellCell(dx, dy + 1, dz) || !isShellCell(dx, dy - 1, dz)
            || !isShellCell(dx, dy, dz + 1) || !isShellCell(dx, dy, dz - 1);
    }

    private static boolean shellPowered(Level level, BlockPos master) {
        for (int dy = 0; dy <= 4; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (!isShellSurface(dx, dy, dz)) continue;
                    if (level.hasNeighborSignal(master.offset(dx, dy, dz))) return true;
                }
            }
        }
        return false;
    }

    private void decay(int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        if (!(stack.getItem() instanceof ZirnoxRodItem rod) || rod.depleted()) return;

        int decay = rod.breeding() ? countNeighbours(slot) : countNeighbours(slot) + 1;
        if (decay <= 0) return;

        int life = ZirnoxRodItem.life(stack) + decay;
        heat += rod.heat() * decay;
        ZirnoxRodItem.setLife(stack, life);
        if (life > rod.maxLife()) {
            inventory.setStackInSlot(slot, depletedOf(rod).copy());
            dirty = true;
        }
    }

    private int countNeighbours(int slot) {
        int count = 0;
        for (int neighbour : NEIGHBOURS[slot]) {
            ItemStack stack = inventory.getStackInSlot(neighbour);
            if (stack.getItem() instanceof ZirnoxRodItem rod && !rod.depleted()) count++;
        }
        return count;
    }

    /**
     * Old {@code FluidTank.loadTank(in, out, slots)}: empty one container into the tank and put the
     * emptied container into the return slot. Previewed before committing so a full return slot
     * never voids the container.
     */
    private void loadTank(HbmFluidTank tank, int inSlot, int outSlot) {
        ItemStack input = inventory.getStackInSlot(inSlot);
        int space = tank.getCapacity() - tank.getAmount();
        if (input.isEmpty() || space <= 0) return;

        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewFillTankFromContainer(input, tank, space);
        if (!preview.moved()) return;

        ItemStack container = preview.container();
        ItemStack output = inventory.getStackInSlot(outSlot);
        if (!output.isEmpty() && (!ItemStack.isSameItemSameTags(output, container)
            || output.getCount() >= output.getMaxStackSize())) {
            return;
        }

        MachineItemInteractions.ContainerTransfer transfer =
            MachineItemInteractions.fillTankFromContainer(input, tank, space);
        if (!transfer.moved()) return;

        input.shrink(1);
        inventory.setStackInSlot(inSlot, input.isEmpty() ? ItemStack.EMPTY : input);
        if (output.isEmpty()) {
            inventory.setStackInSlot(outSlot, container);
        } else {
            output.grow(1);
            inventory.setStackInSlot(outSlot, output);
        }
        dirty = true;
    }

    /** Old {@code control} packet: GUI toggle, refused while a redstone signal holds it on. */
    public boolean toggleFromGui() {
        if (redstonePowered) return false;
        isOn = !isOn;
        dirty = true;
        return true;
    }

    /** Old {@code vent} packet: dump CO₂ to lower the pressure. */
    public void vent(int amount) {
        carbonDioxide.setAmount(Math.max(carbonDioxide.getAmount() - amount, 0));
        dirty = true;
    }

    private void generateSteam() {
        if (heat <= STEAM_THRESHOLD) {
            output = 0;
            return;
        }
        int cycle = (int) (((float) heat - STEAM_THRESHOLD) / (float) MAX_HEAT
            * Math.min((float) carbonDioxide.getAmount() / 14_000F, 1F) * 25F * STEAM_MULT);
        output = cycle;
        if (cycle <= 0) return;
        water.setAmount(Math.max(water.getAmount() - cycle, 0));
        // A typed tank only drains once its fluid is bound; setAmount alone leaves `fluid` null,
        // so the steam would show up in the GUI but no pipe could ever extract it.
        steam.setFluid(steam.getFluid());
        steam.setAmount(Math.min(steam.getAmount() + cycle, steam.getCapacity()));
        dirty = true;
    }

    private boolean checkMeltdown(MachineHost be) {
        if (pressure <= MAX_PRESSURE && heat <= MAX_HEAT) return false;
        meltdown(be);
        return true;
    }

    /**
     * Old {@code meltdown()}: the reactor is destroyed together with its 5×5 shell, detonates and
     * scatters debris. The old mod placed a {@code zirnox_destroyed} wreck; the shell is removed
     * instead and the debris are dropped as foundry scrap (steel maps to old {@code debris_metal}).
     */
    public void meltdown(MachineHost be) {
        for (int i = 0; i < SLOT_COUNT; i++) {
            inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
        heat = 0;
        pressure = 0;
        isOn = false;
        redstonePowered = false;

        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        Direction facing = level.getBlockState(pos).hasProperty(MachineBlock.FACING)
            ? level.getBlockState(pos).getValue(MachineBlock.FACING) : Direction.NORTH;
        // The shell parts link back to this master; drop them before the blast so no orphan
        // machine_part blocks survive the explosion.
        if (be instanceof MachineBlockEntity machine) machine.deformStructure(null);
        // Old meltdown() order: replace the reactor with the blast-resistant wreck FIRST, then
        // detonate at y+3. The wreck shell shields the foundation below, so the reactor's floor
        // survives the explosion exactly like the old dummyable block did.
        level.setBlockAndUpdate(pos, ModBlocks.MACHINES.get(ZirnoxDestroyedBehavior.MACHINE)
            .get().defaultBlockState().setValue(MachineBlock.FACING, facing));
        // Old meltdown used a vanilla strength-12 explosion plus waste(35) and did not touch the
        // radiation field at all; the wreck's own ranged radiation is what poisons the site. The
        // port therefore detonates with no field fallout (waste blocks are not ported yet).
        ExplosionEngine.detonate(level, pos.above(3), ExplosionSpec.builder(ExplosionType.MINI_NUKE)
            .radius(12.0F)
            .radiation(0.0F)
            .build());
        if (level instanceof ServerLevel serverLevel) {
            // Old meltdown order: createExplosion(12) then ExplosionNukeGeneric.waste(35).
            WasteConversion.waste(serverLevel, pos, 35);
        }
        spawnDebris(level, pos);
    }

    /** Old {@code zirnoxDebris()}: 72 pieces in six types, all launched from y+4. */
    private static void spawnDebris(Level level, BlockPos pos) {
        spawnDebris(level, pos, EntityZirnoxDebris.DebrisType.EXCHANGER, 2);
        spawnDebris(level, pos, EntityZirnoxDebris.DebrisType.CONCRETE, 20);
        spawnDebris(level, pos, EntityZirnoxDebris.DebrisType.BLANK, 20);
        spawnDebris(level, pos, EntityZirnoxDebris.DebrisType.ELEMENT, 10);
        spawnDebris(level, pos, EntityZirnoxDebris.DebrisType.GRAPHITE, 10);
        spawnDebris(level, pos, EntityZirnoxDebris.DebrisType.SHRAPNEL, 10);
    }

    private static void spawnDebris(Level level, BlockPos pos,
                                    EntityZirnoxDebris.DebrisType type, int count) {
        for (int i = 0; i < count; i++) {
            EntityZirnoxDebris debris = new EntityZirnoxDebris(level,
                pos.getX() + 0.5D, pos.getY() + 4.0D, pos.getZ() + 0.5D, type);
            double mx = level.random.nextGaussian() * 0.75D;
            double my = 0.01D + level.random.nextDouble() * 1.25D;
            double mz = level.random.nextGaussian() * 0.75D;
            if (type == EntityZirnoxDebris.DebrisType.CONCRETE) {
                mx *= 0.25D;
                my += level.random.nextDouble();
                mz *= 0.25D;
            } else if (type == EntityZirnoxDebris.DebrisType.EXCHANGER) {
                mx += 0.5D;
                my *= 0.1D;
                mz += 0.5D;
            }
            debris.setDeltaMovement(mx, my, mz);
            level.addFreshEntity(debris);
        }
    }

    // ------------------------------------------------------------------ interaction

    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        if (be.getLevel().isClientSide()) return false;
        ItemStack held = player.getItemInHand(hand);
        // Convenience: a rod in hand is inserted into the first free lattice slot. Everything else
        // falls through to the GUI (toggle, vent, fluid containers, rod management).
        if (held.getItem() instanceof ZirnoxRodItem rod && !rod.depleted()) {
            for (int i = 0; i < ROD_SLOTS; i++) {
                if (inventory.getStackInSlot(i).isEmpty()) {
                    inventory.setStackInSlot(i, held.copyWithCount(1));
                    held.shrink(1);
                    be.setChanged();
                    return true;
                }
            }
            player.displayClientMessage(Component.translatable(
                "message.hbm1201nuclear.zirnox.full"), true);
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ GUI

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new ZirnoxMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    // ------------------------------------------------------------------ capabilities

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(@Nullable Direction side) {
        return inventory;
    }

    @Override
    public IFluidHandler fluidHandler() {
        return tanks;
    }

    @Override
    public @Nullable Fluid fluidType() {
        return carbonDioxide.getFluid();
    }

    @Override
    public List<Fluid> fluidTypes() {
        return List.of(carbonDioxide.getFluid(), Fluids.WATER, steam.getFluid());
    }

    /**
     * Old {@code IFluidStandardTransceiverMK2}: every declared port both receives (water/CO₂) and
     * sends (superhot steam), so no port is a one-way endpoint.
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.BOTH;
    }

    /** All three graphs reach every port; the tank/handler then accepts only its own fluid. */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return fluidTypes();
    }

    // ------------------------------------------------------------------ status

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(
            (isOn ? "§aON" : "§7OFF") + (redstonePowered ? " §cRS" : "")
                + "   heat " + heat + "/" + MAX_HEAT
                + "   pressure " + pressure + "/" + MAX_PRESSURE,
            "CO2 " + carbonDioxide.getAmount() + "/" + CO2_CAPACITY
                + "   water " + water.getAmount() + "/" + WATER_CAPACITY
                + "   steam " + steam.getAmount() + "/" + STEAM_CAPACITY);
    }

    // ------------------------------------------------------------------ persistence

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        carbonDioxide.writeTo(tag, "co2");
        water.writeTo(tag, "water");
        steam.writeTo(tag, "steam");
        tag.putInt("heat", heat);
        tag.putInt("pressure", pressure);
        tag.putBoolean("isOn", isOn);
        tag.putBoolean("redstonePowered", redstonePowered);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        carbonDioxide.readFrom(tag, "co2");
        water.readFrom(tag, "water");
        steam.readFrom(tag, "steam");
        heat = Math.max(0, Math.min(MAX_HEAT, tag.getInt("heat")));
        pressure = Math.max(0, Math.min(MAX_PRESSURE, tag.getInt("pressure")));
        isOn = tag.getBoolean("isOn");
        redstonePowered = tag.getBoolean("redstonePowered");
    }

    // ------------------------------------------------------------------ depleted mapping

    private static final Map<Item, RegistryObject<Item>> DEPLETED = buildDepleted();

    private static Map<Item, RegistryObject<Item>> buildDepleted() {
        Map<Item, RegistryObject<Item>> map = new HashMap<>();
        map.put(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get(),
            ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL_DEPLETED);
        map.put(ModItems.ROD_ZIRNOX_URANIUM_FUEL.get(), ModItems.ROD_ZIRNOX_URANIUM_FUEL_DEPLETED);
        map.put(ModItems.ROD_ZIRNOX_TH232.get(), ModItems.ROD_ZIRNOX_THORIUM_FUEL);
        map.put(ModItems.ROD_ZIRNOX_THORIUM_FUEL.get(), ModItems.ROD_ZIRNOX_THORIUM_FUEL_DEPLETED);
        map.put(ModItems.ROD_ZIRNOX_MOX_FUEL.get(), ModItems.ROD_ZIRNOX_MOX_FUEL_DEPLETED);
        map.put(ModItems.ROD_ZIRNOX_PLUTONIUM_FUEL.get(), ModItems.ROD_ZIRNOX_PLUTONIUM_FUEL_DEPLETED);
        map.put(ModItems.ROD_ZIRNOX_U233_FUEL.get(), ModItems.ROD_ZIRNOX_U233_FUEL_DEPLETED);
        map.put(ModItems.ROD_ZIRNOX_U235_FUEL.get(), ModItems.ROD_ZIRNOX_U235_FUEL_DEPLETED);
        map.put(ModItems.ROD_ZIRNOX_LES_FUEL.get(), ModItems.ROD_ZIRNOX_LES_FUEL_DEPLETED);
        map.put(ModItems.ROD_ZIRNOX_LITHIUM.get(), ModItems.ROD_ZIRNOX_TRITIUM);
        map.put(ModItems.ROD_ZIRNOX_ZFB_MOX.get(), ModItems.ROD_ZIRNOX_ZFB_MOX_DEPLETED);
        return Map.copyOf(map);
    }

    private static ItemStack depletedOf(ZirnoxRodItem rod) {
        RegistryObject<Item> result = DEPLETED.get(rod);
        return result == null ? ItemStack.EMPTY : new ItemStack(result.get());
    }

    // ------------------------------------------------------------------ tanks view

    /** External fluid view: CO₂ and water fill only, superhot steam drains only. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 3; }

        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return switch (tank) {
                case 0 -> carbonDioxide.getFluidStack();
                case 1 -> water.getFluidStack();
                default -> steam.getFluidStack();
            };
        }

        @Override public int getTankCapacity(int tank) {
            return switch (tank) {
                case 0 -> CO2_CAPACITY;
                case 1 -> WATER_CAPACITY;
                default -> STEAM_CAPACITY;
            };
        }

        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return switch (tank) {
                case 0 -> carbonDioxide.isFluidValid(0, stack);
                case 1 -> water.isFluidValid(0, stack);
                default -> false;
            };
        }

        @Override public int fill(FluidStack resource, FluidAction action) {
            int filled = carbonDioxide.fillInternal(resource, action);
            if (filled > 0) dirty = true;
            if (filled >= resource.getAmount()) return filled;
            FluidStack rest = resource.copy();
            rest.setAmount(resource.getAmount() - filled);
            int more = water.fillInternal(rest, action);
            if (more > 0) dirty = true;
            return filled + more;
        }

        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack drained = steam.drainInternal(resource, action);
            if (!drained.isEmpty()) dirty = true;
            return drained;
        }

        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack drained = steam.drainInternal(maxDrain, action);
            if (!drained.isEmpty()) dirty = true;
            return drained;
        }

        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "machine_zirnox"; }
    }
}
