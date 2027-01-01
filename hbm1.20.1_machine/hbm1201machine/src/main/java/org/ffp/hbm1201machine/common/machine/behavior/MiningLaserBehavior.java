package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.menu.MiningLaserMenu;
import org.ffp.hbm1201machine.common.recipe.ShredderRecipe;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Mining laser, ported from {@code TileEntityMachineMiningLaser}:
 * <ul>
 *   <li>30 slots: 0 battery, 1-8 upgrades, 9-29 output;</li>
 *   <li>100,000,000 FE buffer, 10,000 FE/t per cycle; OVERDRIVE adds cycles;</li>
 *   <li>holds a 64,000 mB oil output tank; mined {@code ore_bedrock_oil} becomes 500 mB oil;</li>
 *   <li>scans the 3x3 column below the machine, one layer at a time, and slowly breaks the first
 *       breakable block; SPEED shortens the break, EFFECT widens the scan, FORTUNE/SILK_TOUCH
 *       change the drops, POWER reduces consumption;</li>
 *   <li>SMELTER/SHREDDER/NULLIFIER convert or void drops; CENTRIFUGE/CRYSTALLIZER stay on normal
 *       drops until those recipe systems exist;</li>
 *   <li>redstone on the four side conduit positions pauses the laser; the GUI button toggles
 *       {@code isOn}.</li>
 * </ul>
 *
 * <p>The Pivot/Laser aiming and the spiral beam are rendered by
 * {@code LaserAimController}; barricade damming of fluids and the CE/CR upgrade paths are not
 * ported yet.
 */
