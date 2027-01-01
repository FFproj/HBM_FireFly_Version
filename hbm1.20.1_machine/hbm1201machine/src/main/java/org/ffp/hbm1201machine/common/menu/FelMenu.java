package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FelCrystalItem;
import org.ffp.hbm1201machine.common.machine.behavior.FelBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerFEL}: battery (182,144), crystal (141,23); player inventory 83/141. */
public class FelMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = FelBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final FelBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle maxEnergy;
    private final MenuDataBuilder.Handle mode;
    private final MenuDataBuilder.Handle isOn;
    private final MenuDataBuilder.Handle distance;
    private final MenuDataBuilder.Handle missing;
    private final MenuDataBuilder.Handle misaligned;
    private final MenuDataBuilder.Handle powerStarved;
    private final MenuDataBuilder.Handle requiredPower;

    public FelMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FelMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.FEL.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof FelBehavior fel ? fel : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(() -> be.getEnergyStored());
        this.maxEnergy = builder.longValue(() -> Math.max(1, be.getMaxEnergyStored()));
        this.mode = builder.intValue(() -> crystalMode(behavior));
        this.isOn = builder.intValue(() -> behavior != null && behavior.isOn() ? 1 : 0);
        this.distance = builder.intValue(() -> behavior == null ? 0 : behavior.distance());
        this.missing = builder.intValue(
            () -> behavior != null && behavior.missingValidSilex() ? 1 : 0);
        this.misaligned = builder.intValue(
            () -> behavior != null && behavior.misalignedSilex() ? 1 : 0);
        this.powerStarved = builder.intValue(
            () -> behavior != null && behavior.powerStarved() ? 1 : 0);
        this.requiredPower = builder.intValue(
            () -> behavior == null ? 0 : behavior.requiredPower());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, FelBehavior.BATTERY, 182, 144) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            }
        });
        addSlot(new SlotItemHandler(machineInventory, FelBehavior.CRYSTAL, 141, 23) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof FelCrystalItem;
            }
        });
        addPlayerInventory(inventory, 83, 141);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 1 && behavior != null) {
            behavior.toggle();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getItem() instanceof FelCrystalItem) {
            moved = moveItemStackTo(stack, FelBehavior.CRYSTAL, FelBehavior.CRYSTAL + 1, false);
        } else {
            moved = moveItemStackTo(stack, FelBehavior.BATTERY, FelBehavior.BATTERY + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int energy() { return (int) longAt(data, energy.index()); }
    public int maxEnergy() { return (int) longAt(data, maxEnergy.index()); }
    public int modeOrdinal() { return data.get(mode.index()); }
    public boolean isOn() { return data.get(isOn.index()) != 0; }
    public int distance() { return data.get(distance.index()); }
    public boolean missingSilex() { return data.get(missing.index()) != 0; }
    public boolean misalignedSilex() { return data.get(misaligned.index()) != 0; }
    public boolean powerStarved() { return data.get(powerStarved.index()) != 0; }
    public int requiredPower() { return data.get(requiredPower.index()); }

    private static int crystalMode(@Nullable FelBehavior behavior) {
        if (behavior == null) return 0;
        ItemStack crystal = behavior.inventory().getStackInSlot(FelBehavior.CRYSTAL);
        return crystal.getItem() instanceof FelCrystalItem fel
            ? fel.wavelength().ordinal() : 0;
    }
}
