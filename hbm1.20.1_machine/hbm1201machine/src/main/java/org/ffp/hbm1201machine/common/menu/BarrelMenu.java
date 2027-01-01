package org.ffp.hbm1201machine.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.machine.MachineCapability;
import com.fireflytech.core.api.machine.MachineIoMode;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.BarrelBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerBarrel}: identifier, load and unload slot pairs + the mode button. */
public class BarrelMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = BarrelBehavior.SLOT_COUNT;
    public static final int BUTTON_MODE = 0;
    public static final int BUTTON_SIDES = 1;

    private final MachineBlockEntity be;
    @Nullable private final BarrelBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle amount;
    private final MenuDataBuilder.Handle fluid;
    private final MenuDataBuilder.Handle mode;
    private final MenuDataBuilder.Handle mixed;

    public BarrelMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public BarrelMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.BARREL.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof BarrelBehavior barrel ? barrel : null;
        this.machineInventory = behavior != null
            ? behavior.itemHandler() : new ItemStackHandler(BarrelBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.amount = builder.longValue(
            () -> behavior == null ? 0L : behavior.tank().getAmount());
        this.fluid = builder.intValue(() -> {
            if (behavior == null || behavior.tank().getFluid() == null) return -1;
            return FluidIds.id(behavior.tank().getFluid());
        });
        this.mode = builder.intValue(() -> behavior == null ? 0 : behavior.mode());
        this.mixed = builder.intValue(() -> this.mixedFluidFaces() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, BarrelBehavior.IDENTIFIER_IN, 8, 17));
        addSlot(new SlotItemHandler(machineInventory, BarrelBehavior.IDENTIFIER_OUT, 8, 53));
        addSlot(new SlotItemHandler(machineInventory, BarrelBehavior.LOAD_IN, 35, 17));
        addSlot(new SlotItemHandler(machineInventory, BarrelBehavior.LOAD_OUT, 35, 53));
        addSlot(new SlotItemHandler(machineInventory, BarrelBehavior.UNLOAD_IN, 125, 17));
        addSlot(new SlotItemHandler(machineInventory, BarrelBehavior.UNLOAD_OUT, 125, 53));
        addPlayerInventory(inventory);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_SIDES) {
            if (player instanceof ServerPlayer serverPlayer) {
                MachineFaceConfigMenu.open(serverPlayer, be, null, -1);
            }
            return true;
        }
        if (id != BUTTON_MODE || behavior == null) return false;
        behavior.cycleMode();
        // The mode button is the "apply to all faces" shortcut: dropping the explicit fluid face
        // overrides makes the new global default visible on every side (分析/243 N2).
        be.clearFaceModes(BlockPos.ZERO, MachineCapability.FLUID);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < MENU_MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MENU_MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, BarrelBehavior.IDENTIFIER_IN,
                BarrelBehavior.IDENTIFIER_IN + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, BarrelBehavior.LOAD_IN,
                BarrelBehavior.LOAD_IN + 1, false)
                || moveItemStackTo(stack, BarrelBehavior.UNLOAD_IN,
                BarrelBehavior.UNLOAD_IN + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int amount() { return (int) longAt(data, amount.index()); }
    @Nullable public Fluid fluid() { return FluidIds.byId(data.get(fluid.index())); }
    public int mode() { return data.get(mode.index()); }
    /** True when the six fluid faces no longer share one effective mode. */
    public boolean mixed() { return data.get(mixed.index()) != 0; }
    public int capacity() { return behavior == null ? 0 : behavior.tank().getCapacity(); }

    /** Server-side: do the six fluid faces still agree? */
    private boolean mixedFluidFaces() {
        MachineIoMode first = null;
        for (Direction side : Direction.values()) {
            MachineIoMode current = be.faceMode(BlockPos.ZERO, side, MachineCapability.FLUID);
            if (first == null) first = current;
            else if (first != current) return true;
        }
        return false;
    }
}
