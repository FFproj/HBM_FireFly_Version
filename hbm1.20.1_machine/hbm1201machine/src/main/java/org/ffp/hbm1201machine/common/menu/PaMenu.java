package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.reactor.albion.PaBlockEntity;
import org.ffp.hbm1201machine.common.reactor.albion.PaDetectorBlockEntity;
import org.ffp.hbm1201machine.common.reactor.albion.PaDipoleBlockEntity;
import org.ffp.hbm1201machine.common.reactor.albion.PaQuadrupoleBlockEntity;
import org.ffp.hbm1201machine.common.reactor.albion.PaSourceBlockEntity;

/**
 * Shared container for the five accelerator GUIs. Old HBM had one container per component; the
 * port keeps a single class because the differences are only the slot layout and the extra data
 * (source status, dipole direction settings).
 */
public class PaMenu extends BaseMenu {

    public enum Kind {
        SOURCE, RFC, QUADRUPOLE, DIPOLE, DETECTOR
    }

    public static final int BUTTON_CANCEL = 0;
    public static final int BUTTON_DIR_LOWER = 1;
    public static final int BUTTON_DIR_UPPER = 2;
    public static final int BUTTON_DIR_REDSTONE = 3;
    /** Threshold button ids are {@code THRESHOLD_BASE + value}. */
    public static final int THRESHOLD_BASE = 1_000;

    private static final int[][] SOURCE_SLOTS = {
        {8, 72}, {62, 18}, {80, 18}, {62, 45}, {80, 45}
    };
    private static final int[][] RFC_SLOTS = {{53, 72}};
    private static final int[][] QUAD_SLOTS = {{26, 72}, {71, 36}};
    private static final int[][] DIPOLE_SLOTS = {{8, 72}, {89, 26}};
    private static final int[][] DETECTOR_SLOTS = {
        {8, 72}, {62, 18}, {80, 18}, {62, 45}, {80, 45}
    };

    private final PaBlockEntity be;
    private final Kind kind;
    private final IItemHandler machineInventory;
    private final int machineSlots;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle temperature;
    private final MenuDataBuilder.Handle cold;
    private final MenuDataBuilder.Handle hot;
    private final MenuDataBuilder.Handle state;
    private final MenuDataBuilder.Handle lastSpeed;
    private final MenuDataBuilder.Handle dirLower;
    private final MenuDataBuilder.Handle dirUpper;
    private final MenuDataBuilder.Handle dirRedstone;
    private final MenuDataBuilder.Handle threshold;

