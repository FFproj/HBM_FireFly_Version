package org.ffp.hbm1201machine.common.reactor.pwr;

import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.PwrMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Old {@code TileEntityPWRController}: a flood-filled solid reactor core. Every interior and
 * casing cell becomes a {@link PwrPartBlock}; the controller keeps the heat/flux/fuel state and
 * proxies items and coolant through {@code pwr_port} cells.
 */
public class PwrControllerBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity
    implements MenuProvider {

    public static final int SLOT_FUEL = 0;
    public static final int SLOT_HOT = 1;
    public static final int SLOT_FLUID = 2;
    public static final int COOLANT_CAPACITY = 128_000;
    public static final long CORE_HEAT_CAPACITY_BASE = 10_000_000L;
    public static final long HULL_HEAT_CAPACITY_BASE = 10_000_000L;
    public static final long CORE_HEAT_CAPACITY_PER_HEATSINK =
        CORE_HEAT_CAPACITY_BASE / 20L;
    public static final int MAX_HEATSINKS = 80;
    public static final int MAX_SIZE = 4_096;
    public static final int WALK_RANGE = 15;

    /** One assembled cell: its position and the original block it restores to. */
    public record Part(BlockPos pos, PwrPartBlock.Variant variant) {
    }

    private final ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == SLOT_FUEL) {
                return stack.getItem() instanceof PwrFuelItem fuel
                    && fuel.stage() == PwrFuelItem.Stage.FRESH;
            }
            if (slot == SLOT_FLUID) return stack.getItem() instanceof FluidIdentifierItem;
            return false;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == SLOT_FLUID ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> inventory);

    private final HbmFluidTank coolant =
        new HbmFluidTank(null, COOLANT_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank hot =
        new HbmFluidTank(null, COOLANT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final IFluidHandler fluidHandler = FluidHandlers.both(coolant, hot);
    private final LazyOptional<IFluidHandler> fluidCapability =
        LazyOptional.of(() -> fluidHandler);

    private final List<Part> parts = new ArrayList<>();
    private final List<BlockPos> rods = new ArrayList<>();

    private boolean assembled;
    private long coreHeat;
    private long hullHeat;
    private double flux;
    private double rodLevel = 100.0D;
    private double rodTarget = 100.0D;
    private double progress;
    private double processTime;
    private int typeLoaded = -1;
    private int amountLoaded;
    private int rodCount;
    private int connections;
    private int connectionsControlled;
    private int heatexCount;
    private int heatsinkCount;
    private int channelCount;
    private int sourceCount;
    private long coreHeatCapacity = CORE_HEAT_CAPACITY_BASE;
    private int unloadDelay;

    public PwrControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PWR_CONTROLLER.get(), pos, state);
    }

    // --- accessors -----------------------------------------------------------------------------

    public boolean assembled() {
        return assembled;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank coolantTank() {
        return coolant;
    }

    public HbmFluidTank hotTank() {
        return hot;
    }

    public IItemHandler itemHandler() {
        return inventory;
    }

    public IFluidHandler fluidHandler() {
        return fluidHandler;
    }

    public LazyOptional<IItemHandler> itemCapability() {
        return itemCapability;
    }

    public LazyOptional<IFluidHandler> fluidCapability() {
        return fluidCapability;
    }

    public long coreHeat() {
        return coreHeat;
    }

    public long hullHeat() {
        return hullHeat;
    }

    public long coreHeatCapacity() {
        return coreHeatCapacity;
    }

    public long hullHeatCapacity() {
        return HULL_HEAT_CAPACITY_BASE;
    }

    public double flux() {
        return flux;
    }

    public double rodLevel() {
        return rodLevel;
    }

    public double rodTarget() {
        return rodTarget;
    }

    public double progress() {
        return progress;
    }

    public double processTime() {
        return processTime;
    }

    public int amountLoaded() {
        return amountLoaded;
    }

    public int rodCount() {
        return rodCount;
    }

    public int fuelIndex() {
        return typeLoaded;
    }

    public List<BlockPos> rods() {
        return List.copyOf(rods);
    }

    public List<Part> parts() {
        return List.copyOf(parts);
    }

    public void setRodTarget(double value) {
        rodTarget = Math.max(0.0D, Math.min(100.0D, value));
        setChanged();
    }

    // --- assembly ------------------------------------------------------------------------------

    /**
     * Flood-fill assembly, started at the cell behind the controller's front face. The controller
     * itself is seeded so the fill skips it when it reaches the wall again.
     */
    public boolean assemble(ServerLevel level, @Nullable Player player) {
        if (assembled) return true;
        Direction facing = facing(level);
        BlockPos start = worldPosition.relative(facing.getOpposite());
        Map<BlockPos, BlockState> map = new HashMap<>();
        map.put(worldPosition, getBlockState());
        if (!floodFill(level, start, map)) {
            error(player, "Invalid reactor interior");
            return false;
        }

        int fuelCells = 0;
        int sources = 0;
        for (Map.Entry<BlockPos, BlockState> entry : map.entrySet()) {
            PwrPartBlock.Variant variant = PwrPartBlock.Variant.of(entry.getValue());
            if (variant == PwrPartBlock.Variant.FUEL) fuelCells++;
            if (variant == PwrPartBlock.Variant.NEUTRON_SOURCE) sources++;
        }
        if (fuelCells == 0) {
            error(player, "Fuel rods required");
            return false;
        }
        if (sources == 0) {
            error(player, "Neutron sources required");
            return false;
        }

        List<Part> built = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> entry : map.entrySet()) {
            if (entry.getKey().equals(worldPosition)) continue;
            PwrPartBlock.Variant variant = PwrPartBlock.Variant.of(entry.getValue());
            if (variant == null) {
                error(player, "Non-reactor block");
                return false;
            }
            built.add(new Part(entry.getKey().immutable(), variant));
        }

        Block partBlock = org.ffp.hbm1201machine.common.init.ModBlocks.PWR_BLOCK.get();
        for (Part part : built) {
            level.setBlock(part.pos(),
                partBlock.defaultBlockState().setValue(PwrPartBlock.VARIANT, part.variant()), 3);
            if (level.getBlockEntity(part.pos()) instanceof PwrPartBlockEntity be) {
                be.setCore(worldPosition);
            }
        }

        parts.clear();
        parts.addAll(built);
        rods.clear();
        setup(map);
        assembled = true;
        setChanged();
        return true;
    }

    private boolean floodFill(Level level, BlockPos pos, Map<BlockPos, BlockState> map) {
        if (map.containsKey(pos)) return true;
        if (map.size() >= MAX_SIZE) return false;
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof PwrControllerBlock) return true;
        PwrPartBlock.Variant variant = PwrPartBlock.Variant.of(state);
        if (variant == null) return false;
        map.put(pos.immutable(), state);
        if (variant == PwrPartBlock.Variant.CASING
            || variant == PwrPartBlock.Variant.REFLECTOR
            || variant == PwrPartBlock.Variant.PORT) {
            return true;
        }
        for (Direction dir : Direction.values()) {
            if (!floodFill(level, pos.relative(dir), map)) return false;
        }
        return true;
    }

    private void setup(Map<BlockPos, BlockState> map) {
        rodCount = 0;
        connections = 0;
        connectionsControlled = 0;
        heatexCount = 0;
        heatsinkCount = 0;
        channelCount = 0;
        sourceCount = 0;
        rods.clear();

        int doubleConnections = 0;
        int doubleControlled = 0;
        for (Map.Entry<BlockPos, BlockState> entry : map.entrySet()) {
            PwrPartBlock.Variant variant = PwrPartBlock.Variant.of(entry.getValue());
            if (variant == null) continue;
            switch (variant) {
                case FUEL -> {
                    rodCount++;
                    rods.add(entry.getKey().immutable());
                }
                case HEATEX -> heatexCount++;
                case CHANNEL -> channelCount++;
                case HEATSINK -> heatsinkCount++;
                case NEUTRON_SOURCE -> sourceCount++;
                default -> {
                }
            }
        }
        heatsinkCount = Math.min(heatsinkCount, MAX_HEATSINKS);
        coreHeatCapacity = CORE_HEAT_CAPACITY_BASE
            + (long) heatsinkCount * CORE_HEAT_CAPACITY_PER_HEATSINK;

        for (BlockPos rod : rods) {
            for (Direction dir : Direction.values()) {
                boolean controlled = false;
                for (int i = 1; i < WALK_RANGE + 1; i++) {
                    BlockPos check = rod.relative(dir, i);
                    BlockState state = map.get(check);
                    if (state == null) break;
                    PwrPartBlock.Variant variant = PwrPartBlock.Variant.of(state);
                    if (variant == PwrPartBlock.Variant.CASING) break;
                    if (variant == PwrPartBlock.Variant.CONTROL) controlled = true;
                    if (variant == PwrPartBlock.Variant.FUEL) {
                        if (controlled) doubleControlled++;
                        else doubleConnections++;
                        break;
                    }
                    if (variant == PwrPartBlock.Variant.REFLECTOR) {
                        if (controlled) doubleControlled += 2;
                        else doubleConnections += 2;
                        break;
                    }
                }
            }
        }
        connections = doubleConnections / 2;
        connectionsControlled = doubleControlled / 2;
    }

    /** Restore every cell except {@code keep} (the cell the player is breaking right now). */
    public void disassembleExcept(BlockPos keep) {
        disassemble(keep);
    }

    /** Restore every cell (controller broken, reactor fissioned apart). */
    public void disassembleAll() {
        disassemble(null);
    }

    private void disassemble(@Nullable BlockPos keep) {
        if (!assembled) return;
        List<Part> snapshot = new ArrayList<>(parts);
        assembled = false;
        parts.clear();
        rods.clear();
        rodCount = 0;
        connections = 0;
        connectionsControlled = 0;
        heatexCount = 0;
        heatsinkCount = 0;
        channelCount = 0;
        sourceCount = 0;
        for (Part part : snapshot) {
            if (keep != null && part.pos().equals(keep)) continue;
            if (level == null || !level.isLoaded(part.pos())) continue;
            level.setBlock(part.pos(), part.variant().state(), 3);
        }
        setChanged();
    }

    // --- tick ----------------------------------------------------------------------------------

    public void serverTick() {
        if (level == null || level.isClientSide || !assembled) return;

        if (unloadDelay > 0) unloadDelay--;
        if (!areaLoaded()) {
            unloadDelay = 60;
            return;
        }
        if (unloadDelay > 0) return;

        applyFluidIdentifier();
        loadFuel();

        double diff = rodLevel - rodTarget;
        if (diff < 1.0D && diff > -1.0D) rodLevel = rodTarget;
        if (rodTarget > rodLevel) rodLevel++;
        if (rodTarget < rodLevel) rodLevel--;

        double multiplier = 1.0D;
        PwrHeatTable.Step step = PwrHeatTable.forFluid(coolant.getFluid());
        if (step != null) multiplier = step.moderator();

        double newFlux = sourceCount * 20.0D;
        if (typeLoaded >= 0 && typeLoaded < PwrFuel.values().length && amountLoaded > 0) {
            PwrFuel fuel = PwrFuel.values()[typeLoaded];
            double usedRods = processMultiplier();
            double fluxPerRod = flux / rodCount;
            double outputPerRod = fuel.output(fluxPerRod);
            double totalOutput = outputPerRod * amountLoaded * usedRods;
            double totalHeat = totalOutput * fuel.heatEmission();
            if (coolant.getAmount() > 0) totalHeat *= multiplier;

            coreHeat += (long) totalHeat;
            newFlux += totalOutput;
            processTime = fuel.yield();
            progress += totalOutput;
            if (progress >= processTime) {
                progress -= processTime;
                ItemStack hotStack = hotFuelStack(typeLoaded);
                if (!hotStack.isEmpty()) {
                    // Old code always depletes a rod when the progress bar completes; a full
                    // output slot still consumes the fuel, so keep the same behaviour.
                    ItemStack out = inventory.getStackInSlot(SLOT_HOT);
                    if (out.isEmpty()) {
                        inventory.setStackInSlot(SLOT_HOT, hotStack);
                    } else if (ItemStack.isSameItemSameTags(out, hotStack)
                        && out.getCount() < out.getMaxStackSize()) {
                        out.grow(1);
                        inventory.setStackInSlot(SLOT_HOT, out);
                    }
                }
                amountLoaded--;
            }
        }
        if (amountLoaded <= 0) typeLoaded = -1;
        if (amountLoaded > rodCount) amountLoaded = rodCount;

        double rodsForCoolant = rodCount + Math.ceil(heatsinkCount / 4.0D);
        if (rodsForCoolant <= 0.0D) rodsForCoolant = 1.0D;
        double approach = xOverE(heatexCount * 5.0D / rodsForCoolant, 2.0D) / 2.0D;
        long average = (coreHeat + hullHeat) / 2L;
        coreHeat -= (long) ((coreHeat - average) * approach);
        hullHeat -= (long) ((hullHeat - average) * approach);

        updateCoolant(rodsForCoolant);

        coreHeat = (long) (coreHeat * 0.999D);
        hullHeat = (long) (hullHeat * 0.999D);
        flux = newFlux;
        if (coolant.getAmount() > 0) flux *= multiplier;

        if (coreHeat > coreHeatCapacity) {
            meltdown();
            return;
        }
        if (level.getGameTime() % 20L == 0L) setChanged();
    }

    private void loadFuel() {
        ItemStack input = inventory.getStackInSlot(SLOT_FUEL);
        if (input.isEmpty() || !(input.getItem() instanceof PwrFuelItem fuelItem)
            || fuelItem.stage() != PwrFuelItem.Stage.FRESH) {
            return;
        }
        int ordinal = fuelItem.fuel().ordinal();
        if ((typeLoaded == -1 || amountLoaded <= 0)) {
            typeLoaded = ordinal;
            amountLoaded++;
            input.shrink(1);
            inventory.setStackInSlot(SLOT_FUEL, input.isEmpty() ? ItemStack.EMPTY : input);
        } else if (typeLoaded == ordinal && amountLoaded < rodCount) {
            amountLoaded++;
            input.shrink(1);
            inventory.setStackInSlot(SLOT_FUEL, input.isEmpty() ? ItemStack.EMPTY : input);
        }
    }

    private void applyFluidIdentifier() {
        if (amountLoaded > 0) return;
        ItemStack identifier = inventory.getStackInSlot(SLOT_FLUID);
        if (identifier.isEmpty() || !(identifier.getItem() instanceof FluidIdentifierItem item)) {
            return;
        }
        Fluid selected = FluidIdentifierItem.selectedFluid(identifier);
        if (selected != null) coolant.setFluid(selected);
    }

    private void updateCoolant(double rodsForCoolant) {
        PwrHeatTable.Step step = PwrHeatTable.forFluid(coolant.getFluid());
        if (step == null) {
            coolant.setFluid(null);
            hot.setFluid(null);
            return;
        }
        Fluid out = PwrHeatTable.output(step);
        if (out != null) hot.setFluid(out);

        double coolingEff = channelCount / rodsForCoolant * 0.1D;
        if (coolingEff > 1.0D) coolingEff = 1.0D;
        long heatToUse = (long) Math.min(
            Math.min((double) hullHeat, hullHeat * coolingEff * step.efficiency()),
            2_000_000_000.0D);
        int coolCycles = coolant.getAmount() / step.amountIn();
        int hotCycles = (hot.getCapacity() - hot.getAmount()) / step.amountOut();
        int heatCycles = (int) (heatToUse / step.heat());
        int cycles = Math.min(coolCycles, Math.min(hotCycles, heatCycles));
        if (cycles <= 0) return;

        hullHeat -= (long) step.heat() * cycles;
        coolant.setAmount(coolant.getAmount() - step.amountIn() * cycles);
        hot.setAmount(hot.getAmount() + step.amountOut() * cycles);
    }

    private double processMultiplier() {
        double totalConnections = connections
            + connectionsControlled * (1.0D - rodLevel / 100.0D);
        return connectionFunction(totalConnections);
    }

    private static double connectionFunction(double connections) {
        return connections / 10.0D * (1.0D - xOverE(connections, 300.0D))
            + connections / 150.0D * xOverE(connections, 300.0D);
    }

    private static double xOverE(double x, double d) {
        return 1.0D - Math.pow(Math.E, -x / d);
    }

    private boolean areaLoaded() {
        if (!(level instanceof ServerLevel server)) return false;
        // The controller only ticks while its own chunk is loaded. The old ±2-chunk pre-check
        // paused physics for reactors near an unloaded neighbour chunk; restoring cells already
        // checks isLoaded, so the narrow check is enough here.
        return server.getChunkSource().hasChunk(worldPosition.getX() >> 4,
            worldPosition.getZ() >> 4);
    }

    private void meltdown() {
        if (!(level instanceof ServerLevel server)) return;
        List<Part> snapshot = new ArrayList<>(parts);
        List<BlockPos> rodSnapshot = new ArrayList<>(rods);
        assembled = false;
        parts.clear();
        rods.clear();
        rodCount = 0;

        server.removeBlock(worldPosition, false);
        Block corium = ForgeRegistries.BLOCKS.getValue(
            new ResourceLocation("hbm1201nuclear", "block_corium"));
        if (corium == null) corium = Blocks.LAVA;
        for (BlockPos rod : rodSnapshot) {
            server.setBlock(rod, corium.defaultBlockState(), 3);
        }
        for (Part part : snapshot) {
            if (rodSnapshot.contains(part.pos())) continue;
            if (!server.isLoaded(part.pos())) continue;
            server.setBlock(part.pos(), part.variant().state(), 3);
        }

        double x = 0.0D;
        double y = 0.0D;
        double z = 0.0D;
        int count = 0;
        for (BlockPos rod : rodSnapshot) {
            x += rod.getX() + 0.5D;
            y += rod.getY() + 0.5D;
            z += rod.getZ() + 0.5D;
            count++;
        }
        if (count == 0) return;
        server.explode(null, x / count, y / count, z / count, 15.0F,
            Level.ExplosionInteraction.TNT);
    }

    private Direction facing(Level level) {
        BlockState state = level.getBlockState(worldPosition);
        if (state.hasProperty(PwrControllerBlock.FACING)) {
            return state.getValue(PwrControllerBlock.FACING);
        }
        return Direction.NORTH;
    }

    private ItemStack hotFuelStack(int ordinal) {
        if (ordinal < 0 || ordinal >= PwrFuel.values().length) return ItemStack.EMPTY;
        PwrFuel fuel = PwrFuel.values()[ordinal];
        var item = org.ffp.hbm1201machine.common.init.ModItems.PWR_FUEL_HOT.get(fuel.id());
        if (item == null) return ItemStack.EMPTY;
        return new ItemStack(item.get());
    }

    private static void error(@Nullable Player player, String message) {
        if (player != null) player.displayClientMessage(Component.literal(message), false);
    }

    // --- capabilities --------------------------------------------------------------------------

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return itemCapability.cast();
        }
        if (capability == ForgeCapabilities.FLUID_HANDLER) {
            return fluidCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemCapability.invalidate();
        fluidCapability.invalidate();
    }

    // --- persistence ---------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("pwrAssembled", assembled);
        tag.putLong("pwrCoreHeat", coreHeat);
        tag.putLong("pwrHullHeat", hullHeat);
        tag.putDouble("pwrFlux", flux);
        tag.putDouble("pwrRodLevel", rodLevel);
        tag.putDouble("pwrRodTarget", rodTarget);
        tag.putDouble("pwrProgress", progress);
        tag.putDouble("pwrProcessTime", processTime);
        tag.putInt("pwrTypeLoaded", typeLoaded);
        tag.putInt("pwrAmountLoaded", amountLoaded);
        tag.putInt("pwrRodCount", rodCount);
        tag.putInt("pwrConnections", connections);
        tag.putInt("pwrConnectionsControlled", connectionsControlled);
        tag.putInt("pwrHeatex", heatexCount);
        tag.putInt("pwrHeatsink", heatsinkCount);
        tag.putInt("pwrChannel", channelCount);
        tag.putInt("pwrSource", sourceCount);
        tag.putLong("pwrCapacity", coreHeatCapacity);
        tag.put("pwrInventory", inventory.serializeNBT());
        coolant.writeTo(tag, "pwrCoolant");
        hot.writeTo(tag, "pwrHot");

        ListTag partList = new ListTag();
        for (Part part : parts) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", part.pos().asLong());
            entry.putString("variant", part.variant().id());
            partList.add(entry);
        }
        tag.put("pwrParts", partList);

        ListTag rodList = new ListTag();
        for (BlockPos rod : rods) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", rod.asLong());
            rodList.add(entry);
        }
        tag.put("pwrRods", rodList);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        assembled = tag.getBoolean("pwrAssembled");
        coreHeat = tag.getLong("pwrCoreHeat");
        hullHeat = tag.getLong("pwrHullHeat");
        flux = tag.getDouble("pwrFlux");
        rodLevel = tag.getDouble("pwrRodLevel");
        rodTarget = tag.getDouble("pwrRodTarget");
        progress = tag.getDouble("pwrProgress");
        processTime = tag.getDouble("pwrProcessTime");
        typeLoaded = tag.getInt("pwrTypeLoaded");
        amountLoaded = tag.getInt("pwrAmountLoaded");
        rodCount = tag.getInt("pwrRodCount");
        connections = tag.getInt("pwrConnections");
        connectionsControlled = tag.getInt("pwrConnectionsControlled");
        heatexCount = tag.getInt("pwrHeatex");
        heatsinkCount = tag.getInt("pwrHeatsink");
        channelCount = tag.getInt("pwrChannel");
        sourceCount = tag.getInt("pwrSource");
        coreHeatCapacity = Math.max(CORE_HEAT_CAPACITY_BASE, tag.getLong("pwrCapacity"));
        if (tag.contains("pwrInventory")) inventory.deserializeNBT(tag.getCompound("pwrInventory"));
        coolant.readFrom(tag, "pwrCoolant");
        hot.readFrom(tag, "pwrHot");

        parts.clear();
        ListTag partList = tag.getList("pwrParts", Tag.TAG_COMPOUND);
        for (int i = 0; i < partList.size(); i++) {
            CompoundTag entry = partList.getCompound(i);
            parts.add(new Part(BlockPos.of(entry.getLong("pos")),
                PwrPartBlock.Variant.byId(entry.getString("variant"))));
        }
        rods.clear();
        ListTag rodList = tag.getList("pwrRods", Tag.TAG_COMPOUND);
        for (int i = 0; i < rodList.size(); i++) {
            rods.add(BlockPos.of(rodList.getCompound(i).getLong("pos")));
        }
    }

    // --- menu ----------------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.pwr_controller");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PwrMenu(id, inventory, this);
    }

    /** Debug/selftest helper: the fuel catalog index of the loaded type. */
    public String loadedFuelId() {
        if (typeLoaded < 0 || typeLoaded >= PwrFuel.values().length) return "";
        return PwrFuel.values()[typeLoaded].id().toLowerCase(Locale.ROOT);
    }
}
