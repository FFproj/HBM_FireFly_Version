package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.HeaterOvenMenu;
import org.jetbrains.annotations.NotNull;

/**
 * Solid-fuel oven, ported from {@code TileEntityHeaterOven}: two fuel slots, 500,000 TU heat
 * buffer, base 500 TU/t with the firebox fuel heat modifiers and a 0.125 burn-time multiplier.
 * It also pulls heat from an {@link IHeatSource} directly below with 50% efficiency.
 */
public final class HeaterOvenBehavior implements MachineBehavior, IHeatSource,
    MachineRenderStateSource {

    public static final String MACHINE = "heater_oven";
    public static final int MAX_HEAT = 500_000;
    public static final int BASE_HEAT = 500;
    public static final double TIME_MULT = 0.125D;
    public static final double HEAT_EFF = 0.5D;
    public static final int SLOT_COUNT = 2;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return fuelBurnTime(stack) > 0;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(0, 1)
        .build();

    private int heat;
    private int burnTime;
    private int maxBurnTime;
    private int burnHeat;
    private boolean wasOn;
    private boolean dirty;
    /** Old TileEntityHeaterOven door was driven by playersUsing, not by burn state. */
    private int playersUsing;

    public ItemStackHandler inventory() { return inventory; }
    public int heat() { return heat; }
    public int burnTime() { return burnTime; }
    public int maxBurnTime() { return maxBurnTime; }
    public int burnHeat() { return burnHeat; }
    public boolean isOn() { return wasOn; }
    public int maxHeat() { return MAX_HEAT; }

    @Override
    public boolean renderWorking() {
        // Combustion machines are "working" while there is burn time left, even at max heat.
        return burnTime > 0;
    }

    @Override
    public int renderProgress() {
        return burnTime;
    }

    @Override
    public int renderDuration() {
        return maxBurnTime;
    }

    @Override
    public float renderLid() {
        return playersUsing > 0 ? 1.0F : 0.0F;
    }

    public void onMenuOpened() {
        playersUsing++;
    }

    public void onMenuClosed() {
        playersUsing = Math.max(0, playersUsing - 1);
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        pullHeat(level, be.getBlockPos());
        wasOn = false;
        if (burnTime <= 0) {
            tryConsumeFuel(be);
        } else if (heat < MAX_HEAT) {
            // Only working while fuel is actually consumed; at max heat keep it for later.
            burnTime--;
            wasOn = true;
        }

        if (wasOn) {
            heat = Math.min(MAX_HEAT, heat + burnHeat);
        } else {
            heat = Math.max(heat - Math.max(heat / 1000, 1), 0);
            if (burnTime <= 0) burnHeat = 0;
        }
        be.setChanged();
    }

    private void pullHeat(Level level, BlockPos pos) {
        BlockPos below = pos.below();
        if (!level.isLoaded(below)) return;
        BlockEntity neighbour = level.getBlockEntity(below);
        if (!(neighbour instanceof IHeatSource source)) return;
        int available = Math.max(0, Math.min(source.getHeatStored(), MAX_HEAT - heat));
        if (available <= 0) return;
        heat += (int) (available * HEAT_EFF);
        source.useUpHeat(available);
    }

    private void tryConsumeFuel(MachineHost be) {
        if (heat >= MAX_HEAT) return;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack fuel = inventory.getStackInSlot(slot);
            int time = fuelBurnTime(fuel);
            if (time <= 0) continue;
            AshpitBehavior.addAshBelow(be.getLevel(), be.getBlockPos().below(), fuel, time);
            maxBurnTime = burnTime = time;
            burnHeat = heatPerTick(fuel);
            ItemStack remainder = fuel.getCount() <= 1
                ? fuel.getItem().getCraftingRemainingItem(fuel)
                : fuel.copyWithCount(fuel.getCount() - 1);
            inventory.setStackInSlot(slot, remainder == null ? ItemStack.EMPTY : remainder);
            wasOn = true;
            be.setChanged();
            return;
        }
    }

    public static boolean isFuel(ItemStack stack) {
        return fuelBurnTime(stack) > 0;
    }

    private static int fuelBurnTime(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        int base = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
        if (base <= 0) return 0;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        double mod = 1.0D;
        if (path.contains("coke") || path.contains("lignite") || path.contains("coal")) mod = 1.25D;
        else if (path.contains("solid_fuel") || path.contains("rocket_fuel")) mod = 1.5D;
        else if (path.contains("balefire")) mod = 0.5D;
        return Math.max(1, (int) (base * mod * TIME_MULT));
    }

    private static int heatPerTick(ItemStack stack) {
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        int mod = 1;
        if (path.contains("coke") || path.contains("lignite") || path.contains("coal")) mod = 2;
        else if (path.contains("solid_fuel")) mod = 3;
        else if (path.contains("rocket_fuel")) mod = 5;
        else if (path.contains("balefire")) mod = 15;
        return BASE_HEAT * mod;
    }

    @Override public int getHeatStored() { return heat; }
    @Override public void useUpHeat(int amount) { heat = Math.max(0, heat - amount); }

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public boolean hasMenu() { return true; }
    @Override public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new HeaterOvenMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("heat", heat);
        tag.putInt("burnTime", burnTime);
        tag.putInt("maxBurnTime", maxBurnTime);
        tag.putInt("burnHeat", burnHeat);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        heat = Math.max(0, Math.min(MAX_HEAT, tag.getInt("heat")));
        burnTime = Math.max(0, tag.getInt("burnTime"));
        maxBurnTime = Math.max(0, tag.getInt("maxBurnTime"));
        burnHeat = Math.max(0, tag.getInt("burnHeat"));
    }
}
