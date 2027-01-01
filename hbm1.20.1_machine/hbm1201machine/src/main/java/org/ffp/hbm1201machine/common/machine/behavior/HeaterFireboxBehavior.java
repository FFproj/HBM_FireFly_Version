package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.HeaterFireboxMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Solid-fuel firebox, ported from {@code TileEntityHeaterFirebox}:
 * two fuel slots, 100,000 TU heat buffer, base heat 100 TU/t with the old
 * lignite/coal/coke ×2 and solid/rocket ×3/×5 heat modifiers.
 */
public final class HeaterFireboxBehavior implements MachineBehavior, IHeatSource,
    MachineRenderStateSource {

    public static final String MACHINE = "heater_firebox";
    public static final int MAX_HEAT = 100_000;
    public static final int BASE_HEAT = 100;
    public static final int SLOT_COUNT = 2;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return fuelBurnTime(stack) > 0;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = buildSided();

    /**
     * Old {@code TileEntityFireboxBase#getAccessibleSlotsFromSide} exposed slots {@code [0,1]} on
     * every side; both are fuel slots and the class never overrides {@code canExtractItem}, so
     * automation may insert fuel from any face but never extract.
     */
    private SidedItemHandler buildSided() {
        return SidedItemHandler.builder(inventory)
            .insertAllSides(0, 1)
            .build();
    }

    private int heat;
    private int burnTime;
    private int maxBurnTime;
    private int burnHeat;
    private boolean wasOn;
    private boolean dirty;
    /** Old TileEntityFireboxBase.doorAngle was driven by playersUsing, not by burn state. */
    private int playersUsing;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int heat() {
        return heat;
    }

    public int burnTime() {
        return burnTime;
    }

    public int maxBurnTime() {
        return maxBurnTime;
    }

    public int burnHeat() {
        return burnHeat;
    }

    public boolean isOn() {
        return wasOn;
    }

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

        wasOn = false;
        if (burnTime <= 0) {
            tryConsumeFuel(be);
        } else if (heat < MAX_HEAT) {
            // Only report working while fuel is actually being consumed. At max heat the fuel is
            // kept for later, the door closes and the fire/inner layer switches off.
            burnTime--;
            wasOn = true;
        }

        if (wasOn) {
            heat = Math.min(MAX_HEAT, heat + burnHeat);
            // Old TileEntityFireboxBase: SOOT_PER_SECOND * 3 every second.
            if (level.getGameTime() % 20L == 0L) {
                PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.12F);
            }
        } else {
            heat = Math.max(heat - Math.max(heat / 1000, 1), 0);
            if (burnTime <= 0) burnHeat = 0;
        }
        be.setChanged();
    }

    private void tryConsumeFuel(MachineHost be) {
        // At max heat there is nowhere to put the energy; keep the fuel in the slot.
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
        if (path.contains("coke")) mod = 1.25D;
        else if (path.contains("lignite")) mod = 1.25D;
        else if (path.contains("coal")) mod = 1.25D;
        else if (path.contains("solid_fuel") || path.contains("rocket_fuel")) mod = 1.5D;
        else if (path.contains("balefire")) mod = 0.5D;
        return (int) (base * mod);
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

    @Override
    public int getHeatStored() {
        return heat;
    }

    @Override
    public void useUpHeat(int amount) {
        heat = Math.max(0, heat - amount);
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
        return new HeaterFireboxMenu(windowId, inventory, (MachineBlockEntity) be);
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
