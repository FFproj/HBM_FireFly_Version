package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.item.WasteItem;
import org.ffp.hbm1201machine.common.menu.RadgenMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Radiation-powered generator, ported from {@code TileEntityMachineRadGen}: 12 independent fuel
 * queues (slots 0..11) with results in slots 12..23.
 *
 * <table>
 *   <tr><th>fuel</th><th>FE/t</th><th>duration</th><th>result</th></tr>
 *   <tr><td>short waste</td><td>1,500</td><td>30 min</td><td>depleted short waste</td></tr>
 *   <tr><td>tiny short waste</td><td>150</td><td>3 min</td><td>depleted tiny short</td></tr>
 *   <tr><td>long waste</td><td>500</td><td>2 h</td><td>depleted long waste</td></tr>
 *   <tr><td>tiny long waste</td><td>50</td><td>12 min</td><td>depleted tiny long</td></tr>
 *   <tr><td>nuclear scrap</td><td>50</td><td>5 min</td><td>—</td></tr>
 *   <tr><td>rad gem</td><td>25,000</td><td>30 min</td><td>diamond</td></tr>
 * </table>
 */
public final class RadgenBehavior implements MachineBehavior, StatusLineProvider,
    MachineRenderStateSource {

    public static final String MACHINE = "machine_radgen";

    public static final int SLOT_COUNT = 24;
    public static final int QUEUES = 12;
    public static final int OUTPUT_START = 12;
    public static final long MAX_POWER = 1_000_000L;

    private record Fuel(int power, int duration, @Nullable ItemStack output) {}

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot < QUEUES && fuelFor(stack) != null;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < QUEUES ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(0, QUEUES - 1)
        .extractAllSides(OUTPUT_START, SLOT_COUNT - 1)
        .build();

    private final int[] progress = new int[QUEUES];
    private final int[] maxProgress = new int[QUEUES];
    private final int[] production = new int[QUEUES];
    private final ItemStack[] processing = new ItemStack[QUEUES];

    private long power;
    private boolean isOn;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public long power() { return power; }
    public boolean isOn() { return isOn; }
    public int progress(int queue) { return progress[queue]; }
    public int maxProgress(int queue) { return maxProgress[queue]; }
    public int production(int queue) { return production[queue]; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        int total = 0;
        isOn = false;

        for (int i = 0; i < QUEUES; i++) {
            if (processing[i] == null) {
                ItemStack input = inventory.getStackInSlot(i);
                if (input.isEmpty()) continue;
                Fuel fuel = fuelFor(input);
                if (fuel == null) continue;
                if (fuel.output() != null && !canOutputFit(i, fuel.output())) continue;
                processing[i] = input.copy();
                processing[i].setCount(1);
                progress[i] = 0;
                maxProgress[i] = fuel.duration();
                production[i] = fuel.power();
                input.shrink(1);
                inventory.setStackInSlot(i, input.isEmpty() ? ItemStack.EMPTY : input);
                dirty = true;
            }

            isOn = true;
            power = Math.min(MAX_POWER, power + production[i]);
            total += production[i];
            progress[i]++;

            if (progress[i] >= maxProgress[i]) {
                Fuel fuel = fuelFor(processing[i]);
                if (fuel == null) {
                    processing[i] = null;
                    progress[i] = 0;
                    maxProgress[i] = 0;
                    production[i] = 0;
                } else if (fuel.output() == null) {
                    processing[i] = null;
                } else if (canOutputFit(i, fuel.output())) {
                    insertOutput(i, fuel.output());
                    processing[i] = null;
                } else {
                    progress[i] = maxProgress[i];
                }
            }
        }
        be.setChanged();
    }

    private boolean canOutputFit(int queue, ItemStack out) {
        ItemStack slot = inventory.getStackInSlot(OUTPUT_START + queue);
        if (slot.isEmpty()) return true;
        return ItemStack.isSameItemSameTags(slot, out)
            && slot.getCount() + out.getCount() <= slot.getMaxStackSize();
    }

    private void insertOutput(int queue, ItemStack out) {
        int slot = OUTPUT_START + queue;
        ItemStack existing = inventory.getStackInSlot(slot);
        if (existing.isEmpty()) {
            inventory.setStackInSlot(slot, out.copy());
        } else {
            existing.grow(out.getCount());
            inventory.setStackInSlot(slot, existing);
        }
        dirty = true;
    }

    @Nullable
    private static Fuel fuelFor(ItemStack stack) {
        if (stack.isEmpty()) return null;
        Item item = stack.getItem();
        if (item instanceof WasteItem waste && !waste.depleted()) {
            int power;
            int duration;
            if (waste.family() == WasteItem.Family.LONG) {
                power = waste.tiny() ? 50 : 500;
                duration = waste.tiny() ? 14_400 : 144_000;
            } else {
                power = waste.tiny() ? 150 : 1_500;
                duration = waste.tiny() ? 3_600 : 36_000;
            }
            ItemStack depleted = depletedFor(waste, stack);
            return new Fuel(power, duration, depleted);
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id != null && "hbm1201resource".equals(id.getNamespace())) {
            if (id.getPath().equals("scrap_nuclear")) {
                return new Fuel(50, 6_000, null);
            }
            if (id.getPath().equals("gem_rad")) {
                return new Fuel(25_000, 36_000, new ItemStack(Items.DIAMOND));
            }
        }
        return null;
    }

    @Nullable
    private static ItemStack depletedFor(WasteItem waste, ItemStack stack) {
        Item result = switch (waste.family()) {
            case LONG -> waste.tiny()
                ? ModItems.NUCLEAR_WASTE_LONG_DEPLETED_TINY.get()
                : ModItems.NUCLEAR_WASTE_LONG_DEPLETED.get();
            case SHORT -> waste.tiny()
                ? ModItems.NUCLEAR_WASTE_SHORT_DEPLETED_TINY.get()
                : ModItems.NUCLEAR_WASTE_SHORT_DEPLETED.get();
        };
        ItemStack out = new ItemStack(result);
        int wasteClass = waste.wasteClass(stack);
        CompoundTag tag = new CompoundTag();
        tag.putInt("WasteClass", wasteClass);
        out.setTag(tag);
        return out;
    }

    // ---------------- render state (old RenderRadGen) ----------------

    /** Old renderer: the rotor only spins while the generator produces. */
    @Override
    public boolean renderWorking() {
        return isOn;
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
     * aux0 is the old Light group's colour: bright green while generating, dark green when idle.
     * The descriptor pass reads it through {@code color_state}. Values are 0xRRGGBB.
     */
    @Override
    public int[] renderAux() {
        return new int[]{isOn ? 0x00FF00 : 0x001A00};
    }

    // ---------------- handlers ----------------

    @Override
    public ItemStackHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new RadgenMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7State: " + (isOn ? "§aGenerating" : "§8Idle"),
            "§7Energy: §f" + power + " / " + MAX_POWER,
            "§7Output: §f" + totalOutput() + " FE/t");
    }

    public int totalOutput() {
        int total = 0;
        for (int i = 0; i < QUEUES; i++) {
            if (processing[i] != null) total += production[i];
        }
        return total;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(isOn ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putLong("power", power);
        ListTag queues = new ListTag();
        for (int i = 0; i < QUEUES; i++) {
            if (processing[i] == null) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("queue", (byte) i);
            entry.put("stack", processing[i].save(new CompoundTag()));
            entry.putInt("progress", progress[i]);
            entry.putInt("max", maxProgress[i]);
            entry.putInt("power", production[i]);
            queues.add(entry);
        }
        tag.put("queues", queues);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        power = tag.getLong("power");
        ListTag queues = tag.getList("queues", Tag.TAG_COMPOUND);
        for (int k = 0; k < queues.size(); k++) {
            CompoundTag entry = queues.getCompound(k);
            int i = entry.getByte("queue") & 0xFF;
            if (i >= QUEUES) continue;
            processing[i] = ItemStack.of(entry.getCompound("stack"));
            progress[i] = entry.getInt("progress");
            maxProgress[i] = entry.getInt("max");
            production[i] = entry.getInt("power");
        }
    }
}
