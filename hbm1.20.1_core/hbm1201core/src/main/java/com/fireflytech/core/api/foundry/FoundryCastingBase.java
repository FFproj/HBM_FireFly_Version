package com.fireflytech.core.api.foundry;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.material.MaterialStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shared state for the casting blocks (old {@code TileEntityFoundryCastingBase}): a mold slot, an
 * output slot, and the cool-off timer. The concrete mold item type lives in a content module, so
 * that module supplies the four mold hooks below.
 *
 * <p>Old behaviour reproduced here:
 * <ul>
 *   <li>{@code cooloff = 100} initially and {@code 200} after a cast;</li>
 *   <li>cast only when the buffer equals the mold cost, a mold is installed and the output slot
 *       is empty;</li>
 *   <li>{@code amount} is clamped to the capacity every tick; {@code amount == 0} clears the type;</li>
 *   <li>automation may only extract the output slot (old {@code getSlotsForFace}).</li>
 * </ul>
 */
public abstract class FoundryCastingBase implements FoundryBase {

    public static final int MOLD_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;

    /** Old field initialiser: {@code cooloff = 100}, reset to 200 after a cast. */
    public static final int INITIAL_COOLOFF = 100;
    public static final int COOLOFF = 200;

    @Nullable
    private ResourceLocation type;
    private int amount;
    private int cooloff = INITIAL_COOLOFF;
    private boolean changed;

    protected final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            // Player insertion happens through the interaction path; automation may not insert.
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed = true;
        }
    };

    private final SidedItemHandler automation = buildAutomation(inventory);

    private static SidedItemHandler buildAutomation(IItemHandler inventory) {
        SidedItemHandler.Builder builder = SidedItemHandler.builder(inventory);
        for (Direction side : Direction.values()) builder.extract(side, OUTPUT_SLOT);
        return builder.build();
    }

    // ---------------- FoundryBase ----------------

    @Override
    @Nullable
    public ResourceLocation type() {
        return type;
    }

    @Override
    public int amount() {
        return amount;
    }

    @Override
    public void setType(@Nullable ResourceLocation type) {
        this.type = type;
    }

    @Override
    public void setAmount(int amount) {
        this.amount = Math.max(0, amount);
    }

    /** Capacity is the installed mold cost, or 0 without one (old {@code getCapacity}). */
    @Override
    public int capacity() {
        ItemStack mold = installedMold();
        return mold.isEmpty() ? 0 : moldCost(mold);
    }

    @Override
    public boolean standardCheck(MaterialStack stack) {
        if (!FoundryBase.super.standardCheck(stack)) return false;
        if (!inventory.getStackInSlot(OUTPUT_SLOT).isEmpty()) return false;
        ItemStack mold = installedMold();
        return !mold.isEmpty() && moldAccepts(mold, stack.material());
    }

    // ---------------- content-module hooks ----------------

    /** Old {@code getMoldSize()}: 1 = basin (large molds), 0 = shallow mold block. */
    public abstract int moldSize();

    /** The mold stack currently valid for this block, or {@link ItemStack#EMPTY} (never null). */
    @NotNull
    public abstract ItemStack installedMold();

    /** Quanta required for one cast with this mold (old {@code Mold.getCost}). */
    public abstract int moldCost(ItemStack mold);

    /** Whether the mold can cast this material (old {@code Mold.getOutput(material) != null}). */
    public abstract boolean moldAccepts(ItemStack mold, ResourceLocation material);

    /** Produces the cast item (old {@code Mold.getOutput(material)}); never mutate the mold. */
    public abstract ItemStack createOutput(ItemStack mold, ResourceLocation material);

    /** Turns the buffer into the module's scrap item (old {@code ItemScraps.create}). */
    public abstract ItemStack createScrap(ResourceLocation material, int amount);

    // ---------------- inventory ----------------

    public ItemStackHandler inventory() {
        return inventory;
    }

    /** Automation view: extraction of the finished item only. */
    public SidedItemHandler automationView() {
        return automation;
    }

    /** Marks the buffer/inventory as changed so the host can persist/sync it. */
    protected void markChanged() {
        changed = true;
    }

    public int cooloff() {
        return cooloff;
    }

    public void setCooloff(int cooloff) {
        this.cooloff = cooloff;
    }

    public boolean consumeChangedFlag() {
        boolean flag = changed;
        changed = false;
        return flag;
    }

    // ---------------- ticking ----------------

    /**
     * Old {@code TileEntityFoundryCastingBase.updateEntity} block. Returns true when the inventory
     * changed (so the caller can mark dirty/sync).
     */
    public boolean castingTick() {
        int capacity = capacity();
        if (amount > capacity) amount = capacity;
        if (amount == 0) type = null;

        boolean dirty = consumeChangedFlag();
        ItemStack mold = installedMold();
        if (!mold.isEmpty() && capacity > 0 && amount == capacity && type != null
            && inventory.getStackInSlot(OUTPUT_SLOT).isEmpty()) {
            if (--cooloff <= 0) {
                ItemStack out = createOutput(mold, type);
                if (!out.isEmpty()) {
                    inventory.setStackInSlot(OUTPUT_SLOT, out.copy());
                    dirty = true;
                }
                amount = 0;
                type = null;
                cooloff = COOLOFF;
                dirty = true;
            }
        } else {
            cooloff = COOLOFF;
        }
        return dirty;
    }

    /** Old casting {@code breakBlock}: drop the buffer as scrap (empty when nothing is held). */
    public ItemStack scrapOnBreak() {
        if (amount <= 0 || type == null) return ItemStack.EMPTY;
        return createScrap(type, amount);
    }

    // ---------------- persistence ----------------

    public void saveCasting(CompoundTag tag) {
        saveBase(tag);
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("cooloff", cooloff);
    }

    public void loadCasting(CompoundTag tag) {
        loadBase(tag);
        inventory.deserializeNBT(tag.getCompound("inventory"));
        // A legacy/edited saved handler may be smaller than the fixed slot indices (分析/284 §4).
        if (inventory.getSlots() != 2) inventory.setSize(2);
        cooloff = tag.contains("cooloff") ? tag.getInt("cooloff") : INITIAL_COOLOFF;
        consumeChangedFlag();
        int capacity = capacity();
        if (capacity > 0 && amount > capacity) amount = capacity;
    }
}
