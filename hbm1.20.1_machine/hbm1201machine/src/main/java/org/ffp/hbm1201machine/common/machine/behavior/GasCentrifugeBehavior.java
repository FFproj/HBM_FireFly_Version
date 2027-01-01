package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.recipe.GasCentrifugeRecipe;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.GasCentrifugeMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Gas centrifuge, ported from {@code TileEntityMachineGasCent}.
 *
 * <p>The old machine used "pseudo fluids" for the enrichment cascade: real UF6/PUF6 is converted
 * into an internal stage fluid (NUF6/PF6), processed stage by stage (NU−→LE−→ME−→HE−→products), and
 * every 10 ticks the stage output is pushed into the gas centrifuge placed behind it. The same
 * model is kept here, with the pseudo-fluid tanks reduced to a stage + two amounts:
 *
 * <ul>
 *   <li>real tank: 2,000 mB UF6/PUF6 (input port);</li>
 *   <li>stage: NUF6 (400→300), LEUF6 (300→200), MEUF6 (200→100), HEUF6 (300→0, needs the
 *       GC-speed upgrade), PF6 (300→0);</li>
 *   <li>LEUF6 without a neighbour converts 600 output fluid into 6 uranium-fuel nuggets and one
 *       fluorite (old fallback, low-enriched fuel without a full cascade);</li>
 *   <li>FE: 100,000 buffer, 200 FE/t (300 with the upgrade), 150 ticks (80 with the upgrade).</li>
 * </ul>
 */
