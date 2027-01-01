package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.CrystallizerMenu;
import org.ffp.hbm1201machine.common.recipe.CrystallizerRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Crystallizer, ported from {@code TileEntityMachineCrystallizer}: item + optional acid → crystal.
 *
 * <ul>
 *   <li>FE buffer 1,000,000; base demand 1,000 FE/t; recipe duration 600 ticks (data-driven);</li>
 *   <li>SPEED shortens the operation but costs more FE; EFFECT adds a free-output chance;
 *       OVERDRIVE runs up to seven cycles per tick;</li>
 *   <li>acid tank 8,000 mB, typed by the identifier slot or the first fluid piped in.</li>
 * </ul>
 */
public final class CrystallizerBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_crystallizer";
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int IDENTIFIER_SLOT = 2;
    public static final int UPGRADE_A = 3;
    public static final int UPGRADE_B = 4;
    public static final int SLOT_COUNT = 5;

    public static final int TANK_CAPACITY = 8_000;
    public static final int MAX_POWER = 1_000_000;
    public static final int BASE_DEMAND = 1_000;
    public static final int BASE_DURATION = 600;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT -> true;
                case IDENTIFIER_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                case UPGRADE_A, UPGRADE_B -> stack.getItem()
                    instanceof com.fireflytech.core.api.machine.UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot >= UPGRADE_A ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT, IDENTIFIER_SLOT)
        .extractAllSides(OUTPUT)
        .build();

    private final HbmFluidTank tank = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT);

    private int progress;
    private int duration = BASE_DURATION;
    private boolean running;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank tank() { return tank; }
    public int progress() { return progress; }
    public int duration() { return duration; }
    public boolean isRunning() { return running; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        applyIdentifier();
        running = false;
        CrystallizerRecipe recipe = findRecipe(level, inventory.getStackInSlot(INPUT), tank);
        if (recipe == null) {
            progress = 0;
            return;
        }
        MachineUpgrades.Levels levels = MachineUpgrades.scan(inventory, UPGRADE_A, UPGRADE_B);
        duration = duration(recipe, levels);
        int cycles = Math.min(1 + levels.overdrive() * 2, 7);
        for (int i = 0; i < cycles; i++) {
            if (!canProcess(recipe, levels)) {
                progress = 0;
                break;
            }
            int cost = powerRequired(levels);
            if (be.getEnergyStoredLong() < cost) break;
            be.extractEnergyLong(cost);
            running = true;
            progress++;
            if (progress > duration(recipe, levels)) {
                progress = 0;
                process(recipe, levels, level);
            }
        }
        be.setChanged();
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

    @Nullable
    private static CrystallizerRecipe findRecipe(Level level, ItemStack stack, HbmFluidTank tank) {
        if (stack.isEmpty()) return null;
        CrystallizerRecipe noFluidFallback = null;
        for (CrystallizerRecipe recipe
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CRYSTALLIZER.get())) {
            if (!recipe.matchesStack(stack)) continue;
            if (recipe.fluidId().isEmpty() || recipe.fluidAmount() <= 0) {
                if (noFluidFallback == null) noFluidFallback = recipe;
                continue;
            }
            if (fluidReady(recipe, tank)) return recipe;
        }
        return noFluidFallback;
    }

    private boolean canProcess(CrystallizerRecipe recipe, MachineUpgrades.Levels levels) {
        ItemStack input = inventory.getStackInSlot(INPUT);
        if (input.isEmpty() || !recipe.matchesStack(input)) return false;
        if (!fluidReady(recipe, tank)) return false;
        ItemStack existing = inventory.getStackInSlot(OUTPUT);
        ItemStack result = recipe.result();
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameTags(existing, result)) return false;
            if (existing.getCount() + result.getCount() > existing.getMaxStackSize()) return false;
        }
        return true;
    }

    private static boolean fluidReady(CrystallizerRecipe recipe, HbmFluidTank tank) {
        if (recipe.fluidId().isEmpty() || recipe.fluidAmount() <= 0) return true;
        String raw = recipe.fluidId();
        ResourceLocation key = raw.contains(":")
            ? ResourceLocation.tryParse(raw) : new ResourceLocation("hbm1201resource", raw);
        if ("water".equals(raw) || "minecraft:water".equals(raw)) {
            key = new ResourceLocation("minecraft", "water");
        }
        Fluid fluid = key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        return fluid != null
            && com.fireflytech.core.api.fluid.FluidIds.isSame(tank.getFluid(), fluid)
            && tank.getAmount() >= recipe.fluidAmount();
    }

    private void process(CrystallizerRecipe recipe, MachineUpgrades.Levels levels, Level level) {
        ItemStack result = recipe.result();
        ItemStack existing = inventory.getStackInSlot(OUTPUT);
        if (existing.isEmpty()) {
            // Old recipes such as scrap_oil -> 100x nugget_arsenic exceed the 64 item limit;
            // the old machine wrote them straight into its output slot too.
            inventory.setStackInSlot(OUTPUT, result.copy());
        } else if (!ItemSlotUtil.insert(inventory, OUTPUT, result)) {
            return;
        }
        if (!recipe.fluidId().isEmpty() && recipe.fluidAmount() > 0) {
            tank.setAmount(Math.max(0, tank.getAmount() - recipe.fluidAmount()));
        }
        // Old EFFECT upgrade: `efficiency * productivity` chance to not consume the input.
        float freeChance = Math.min(levels.effect() * recipe.productivity(), 0.99F);
        if (freeChance <= 0 || level.random.nextFloat() >= freeChance) {
            ItemStack input = inventory.getStackInSlot(INPUT);
            input.shrink(recipe.inputCount());
            inventory.setStackInSlot(INPUT, input.isEmpty() ? ItemStack.EMPTY : input);
        }
        dirty = true;
    }

    private static int powerRequired(MachineUpgrades.Levels levels) {
        return BASE_DEMAND + levels.speed() * BASE_DEMAND + levels.effect() * BASE_DEMAND * 2;
    }

    private static int duration(CrystallizerRecipe recipe, MachineUpgrades.Levels levels) {
        int speed = levels.speed();
        int base = recipe.duration();
        return speed > 0
            ? (int) Math.ceil(base * Math.max(1.0F - 0.25F * speed, 0.25F))
            : base;
    }

    @Override
    public ItemStackHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public IFluidHandler fluidHandler() { return tank; }

    /** The acid tank is a pure input. */
    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, net.minecraft.core.BlockPos offset, @Nullable Direction side) {
        return com.fireflytech.core.api.fluid.FluidPortRole.INPUT;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, net.minecraft.core.BlockPos offset) {
        Fluid fluid = tank.getFluid();
        return fluid == null ? List.of() : List.of(fluid);
    }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new CrystallizerMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Progress: §f" + progress,
            "§7Tank: §f" + tank.getAmount() + " / " + TANK_CAPACITY + " mB",
            "§7State: " + (running ? "§aGrowing" : "§8Idle"));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        tag.putInt("progress", progress);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        progress = Math.max(0, tag.getInt("progress"));
    }
}
