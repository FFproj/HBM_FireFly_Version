package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.MachinePlacement;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.ExcavatorMenu;
import org.ffp.hbm1201machine.common.recipe.ShredderRecipe;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.ffp.hbm1201resource.common.item.BedrockOreBaseItem;
import org.ffp.hbm1201resource.common.ore.BedrockOreDeposit;
import org.ffp.hbm1201resource.common.item.LegacyDrillbitItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Excavator, ported from {@code TileEntityMachineExcavator} (930 lines; 采矿批次 step 3).
 *
 * <ul>
 *   <li>14 slots: 0 battery, 1 fluid identifier, 2-3 upgrades, 4 drill bit, 5-13 output buffer;</li>
 *   <li>1,000,000 FE; {@code 10,000 * (1+SPEED) / (1+POWER)} FE/t; 16,000 mB input tank (acid,
 *       unused until bedrock acid requirements are ported);</li>
 *   <li>drills one layer at a time, starting one block below the lowest slice cell and going down
 *       to the world's minimum build height (1.20 bedrock, not the old absolute Y=0); EFFECT
 *       widens the rings (1, 3, 5, 7); SPEED scales the drill speed; the installed drill bit
 *       decides tier, fortune, vein-mining and silk-touch support;</li>
 *   <li>drops are crushed through {@code hbm1201machine:shredder} when crusher mode is on, and
 *       picked up into the 9-slot buffer (overflow spills into the world);</li>
 *   <li>any vanilla {@code minecraft:bedrock} block is treated as bedrock ore: it takes the
 *       6,000-tick hardness, and its deposit (resource / tier / acid) is derived from the block's
 *       chunk and coordinates by {@link BedrockOreDeposit}; the bedrock stays in place.</li>
 * </ul>
 *
 * <p>Deferred: walling ({@code barricade} block does not exist in this port yet), the
 * container/conveyor ejection at the drill's output side, and the drill/crusher/shaft render
 * animation.
 */
