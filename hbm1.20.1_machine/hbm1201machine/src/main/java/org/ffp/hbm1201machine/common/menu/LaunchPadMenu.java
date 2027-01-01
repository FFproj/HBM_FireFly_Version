package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerLaunchPadLarge}: seven pad slots, twin tank/energy readouts and the
 * readiness state. Both the small silo pad and the large erector pad use this menu.
 */
public class LaunchPadMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = 7;

    private final LaunchPadBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle targetX;
    private final MenuDataBuilder.Handle targetZ;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle fuelAmount;
    private final MenuDataBuilder.Handle fuelFluid;
    private final MenuDataBuilder.Handle oxidizerAmount;
    private final MenuDataBuilder.Handle oxidizerFluid;
    private final MenuDataBuilder.Handle canLaunch;
    private final MenuDataBuilder.Handle missileValid;
    private final MenuDataBuilder.Handle fuelReady;
    private final MenuDataBuilder.Handle oxidizerReady;
    private final MenuDataBuilder.Handle state;
    private final MenuDataBuilder.Handle liquidFueled;

    public LaunchPadMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (LaunchPadBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public LaunchPadMenu(int windowId, Inventory inventory, LaunchPadBlockEntity be) {
        super(ModMenus.LAUNCH_PAD.get(), windowId);
        this.be = be;
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.targetX = builder.longValue(be::targetX);
        this.targetZ = builder.longValue(be::targetZ);
        this.energy = builder.longValue(() -> be.getEnergyStored());
        this.fuelAmount = builder.longValue(() -> be.fuelTank().getAmount());
        this.fuelFluid = builder.intValue(() -> fluidId(be.fuelTank().getFluid()));
        this.oxidizerAmount = builder.longValue(() -> be.oxidizerTank().getAmount());
        this.oxidizerFluid = builder.intValue(() -> fluidId(be.oxidizerTank().getFluid()));
        this.canLaunch = builder.intValue(() -> be.canLaunch() ? 1 : 0);
        this.missileValid = builder.intValue(() -> be.isMissileValid() ? 1 : 0);
        this.fuelReady = builder.intValue(be::liquidState);
        this.oxidizerReady = builder.intValue(be::oxidizerState);
        this.state = builder.intValue(() -> be.state());
        this.liquidFueled = builder.intValue(() -> be.isLiquidFueled() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(be.inventory(), LaunchPadBlockEntity.PAD_SLOT_MISSILE,
            26, 36));
        addSlot(new SlotItemHandler(be.inventory(), LaunchPadBlockEntity.PAD_SLOT_DESIGNATOR,
            26, 72));
        addSlot(new SlotItemHandler(be.inventory(), LaunchPadBlockEntity.PAD_SLOT_BATTERY,
            107, 90));
        addSlot(new SlotItemHandler(be.inventory(), LaunchPadBlockEntity.PAD_SLOT_FUEL_IN,
            125, 90));
        addSlot(new OutputSlot(be.inventory(), LaunchPadBlockEntity.PAD_SLOT_FUEL_OUT,
            125, 108));
        addSlot(new SlotItemHandler(be.inventory(), LaunchPadBlockEntity.PAD_SLOT_OXIDIZER_IN,
            143, 90));
        addSlot(new OutputSlot(be.inventory(), LaunchPadBlockEntity.PAD_SLOT_OXIDIZER_OUT,
            143, 108));
        addPlayerInventory(inventory, 154, 212);
    }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }

    public int targetX() {
        return (int) BaseMenu.longAt(data, targetX.index());
    }

    public int targetZ() {
        return (int) BaseMenu.longAt(data, targetZ.index());
    }

    public long energy() {
        return BaseMenu.longAt(data, energy.index());
    }

    public long fuelAmount() {
        return BaseMenu.longAt(data, fuelAmount.index());
    }

    @Nullable
    public Fluid fuelFluid() {
        return FluidIds.byId(data.get(fuelFluid.index()));
    }

    public long oxidizerAmount() {
        return BaseMenu.longAt(data, oxidizerAmount.index());
    }

    @Nullable
    public Fluid oxidizerFluid() {
        return FluidIds.byId(data.get(oxidizerFluid.index()));
    }

    public boolean canLaunch() {
        return data.get(canLaunch.index()) != 0;
    }

    public boolean missileValid() {
        return data.get(missileValid.index()) != 0;
    }

    public int fuelReady() {
        return data.get(fuelReady.index());
    }

    public int oxidizerReady() {
        return data.get(oxidizerReady.index());
    }

    public int state() {
        return data.get(state.index());
    }

    public boolean liquidFueled() {
        return data.get(liquidFueled.index()) != 0;
    }

    public ItemStack stack(int index) {
        return index >= 0 && index < MENU_MACHINE_SLOTS
            ? be.inventory().getStackInSlot(index) : ItemStack.EMPTY;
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
        if (index < MENU_MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MENU_MACHINE_SLOTS, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, MENU_MACHINE_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Tank output slots accept nothing (old mayPlace=false). */
    private static final class OutputSlot extends SlotItemHandler {
        private OutputSlot(net.minecraftforge.items.IItemHandler handler, int index,
                           int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
