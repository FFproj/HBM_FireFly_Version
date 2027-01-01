package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.AshpitMenu;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.jetbrains.annotations.NotNull;

/**
 * Ashpit, ported from {@code TileEntityAshpit}:
 * <ul>
 *   <li>5 take-only output slots; no player input;</li>
 *   <li>five counters (wood/coal/misc/fly/soot) fed by fireboxes and (later) chimneys;</li>
 *   <li>when a counter reaches its threshold (2,000 / 2,000 / 2,000 / 2,000 / 8,000) one ash
 *       item is pushed into a free or matching slot and the counter drops by the threshold.</li>
 * </ul>
 *
 * <p>Firebox/oven behaviours call {@link #addAshBelow} when they start burning a fuel item.
 */
public final class AshpitBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "machine_ashpit";
    public static final int SLOT_COUNT = 5;

    public enum AshType {
        WOOD("powder_ash_wood", 2_000),
        COAL("powder_ash_coal", 2_000),
        MISC("powder_ash_misc", 2_000),
        FLY("powder_ash_fly", 2_000),
        SOOT("powder_ash_soot", 8_000);

        private final String itemId;
        private final int threshold;

        AshType(String itemId, int threshold) {
            this.itemId = itemId;
            this.threshold = threshold;
        }

        public String itemId() {
            return itemId;
        }

        public int threshold() {
            return threshold;
        }
    }

    private final int[] levels = new int[AshType.values().length];

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return false; // take-only output slots
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .extractAllSides(0, 1, 2, 3, 4)
        .build();

    private int playersUsing;
    private boolean isFull;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int level(AshType type) {
        return levels[type.ordinal()];
    }

    public void addAsh(AshType type, int amount) {
        if (amount <= 0) return;
        levels[type.ordinal()] += amount;
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        for (AshType type : AshType.values()) {
            int index = type.ordinal();
            if (levels[index] < type.threshold()) continue;
            if (push(type)) {
                levels[index] -= type.threshold();
                dirty = true;
            }
        }
        boolean full = false;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) { full = true; break; }
        }
        isFull = full;
    }

    private boolean push(AshType type) {
        Item item = ModItems.LEGACY_M2_ITEMS.get(type.itemId()).get();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                inventory.setStackInSlot(slot, new ItemStack(item));
                return true;
            }
            if (stack.is(item) && stack.getCount() < stack.getMaxStackSize()) {
                stack.grow(1);
                inventory.setStackInSlot(slot, stack);
                return true;
            }
        }
        return false;
    }

    // --- firebox/oven hook ---------------------------------------------------------------------

    /** Called by a firebox/oven when it starts burning {@code fuel}; looks for an ashpit below. */
    public static void addAshBelow(Level level, BlockPos below, ItemStack fuel, int amount) {
        if (level == null || level.isClientSide || amount <= 0) return;
        if (!(level.getBlockEntity(below) instanceof MachineBlockEntity be)) return;
        if (be.behavior() instanceof AshpitBehavior ashpit) {
            ashpit.addAsh(ashTypeOf(fuel), amount);
        }
    }

    /** Old {@code getAshFromFuel}: charcoal/wood → WOOD, coal/coke/lignite → COAL, else MISC. */
    public static AshType ashTypeOf(ItemStack stack) {
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (stack.is(Items.CHARCOAL) || path.contains("log") || path.contains("wood")
            || path.contains("plank") || path.contains("sapling")) {
            return AshType.WOOD;
        }
        if (path.contains("coal") || path.contains("coke") || path.contains("lignite")) {
            return AshType.COAL;
        }
        return AshType.MISC;
    }

    // --- render state (door follows GUI open/close, InnerBurning when any ash is stored) --------

    public void onMenuOpened() {
        playersUsing++;
    }

    public void onMenuClosed() {
        playersUsing = Math.max(0, playersUsing - 1);
    }

    @Override public boolean renderWorking() { return isFull; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 0; }
    @Override public float renderLid() { return playersUsing > 0 ? 1.0F : 0.0F; }

    // --- GUI -----------------------------------------------------------------------------------

    @Override
    public IItemHandler itemHandler() {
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
        return new AshpitMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        for (AshType type : AshType.values()) {
            tag.putInt("ash_" + type.name().toLowerCase(), levels[type.ordinal()]);
        }
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        for (AshType type : AshType.values()) {
            String key = "ash_" + type.name().toLowerCase();
            levels[type.ordinal()] = Math.max(0, tag.getInt(key));
        }
    }
}
