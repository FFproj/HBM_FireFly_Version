package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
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
import net.minecraftforge.network.NetworkHooks;
import com.fireflytech.core.api.material.MoltenMaterials;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.ElectrolyserBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerElectrolyserMetal}: battery, two upgrades, the crystal input and six
 * byproduct outputs. The mode button reopens the fluid menu.
 */
public class ElectrolyserMetalMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = 10;

    private final MachineBlockEntity be;
    @Nullable
    private final ElectrolyserBehavior behavior;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle acid;
    private final MenuDataBuilder.Handle acidFluid;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle duration;
    private final MenuDataBuilder.Handle usage;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle leftMaterial;
    private final MenuDataBuilder.Handle leftAmount;
    private final MenuDataBuilder.Handle rightMaterial;
    private final MenuDataBuilder.Handle rightAmount;

    public ElectrolyserMetalMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ElectrolyserMetalMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ELECTROLYSER_METAL.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ElectrolyserBehavior electrolyser ? electrolyser : null;
        IItemHandler machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(ElectrolyserBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.acid = builder.longValue(() -> behavior == null ? 0L : behavior.acidTank().getAmount());
        this.acidFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.acidTank().getFluid()));
        this.progress = builder.longValue(() -> behavior == null ? 0L : behavior.progressMetal());
        this.duration = builder.intValue(() -> behavior == null ? 0 : behavior.durationMetal());
        this.usage = builder.intValue(() -> behavior == null ? 0 : behavior.usageMetal());
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunningMetal() ? 1 : 0);
        this.leftMaterial = builder.intValue(() -> {
            if (behavior == null || behavior.leftStack() == null) return -1;
            return MoltenMaterials.indexOf(behavior.leftStack().material());
        });
        this.leftAmount = builder.longValue(
            () -> behavior == null || behavior.leftStack() == null ? 0L : behavior.leftStack().amount());
        this.rightMaterial = builder.intValue(() -> {
            if (behavior == null || behavior.rightStack() == null) return -1;
            return MoltenMaterials.indexOf(behavior.rightStack().material());
        });
        this.rightAmount = builder.longValue(
            () -> behavior == null || behavior.rightStack() == null ? 0L : behavior.rightStack().amount());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.BATTERY_SLOT, 186, 109));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.UPGRADE_A, 186, 140));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.UPGRADE_B, 186, 158));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.METAL_INPUT_SLOT, 10, 22));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.METAL_BYPRODUCT_SLOT, 136, 18));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.METAL_BYPRODUCT_SLOT + 1, 154, 18));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.METAL_BYPRODUCT_SLOT + 2, 136, 36));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.METAL_BYPRODUCT_SLOT + 3, 154, 36));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.METAL_BYPRODUCT_SLOT + 4, 136, 54));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.METAL_BYPRODUCT_SLOT + 5, 154, 54));
        addPlayerInventory(inventory, 122);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || behavior == null || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        behavior.setMode(ElectrolyserBehavior.MODE_FLUID);
        be.setChanged();
        NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
            (windowId, inv, p) -> behavior.createMenu(windowId, inv, be),
            be.getBlockState().getBlock().getName()), be.getBlockPos());
        return true;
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
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, ElectrolyserBehavior.BATTERY_SLOT,
                ElectrolyserBehavior.BATTERY_SLOT + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, ElectrolyserBehavior.UPGRADE_A,
                ElectrolyserBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, 3, 4, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int acidAmount() { return (int) longAt(data, acid.index()); }
    @Nullable public Fluid acidFluid() { return FluidIds.byId(data.get(acidFluid.index())); }
    public int progress() { return (int) longAt(data, progress.index()); }
    public int duration() { return data.get(duration.index()); }
    public int usage() { return data.get(usage.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }
    @Nullable public ResourceLocation leftMaterial() {
        return MoltenMaterials.idAt(data.get(leftMaterial.index()));
    }
    public int leftAmount() { return (int) longAt(data, leftAmount.index()); }
    @Nullable public ResourceLocation rightMaterial() {
        return MoltenMaterials.idAt(data.get(rightMaterial.index()));
    }
    public int rightAmount() { return (int) longAt(data, rightAmount.index()); }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
