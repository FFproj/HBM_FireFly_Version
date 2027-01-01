package org.ffp.hbm1201machine.common.machine.behavior;

import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.menu.ExposureChamberMenu;
import org.jetbrains.annotations.NotNull;

/**
 * Exposure chamber, ported from old {@code TileEntityMachineExposureChamber}. A particle capsule
 * feeds eight shots into the chamber; each shot needs 200 ticks and 10k FE.
 *
 * <p>Slots: 0 capsule in, 1 internal cache (not shown), 2 empty capsule out, 3 target ingot,
 * 4 output, 5 battery, 6-7 upgrades (accepted, not applied yet). The four old recipes are
 * hardcoded here; a JSON recipe pass can replace them later.</p>
 */
public final class ExposureChamberBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_exposure_chamber";

    public static final int SLOT_CAPSULE = 0;
    public static final int SLOT_CACHE = 1;
    public static final int SLOT_EMPTY = 2;
    public static final int SLOT_TARGET = 3;
    public static final int SLOT_OUTPUT = 4;
    public static final int SLOT_BATTERY = 5;
    public static final int SLOT_COUNT = 8;

    public static final int PROCESS_TIME = 200;
    public static final int CONSUMPTION = 10_000;
    public static final int MAX_PARTICLES = 8;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot != SLOT_EMPTY && slot != SLOT_OUTPUT;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == SLOT_CACHE ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private int progress;
    private int savedParticles;
    private int processTime = PROCESS_TIME;
    private int consumption = CONSUMPTION;
    private boolean isOn;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int progress() {
        return progress;
    }

    public int processTime() {
        return processTime;
    }

    public int savedParticles() {
        return savedParticles;
    }

    public int maxParticles() {
        return MAX_PARTICLES;
    }

    public boolean isOn() {
        return isOn;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        chargeFromBattery(be);

        if (savedParticles <= 0) {
            inventory.setStackInSlot(SLOT_CACHE, ItemStack.EMPTY);
        }

        ItemStack capsule = inventory.getStackInSlot(SLOT_CAPSULE);
        ItemStack target = inventory.getStackInSlot(SLOT_TARGET);
        if (savedParticles <= 0 && !capsule.isEmpty() && !target.isEmpty()
            && recipe(capsule, target) != null) {
            loadCapsule();
        }

        isOn = false;
        ItemStack cached = inventory.getStackInSlot(SLOT_CACHE);
        if (savedParticles > 0 && !cached.isEmpty() && !target.isEmpty()
            && be.getEnergyStoredLong() >= consumption) {
            Recipe recipe = recipe(cached, target);
            if (recipe != null && outputFits(recipe.output())) {
                progress++;
                be.extractEnergyLong(consumption);
                isOn = true;
                if (progress >= processTime) {
                    progress = 0;
                    savedParticles--;
                    target.shrink(1);
                    addOutput(recipe.output());
                    if (savedParticles <= 0) inventory.setStackInSlot(SLOT_CACHE, ItemStack.EMPTY);
                }
            } else {
                progress = 0;
            }
        } else {
            progress = 0;
        }
    }

    private void loadCapsule() {
        ItemStack capsule = inventory.getStackInSlot(SLOT_CAPSULE);
        if (capsule.isEmpty()) return;
        ItemStack empty = new ItemStack(ModItems.PARTICLE_EMPTY.get());
        ItemStack out = inventory.getStackInSlot(SLOT_EMPTY);
        if (!out.isEmpty() && (!ItemStack.isSameItemSameTags(out, empty)
            || out.getCount() >= out.getMaxStackSize())) {
            return;
        }
        ItemStack cached = capsule.copy();
        cached.setCount(1);
        inventory.setStackInSlot(SLOT_CACHE, cached);
        capsule.shrink(1);
        if (out.isEmpty()) inventory.setStackInSlot(SLOT_EMPTY, empty);
        else out.grow(1);
        savedParticles = MAX_PARTICLES;
    }

    private void chargeFromBattery(MachineHost be) {
        ItemStack batteryStack = inventory.getStackInSlot(SLOT_BATTERY);
        if (batteryStack.isEmpty()) return;
        IEnergyStorage battery = batteryStack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (battery == null) return;
        long room = be.getMaxEnergyStoredLong() - be.getEnergyStoredLong();
        if (room <= 0) return;
        int moved = battery.extractEnergy((int) Math.min(room, 10_000L), false);
        if (moved > 0) be.receiveEnergyLong(moved);
    }

    private boolean outputFits(ItemStack output) {
        ItemStack out = inventory.getStackInSlot(SLOT_OUTPUT);
        return out.isEmpty() || (ItemStack.isSameItemSameTags(out, output)
            && out.getCount() + output.getCount() <= out.getMaxStackSize());
    }

    private void addOutput(ItemStack output) {
        ItemStack out = inventory.getStackInSlot(SLOT_OUTPUT);
        if (out.isEmpty()) inventory.setStackInSlot(SLOT_OUTPUT, output.copy());
        else out.grow(output.getCount());
    }

    private static Recipe recipe(ItemStack particle, ItemStack target) {
        Item item = particle.getItem();
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(target.getItem());
        String path = id == null ? "" : id.getPath();
        if (item == ModItems.PARTICLE_HIGGS.get()) {
            if (path.equals("ingot_uranium")) return new Recipe(resource("ingot_schraranium"));
            if (path.equals("ingot_u238")) return new Recipe(resource("ingot_schrabidium"));
        }
        if (item == ModItems.PARTICLE_DARK.get() && path.equals("ingot_plutonium")) {
            return new Recipe(resource("ingot_euphemium"));
        }
        if (item == ModItems.PARTICLE_SPARKTICLE.get() && path.equals("ingot_schrabidium")) {
            return new Recipe(resource("ingot_dineutronium"));
        }
        return null;
    }

    private static Item resource(String path) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private record Recipe(Item item) {
        ItemStack output() {
            return new ItemStack(item);
        }
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory,
                                            MachineHost be) {
        return new ExposureChamberMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("progress", progress);
        tag.putInt("savedParticles", savedParticles);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        progress = tag.getInt("progress");
        savedParticles = tag.getInt("savedParticles");
    }
}
