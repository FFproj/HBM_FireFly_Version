package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.blockentity.MissileAssemblyBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;

/**
 * Old {@code ContainerMachineMissileAssembly}: five part slots, one output slot and a single
 * "assemble" button (176x222 panel, player inventory starts at y=140).
 */
public class MissileAssemblyMenu extends BaseMenu {

    public static final int BUTTON_ASSEMBLE = 0;
    public static final int MACHINE_SLOTS = MissileAssemblyBlockEntity.SLOTS;

    private final MissileAssemblyBlockEntity be;
    private final com.fireflytech.core.common.menu.MenuDataBuilder.Handle chipReady;
    private final com.fireflytech.core.common.menu.MenuDataBuilder.Handle warheadReady;
    private final com.fireflytech.core.common.menu.MenuDataBuilder.Handle fuselageReady;
    private final com.fireflytech.core.common.menu.MenuDataBuilder.Handle stabilityReady;
    private final com.fireflytech.core.common.menu.MenuDataBuilder.Handle thrusterReady;
    private final com.fireflytech.core.common.menu.MenuDataBuilder.Handle canBuild;
    private final net.minecraft.world.inventory.ContainerData data;

    public MissileAssemblyMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MissileAssemblyBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public MissileAssemblyMenu(int windowId, Inventory inventory, MissileAssemblyBlockEntity be) {
        super(ModMenus.MISSILE_ASSEMBLY.get(), windowId);
        this.be = be;
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        com.fireflytech.core.common.menu.MenuDataBuilder builder =
            com.fireflytech.core.common.menu.MenuDataBuilder.of(client);
        this.chipReady = builder.intValue(be::chipState);
        this.warheadReady = builder.intValue(be::warheadState);
        this.fuselageReady = builder.intValue(be::fuselageState);
        this.stabilityReady = builder.intValue(be::stabilityState);
        this.thrusterReady = builder.intValue(be::thrusterState);
        this.canBuild = builder.intValue(() -> be.canBuild() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        IItemHandler handler = be.inventory();
        for (int i = 0; i < 5; i++) {
            addSlot(new SlotItemHandler(handler, i, 8 + 18 * i, 36));
        }
        addSlot(new OutputSlot(handler, MissileAssemblyBlockEntity.OUTPUT, 152, 36));
        addPlayerInventory(inventory, 140, 198);
    }

    public MissileAssemblyBlockEntity blockEntity() {
        return be;
    }

    public ItemStack stack(int index) {
        return index >= 0 && index < slots.size() ? slots.get(index).getItem() : ItemStack.EMPTY;
    }

    public int chipReady() {
        return data.get(chipReady.index());
    }

    public int warheadReady() {
        return data.get(warheadReady.index());
    }

    public int fuselageReady() {
        return data.get(fuselageReady.index());
    }

    public int stabilityReady() {
        return data.get(stabilityReady.index());
    }

    public int thrusterReady() {
        return data.get(thrusterReady.index());
    }

    public boolean canBuild() {
        return data.get(canBuild.index()) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_ASSEMBLE) return false;
        be.construct();
        return true;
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
            moved = moveItemStackTo(stack, 0, MissileAssemblyBlockEntity.OUTPUT, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Old {@code SlotTakeOnly}: the assembled missile cannot be put back. */
    private static final class OutputSlot extends SlotItemHandler {
        private OutputSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