    public PaMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(null, windowId, inventory, buf);
    }

    /** Network factory variant: the menu type is supplied by each registry entry. */
    public PaMenu(MenuType<?> type, int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(type, windowId, inventory, blockEntity(inventory, buf));
    }

    private static PaBlockEntity blockEntity(Inventory inventory, FriendlyByteBuf buf) {
        return (PaBlockEntity) inventory.player.level()
            .getBlockEntity(buf.readBlockPos());
    }

    public PaMenu(MenuType<?> type, int windowId, Inventory inventory, PaBlockEntity be) {
        super(type, windowId);
        this.be = be;
        this.kind = kindOf(be);
        this.machineInventory = be.inventory();
        this.machineSlots = machineInventory.getSlots();

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::storedEnergy);
        this.temperature = builder.intValue(() -> (int) Math.ceil(be.temperature()));
        this.cold = builder.intValue(() -> be.coldTank().getAmount());
        this.hot = builder.intValue(() -> be.hotTank().getAmount());
        this.state = builder.intValue(() -> {
            if (be instanceof PaSourceBlockEntity source) return source.state.ordinal();
            return 0;
        });
        this.lastSpeed = builder.intValue(() -> {
            if (be instanceof PaSourceBlockEntity source) return source.lastSpeed;
            return 0;
        });
        this.dirLower = builder.intValue(() -> {
            if (be instanceof PaDipoleBlockEntity dipole) return dipole.dirLower();
            return 0;
        });
        this.dirUpper = builder.intValue(() -> {
            if (be instanceof PaDipoleBlockEntity dipole) return dipole.dirUpper();
            return 0;
        });
        this.dirRedstone = builder.intValue(() -> {
            if (be instanceof PaDipoleBlockEntity dipole) return dipole.dirRedstone();
            return 0;
        });
        this.threshold = builder.intValue(() -> {
            if (be instanceof PaDipoleBlockEntity dipole) return dipole.threshold();
            return 0;
        });
        this.data = builder.build();
        addDataSlots(data);

        int[][] positions = positions(kind);
        for (int i = 0; i < machineSlots; i++) {
            final int index = i;
            final boolean output = isOutputSlot(index);
            addSlot(new SlotItemHandler(machineInventory, index,
                positions[i][0], positions[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !output;
                }
            });
        }
        addPlayerInventory(inventory, 122, 180);
    }

    private static Kind kindOf(PaBlockEntity be) {
        if (be instanceof PaSourceBlockEntity) return Kind.SOURCE;
        if (be instanceof PaQuadrupoleBlockEntity) return Kind.QUADRUPOLE;
        if (be instanceof PaDipoleBlockEntity) return Kind.DIPOLE;
        if (be instanceof PaDetectorBlockEntity) return Kind.DETECTOR;
        return Kind.RFC;
    }

    private static int[][] positions(Kind kind) {
        switch (kind) {
            case SOURCE: return SOURCE_SLOTS;
            case QUADRUPOLE: return QUAD_SLOTS;
            case DIPOLE: return DIPOLE_SLOTS;
            case DETECTOR: return DETECTOR_SLOTS;
            default: return RFC_SLOTS;
        }
    }

    private boolean isOutputSlot(int index) {
        if (kind == Kind.DETECTOR) return index == 3 || index == 4;
        if (kind == Kind.SOURCE) return index == 3 || index == 4;
        return false;
    }

    public Kind kind() {
        return kind;
    }

    public PaBlockEntity blockEntity() {
        return be;
    }

    public long power() {
        return longAt(data, power.index());
    }

    public long capacity() {
        return be.maxEnergy();
    }

    public int temperature() {
        return dataValue(temperature.index());
    }

    public int cold() {
        return dataValue(cold.index());
    }

    public int hot() {
        return dataValue(hot.index());
    }

    public int coolantCapacity() {
        return PaBlockEntity.COOLANT_CAPACITY;
    }

    public int stateOrdinal() {
        return dataValue(state.index());
    }

    public int lastSpeed() {
        return dataValue(lastSpeed.index());
    }

    public int dirLower() {
        return dataValue(dirLower.index());
    }

    public int dirUpper() {
        return dataValue(dirUpper.index());
    }

    public int dirRedstone() {
        return dataValue(dirRedstone.index());
    }

    public int threshold() {
        return dataValue(threshold.index());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (kind == Kind.SOURCE && id == BUTTON_CANCEL) {
            if (be instanceof PaSourceBlockEntity source) {
                source.particle = null;
                source.state = org.ffp.hbm1201machine.common.reactor.albion.PaState.IDLE;
                return true;
            }
            return false;
        }
        if (kind == Kind.DIPOLE && be instanceof PaDipoleBlockEntity dipole) {
            if (id == BUTTON_DIR_LOWER) {
                dipole.setDirLower(dipole.dirLower() + 1);
                return true;
            }
            if (id == BUTTON_DIR_UPPER) {
                dipole.setDirUpper(dipole.dirUpper() + 1);
                return true;
            }
            if (id == BUTTON_DIR_REDSTONE) {
                dipole.setDirRedstone(dipole.dirRedstone() + 1);
                return true;
            }
            if (id >= THRESHOLD_BASE) {
                dipole.setThreshold(id - THRESHOLD_BASE);
                return true;
            }
        }
        return false;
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
        if (index < machineSlots) {
            moved = moveItemStackTo(stack, machineSlots, slots.size(), true);
        } else {
            int limit = kind == Kind.RFC ? 1 : 3;
            if (kind == Kind.QUADRUPOLE || kind == Kind.DIPOLE) limit = 2;
            moved = moveItemStackTo(stack, 0, limit, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
