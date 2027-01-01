package com.fireflytech.core.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.machine.ButtonSpec;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineGuiButtonHandler;
import com.fireflytech.core.api.machine.MachineGuiSpec;
import com.fireflytech.core.api.machine.MachineGuiStateSource;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SlotKind;
import com.fireflytech.core.api.machine.SlotSpec;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.machine.TankSpec;
import com.fireflytech.core.common.machine.CoreMachineBlock;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Default declarative GUI menu for kit machines (分析/241 §3.4). Slots come from the behaviour's
 * {@link MachineBehavior#menuInventory()}; energy, progress, status and tanks are synced through
 * {@link MenuDataBuilder} (client mirror, no client-side block-entity reads).
 */
public class CoreMachineMenu extends BaseMenu {

    /** Bound by {@code MachineKit} during common setup; only used for {@code getType()}. */
    @Nullable
    private static MenuType<CoreMachineMenu> boundType;

    public static void bindType(@Nullable MenuType<CoreMachineMenu> type) {
        boundType = type;
    }

    private final MachineGuiSpec spec;
    @Nullable private final MachineHost host;
    @Nullable private final MachineBehavior behavior;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle energyCapacity;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle duration;
    private final MenuDataBuilder.Handle status;
    private final List<MenuDataBuilder.Handle> tanks = new ArrayList<>();
    private final List<MenuDataBuilder.Handle> buttonStates = new ArrayList<>();
    /** Kind of each bound machine slot, in menu-slot order (player slots follow). */
    private final List<SlotKind> machineSlotKinds = new ArrayList<>();

    public CoreMachineMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineHost) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public CoreMachineMenu(int windowId, Inventory inventory, @Nullable MachineHost host) {
        super(boundType, windowId);
        this.host = host;
        this.spec = specOf(host);
        this.behavior = host instanceof com.fireflytech.core.common.machine.AbstractMachineBlockEntity
            machine ? machine.behavior() : null;

        boolean client = host == null || host.getLevel() == null || host.getLevel().isClientSide;
        MachineGuiStateSource gui = behavior instanceof MachineGuiStateSource source ? source : null;
        StatusLineProvider provider =
            behavior instanceof StatusLineProvider statusProvider ? statusProvider : null;

        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(() -> host == null ? 0L : host.getEnergyStoredLong());
        this.energyCapacity = builder.longValue(
            () -> host == null ? 0L : host.getMaxEnergyStoredLong());
        this.progress = builder.intValue(() -> gui == null ? 0 : gui.guiProgress());
        this.duration = builder.intValue(
            () -> gui == null || host == null ? 0 : gui.guiDuration(host));
        this.status = builder.intValue(() -> {
            if (provider == null || host == null) return -1;
            MachineStatusLine line = provider.statusLine(host);
            return line == null ? -1 : line.status().ordinal();
        });
        IFluidHandler fluid = behavior == null ? null : behavior.fluidHandler();
        for (TankSpec tank : spec.tanks()) {
            int index = tank.tankIndex();
            tanks.add(builder.tank(
                () -> fluid == null || index < 0 || index >= fluid.getTanks()
                    ? FluidStack.EMPTY : fluid.getFluidInTank(index),
                () -> fluid == null || index < 0 || index >= fluid.getTanks()
                    ? 0L : fluid.getTankCapacity(index)));
        }
        MachineGuiButtonHandler buttonHandler =
            behavior instanceof MachineGuiButtonHandler handler ? handler : null;
        for (ButtonSpec button : spec.buttons()) {
            buttonStates.add(builder.intValue(() -> {
                if (buttonHandler == null || host == null) return 0;
                return buttonHandler.guiButtonState(host, button.id());
            }));
        }
        this.data = builder.build();
        addDataSlots(data);

        IItemHandler machineInventory = behavior == null ? null : behavior.menuInventory();
        for (SlotSpec slot : spec.slots()) {
            if (machineInventory == null || slot.index() >= machineInventory.getSlots()) continue;
            addSlot(new SlotItemHandler(machineInventory, slot.index(), slot.x(), slot.y()) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return slot.kind().playerCanInsert() && super.mayPlace(stack);
                }
            });
            machineSlotKinds.add(slot.kind());
        }
        addPlayerInventory(inventory, spec.playerInventoryY());
    }

    @Nullable
    private static MachineGuiSpec specOf(@Nullable MachineHost host) {
        if (host instanceof BlockEntity be
            && be.getBlockState().getBlock() instanceof CoreMachineBlock block
            && block.spec().gui() != null) {
            return block.spec().gui();
        }
        return MachineGuiSpec.fallback();
    }

    @Override
    public boolean stillValid(Player player) {
        if (!(host instanceof BlockEntity be)) return false;
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    /**
     * Shift-click transfer: machine slots ↔ player inventory. Items are routed by
     * {@link SlotKind} — energy items to BATTERY, upgrades to UPGRADE, everything else to
     * INPUT/NORMAL/FILTER. Output slots only ever move products to the player; the
     * {@code mayPlace} override already blocks player inserts there.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int machineSlots = machineSlotKinds.size();
        boolean moved;
        if (index < machineSlots) {
            moved = moveItemStackTo(stack, machineSlots, slots.size(), true);
        } else if (stack.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
            .isPresent()) {
            moved = moveToKinds(stack, SlotKind.BATTERY);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveToKinds(stack, SlotKind.UPGRADE);
        } else {
            moved = moveToKinds(stack, SlotKind.INPUT, SlotKind.NORMAL, SlotKind.FILTER);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Moves into contiguous runs of the given slot kinds, in declaration order. */
    private boolean moveToKinds(ItemStack stack, SlotKind... kinds) {
        boolean moved = false;
        for (SlotKind kind : kinds) {
            int runStart = -1;
            for (int i = 0; i <= machineSlotKinds.size(); i++) {
                boolean inKind = i < machineSlotKinds.size() && machineSlotKinds.get(i) == kind;
                if (inKind && runStart < 0) {
                    runStart = i;
                } else if (!inKind && runStart >= 0) {
                    if (stack.isEmpty()) return moved;
                    moved |= moveItemStackTo(stack, runStart, i, false);
                    runStart = -1;
                }
            }
        }
        return moved;
    }

    /**
     * Server-side button press. The behaviour decides the effect; the menu marks the host dirty so
     * the toggle state is persisted with the block entity and rebroadcasts the mirrored data.
     */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (host == null || !(behavior instanceof MachineGuiButtonHandler handler)) return false;
        if (!handler.onGuiButton(host, id)) return false;
        host.setChanged();
        broadcastChanges();
        return true;
    }

    // --- client-readable values -------------------------------------------------------------

    public MachineGuiSpec spec() {
        return spec;
    }

    public long energyStored() {
        return longAt(data, energy.index());
    }

    public long energyCapacity() {
        return longAt(data, energyCapacity.index());
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int duration() {
        return data.get(duration.index());
    }

    @Nullable
    public MachineStatus status() {
        int ordinal = data.get(status.index());
        MachineStatus[] values = MachineStatus.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }

    public int tankCount() {
        return tanks.size();
    }

    public long tankAmount(int index) {
        return index >= 0 && index < tanks.size() ? longAt(data, tanks.get(index).index()) : 0;
    }

    public long tankCapacity(int index) {
        return index >= 0 && index < tanks.size()
            ? longAt(data, tanks.get(index).index() + 2) : 0;
    }

    @Nullable
    public Fluid tankFluid(int index) {
        if (index < 0 || index >= tanks.size()) return null;
        return FluidIds.byId(data.get(tanks.get(index).index() + 4));
    }

    public int buttonCount() {
        return buttonStates.size();
    }

    /** Mirrored 0/1 state of the {@code index}-th declared button. */
    public int buttonState(int index) {
        return index >= 0 && index < buttonStates.size()
            ? data.get(buttonStates.get(index).index()) : 0;
    }

    /** Number of machine slots bound before the player inventory (for probes/tests). */
    public int machineSlotCount() {
        return machineSlotKinds.size();
    }
}