public final class MiningLaserBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "machine_mining_laser";

    public static final int BATTERY = 0;
    public static final int UPGRADE_START = 1;
    public static final int UPGRADE_END = 8;
    public static final int OUTPUT_START = 9;
    public static final int OUTPUT_END = 29;
    public static final int SLOT_COUNT = 30;

    public static final long MAX_POWER = 100_000_000L;
    public static final int CONSUMPTION = 10_000;
    public static final int TANK_CAPACITY = 64_000;
    public static final int OIL_PER_ORE = 500;

    public static final int BUTTON_TOGGLE = 0;

    private static final int MAX_RANGE = 25;

    private final HbmFluidTank tank = new HbmFluidTank(ResourceFluids.byId("oil"),
        TANK_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final IFluidHandler fluidHandler = FluidHandlers.of(List.of(tank));

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == BATTERY) {
                return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            }
            if (slot >= UPGRADE_START && slot <= UPGRADE_END) {
                return stack.getItem() instanceof UpgradeItem;
            }
            return false; // output slots are take-only
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SimpleContainer recipeInput = new SimpleContainer(1);

    private boolean isOn;
    private boolean redstonePowered;
    private boolean beam;
    private boolean hasTarget;
    @Nullable
    private BlockPos machinePos;
    private int targetX;
    private int targetY;
    private int targetZ;
    private int lastTargetX;
    private int lastTargetY;
    private int lastTargetZ;
    /** Old {@code breakProgress}: 0..1 towards the next block. */
    private double breakProgress;
    private BlockPos lastPartialPos;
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

    public void toggle() {
        isOn = !isOn;
        dirty = true;
    }

    public boolean isBeam() {
        return beam;
    }

    public double progress() {
        return breakProgress;
    }

    public int range() {
        return Math.min(MAX_RANGE, 1 + upgradeLevel("EFFECT") * 2);
    }

    public int consumption() {
        int speed = upgradeLevel("SPEED");
        int power = upgradeLevel("POWER");
        return CONSUMPTION - (CONSUMPTION * power / 16) + (CONSUMPTION * speed / 16);
    }

    // --- tick -----------------------------------------------------------------------------------

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        machinePos = be.getBlockPos().immutable();
        if (!hasTarget) {
            // Point straight down before the first scan finds a block (old renderer used stale
            // targetX/Z = 0 and aimed diagonally at the world origin). Initialise once only: the
            // scan must be able to descend past the machine's own shell on later ticks.
            targetX = machinePos.getX();
            targetY = machinePos.getY() - 2;
            targetZ = machinePos.getZ();
            hasTarget = true;
        }
        dischargeBattery(be);

        boolean powered = isRedstonePowered(level, be.getBlockPos());
        if (powered != redstonePowered) {
            redstonePowered = powered;
            dirty = true;
        }

        boolean shouldRun = isOn && !redstonePowered;
        int beforeTargetX = targetX;
        int beforeTargetY = targetY;
        int beforeTargetZ = targetZ;
        boolean beforeBeam = beam;
        double beforeProgress = breakProgress;

        if (shouldRun) {
            if (lastTargetX != targetX || lastTargetY != targetY || lastTargetZ != targetZ) {
                breakProgress = 0.0D;
                clearPartialBreak(level);
            }
            int cycles = 1 + upgradeLevel("OVERDRIVE");
            int speed = 1 + upgradeLevel("SPEED");
            int consumption = consumption();
            for (int i = 0; i < cycles; i++) {
                if (be.getEnergyStoredLong() < consumption) {
                    beam = false;
                    break;
                }
                be.extractEnergyLong(consumption);
                if (targetY <= 0) targetY = be.getBlockPos().getY() - 2;
                scan(level, be.getBlockPos(), range());
                processTarget(level, speed);
            }
            if (level instanceof ServerLevel server) fillAdjacentContainers(server, be.getBlockPos());
        } else {
            targetY = be.getBlockPos().getY() - 2;
            beam = false;
        }
        lastTargetX = targetX;
        lastTargetY = targetY;
        lastTargetZ = targetZ;

        if (beforeTargetX != targetX || beforeTargetY != targetY || beforeTargetZ != targetZ
            || beforeBeam != beam || beforeProgress != breakProgress) {
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private boolean isRedstonePowered(Level level, BlockPos master) {
        if (level.hasNeighborSignal(master)) return true;
        return level.hasNeighborSignal(master.offset(2, 0, 0))
            || level.hasNeighborSignal(master.offset(-2, 0, 0))
            || level.hasNeighborSignal(master.offset(0, 0, 2))
            || level.hasNeighborSignal(master.offset(0, 0, -2));
    }

    private void processTarget(Level level, int speed) {
        BlockPos pos = new BlockPos(targetX, targetY, targetZ);
        BlockState state = level.getBlockState(pos);

        if (!state.getFluidState().isEmpty()) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            clearPartialBreak(level);
            return;
        }

        if (!beam || !canBreak(level, pos, state)) return;

        double hardness = state.getDestroySpeed(level, pos);
        if (hardness <= 0.0F) {
            breakTarget(level, pos);
            return;
        }

        breakProgress += speed / (hardness * 15.0D);
        if (level instanceof ServerLevel server) {
            server.destroyBlockProgress(-1, pos, (int) Math.floor(Math.min(breakProgress, 1.0D) * 10));
            lastPartialPos = pos;
        }
        if (breakProgress >= 1.0D) {
            breakTarget(level, pos);
        }
    }

    private void scan(Level level, BlockPos master, int range) {
        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                BlockPos pos = master.offset(x, targetY - master.getY(), z);
                BlockState state = level.getBlockState(pos);
                if (!state.getFluidState().isEmpty()) continue;
                if (canBreak(level, pos, state)) {
                    targetX = pos.getX();
                    targetZ = pos.getZ();
                    beam = true;
                    hasTarget = true;
                    return;
                }
            }
        }
        beam = false;
        targetY--;
    }

    private boolean canBreak(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (state.isAir() || block == Blocks.BEDROCK) return false;
        // Never mine the laser's own shell: the old model's emitter was a render part below the
        // core, but here those cells are real sliced-machine blocks.
        if (block instanceof SlicedMachinePartBlock) return false;
        return state.getDestroySpeed(level, pos) >= 0.0F;
    }

    private void clearPartialBreak(Level level) {
        if (lastPartialPos != null && level instanceof ServerLevel server) {
            server.destroyBlockProgress(-1, lastPartialPos, -1);
            lastPartialPos = null;
        }
    }

    private void breakTarget(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        List<ItemStack> drops = dropsFor(level, pos, state);

        level.destroyBlock(pos, false);
        clearPartialBreak(level);
        breakProgress = 0.0D;

        for (ItemStack stack : drops) {
            ItemStack result = transformDrop(level, stack);
            if (result.isEmpty()) continue;
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, result));
        }

        suckDrops(level);
        if (hasUpgrade("SCREM") && level instanceof ServerLevel server) {
            // Old TileEntityMachineMiningLaser.doesScream(): volume 2000 (effectively global).
            server.playSound(null, pos,
                org.ffp.hbm1201machine.common.init.ModSounds.SCREM.get(),
                net.minecraft.sounds.SoundSource.BLOCKS, 2000.0F, 1.0F);
        }
    }

    private List<ItemStack> dropsFor(Level level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel server)) return List.of();
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        if (hasUpgrade("SILK_TOUCH")) {
            tool.enchant(Enchantments.SILK_TOUCH, 1);
        } else {
            int fortune = upgradeLevel("FORTUNE");
            if (fortune > 0) tool.enchant(Enchantments.BLOCK_FORTUNE, fortune);
        }
        LootParams.Builder params = new LootParams.Builder(server)
            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
            .withParameter(LootContextParams.TOOL, tool);
        return state.getDrops(params);
    }

    /** Applies the exclusive SMELTER/SHREDDER/NULLIFIER upgrades (CE/CR not ported yet). */
    private ItemStack transformDrop(Level level, ItemStack stack) {
        if (stack.isEmpty()) return stack;
        if (hasUpgrade("NULLIFIER") && isBadDrop(stack)) return ItemStack.EMPTY;

        if (hasUpgrade("SMELTER")) {
            SmeltingRecipe recipe = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack), level)
                .orElse(null);
            if (recipe != null) {
                ItemStack result = recipe.getResultItem(level.registryAccess()).copy();
                result.setCount(Math.min(result.getMaxStackSize(), stack.getCount()));
                return result;
            }
        }
        if (hasUpgrade("SHREDDER")) {
            ShredderRecipe recipe = level.getRecipeManager()
                .getRecipeFor(ModRecipeTypes.SHREDDER.get(), new SimpleContainer(stack), level)
                .orElse(null);
            if (recipe != null) {
                ItemStack result = recipe.result();
                result.setCount(Math.min(result.getMaxStackSize(), stack.getCount()));
                return result;
            }
        }
        return stack;
    }

    /** Old {@code bad} set: bulk stone-like drops the NULLIFIER voids. */
    private static boolean isBadDrop(ItemStack stack) {
        if (stack.is(Items.FLINT) || stack.is(Items.SNOWBALL) || stack.is(Items.WHEAT_SEEDS)) {
            return true;
        }
        Block block = Block.byItem(stack.getItem());
        if (block == Blocks.AIR) return false;
        return block == Blocks.DIRT
            || block == Blocks.STONE
            || block == Blocks.COBBLESTONE
            || block == Blocks.SAND
            || block == Blocks.SANDSTONE
            || block == Blocks.GRAVEL
            || block == ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm1201resource", "basalt"))
            || block == ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm1201resource", "stone_gneiss"));
    }

    /**
     * Old {@code suckDrops}: oil ore becomes 500 mB in the tank, everything else is pulled into
     * output slots 9-29; living entities at the target catch fire.
     */
    private void suckDrops(Level level) {
        AABB area = new AABB(targetX + 0.5D - 3.0D, targetY + 0.5D - 1.0D, targetZ + 0.5D - 3.0D,
            targetX + 0.5D + 3.0D, targetY + 0.5D + 1.0D, targetZ + 0.5D + 3.0D);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area)) {
            if (!item.isAlive()) continue;
            ItemStack stack = item.getItem();
            if (isOilOre(stack)) {
                tank.addInternal(Math.min(OIL_PER_ORE, TANK_CAPACITY - tank.getAmount()));
                item.discard();
                continue;
            }
            ItemStack remainder = insertOutput(stack.copy());
            if (remainder.isEmpty()) item.discard();
            else item.setItem(remainder);
        }

        AABB fire = new AABB(targetX, targetY, targetZ, targetX + 1, targetY + 1, targetZ + 1);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, fire)) {
            entity.setSecondsOnFire(5);
        }
    }

    private static boolean isOilOre(ItemStack stack) {
        Block oil = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm1201resource", "ore_bedrock_oil"));
        return oil != null && oil != Blocks.AIR && stack.is(oil.asItem());
    }

    /** Inserts into output slots 9-29; returns what did not fit. */
    private ItemStack insertOutput(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        // Fill existing equal stacks first, then empty slots (old tryAddItem semantics).
        for (int pass = 0; pass < 2; pass++) {
            for (int slot = OUTPUT_START; slot <= OUTPUT_END && !stack.isEmpty(); slot++) {
                ItemStack existing = inventory.getStackInSlot(slot);
                if (pass == 0) {
                    if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, stack)) continue;
                    int limit = Math.min(existing.getMaxStackSize(), inventory.getSlotLimit(slot));
                    int moved = Math.min(limit - existing.getCount(), stack.getCount());
                    if (moved <= 0) continue;
                    existing.grow(moved);
                    stack.shrink(moved);
                    inventory.setStackInSlot(slot, existing);
                } else if (existing.isEmpty()) {
                    int moved = Math.min(stack.getMaxStackSize(), stack.getCount());
                    ItemStack copy = stack.copy();
                    copy.setCount(moved);
                    inventory.setStackInSlot(slot, copy);
                    stack.shrink(moved);
                }
            }
        }
        return stack;
    }

    private void fillAdjacentContainers(ServerLevel level, BlockPos master) {
        BlockPos[] targets = {
            master.offset(2, 0, 0), master.offset(-2, 0, 0),
            master.offset(0, 0, 2), master.offset(0, 0, -2)
        };
        for (BlockPos pos : targets) {
            net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
            if (be == null) continue;
            IItemHandler handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
            if (handler == null) continue;
            for (int slot = OUTPUT_START; slot <= OUTPUT_END; slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (stack.isEmpty()) continue;
                inventory.setStackInSlot(slot, ItemHandlerHelper.insertItemStacked(handler, stack, false));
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

    private int upgradeLevel(String type) {
        int level = 0;
        for (int slot = UPGRADE_START; slot <= UPGRADE_END; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.getItem() instanceof UpgradeItem upgrade
                && type.equals(upgrade.upgradeType())) {
                level += upgrade.tier();
            }
        }
        return level;
    }

    private boolean hasUpgrade(String type) {
        for (int slot = UPGRADE_START; slot <= UPGRADE_END; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.getItem() instanceof UpgradeItem upgrade
                && type.equals(upgrade.upgradeType())) {
                return true;
            }
        }
        return false;
    }

    // --- render state (Pivot/Laser aiming + beam are drawn by LaserAimController) ---------------

    @Override
    public boolean renderWorking() {
        return isOn && !redstonePowered;
    }

    @Override
    public int renderProgress() {
        return 0;
    }

    @Override
    public int renderDuration() {
        return 0;
    }

    /**
     * aux[0..2] = target offset from the master + 64 (the packet only carries non-negative ints),
     * aux[3] = beam visible, aux[4] = switched on.
     */
    @Override
    public int[] renderAux() {
        if (machinePos == null) return new int[0];
        return new int[]{
            Math.max(0, targetX - machinePos.getX() + 64),
            Math.max(0, targetY - machinePos.getY() + 64),
            Math.max(0, targetZ - machinePos.getZ() + 64),
            beam ? 1 : 0,
            isOn ? 1 : 0
        };
    }

    // --- menu / capabilities --------------------------------------------------------------------

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return be instanceof MachineBlockEntity machine ? new MiningLaserMenu(windowId, inventory, machine) : null;
    }

    @Override
    public @Nullable IFluidHandler fluidHandler() {
        return fluidHandler;
    }

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable net.minecraft.core.Direction side) {
        return FluidPortRole.OUTPUT;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return List.of(ResourceFluids.byId("oil"));
    }

    @Override
    public Fluid fluidType() {
        return ResourceFluids.byId("oil");
    }

    @Override
    public List<Fluid> fluidTypes() {
        return List.of(ResourceFluids.byId("oil"));
    }

    @Override
    public @Nullable IItemHandler itemHandler() {
        return inventory;
    }

    // --- persistence ----------------------------------------------------------------------------

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "oil");
        tag.putBoolean("on", isOn);
        tag.putInt("targetX", targetX);
        tag.putInt("targetY", targetY);
        tag.putInt("targetZ", targetZ);
        tag.putInt("lastTargetX", lastTargetX);
        tag.putInt("lastTargetY", lastTargetY);
        tag.putInt("lastTargetZ", lastTargetZ);
        tag.putBoolean("beam", beam);
        tag.putDouble("progress", breakProgress);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "oil");
        isOn = tag.getBoolean("on");
        targetX = tag.getInt("targetX");
        targetY = tag.getInt("targetY");
        targetZ = tag.getInt("targetZ");
        lastTargetX = tag.getInt("lastTargetX");
        lastTargetY = tag.getInt("lastTargetY");
        lastTargetZ = tag.getInt("lastTargetZ");
        beam = tag.getBoolean("beam");
        breakProgress = tag.getDouble("progress");
        redstonePowered = false;
    }
}