public final class GasCentrifugeBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_gascent";
    public static final int OUTPUT_0 = 0;
    public static final int OUTPUT_COUNT = 4;
    public static final int BATTERY = 4;
    public static final int IDENTIFIER_SLOT = 5;
    public static final int UPGRADE = 6;
    public static final int SLOT_COUNT = 7;
    public static final long BATTERY_CHARGE_RATE = 10_000L;

    public static final int MAX_POWER = 100_000;
    public static final int REAL_CAPACITY = 2_000;
    public static final int PSEUDO_CAPACITY = 8_000;
    public static final int PROCESS_TIME = 150;
    public static final int FAST_PROCESS_TIME = 80;
    public static final int CONSUMPTION = 200;
    public static final int FAST_CONSUMPTION = 300;

    /** Old pseudo-fluid stages are now data-driven; empty means "no stage". */
    private String stage = "";

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY -> stack.getCapability(
                    net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).isPresent();
                case IDENTIFIER_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                case UPGRADE -> isFastUpgrade(stack);
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < OUTPUT_COUNT ? 64 : 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .extractAllSides(OUTPUT_0, OUTPUT_0 + 1, OUTPUT_0 + 2, OUTPUT_0 + 3)
        .insertAllSides(IDENTIFIER_SLOT, UPGRADE)
        .build();

    private final HbmFluidTank tank = new HbmFluidTank(null, REAL_CAPACITY, 2, HbmFluidTank.Mode.INPUT);

    private int inputAmount;
    private int outputAmount;
    private int progress;
    private boolean running;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank tank() { return tank; }
    public String stageId() { return stage; }
    public String stageName() { return stage.isEmpty() ? "NONE" : stage; }
    public int inputAmount() { return inputAmount; }
    public int outputAmount() { return outputAmount; }
    public int progress() { return progress; }
    public boolean isRunning() { return running; }
    public int processTime() { return fastUpgrade() ? FAST_PROCESS_TIME : PROCESS_TIME; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        applyIdentifier();
        chargeFromBattery(be);
        convert(level);
        boolean fast = fastUpgrade();
        running = false;
        int cost = fast ? FAST_CONSUMPTION : CONSUMPTION;
        if (canEnrich(level, fast) && be.getEnergyStoredLong() >= cost) {
            be.extractEnergyLong(cost);
            running = true;
            progress++;
            if (progress >= processTime()) {
                progress = 0;
                enrich(level);
            }
            be.setChanged();
        } else {
            progress = 0;
        }
        if (level.getGameTime() % 10L == 0L) {
            cascade(level, be);
        }
    }

    /** Old {@code Library.chargeTEFromItems}: drain an energy item in the battery slot. */
    private void chargeFromBattery(MachineHost be) {
        ItemStack battery = inventory.getStackInSlot(BATTERY);
        if (battery.isEmpty()) return;
        long space = be.getMaxEnergyStoredLong() - be.getEnergyStoredLong();
        if (space <= 0) return;
        battery.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
            .ifPresent(storage -> {
                int request = (int) Math.min(Integer.MAX_VALUE,
                    Math.min(space, BATTERY_CHARGE_RATE));
                int moved = storage.extractEnergy(request, false);
                if (moved > 0) be.addEnergyLong(moved);
            });
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER_SLOT);
        if (identifier.isEmpty() || !tank.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item && item.hasExplicitFluid(identifier)) {
            Fluid selected = com.fireflytech.core.api.fluid.FluidIds.canonical(item.selected(identifier));
            if (selected != null) {
                tank.setFluid(selected);
                dirty = true;
            }
        }
    }

    /**
     * Old {@code attemptConversion}: real UF6/PUF6/WATZ tank → internal stage input. The stage id
     * is the fluid id itself (WATZ maps to the old MUD pseudo-fluid); NUF6 is gone, so the first
     * recipe processes {@code uf6} directly.
     */
    private void convert(Level level) {
        if (tank.getAmount() <= 0 || inputAmount >= PSEUDO_CAPACITY) return;
        String id = fluidId(tank.getFluid());
        if (id == null) return;
        String stageId = id.equals("watz") ? "MUD" : id;
        if (!stageId.equals("uf6") && !stageId.equals("puf6") && !stageId.equals("MUD")) return;
        if (findRecipe(level, stageId) == null) return;
        if (inputAmount > 0 && !stage.equals(stageId)) return;
        int moved = Math.min(PSEUDO_CAPACITY - inputAmount, tank.getAmount());
        if (moved <= 0) return;
        tank.setAmount(tank.getAmount() - moved);
        inputAmount += moved;
        stage = stageId;
        dirty = true;
    }

    @Nullable
    private static GasCentrifugeRecipe findRecipe(Level level, String stage) {
        if (stage.isEmpty()) return null;
        for (GasCentrifugeRecipe recipe
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.GAS_CENTRIFUGE.get())) {
            if (recipe.stage().equals(stage)) return recipe;
        }
        return null;
    }

    private boolean canEnrich(Level level, boolean fast) {
        GasCentrifugeRecipe recipe = findRecipe(level, stage);
        if (recipe == null || inputAmount < recipe.consumed()) return false;
        if (outputAmount + recipe.produced() > PSEUDO_CAPACITY) return false;
        if (recipe.highSpeed() && !fast) return false;
        return canFitOutputs(recipe);
    }

    private void enrich(Level level) {
        if (!canEnrich(level, fastUpgrade())) return;
        GasCentrifugeRecipe recipe = findRecipe(level, stage);
        if (recipe == null) return;
        inputAmount -= recipe.consumed();
        outputAmount += recipe.produced();
        for (int i = 0; i < recipe.resultCount(); i++) {
            insertOutput(recipe.result(i));
        }
        dirty = true;
    }

    /** Old 10-tick cascade step: push our stage output into the machine behind us. */
    private void cascade(Level level, MachineHost be) {
        if (stage.isEmpty() || outputAmount <= 0) return;
        GasCentrifugeRecipe recipe = findRecipe(level, stage);
        String nextStage = recipe == null ? "" : recipe.output();
        if (!nextStage.isEmpty()) {
            Direction facing = level.getBlockState(be.getBlockPos())
                .hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? level.getBlockState(be.getBlockPos()).getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
            BlockPos behind = be.getBlockPos().relative(facing.getOpposite());
            if (level.getBlockEntity(behind)
                instanceof MachineBlockEntity other
                && other.behavior() instanceof GasCentrifugeBehavior next
                && next.tank.getFluid() == tank.getFluid()) {
                if (next.inputAmount == 0 || next.stage.equals(nextStage)) {
                    int moved = Math.min(outputAmount, PSEUDO_CAPACITY - next.inputAmount);
                    if (moved > 0) {
                        outputAmount -= moved;
                        next.inputAmount += moved;
                        next.stage = nextStage;
                        next.dirty = true;
                        dirty = true;
                        return;
                    }
                }
            }
        }
        // Old fallback: LEUF6 with no cascade partner becomes low-enriched fuel.
        if ("LEUF6".equals(stage) && outputAmount >= 600
            && canFit(stack("nugget_uranium_fuel", 6), stack("fluorite", 1))) {
            outputAmount -= 600;
            insertOutput(stack("nugget_uranium_fuel", 6));
            insertOutput(stack("fluorite", 1));
            dirty = true;
        }
    }

    private boolean canFitOutputs(GasCentrifugeRecipe recipe) {
        for (int i = 0; i < recipe.resultCount(); i++) {
            if (!canFit(recipe.result(i))) return false;
        }
        return true;
    }

    private boolean canFit(ItemStack... stacks) {
        int[] free = new int[OUTPUT_COUNT];
        for (int i = 0; i < OUTPUT_COUNT; i++) {
            ItemStack existing = inventory.getStackInSlot(i);
            free[i] = existing.isEmpty() ? 64 : (isSame(existing, stacks) ? 64 - existing.getCount() : 0);
        }
        for (ItemStack needed : stacks) {
            if (needed.isEmpty()) continue;
            int remaining = needed.getCount();
            for (int i = 0; i < OUTPUT_COUNT && remaining > 0; i++) {
                int used = Math.min(free[i], remaining);
                free[i] -= used;
                remaining -= used;
            }
            if (remaining > 0) return false;
        }
        return true;
    }

    private static boolean isSame(ItemStack existing, ItemStack[] wanted) {
        for (ItemStack stack : wanted) {
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(existing, stack)) return true;
        }
        return false;
    }

    private void insertOutput(ItemStack stack) {
        if (stack.isEmpty()) return;
        for (int i = 0; i < OUTPUT_COUNT; i++) {
            if (ItemSlotUtil.canInsert(inventory, i, stack)) {
                ItemSlotUtil.insert(inventory, i, stack);
                return;
            }
        }
    }

    private boolean fastUpgrade() {
        return isFastUpgrade(inventory.getStackInSlot(UPGRADE));
    }

    private static boolean isFastUpgrade(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key != null && "upgrade_gc_speed".equals(key.getPath());
    }

    private static ItemStack stack(String path, int count) {
        var item = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm1201resource", path));
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    @Nullable
    private static String fluidId(@Nullable Fluid fluid) {
        if (fluid == null) return null;
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        if (key == null) return null;
        String path = key.getPath();
        if (path.endsWith("_flowing")) path = path.substring(0, path.length() - "_flowing".length());
        return path;
    }

    @Override
    public ItemStackHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public IFluidHandler fluidHandler() { return tank; }

    /** The real UF6 tank is a pure input; the stage fluids never leave through the pipe network. */
    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return com.fireflytech.core.api.fluid.FluidPortRole.INPUT;
    }

    /**
     * The tank is typed by the identifier slot or by the first fill. Advertise the accepted real
     * fluids while it is untyped: the static {@code MachineBehaviors.fluidTypesOf} probe builds a
     * fresh instance whose tank is empty, and an empty list made pipes/port markers disappear.
     */
    @Override
    public List<Fluid> fluidTypes() {
        Fluid current = tank.getFluid();
        if (current != null) return List.of(current);
        List<Fluid> accepted = new java.util.ArrayList<>(3);
        Fluid uf6 = com.fireflytech.core.api.fluid.FluidIds.byName("hbm1201resource:uf6");
        Fluid puf6 = com.fireflytech.core.api.fluid.FluidIds.byName("hbm1201resource:puf6");
        Fluid watz = com.fireflytech.core.api.fluid.FluidIds.byName("hbm1201resource:watz");
        if (uf6 != null) accepted.add(uf6);
        if (puf6 != null) accepted.add(puf6);
        if (watz != null) accepted.add(watz);
        return accepted;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        Fluid fluid = tank.getFluid();
        return fluid == null ? fluidTypes() : List.of(fluid);
    }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new GasCentrifugeMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        String cascade = "?";
        if (be.getLevel() != null) {
            Direction facing = be.getLevel().getBlockState(be.getBlockPos())
                .hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? be.getLevel().getBlockState(be.getBlockPos())
                    .getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
            cascade = facing.getOpposite().getName();
        }
        return List.of(
            "§7Stage: §f" + (stage.isEmpty() ? "—" : stage)
                + " §7(" + inputAmount + " → " + outputAmount + " mB)",
            "§7Progress: §f" + progress + " / " + processTime(),
            "§7Cascade: §f" + cascade + " §7(behind)",
            "§7State: " + (running ? "§aEnriching" : "§8Idle"));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        tag.putString("stage", stage);
        tag.putInt("input", inputAmount);
        tag.putInt("output", outputAmount);
        tag.putInt("progress", progress);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        stage = tag.getString("stage");
        inputAmount = Math.max(0, Math.min(PSEUDO_CAPACITY, tag.getInt("input")));
        outputAmount = Math.max(0, Math.min(PSEUDO_CAPACITY, tag.getInt("output")));
        progress = Math.max(0, Math.min(FAST_PROCESS_TIME, tag.getInt("progress")));
    }
}
