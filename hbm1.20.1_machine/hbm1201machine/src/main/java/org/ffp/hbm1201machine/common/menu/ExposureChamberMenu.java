package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.ExposureChamberBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineExposureChamber}: capsule/target/output/battery/upgrades, 176x186. */
public class ExposureChamberMenu extends BaseMenu {

    public static final int VISIBLE_SLOTS = 7;
    private static final int[] BEHAVIOR_SLOT = {
        ExposureChamberBehavior.SLOT_CAPSULE,
        ExposureChamberBehavior.SLOT_EMPTY,
        ExposureChamberBehavior.SLOT_TARGET,
        ExposureChamberBehavior.SLOT_OUTPUT,
        ExposureChamberBehavior.SLOT_BATTERY,
        6, 7
    };
    private static final int[][] SLOT_POS = {
        {8, 18}, {8, 54}, {80, 36}, {116, 36}, {152, 54}, {44, 54}, {62, 54}
    };

    private final MachineBlockEntity be;
    @Nullable
    private final ExposureChamberBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle processTime;
    private final MenuDataBuilder.Handle particles;

    public ExposureChamberMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ExposureChamberMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.EXPOSURE_CHAMBER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ExposureChamberBehavior chamber ? chamber : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(ExposureChamberBehavior.SLOT_COUNT);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.processTime = builder.intValue(() -> behavior == null
            ? ExposureChamberBehavior.PROCESS_TIME : behavior.processTime());
        this.particles = builder.intValue(() -> behavior == null ? 0 : behavior.savedParticles());
        this.data = builder.build();
        addDataSlots(data);

        for (int i = 0; i < VISIBLE_SLOTS; i++) {
            int behaviorSlot = BEHAVIOR_SLOT[i];
            boolean output = behaviorSlot == ExposureChamberBehavior.SLOT_EMPTY
                || behaviorSlot == ExposureChamberBehavior.SLOT_OUTPUT;
            addSlot(new SlotItemHandler(machineInventory, behaviorSlot,
                SLOT_POS[i][0], SLOT_POS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !output;
                }
            });
        }
        addPlayerInventory(inventory, 104, 162);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < VISIBLE_SLOTS) {
            moved = moveItemStackTo(stack, VISIBLE_SLOTS, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, VISIBLE_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long power() {
        return longAt(data, power.index());
    }

    public long capacity() {
        return be.getMaxEnergyStoredLong();
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int processTime() {
        return Math.max(1, data.get(processTime.index()));
    }

    public int particles() {
        return data.get(particles.index());
    }

    public int maxParticles() {
        return ExposureChamberBehavior.MAX_PARTICLES;
    }
}
