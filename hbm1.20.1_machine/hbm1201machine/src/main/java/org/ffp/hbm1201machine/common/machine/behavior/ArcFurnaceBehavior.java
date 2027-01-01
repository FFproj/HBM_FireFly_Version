package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.api.material.CrucibleUtil;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.menu.ArcFurnaceMenu;
import org.ffp.hbm1201machine.common.recipe.ArcFurnaceRecipe;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.common.item.LegacyArcElectrodeItem;
import org.ffp.hbm1201resource.common.item.LegacyBurntElectrodeItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Arc furnace, solid-mode first version:
 * <ul>
 *   <li>slots 0-2 are reserved for electrodes (visual only for now);</li>
 *   <li>slot 3 battery, slot 4 speed upgrade;</li>
 *   <li>slots 5-24 inputs, 25-29 outputs;</li>
 *   <li>FE 2.5M buffer, 1000*5^speed FE/t, duration 400/(2*speed+1) ticks;</li>
 *   <li>recipes come from datapack JSON ({@code hbm1201machine:arc_furnace}).</li>
 * </ul>
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (CMD-265): the base class owns energy,
 * progress and output blocking. This subclass keeps recipe selection (any input slot, output must
 * fit) and electrode wear, and maps {@code status() == WORKING} onto the old {@code progressing}
 * flag for the render state.
 *
 * <p>Liquid/electrode-depletion modes are intentionally not ported yet.
 */
