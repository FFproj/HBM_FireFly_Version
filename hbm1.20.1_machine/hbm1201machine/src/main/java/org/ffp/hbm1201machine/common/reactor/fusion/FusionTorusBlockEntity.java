package org.ffp.hbm1201machine.common.reactor.fusion;

import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.menu.FusionTorusMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Fusion torus controller: four 4,000 mB tanks, klystron ignition, the ten plasma recipes, and
 * plasma distribution to receivers within 16 blocks. Old {@code TileEntityFusionTorus}.
 */
public class FusionTorusBlockEntity extends BlockEntity implements MenuProvider {

    public static final int TANK_CAPACITY = 4_000;
    public static final int RECEIVER_RANGE = 16;
    public static final float KELVIN = 273.0F;
    public static final float TEMPERATURE_TARGET = KELVIN - 150.0F;
    public static final float TEMP_CHANGE_PER_MB = 0.5F;
    public static final float TEMP_PASSIVE_HEATING = 2.5F;
    public static final float TEMP_CHANGE_MAX = 5.0F + TEMP_PASSIVE_HEATING;

    private final HbmFluidTank[] tanks = new HbmFluidTank[]{
        new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT),
        new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT),
        new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT),
        new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT),
        new HbmFluidTank(FluidIds.byNameOrWaterWithNamespace("perfluoromethyl_cold",
            "hbm1201resource"), TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT),
        new HbmFluidTank(FluidIds.byNameOrWaterWithNamespace("perfluoromethyl",
            "hbm1201resource"), TANK_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT)
    };
    private final IFluidHandler fluidHandler = FluidHandlers.of(List.of(tanks));
    private final LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> fluidHandler);
    private final ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> inventory);

    private final List<BlockPos> shells = new ArrayList<>();
    private boolean formed;
    private boolean ignited;
    private long klystronEnergy;
    private long plasmaEnergy;
    private double neutronFlux;
    private float r = 1.0F;
    private float g = 0.2F;
    private float b = 0.6F;
    private int progress;
    @Nullable
    private String recipeId;
    private List<BlockPos> receiverCache = List.of();
    private int receiverCacheTimer;
    private float temperature = KELVIN + 20.0F;
    private boolean lastIgnited;

    public FusionTorusBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUSION_TORUS.get(), pos, state);
    }

    public boolean formed() {
        return formed;
    }

    public void form(List<BlockPos> shellPositions) {
        shells.clear();
        shells.addAll(shellPositions);
        formed = true;
        setChanged();
    }

    /** Restore every shell cell to its component block. */
    public void deform() {
        if (!formed) return;
        formed = false;
        Block component = org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_COMPONENT.get();
        for (BlockPos shell : shells) {
            if (level == null || !level.isLoaded(shell)) continue;
            BlockState state = level.getBlockState(shell);
            if (!(state.getBlock() instanceof FusionTorusBlock)) continue;
            level.setBlock(shell, component.defaultBlockState()
                .setValue(FusionComponentBlock.VARIANT,
                    state.getValue(FusionTorusBlock.VARIANT)), 3);
        }
        shells.clear();
        setChanged();
    }

    public void addKlystronEnergy(long energy) {
        if (energy > 0) klystronEnergy += energy;
    }

    public HbmFluidTank tank(int index) {
        return tanks[index];
    }

    public boolean ignited() {
        return ignited;
    }

    public float red() {
        return r;
    }

    public float green() {
        return g;
    }

    public float blue() {
        return b;
    }

    public long plasmaEnergy() {
        return plasmaEnergy;
    }

    public long klystronEnergy() {
        return klystronEnergy;
    }

    public double neutronFlux() {
        return neutronFlux;
    }

    @Nullable
    public String recipeId() {
        return recipeId;
    }

    public void serverTick() {
        if (level == null || level.isClientSide || !formed) return;

        updateTemperature();
        FusionRecipes.Recipe recipe = findRecipe();
        long ignition = recipe == null ? 0L : recipe.ignition();
        ignited = recipe != null && cooled() && klystronEnergy >= ignition;
        plasmaEnergy = 0L;
        neutronFlux = 0.0D;

        if (ignited) {
            r = recipe.r();
            g = recipe.g();
            b = recipe.b();
            neutronFlux = recipe.neutronFlux();
            plasmaEnergy = recipe.outputTemp();
            recipeId = recipe.id();
            if (++progress >= FusionRecipes.DURATION) {
                progress = 0;
                consume(recipe);
            }
        } else {
            progress = 0;
            recipeId = null;
        }

        distribute();
        klystronEnergy = 0L;
        if (ignited != lastIgnited) {
            lastIgnited = ignited;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        if (ignited && level.getGameTime() % 40L == 0L) {
            level.playSound(null, worldPosition,
                org.ffp.hbm1201machine.common.init.ModSounds.FUSION_LOOP.get(),
                net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, 0.9F + level.random.nextFloat() * 0.2F);
        }
        if (level.getGameTime() % 20L == 0L) setChanged();
    }

    /** Old {@code TileEntityCooledBase}: passive heating to 293 K, coolant drains it to 123 K. */
    private void updateTemperature() {
        temperature += TEMP_PASSIVE_HEATING;
        if (temperature > KELVIN + 20.0F) temperature = KELVIN + 20.0F;
        if (temperature <= TEMPERATURE_TARGET) return;
        int cyclesTemp = (int) Math.ceil(
            Math.min(temperature - TEMPERATURE_TARGET, TEMP_CHANGE_MAX)
                / TEMP_CHANGE_PER_MB);
        int cyclesCool = tanks[4].getAmount();
        int cyclesHot = tanks[5].getCapacity() - tanks[5].getAmount();
        int cycles = Math.min(cyclesTemp, Math.min(cyclesCool, cyclesHot));
        if (cycles <= 0) return;
        tanks[4].setAmount(tanks[4].getAmount() - cycles);
        tanks[5].setAmount(tanks[5].getAmount() + cycles);
        temperature -= TEMP_CHANGE_PER_MB * cycles;
    }

    public boolean cooled() {
        return temperature <= TEMPERATURE_TARGET;
    }

    public float temperature() {
        return temperature;
    }

    @Nullable
    private FusionRecipes.Recipe findRecipe() {
        for (FusionRecipes.Recipe recipe : FusionRecipes.all()) {
            if (matches(recipe)) return recipe;
        }
        return null;
    }

    private boolean matches(FusionRecipes.Recipe recipe) {
        String[] fluids = recipe.inputFluids();
        if (fluids.length > 3) return false;
        for (int i = 0; i < fluids.length; i++) {
            Fluid fluid = tanks[i].getFluid();
            if (fluid == null || tanks[i].getAmount() <= 0) return false;
            ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
            if (key == null || !fluids[i].equals(key.getPath())) return false;
        }
        // Tanks above the recipe's input count must be empty so recipes cannot overlap.
        for (int i = fluids.length; i < 3; i++) {
            if (tanks[i].getAmount() > 0) return false;
        }
        String[] outputs = recipe.outputFluids();
        if (outputs.length > 1) return false;
        if (outputs.length == 1) {
            Fluid out = tanks[3].getFluid();
            if (tanks[3].getAmount() > 0) {
                ResourceLocation key = ForgeRegistries.FLUIDS.getKey(out);
                if (key == null || !outputs[0].equals(key.getPath())) return false;
            }
            if (tanks[3].getAmount() + recipe.outputAmounts()[0] > TANK_CAPACITY) return false;
        }
        return true;
    }

    private void consume(FusionRecipes.Recipe recipe) {
        for (int i = 0; i < recipe.inputFluids().length; i++) {
            if (tanks[i].getAmount() < recipe.inputAmounts()[i]) return;
        }
        for (int i = 0; i < recipe.inputFluids().length; i++) {
            tanks[i].setAmount(tanks[i].getAmount() - recipe.inputAmounts()[i]);
        }
        if (recipe.outputFluids().length == 1) {
            Fluid out = FluidIds.byNameOrWaterWithNamespace(recipe.outputFluids()[0],
                "hbm1201resource");
            tanks[3].setFluid(out);
            tanks[3].setAmount(tanks[3].getAmount() + recipe.outputAmounts()[0]);
        }
        if (recipe.outputItem() != null && !recipe.outputItem().isEmpty()) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(recipe.outputItem()));
            if (item != null) {
                ItemStack out = new ItemStack(item, recipe.outputItemCount());
                ItemStack slot = inventory.getStackInSlot(0);
                if (slot.isEmpty()) {
                    inventory.setStackInSlot(0, out);
                } else if (ItemStack.isSameItemSameTags(slot, out)
                    && slot.getCount() + out.getCount() <= slot.getMaxStackSize()) {
                    slot.grow(out.getCount());
                    inventory.setStackInSlot(0, slot);
                }
            }
        }
        setChanged();
    }

    private void distribute() {
        if (plasmaEnergy <= 0L || !(level instanceof ServerLevel server)) return;
        if (--receiverCacheTimer <= 0) {
            receiverCacheTimer = 20;
            List<BlockPos> found = new ArrayList<>();
            BlockPos min = worldPosition.offset(-RECEIVER_RANGE, -RECEIVER_RANGE, -RECEIVER_RANGE);
            BlockPos max = worldPosition.offset(RECEIVER_RANGE, RECEIVER_RANGE, RECEIVER_RANGE);
            for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
                if (server.getBlockEntity(pos) instanceof IFusionReceiver) {
                    found.add(pos.immutable());
                }
            }
            receiverCache = List.copyOf(found);
        }
        if (receiverCache.isEmpty()) return;
        int count = receiverCache.size();
        double intensity;
        if (count <= 1) intensity = 1.0D;
        else if (count == 2) intensity = 0.625D;
        else if (count == 3) intensity = 0.5D;
        else intensity = 0.4375D;
        long each = (long) Math.ceil(plasmaEnergy * intensity);
        for (BlockPos pos : receiverCache) {
            if (!(server.getBlockEntity(pos) instanceof IFusionReceiver receiver)) continue;
            receiver.receiveFusionPower(each, neutronFlux, r, g, b);
        }
    }

    // --- capabilities --------------------------------------------------------------------------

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

    public IFluidHandler fluidHandler() {
        return fluidHandler;
    }

    public LazyOptional<IFluidHandler> fluidCapability() {
        return fluidCapability;
    }

    public LazyOptional<IItemHandler> itemCapability() {
        return itemCapability;
    }

    // --- persistence ---------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("fusionFormed", formed);
        for (int i = 0; i < tanks.length; i++) tanks[i].writeTo(tag, "fusionTank" + i);
        tag.put("fusionItems", inventory.serializeNBT());
        ListTag list = new ListTag();
        for (BlockPos shell : shells) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", shell.asLong());
            list.add(entry);
        }
        tag.put("fusionShells", list);
        tag.putInt("fusionProgress", progress);
        tag.putLong("fusionKlystron", klystronEnergy);
        tag.putFloat("fusionTemperature", temperature);
        tag.putBoolean("fusionIgnited", ignited);
        tag.putFloat("fusionR", r);
        tag.putFloat("fusionG", g);
        tag.putFloat("fusionB", b);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        formed = tag.getBoolean("fusionFormed");
        for (int i = 0; i < tanks.length; i++) tanks[i].readFrom(tag, "fusionTank" + i);
        if (tag.contains("fusionItems")) inventory.deserializeNBT(tag.getCompound("fusionItems"));
        shells.clear();
        ListTag list = tag.getList("fusionShells", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            shells.add(BlockPos.of(list.getCompound(i).getLong("pos")));
        }
        progress = tag.getInt("fusionProgress");
        klystronEnergy = tag.getLong("fusionKlystron");
        temperature = tag.contains("fusionTemperature") ? tag.getFloat("fusionTemperature")
            : KELVIN + 20.0F;
        ignited = tag.getBoolean("fusionIgnited");
        if (tag.contains("fusionR")) {
            r = tag.getFloat("fusionR");
            g = tag.getFloat("fusionG");
            b = tag.getFloat("fusionB");
        }
    }

    // --- menu ----------------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.fusion_torus");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FusionTorusMenu(id, inventory, this);
    }
}
