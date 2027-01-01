package org.ffp.hbm1201machine.common.reactor.icf;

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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.IcfMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code TileEntityICF}: 12 slots (five inputs, the active slot, five outputs, one coolant
 * identifier), a generic coolant/hot pair (six old heatable fluids) and a stellar-flux output.
 */
public class IcfBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOT_INPUT_FIRST = 0;
    public static final int SLOT_INPUT_LAST = 4;
    public static final int SLOT_PELLET = 5;
    public static final int SLOT_OUTPUT_FIRST = 6;
    public static final int SLOT_OUTPUT_LAST = 10;
    public static final int SLOT_IDENTIFIER = 11;
    /** Old name kept for menus: the first depleted-pellet output slot. */
    public static final int SLOT_DEPLETED = SLOT_OUTPUT_FIRST;

    public static final int COOLANT_CAPACITY = 512_000;
    public static final int FLUX_CAPACITY = 24_000;
    public static final double MAX_HEAT = 1_000_000_000_000.0D;

    private final HbmFluidTank sodium = new HbmFluidTank(null, COOLANT_CAPACITY, 2,
        HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank sodiumHot = new HbmFluidTank(null, COOLANT_CAPACITY, 2,
        HbmFluidTank.Mode.OUTPUT);
    private final HbmFluidTank stellarFlux = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("stellar_flux", "hbm1201resource"),
        FLUX_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final IFluidHandler handler = FluidHandlers.of(List.of(sodium, sodiumHot,
        stellarFlux));
    private final LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> handler);
    private final ItemStackHandler inventory = new ItemStackHandler(12) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot <= SLOT_PELLET) return stack.getItem() instanceof IcfPelletItem;
            if (slot == SLOT_IDENTIFIER) return stack.getItem() instanceof FluidIdentifierItem;
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> inventory);

    private long laser;
    private double heat;
    private long heatup;
    private Fluid coolant = fluid("sodium");
    @Nullable
    private BlockPos chamberOrigin;
    @Nullable
    private Direction chamberFacing;

    public IcfBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICF.get(), pos, state);
        sodium.setFluid(coolant);
        sodiumHot.setFluid(fluid("sodium_hot"));
    }

    private static Fluid fluid(String name) {
        return FluidIds.byNameOrWaterWithNamespace(name, "hbm1201resource");
    }

    public void addLaser(long value) {
        if (value > 0L) laser += value;
    }

    public long laser() {
        return laser;
    }

    public double heat() {
        return heat;
    }

    public long heatup() {
        return heatup;
    }

    public HbmFluidTank sodiumTank() {
        return sodium;
    }

    public HbmFluidTank sodiumHotTank() {
        return sodiumHot;
    }

    public HbmFluidTank fluxTank() {
        return stellarFlux;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public Fluid coolant() {
        return coolant;
    }

    public void setChamber(BlockPos origin, Direction facing) {
        chamberOrigin = origin.immutable();
        chamberFacing = facing;
        setChanged();
    }

    public boolean hasChamber() {
        return chamberOrigin != null && chamberFacing != null;
    }

    /** Restores the hollow 17x7x5 shell (base components + air) when the core is removed. */
    public void restoreChamber() {
        if (level == null || level.isClientSide || chamberOrigin == null
            || chamberFacing == null) return;
        Direction back = chamberFacing.getOpposite();
        Direction right = chamberFacing.getClockWise();
        for (int depth = 0; depth < IcfStructBlockEntity.LENGTH; depth++) {
            for (int side = -IcfStructBlockEntity.HALF_WIDTH;
                 side <= IcfStructBlockEntity.HALF_WIDTH; side++) {
                for (int height = -IcfStructBlockEntity.HALF_HEIGHT;
                     height <= IcfStructBlockEntity.HALF_HEIGHT; height++) {
                    BlockPos pos = chamberOrigin.relative(back, depth)
                        .relative(right, side).above(height);
                    if (pos.equals(chamberOrigin)) continue;
                    boolean wall = depth == 0 || depth == IcfStructBlockEntity.LENGTH - 1
                        || Math.abs(side) == IcfStructBlockEntity.HALF_WIDTH
                        || Math.abs(height) == IcfStructBlockEntity.HALF_HEIGHT;
                    level.setBlock(pos, wall
                        ? ModBlocks.ICF_COMPONENT.get().defaultBlockState()
                        : Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        chamberOrigin = null;
        chamberFacing = null;
        setChanged();
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        ensureTankTypes();
        applyIdentifier();
        ejectDepleted();
        insertFresh();

        long inputLaser = laser;
        laser = 0L;
        heatup = 0L;

        ItemStack pellet = inventory.getStackInSlot(SLOT_PELLET);
        if (!pellet.isEmpty() && pellet.getItem() instanceof IcfPelletItem) {
            if (IcfPelletItem.difficulty(pellet) <= inputLaser) {
                heatup = IcfPelletItem.react(pellet, inputLaser);
                heat += heatup;
                int flux = (int) Math.ceil(heat * 10.0D / MAX_HEAT);
                if (flux > 0) {
                    stellarFlux.setFluid(fluid("stellar_flux"));
                    stellarFlux.setAmount(Math.min(FLUX_CAPACITY,
                        stellarFlux.getAmount() + flux));
                }
                if (IcfPelletItem.depletion(pellet) >= IcfPelletItem.maxDepletion(pellet)) {
                    // Old flow: the depleted pellet sits in the active slot for one tick, then
                    // ejectDepleted() moves it into the first empty output slot.
                    inventory.setStackInSlot(SLOT_PELLET, new ItemStack(
                        ModItems.ICF_PELLET_DEPLETED.get()));
                }
            }
        }
        if (heatup == 0L) heat += inputLaser * 0.25D;

        cool();
        heat *= 0.999D;
        if (heat > MAX_HEAT) heat = MAX_HEAT;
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

    private void ensureTankTypes() {
        CoolantSpec spec = coolantSpec(coolant);
        if (spec == null) return;
        if (sodium.getAmount() == 0 && sodium.getFluid() == null) sodium.setFluid(spec.in());
        if (sodiumHot.getAmount() == 0) sodiumHot.setFluid(spec.out());
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(SLOT_IDENTIFIER);
        if (!(identifier.getItem() instanceof FluidIdentifierItem)) return;
        Fluid selected = FluidIdentifierItem.selectedFluid(identifier);
        CoolantSpec spec = coolantSpec(selected);
        if (spec == null || FluidIds.isSame(coolant, spec.in())) return;
        if (sodium.getAmount() > 0 || sodiumHot.getAmount() > 0) return;
        coolant = spec.in();
        sodium.setFluid(spec.in());
        sodiumHot.setFluid(spec.out());
        setChanged();
    }

    private void ejectDepleted() {
        ItemStack active = inventory.getStackInSlot(SLOT_PELLET);
        if (active.getItem() != ModItems.ICF_PELLET_DEPLETED.get()) return;
        for (int slot = SLOT_OUTPUT_FIRST; slot <= SLOT_OUTPUT_LAST; slot++) {
            if (inventory.getStackInSlot(slot).isEmpty()) {
                inventory.setStackInSlot(slot, active.copy());
                inventory.setStackInSlot(SLOT_PELLET, ItemStack.EMPTY);
                return;
            }
        }
    }

    private void insertFresh() {
        if (!inventory.getStackInSlot(SLOT_PELLET).isEmpty()) return;
        for (int slot = SLOT_INPUT_FIRST; slot <= SLOT_INPUT_LAST; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.getItem() instanceof IcfPelletItem) {
                inventory.setStackInSlot(SLOT_PELLET, stack.copy());
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
                return;
            }
        }
    }

    private void cool() {
        CoolantSpec spec = coolantSpec(sodium.getFluid());
        if (spec == null) spec = coolantSpec(coolant);
        if (spec == null) return;
        if (sodiumHot.getAmount() == 0) sodiumHot.setFluid(spec.out());
        if (!FluidIds.isSame(sodiumHot.getFluid(), spec.out())) return;

        int heatCycles = (int) Math.min(heat / 4.0D / spec.heatReq() * spec.efficiency(),
            heat / spec.heatReq());
        int cycles = Math.min(heatCycles,
            Math.min(sodium.getAmount(), sodiumHot.getCapacity() - sodiumHot.getAmount()));
        if (cycles <= 0) return;
        heat -= (double) spec.heatReq() * cycles;
        sodium.setAmount(sodium.getAmount() - cycles);
        sodiumHot.setAmount(sodiumHot.getAmount() + cycles);
    }

    private static boolean same(Fluid fluid, String name) {
        return FluidIds.isSame(fluid, fluid(name));
    }

    @Nullable
    private static CoolantSpec coolantSpec(@Nullable Fluid fluid) {
        if (fluid == null) return null;
        if (same(fluid, "sodium")) {
            return new CoolantSpec(fluid("sodium"), fluid("sodium_hot"), 400, 3.0D);
        }
        if (same(fluid, "coolant")) {
            return new CoolantSpec(fluid("coolant"), fluid("coolant_hot"), 300, 1.0D);
        }
        if (same(fluid, "perfluoromethyl")) {
            return new CoolantSpec(fluid("perfluoromethyl"), fluid("perfluoromethyl_hot"),
                300, 1.0D);
        }
        if (same(fluid, "mug")) {
            return new CoolantSpec(fluid("mug"), fluid("mug_hot"), 400, 1.25D);
        }
        if (same(fluid, "blood")) {
            return new CoolantSpec(fluid("blood"), fluid("blood_hot"), 500, 1.25D);
        }
        if (same(fluid, "lead")) {
            return new CoolantSpec(fluid("lead"), fluid("lead_hot"), 800, 4.0D);
        }
        return null;
    }

    private record CoolantSpec(Fluid in, Fluid out, int heatReq, double efficiency) {
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) return fluidCapability.cast();
        if (capability == ForgeCapabilities.ITEM_HANDLER) return itemCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidCapability.invalidate();
        itemCapability.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("icfLaser", laser);
        tag.putDouble("icfHeat", heat);
        tag.putString("icfCoolant", FluidIds.nameOf(coolant));
        if (chamberOrigin != null) tag.putLong("icfChamberPos", chamberOrigin.asLong());
        if (chamberFacing != null) tag.putString("icfChamberFacing", chamberFacing.getName());
        tag.put("icfItems", inventory.serializeNBT());
        sodium.writeTo(tag, "icfSodium");
        sodiumHot.writeTo(tag, "icfSodiumHot");
        stellarFlux.writeTo(tag, "icfFlux");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        laser = tag.getLong("icfLaser");
        heat = tag.getDouble("icfHeat");
        if (tag.contains("icfCoolant")) {
            Fluid loaded = FluidIds.byName(tag.getString("icfCoolant"));
            if (loaded != null) coolant = loaded;
        }
        if (tag.contains("icfChamberPos")) chamberOrigin = BlockPos.of(tag.getLong("icfChamberPos"));
        if (tag.contains("icfChamberFacing")) {
            chamberFacing = Direction.byName(tag.getString("icfChamberFacing"));
        }
        if (tag.contains("icfItems")) inventory.deserializeNBT(tag.getCompound("icfItems"));
        sodium.readFrom(tag, "icfSodium");
        sodiumHot.readFrom(tag, "icfSodiumHot");
        stellarFlux.readFrom(tag, "icfFlux");
        if (sodium.getFluid() == null) sodium.setFluid(coolant);
        CoolantSpec spec = coolantSpec(coolant);
        if (spec != null && sodiumHot.getFluid() == null) sodiumHot.setFluid(spec.out());
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.icf");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new IcfMenu(id, inventory, this);
    }
}