public final class ExcavatorBehavior implements MachineBehavior, StatusLineProvider,
    MachineRenderStateSource {

    public static final String MACHINE = "machine_excavator";

    public static final int BATTERY = 0;
    public static final int FLUID_ID = 1;
    public static final int UPGRADE_A = 2;
    public static final int UPGRADE_B = 3;
    public static final int DRILL_SLOT = 4;
    public static final int OUTPUT_START = 5;
    public static final int OUTPUT_END = 14; // exclusive
    public static final int SLOT_COUNT = 14;

    public static final long MAX_POWER = 1_000_000L;
    public static final int BASE_CONSUMPTION = 10_000;
    public static final int TANK_CAPACITY = 16_000;
    public static final int TANK_TIER = 2;
    public static final int BEDROCK_HARDNESS = 5 * 60 * 20;
    /**
     * The drill starts one block below the lowest occupied slice cell. The old TE used
     * {@code coreY - 4}; the port's model is anchored differently (slice minY = -1), so the
     * equivalent first target is {@code masterY + minY - 1}.
     */
    public static final int FIRST_TARGET_BELOW_SHELL = 1;
    public static final int CHUTE_TICKS = 40;

    public static final int BUTTON_DRILL = 0;
    public static final int BUTTON_CRUSHER = 1;
    public static final int BUTTON_WALLING = 2;
    public static final int BUTTON_VEIN = 3;
    public static final int BUTTON_SILK = 4;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == BATTERY) {
                return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            }
            if (slot == FLUID_ID) return stack.getItem() instanceof FluidIdentifierItem;
            if (slot == UPGRADE_A || slot == UPGRADE_B) return stack.getItem() instanceof UpgradeItem;
            if (slot == DRILL_SLOT) return stack.getItem() instanceof LegacyDrillbitItem;
            return false; // 5-13 are take-only output
        }

        @Override
        public int getSlotLimit(int slot) {
            if (slot <= DRILL_SLOT) return 1;
            return 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(BATTERY, FLUID_ID, UPGRADE_A, UPGRADE_B, DRILL_SLOT)
        .extractAllSides(OUTPUT_START, OUTPUT_START + 1, OUTPUT_START + 2,
            OUTPUT_START + 3, OUTPUT_START + 4, OUTPUT_START + 5, OUTPUT_START + 6,
            OUTPUT_START + 7, OUTPUT_START + 8)
        .build();

    /** Old {@code FluidTank(Fluids.NONE, 16_000)}: generic receiver, only used by acid ores. */
    private final HbmFluidTank tank = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.INPUT);
    private final SimpleContainer recipeInput = new SimpleContainer(1);

    private boolean enableDrill;
    private boolean enableCrusher;
    private boolean enableWalling;
    private boolean enableVeinMiner;
    private boolean enableSilkTouch;

    private boolean operational;
    private boolean bedrockDrilling;
    private int targetDepth;
    private int ticksWorked;
    private int chuteTimer;
    private int consumption = BASE_CONSUMPTION;
    private double drillSpeed = 1.0D;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank tank() { return tank; }

    public boolean enableDrill() { return enableDrill; }
    public boolean enableCrusher() { return enableCrusher; }
    public boolean enableWalling() { return enableWalling; }
    public boolean enableVeinMiner() { return enableVeinMiner; }
    public boolean enableSilkTouch() { return enableSilkTouch; }
    public boolean operational() { return operational; }
    public int targetDepth() { return targetDepth; }
    public int chuteTimer() { return chuteTimer; }
    public int consumption() { return consumption; }
    public int drillTier() {
        LegacyDrillbitItem drill = installedDrill();
        return drill == null ? 0 : drill.drillTier();
    }
    public int drillSpeedPercent() { return (int) Math.round(drillSpeed * 100.0D); }

    @Nullable
    public LegacyDrillbitItem installedDrill() {
        ItemStack stack = inventory.getStackInSlot(DRILL_SLOT);
        if (stack.getItem() instanceof LegacyDrillbitItem drill) return drill;
        return null;
    }

    public void toggle(int button) {
        switch (button) {
            case BUTTON_DRILL -> enableDrill = !enableDrill;
            case BUTTON_CRUSHER -> enableCrusher = !enableCrusher;
            case BUTTON_WALLING -> enableWalling = !enableWalling;
            case BUTTON_VEIN -> enableVeinMiner = !enableVeinMiner;
            case BUTTON_SILK -> enableSilkTouch = !enableSilkTouch;
            default -> { return; }
        }
        dirty = true;
    }

    // --- tick -----------------------------------------------------------------------------------

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        applyIdentifier();
        dischargeBattery(be);
        if (chuteTimer > 0) chuteTimer--;

        int speedLevel = upgradeLevel(UpgradeType.SPEED);
        int powerLevel = upgradeLevel(UpgradeType.POWER);
        int effectLevel = upgradeLevel(UpgradeType.EFFECT);
        consumption = BASE_CONSUMPTION * (1 + speedLevel) / (1 + powerLevel);

        LegacyDrillbitItem drill = installedDrill();
        boolean beforeOperational = operational;
        boolean beforeBedrock = bedrockDrilling;
        int beforeDepth = targetDepth;
        boolean beforeDrill = enableDrill;

        operational = false;
        if (enableDrill && drill != null && be.getEnergyStoredLong() >= consumption) {
            operational = true;
            be.extractEnergyLong(consumption);
            drillSpeed = drill.drillSpeed() * (1.0D + speedLevel / 2.0D);

            // 1.20's bedrock layer sits at the world's minimum build height, not at Y=0.
            int floorY = level.getMinBuildHeight();
            int maxDepth = firstTargetY(be) - floorY;
            if ((bedrockDrilling || targetDepth <= maxDepth)
                && tryDrill(level, be, 1 + effectLevel * 2, drill)) {
                targetDepth++;
                if (targetDepth > maxDepth) enableDrill = false;
            }
        } else {
            // Old behaviour: no drill / no power / switched off restarts from the top.
            targetDepth = 0;
        }

        if (beforeOperational != operational || beforeBedrock != bedrockDrilling
            || beforeDepth != targetDepth || beforeDrill != enableDrill) {
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /**
     * Old {@code tryDrill}: process rings from the inside out. Returns true when every ring is
     * ignorable, i.e. the drill may advance one layer. A ring with blocks keeps the drill at the
     * same depth until its accumulated hardness has been worked off.
     */
    private boolean tryDrill(Level level, MachineHost be, int radius, LegacyDrillbitItem drill) {
        int y = drillY(be);
        if (targetDepth == 0 || y <= level.getMinBuildHeight()) radius = 1;

        for (int ring = 1; ring <= radius; ring++) {
            boolean ignoreAll = true;
            float combinedHardness = 0.0F;
            BlockPos bedrockOre = null;
            bedrockDrilling = false;

            outer:
            for (int x = -ring; x <= ring; x++) {
                for (int z = -ring; z <= ring; z++) {
                    if (ring != 1 && Math.abs(x) != ring && Math.abs(z) != ring) continue;
                    BlockPos pos = new BlockPos(be.getBlockPos().getX() + x, y,
                        be.getBlockPos().getZ() + z);
                    BlockState state = level.getBlockState(pos);

                    if (state.is(Blocks.BEDROCK)) {
                        combinedHardness = BEDROCK_HARDNESS;
                        bedrockOre = pos;
                        bedrockDrilling = true;
                        enableCrusher = false;
                        ignoreAll = false;
                        break outer;
                    }
                    if (shouldIgnoreBlock(level, pos, state)) continue;
                    ignoreAll = false;
                    combinedHardness += Math.max(0.0F, state.getDestroySpeed(level, pos));
                }
            }

            if (!ignoreAll) {
                ticksWorked++;
                int ticksToWork = (int) Math.ceil(combinedHardness / Math.max(0.01D, drillSpeed));
                if (ticksWorked >= ticksToWork) {
                    if (bedrockOre == null) {
                        breakBlocks(level, be, ring, drill);
                        if (ring == radius) mineOuterOres(level, be, ring + 1, drill);
                        tryCollect(level, be, radius + 1);
                    } else {
                        collectBedrock(level, be, bedrockOre, drill);
                    }
                    ticksWorked = 0;
                }
                return false;
            }
            tryCollect(level, be, radius + 1);
        }

        ticksWorked = 0;
        return true;
    }

    /** World Y of the first drill target (the depth limit comes from the world minimum). */
    private int firstTargetY(MachineHost be) {
        return be.getBlockPos().getY()
            + MachinePlacement.sliceMinY(MACHINE) - FIRST_TARGET_BELOW_SHELL;
    }

    private int drillY(MachineHost be) {
        return firstTargetY(be) - targetDepth;
    }

    private void breakBlocks(Level level, MachineHost be, int ring, LegacyDrillbitItem drill) {
        int y = drillY(be);
        for (int x = -ring; x <= ring; x++) {
            for (int z = -ring; z <= ring; z++) {
                if (ring != 1 && Math.abs(x) != ring && Math.abs(z) != ring) continue;
                BlockPos pos = new BlockPos(be.getBlockPos().getX() + x, y,
                    be.getBlockPos().getZ() + z);
                if (!shouldIgnoreBlock(level, pos, level.getBlockState(pos))) {
                    tryMineAt(level, pos, drill);
                }
            }
        }
    }

    private void mineOuterOres(Level level, MachineHost be, int ring, LegacyDrillbitItem drill) {
        int y = drillY(be);
        for (int x = -ring; x <= ring; x++) {
            for (int z = -ring; z <= ring; z++) {
                if (ring != 1 && Math.abs(x) != ring && Math.abs(z) != ring) continue;
                BlockPos pos = new BlockPos(be.getBlockPos().getX() + x, y,
                    be.getBlockPos().getZ() + z);
                BlockState state = level.getBlockState(pos);
                if (shouldIgnoreBlock(level, pos, state)) continue;
                if (state.is(Tags.Blocks.ORES)) tryMineAt(level, pos, drill);
            }
        }
    }

    /** Old {@code tryMineAtLocation}: vein-mine an ore cluster when the drill supports it. */
    private void tryMineAt(Level level, BlockPos pos, LegacyDrillbitItem drill) {
        BlockState state = level.getBlockState(pos);
        if (enableVeinMiner && drill.veinMiner() && state.is(Tags.Blocks.ORES)) {
            breakRecursively(level, pos, state.getBlock(), 10, drill, new HashSet<>());
            return;
        }
        breakSingleBlock(level, pos, drill);
    }

    private void breakRecursively(Level level, BlockPos pos,
                                  net.minecraft.world.level.block.Block expected, int depth,
                                  LegacyDrillbitItem drill, Set<BlockPos> seen) {
        if (depth < 0 || !seen.add(pos)) return;
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() != expected) return;
        if (shouldIgnoreBlock(level, pos, state)) return;

        for (Direction dir : Direction.values()) {
            breakRecursively(level, pos.relative(dir), expected, depth - 1, drill, seen);
        }
        dropBlock(level, pos, state, drill);
    }

    /** Breaks one block and moves its (possibly crushed) drops into the 9-slot buffer. */
    private void breakSingleBlock(Level level, BlockPos pos, LegacyDrillbitItem drill) {
        dropBlock(level, pos, level.getBlockState(pos), drill);
    }

    private void dropBlock(Level level, BlockPos pos, BlockState state, LegacyDrillbitItem drill) {
        List<ItemStack> drops = dropsFor(level, pos, state, drill);
        level.destroyBlock(pos, false);
        chuteTimer = CHUTE_TICKS;

        for (ItemStack drop : drops) {
            ItemStack result = enableCrusher ? crush(level, drop) : drop;
            if (result.isEmpty()) continue;
            ItemStack remainder = insertOutput(result.copy());
            if (!remainder.isEmpty()) {
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                    pos.getZ() + 0.5D, remainder));
            }
        }
        dirty = true;
    }

    private List<ItemStack> dropsFor(Level level, BlockPos pos, BlockState state,
                                     LegacyDrillbitItem drill) {
        if (!(level instanceof ServerLevel server)) return List.of();
        // Netherite harvest level keeps obsidian-class blocks dropping like the old getDrops did.
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        boolean silk = enableSilkTouch && drill.silkTouch();
        if (silk) {
            tool.enchant(Enchantments.SILK_TOUCH, 1);
        } else if (drill.fortune() > 0) {
            tool.enchant(Enchantments.BLOCK_FORTUNE, drill.fortune());
        }
        LootParams.Builder params = new LootParams.Builder(server)
            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
            .withParameter(LootContextParams.TOOL, tool);
        return state.getDrops(params);
    }

    /** Old crusher mode: every drop goes through the shredder recipe; scrap means keep original. */
    private ItemStack crush(Level level, ItemStack drop) {
        recipeInput.setItem(0, drop);
        ShredderRecipe recipe = level.getRecipeManager()
            .getRecipeFor(ModRecipeTypes.SHREDDER.get(), recipeInput, level).orElse(null);
        if (recipe == null) return drop;
        ItemStack result = recipe.result().copy();
        if (result.isEmpty()) return drop;
        ItemStack scrap = ModItems.LEGACY_M2_ITEMS.get("scrap") == null
            ? ItemStack.EMPTY : new ItemStack(ModItems.LEGACY_M2_ITEMS.get("scrap").get());
        if (!scrap.isEmpty() && ItemStack.isSameItemSameTags(result, scrap)) return drop;
        result.setCount(Math.min(result.getMaxStackSize(), result.getCount() * drop.getCount()));
        return result;
    }

    /**
     * Old {@code collectBedrock}: leaves the bedrock in place, resolves the coordinate-derived
     * deposit, checks the drill tier and acid requirement (consuming the fluid), copies the
     * resource and stamps the column's six-channel density with the drill fortune multiplier
     * ({@code 1 + fortune * 0.1}).
     */
    private void collectBedrock(Level level, MachineHost be, BlockPos pos, LegacyDrillbitItem drill) {
        BedrockOreDeposit.Deposit deposit = BedrockOreDeposit.at(level, pos);
        ItemStack resource = deposit.resource();
        if (resource.isEmpty()) return;
        if (deposit.tier() > drill.drillTier()) return;

        FluidStack acid = deposit.acidRequirement();
        if (acid != null) {
            Fluid tankFluid = tank.getFluid();
            if (tankFluid == null || !FluidIds.isSame(tankFluid, acid.getFluid())) return;
            if (tank.getAmount() < acid.getAmount()) return;
            tank.setAmount(tank.getAmount() - acid.getAmount());
            dirty = true;
        }

        ItemStack stack = resource.copy();
        if (stack.is(ModItems.BEDROCK_ORE_BASE.get())) {
            BedrockOreBaseItem.setColumnAmounts(stack, pos.getX(), pos.getZ(),
                1D + drill.fortune() * 0.1D);
        }
        ItemStack remainder = insertOutput(stack);
        if (!remainder.isEmpty()) {
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 1.0D,
                pos.getZ() + 0.5D, remainder));
        }
        chuteTimer = CHUTE_TICKS;
        dirty = true;
    }

    /** Old {@code tryCollect}: pull nearby dropped items into the buffer. */
    private void tryCollect(Level level, MachineHost be, int radius) {
        int y = drillY(be);
        AABB area = new AABB(
            be.getBlockPos().getX() - radius, y - 1, be.getBlockPos().getZ() - radius,
            be.getBlockPos().getX() + radius + 1, y + 2, be.getBlockPos().getZ() + radius + 1);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area)) {
            if (!item.isAlive()) continue;
            ItemStack remainder = insertOutput(item.getItem().copy());
            if (remainder.isEmpty()) item.discard();
            else item.setItem(remainder);
        }
    }

    /** Merges a stack into slots 5-13 and returns the leftover. */
    private ItemStack insertOutput(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack remainder = stack.copy();
        for (int slot = OUTPUT_START; slot < OUTPUT_END && !remainder.isEmpty(); slot++) {
            ItemStack existing = inventory.getStackInSlot(slot);
            if (existing.isEmpty()) {
                int put = Math.min(remainder.getCount(), Math.min(remainder.getMaxStackSize(), 64));
                ItemStack placed = remainder.copy();
                placed.setCount(put);
                inventory.setStackInSlot(slot, placed);
                remainder.shrink(put);
            } else if (ItemStack.isSameItemSameTags(existing, remainder)) {
                int room = Math.min(existing.getMaxStackSize(), 64) - existing.getCount();
                int put = Math.min(room, remainder.getCount());
                if (put > 0) {
                    existing.grow(put);
                    inventory.setStackInSlot(slot, existing);
                    remainder.shrink(put);
                }
            }
        }
        if (!remainder.isEmpty()) chuteTimer = CHUTE_TICKS;
        return remainder;
    }

    private boolean shouldIgnoreBlock(Level level, BlockPos pos, BlockState state) {
        if (state.isAir()) return true;
        if (!state.getFluidState().isEmpty()) return true;
        if (state.getBlock() instanceof SlicedMachinePartBlock) return true;
        if (state.is(Blocks.BEDROCK)) return true;
        return state.getDestroySpeed(level, pos) < 0.0F;
    }

    // --- helper slots / fluid -------------------------------------------------------------------

    private int upgradeLevel(UpgradeType type) {
        return MachineUpgrades.level(inventory, new int[]{UPGRADE_A, UPGRADE_B}, type);
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY, stack);
        }
    }

    private void applyIdentifier() {
        if (!tank.isEmpty()) return;
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID);
        if (!(identifier.getItem() instanceof FluidIdentifierItem item)) return;
        if (!item.hasExplicitFluid(identifier)) return;
        Fluid selected = FluidIds.canonical(item.selected(identifier));
        if (selected == null || tank.getFluid() == selected) return;
        tank.setAmount(0);
        tank.setFluid(selected);
        dirty = true;
    }

    @Override
    public IFluidHandler fluidHandler() {
        return tank;
    }

    @Override
    public @Nullable Fluid fluidType() {
        return tank.getFluid();
    }

    @Override
    public List<Fluid> fluidTypes() {
        Fluid fluid = tank.getFluid();
        if (fluid == null) return List.of();
        return List.of(fluid);
    }

    /** Old {@code getReceivingTanks}: every port can fill the acid tank, none can drain it. */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.INPUT;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(FluidPortRole.INPUT, List.of(tank), fluidTypes());
    }

    // --- item handler / menu / status / persistence ---------------------------------------------

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(@Nullable Direction side) {
        if (side == null) return inventory;
        return sided.forSide(side);
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new ExcavatorMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(6);
        lines.add("§7State: " + (enableDrill ? (operational ? "§aDrilling" : "§eReady") : "§8Off"));
        lines.add("§7Depth: §f" + targetDepth + " §7(Y §f" + drillY(be) + "§7)");
        LegacyDrillbitItem drill = installedDrill();
        lines.add("§7Drill: §f" + (drill == null ? "§cmissing" : "tier " + drill.drillTier()
            + " / " + drillSpeedPercent() + "%"));
        lines.add("§7Flags: " + flag("Crusher", enableCrusher) + flag("Walling", enableWalling)
            + flag("Vein", enableVeinMiner) + flag("Silk", enableSilkTouch));
        lines.add("§bPower: §f" + be.getEnergyStoredLong() + " / " + MAX_POWER + " FE ("
            + consumption + " FE/t)");
        return lines;
    }

    private static String flag(String name, boolean on) {
        return (on ? "§a" : "§8") + name + " ";
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        if (operational) return MachineStatusLine.of(MachineStatus.WORKING);
        if (!enableDrill) return MachineStatusLine.of(MachineStatus.IDLE);
        if (installedDrill() == null) return MachineStatusLine.of(MachineStatus.NO_INPUT);
        return MachineStatusLine.of(MachineStatus.NO_ENERGY);
    }

    // --- render state (the BER controller integrates rotation/extension client-side) -------------

    @Override
    public boolean renderWorking() {
        return operational;
    }

    @Override
    public int renderProgress() {
        return 0;
    }

    @Override
    public int renderDuration() {
        return 0;
    }

    /** Old drill/crusher rotation: 15 degrees per tick ({@code continuousAngle} uses 6 * speed). */
    @Override
    public int renderSpeed() {
        return 5;
    }

    /** aux[0] = target depth (drill extension), aux[1] = crusher enabled, aux[2] = chute timer. */
    @Override
    public int[] renderAux() {
        return new int[]{Math.max(0, targetDepth), enableCrusher ? 1 : 0, Math.max(0, chuteTimer)};
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putBoolean("drill", enableDrill);
        tag.putBoolean("crusher", enableCrusher);
        tag.putBoolean("walling", enableWalling);
        tag.putBoolean("vein", enableVeinMiner);
        tag.putBoolean("silk", enableSilkTouch);
        tag.putInt("targetDepth", targetDepth);
        tag.putInt("chuteTimer", chuteTimer);
        tank.writeTo(tag, "tank");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        enableDrill = tag.getBoolean("drill");
        enableCrusher = tag.getBoolean("crusher");
        enableWalling = tag.getBoolean("walling");
        enableVeinMiner = tag.getBoolean("vein");
        enableSilkTouch = tag.getBoolean("silk");
        targetDepth = Math.max(0, tag.getInt("targetDepth"));
        chuteTimer = Math.max(0, tag.getInt("chuteTimer"));
        tank.readFrom(tag, "tank");
        operational = false;
        bedrockDrilling = false;
        ticksWorked = 0;
    }
}
