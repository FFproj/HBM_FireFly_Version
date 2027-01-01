package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerLaunchTable}: 8 slots at the 1.0.27 coordinates, plus the energy, solid
 * and two tank readouts and the target column.
 */
public class LaunchTableMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = LaunchTableBlockEntity.SLOT_COUNT;

    private final LaunchTableBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle targetX;
    private final MenuDataBuilder.Handle targetZ;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle solid;
    private final MenuDataBuilder.Handle fuelAmount;
    private final MenuDataBuilder.Handle fuelFluid;
    private final MenuDataBuilder.Handle oxidizerAmount;
    private final MenuDataBuilder.Handle oxidizerFluid;
    private final MenuDataBuilder.Handle padSize;
    private final MenuDataBuilder.Handle canLaunch;
    private final MenuDataBuilder.Handle liquidReady;
    private final MenuDataBuilder.Handle oxidizerReady;
    private final MenuDataBuilder.Handle solidReady;
    private final MenuDataBuilder.Handle designatorReady;
    private final MenuDataBuilder.Handle missileValid;
    private final MenuDataBuilder.Handle liquidFueled;

    public LaunchTableMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (LaunchTableBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public LaunchTableMenu(int windowId, Inventory inventory, LaunchTableBlockEntity be) {
        this(ModMenus.LAUNCH_TABLE.get(), windowId, inventory, be);
    }

    /** Shared layout for the compact launcher, which registers its own menu type. */
    protected LaunchTableMenu(@Nullable MenuType<?> type, int windowId, Inventory inventory,
                              LaunchTableBlockEntity be) {
        super(type, windowId);
        this.be = be;
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        // ContainerData slots are 16-bit; energy/tanks/solid exceed 32767, so split them into
        // the MenuDataBuilder long pair or the client mirror truncates 100000 to -31072.
        this.targetX = builder.longValue(be::targetX);
        this.targetZ = builder.longValue(be::targetZ);
        this.energy = builder.longValue(() -> be.getEnergyStored());
        this.solid = builder.longValue(be::solid);
        this.fuelAmount = builder.longValue(() -> be.fuelTank().getAmount());
        this.fuelFluid = builder.intValue(() -> fluidId(be.fuelTank().getFluid()));
        this.oxidizerAmount = builder.longValue(() -> be.oxidizerTank().getAmount());
        this.oxidizerFluid = builder.intValue(() -> fluidId(be.oxidizerTank().getFluid()));
        this.padSize = builder.intValue(() -> be.padSize().ordinal());
        this.canLaunch = builder.intValue(() -> be.canLaunch() ? 1 : 0);
        this.liquidReady = builder.intValue(be::liquidState);
        this.oxidizerReady = builder.intValue(be::oxidizerState);
        this.solidReady = builder.intValue(be::solidState);
        this.designatorReady = builder.intValue(() -> be.hasDesignator() ? 1 : 0);
        this.missileValid = builder.intValue(() -> be.isMissileValid() ? 1 : 0);
        this.liquidFueled = builder.intValue(() -> be.isLiquidFueled() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        // 1.0.27 ContainerLaunchTable coordinates.
        addSlot(new SlotItemHandler(be.inventory(), LaunchTableBlockEntity.SLOT_MISSILE, 26, 36));
        addSlot(new SlotItemHandler(be.inventory(), LaunchTableBlockEntity.SLOT_DESIGNATOR, 26, 72));
        addSlot(new SlotItemHandler(be.inventory(), LaunchTableBlockEntity.SLOT_FUEL_IN, 116, 72));
        addSlot(new SlotItemHandler(be.inventory(), LaunchTableBlockEntity.SLOT_OXIDIZER_IN, 134, 72));
        addSlot(new SlotItemHandler(be.inventory(), LaunchTableBlockEntity.SLOT_SOLID, 152, 90));
        addSlot(new SlotItemHandler(be.inventory(), LaunchTableBlockEntity.SLOT_BATTERY, 116, 108));
        addSlot(new SlotItemHandler(be.inventory(), LaunchTableBlockEntity.SLOT_FUEL_OUT, 116, 90));
        addSlot(new SlotItemHandler(be.inventory(), LaunchTableBlockEntity.SLOT_OXIDIZER_OUT, 134, 90));
        addPlayerInventory(inventory, 140, 198);
    }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }

    public BlockPos pos() {
        return be.getBlockPos();
    }

    public ItemStack stack(int index) {
        return index >= 0 && index < LaunchTableBlockEntity.SLOT_COUNT
            ? be.inventory().getStackInSlot(index) : ItemStack.EMPTY;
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

    public long solid() {
        return BaseMenu.longAt(data, solid.index());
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

    public int padSize() {
        return data.get(padSize.index());
    }

    public boolean canLaunch() {
        return data.get(canLaunch.index()) != 0;
    }

    public int liquidReady() {
        return data.get(liquidReady.index());
    }

    public int oxidizerReady() {
        return data.get(oxidizerReady.index());
    }

    public int solidReady() {
        return data.get(solidReady.index());
    }

    public boolean designatorReady() {
        return data.get(designatorReady.index()) != 0;
    }

    public boolean liquidFueled() {
        return data.get(liquidFueled.index()) != 0;
    }

    public boolean missileValid() {
        return data.get(missileValid.index()) != 0;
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
            moved = moveItemStackTo(stack, 0, LaunchTableBlockEntity.SLOT_FUEL_OUT, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
