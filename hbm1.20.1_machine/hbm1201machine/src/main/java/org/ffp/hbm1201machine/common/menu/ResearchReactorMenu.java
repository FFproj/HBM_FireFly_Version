package org.ffp.hbm1201machine.common.menu;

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
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.ResearchReactorBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerReactorResearch} (176x222): twelve plate-fuel slots in a diamond,
 * player inventory at (8,140)/(8,198).
 */
public class ResearchReactorMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = ResearchReactorBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final ResearchReactorBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle flux;
    private final MenuDataBuilder.Handle level;
    private final MenuDataBuilder.Handle target;
    private final MenuDataBuilder.Handle water;

    public ResearchReactorMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ResearchReactorMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.RESEARCH_REACTOR.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ResearchReactorBehavior reactor ? reactor : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.heat = builder.intValue(() -> behavior == null ? 0 : behavior.heat());
        this.flux = builder.intValue(() -> behavior == null ? 0 : behavior.totalFlux());
        this.level = builder.intValue(
            () -> behavior == null ? 0 : (int) Math.round(behavior.level() * 10_000.0D));
        this.target = builder.intValue(
            () -> behavior == null ? 0 : (int) Math.round(behavior.targetLevel() * 10_000.0D));
        this.water = builder.intValue(() -> behavior == null ? 0 : behavior.water());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, 0, 95, 22));
        addSlot(new SlotItemHandler(machineInventory, 1, 131, 22));
        addSlot(new SlotItemHandler(machineInventory, 2, 77, 40));
        addSlot(new SlotItemHandler(machineInventory, 3, 113, 40));
        addSlot(new SlotItemHandler(machineInventory, 4, 149, 40));
        addSlot(new SlotItemHandler(machineInventory, 5, 95, 58));
        addSlot(new SlotItemHandler(machineInventory, 6, 131, 58));
        addSlot(new SlotItemHandler(machineInventory, 7, 77, 76));
        addSlot(new SlotItemHandler(machineInventory, 8, 113, 76));
        addSlot(new SlotItemHandler(machineInventory, 9, 149, 76));
        addSlot(new SlotItemHandler(machineInventory, 10, 95, 94));
        addSlot(new SlotItemHandler(machineInventory, 11, 131, 94));
        addPlayerInventory(inventory, 140, 198);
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
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, MACHINE_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int heat() { return data.get(heat.index()); }
    public int flux() { return data.get(flux.index()); }
    public int level() { return data.get(level.index()); }
    public int target() { return data.get(target.index()); }
    public int water() { return data.get(water.index()); }
    public net.minecraft.core.BlockPos position() { return be.getBlockPos(); }
    @Nullable public ResearchReactorBehavior behavior() { return behavior; }
}