public final class ArcFurnaceBehavior extends ProcessingMachineBehavior
    implements MachineRenderStateSource {

    public static final String MACHINE = "machine_arc_furnace";
    public static final int SLOT_COUNT = 30;
    public static final int BATTERY = 3;
    public static final int UPGRADE = 4;
    public static final int INPUT_START = 5;
    public static final int INPUT_COUNT = 20;
    public static final int OUTPUT_START = 25;
    public static final int OUTPUT_COUNT = 5;

    public static final int BASE_DURATION = 400;
    public static final int BASE_ENERGY = 1_000;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot < 3) return stack.getItem() instanceof LegacyArcElectrodeItem;
            if (slot == BATTERY) return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            if (slot == UPGRADE) return stack.getItem() instanceof UpgradeItem;
            return slot >= INPUT_START && slot < INPUT_START + INPUT_COUNT;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY || slot == UPGRADE ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = buildSided();

    /**
     * Old {@code TileEntityMachineArcFurnaceLarge#getAccessibleSlotsFromSide} exposed electrodes
     * 0-2, inputs 5-24 and outputs 25-29 on every side (side argument ignored). Battery slots 3-4
     * were not accessible; our upgrade slot is an addition and stays GUI-only too.
     */
    private SidedItemHandler buildSided() {
        SidedItemHandler.Builder b = SidedItemHandler.builder(inventory);
        for (Direction side : Direction.values()) {
            b.insert(side, 0, 1, 2)
                .insertRange(side, INPUT_START, INPUT_START + INPUT_COUNT)
                .extractRange(side, OUTPUT_START, OUTPUT_START + OUTPUT_COUNT);
        }
        return b.build();
    }

    private final SimpleContainer recipeInput = new SimpleContainer(1);
    @Nullable
    private ArcFurnaceRecipe recipe;
    private int recipeSlot = -1;
    private boolean dirty;
    /** Old {@code liquids}: molten output buffer poured to a crucible/basin in front. */
    private final List<MaterialStack> molten = new ArrayList<>();
    private int pourParticleTicks;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int speedLevel() {
        return MachineUpgrades.level(inventory, new int[]{UPGRADE}, UpgradeType.SPEED);
    }

    // --- ProcessingMachineBehavior hooks -----------------------------------------------------

    @Override
    protected int baseDuration(MachineHost host) {
        return BASE_DURATION;
    }

    @Override
    protected double energyPerTick(MachineHost host) {
        // Old formula: 1000 * 5^speed.
        return BASE_ENERGY * Math.pow(5, speedLevel());
    }

    /** Old code kept progress when the buffer ran dry (default pause semantics). */
    @Override
    protected boolean redstonePaused(MachineHost host) {
        return false;
    }

    @Override
    protected boolean canProcess(MachineHost host) {
        Level level = host.getLevel();
        if (level == null) return false;
        setDuration(Math.max(1, BASE_DURATION / (speedLevel() * 2 + 1)));

        if (!hasElectrodes()) {
            recipe = null;
            recipeSlot = -1;
            return false;
        }
        if (recipe == null || !isStillValid(level)) {
            if (!selectRecipe(level)) return false;
        }
        return true;
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        if (recipe == null) return false;
        if (recipe.hasSolidOutput()) {
            Level level = host.getLevel();
            return level != null && canOutput(recipe.getResultItem(level.registryAccess()));
        }
        return recipe.hasMoltenOutput() && molten.isEmpty();
    }

    @Override
    protected void finishProcess(MachineHost host) {
        Level level = host.getLevel();
        if (level != null) {
            complete(level);
            // Old TileEntityMachineArcFurnaceLarge: SOOT 10 per completed operation.
            PollutionSystem.add(level, host.getBlockPos(), PollutionType.SOOT, 10.0F);
        }
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        dischargeBattery(be);
        super.serverTick(be);
        pourMolten(level, be);
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /** Old liquids pour: front face at 2.875 blocks, 6-block drop, 72 quanta (one ingot) per tick. */
    private void pourMolten(Level level, MachineHost be) {
        if (molten.isEmpty()) return;
        BlockPos pos = be.getBlockPos();
        BlockState state = level.getBlockState(pos);
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
        Vec3 start = new Vec3(
            pos.getX() + 0.5D + facing.getStepX() * 2.875D,
            pos.getY() + 1.25D,
            pos.getZ() + 0.5D + facing.getStepZ() * 2.875D);
        CrucibleUtil.PourTarget target = CrucibleUtil.getPouringTarget(level, start, 6.0D);
        if (target.acceptor() == null) return;
        int before = 0;
        for (MaterialStack stack : molten) before += stack.amount();
        CrucibleUtil.pourFullStack(level, start, 6.0D, true, molten, MaterialShape.INGOT.quanta());
        molten.removeIf(MaterialStack::isEmpty);
        int after = 0;
        for (MaterialStack stack : molten) after += stack.amount();
        if (after != before) {
            dirty = true;
            if (level instanceof ServerLevel server && target.hit() != null
                && ++pourParticleTicks % 2 == 0) {
                Vec3 hit = target.hit().getLocation();
                server.sendParticles(ParticleTypes.LAVA, hit.x, hit.y + 0.05D, hit.z,
                    1, 0.05D, 0.0D, 0.05D, 0.0D);
            }
        }
    }

    // --- MachineRenderStateSource: arc furnace descriptor state (分析/144) ---

    /** Old {@code ELECTRODE_NONE/FRESH/USED/DEPLETED} = 0..3. */
    private int electrodeState(int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack.getItem() instanceof LegacyBurntElectrodeItem) return 3;
        if (stack.getItem() instanceof LegacyArcElectrodeItem) {
            return status() == MachineStatus.WORKING || LegacyArcElectrodeItem.getDurability(stack) > 0
                ? 2 : 1;
        }
        return 0;
    }

    /** Mirrors old {@code hasMaterial}: any input slot holds something. */
    private boolean hasInputMaterial() {
        for (int i = INPUT_START; i < INPUT_START + INPUT_COUNT; i++) {
            if (!inventory.getStackInSlot(i).isEmpty()) return true;
        }
        return false;
    }

    @Override
    public boolean renderWorking() {
        return status() == MachineStatus.WORKING;
    }

    @Override
    public int renderProgress() {
        return progress();
    }

    @Override
    public int renderDuration() {
        return duration() > 0 ? duration() : BASE_DURATION;
    }

    /**
     * Old lid is closed (0) while the furnace is progressing and opens (1) when it cannot work,
     * i.e. {@code lid} is the inverse of the processing flag (RenderArcFurnace translations).
     */
    @Override
    public float renderLid() {
        return status() == MachineStatus.WORKING ? 0.0F : 1.0F;
    }

    @Override
    public int renderSpeed() {
        // Old lid rate is 60 / (upgrade * 0.5 + 1) ticks; the client uses this as the level.
        return speedLevel();
    }

    @Override
    public int[] renderAux() {
        return new int[]{
            electrodeState(0),
            electrodeState(1),
            electrodeState(2),
            status() == MachineStatus.WORKING ? 1 : 0,
            hasInputMaterial() ? 1 : 0
        };
    }

    // --- recipe selection / completion --------------------------------------------------------

    private boolean selectRecipe(Level level) {
        for (int i = INPUT_START; i < INPUT_START + INPUT_COUNT; i++) {
            ItemStack input = inventory.getStackInSlot(i);
            if (input.isEmpty()) continue;
            recipeInput.setItem(0, input);
            Optional<ArcFurnaceRecipe> found =
                level.getRecipeManager().getRecipeFor(ModRecipeTypes.ARC_FURNACE.get(), recipeInput, level);
            if (found.isPresent() && canAccept(found.get(), level)) {
                recipe = found.get();
                recipeSlot = i;
                return true;
            }
        }
        recipe = null;
        recipeSlot = -1;
        return false;
    }

    private boolean canAccept(ArcFurnaceRecipe candidate, Level level) {
        if (candidate.hasSolidOutput()) {
            return canOutput(candidate.getResultItem(level.registryAccess()));
        }
        return candidate.hasMoltenOutput() && molten.isEmpty();
    }

    private boolean isStillValid(Level level) {
        if (recipeSlot < INPUT_START || recipeSlot >= INPUT_START + INPUT_COUNT) return false;
        ItemStack input = inventory.getStackInSlot(recipeSlot);
        if (input.isEmpty()) return false;
        recipeInput.setItem(0, input);
        return recipe != null && level.getRecipeManager()
            .getRecipeFor(ModRecipeTypes.ARC_FURNACE.get(), recipeInput, level)
            .map(found -> found.getId().equals(recipe.getId())).orElse(false);
    }

    private void complete(Level level) {
        if (recipe == null || recipeSlot < 0) return;
        ItemStack input = inventory.getStackInSlot(recipeSlot);
        if (input.isEmpty()) return;
        boolean solid = recipe.hasSolidOutput();
        ItemStack result = recipe.getResultItem(level.registryAccess()).copy();
        List<MaterialStack> moltenOut = recipe.moltenOutputs();
        input.shrink(1);
        inventory.setStackInSlot(recipeSlot, input.isEmpty() ? ItemStack.EMPTY : input);
        if (solid) {
            addOutput(result);
        } else {
            for (MaterialStack stack : moltenOut) CrucibleUtil.add(molten, stack);
        }
        damageElectrodes();
        recipe = null;
        recipeSlot = -1;
    }

    private boolean hasElectrodes() {
        for (int i = 0; i < 3; i++) {
            if (!(inventory.getStackInSlot(i).getItem() instanceof LegacyArcElectrodeItem)) return false;
        }
        return true;
    }

    /** Old process(): one durability point per completed operation, then melt to burnt. */
    private void damageElectrodes() {
        for (int i = 0; i < 3; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!(stack.getItem() instanceof LegacyArcElectrodeItem electrode)) continue;
            if (LegacyArcElectrodeItem.damage(stack, electrode.maxDurability())) {
                Item burnt = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation(Hbm1201resource.MODID, electrode.burntId()));
                inventory.setStackInSlot(i, burnt == null ? ItemStack.EMPTY : new ItemStack(burnt));
            } else {
                inventory.setStackInSlot(i, stack);
            }
        }
    }

    private boolean canOutput(ItemStack result) {
        if (result.isEmpty()) return false;
        for (int i = OUTPUT_START; i < OUTPUT_START + OUTPUT_COUNT; i++) {
            ItemStack out = inventory.getStackInSlot(i);
            if (out.isEmpty()) return true;
            if (ItemStack.isSameItemSameTags(out, result)
                && out.getCount() + result.getCount() <= out.getMaxStackSize()) return true;
        }
        return false;
    }

    private void addOutput(ItemStack result) {
        for (int i = OUTPUT_START; i < OUTPUT_START + OUTPUT_COUNT; i++) {
            ItemStack out = inventory.getStackInSlot(i);
            if (out.isEmpty()) {
                inventory.setStackInSlot(i, result.copy());
                return;
            }
            if (ItemStack.isSameItemSameTags(out, result)
                && out.getCount() + result.getCount() <= out.getMaxStackSize()) {
                out.grow(result.getCount());
                inventory.setStackInSlot(i, out);
                return;
            }
        }
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY, stack);
        }
    }

    @Override
    public ItemStackHandler itemHandler() {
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
        return new ArcFurnaceMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        // Legacy root key kept for old saves and external tools.
        tag.putInt("progress", progress());
        ListTag moltenTag = new ListTag();
        for (MaterialStack stack : molten) moltenTag.add(stack.save());
        tag.put("molten", moltenTag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        molten.clear();
        if (tag.contains("molten")) {
            ListTag moltenTag = tag.getList("molten", CompoundTag.TAG_COMPOUND);
            for (int i = 0; i < moltenTag.size(); i++) {
                MaterialStack stack = MaterialStack.load(moltenTag.getCompound(i));
                if (stack != null && !stack.isEmpty()) CrucibleUtil.add(molten, stack);
            }
        }
        if (tag.contains("processing")) {
            super.load(tag, be);
        } else {
            setProgress(Math.max(0, tag.getInt("progress")));
        }
    }
}
