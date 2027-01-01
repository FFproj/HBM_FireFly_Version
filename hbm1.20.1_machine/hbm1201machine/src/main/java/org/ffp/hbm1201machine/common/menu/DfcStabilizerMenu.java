package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.reactor.dfc.AmsLensItem;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Old {@code gui_stabilizer.png}: lens slot, power bar, watts bar and the +/- button. */
public class DfcStabilizerMenu extends BaseMenu {

    public static final int BUTTON_WATTS_UP = 0;
    public static final int BUTTON_WATTS_DOWN = 2;

    private final DfcPartBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle watts;
    private final MenuDataBuilder.Handle damage;

    public DfcStabilizerMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (DfcPartBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public DfcStabilizerMenu(int windowId, Inventory inventory, @Nullable DfcPartBlockEntity be) {
        super(ModMenus.DFC_STABILIZER.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(() -> be == null ? 0L : be.energyStored());
        this.watts = builder.intValue(() -> be == null ? 0 : be.watts());
        this.damage = builder.longValue(() -> be == null ? -1L
            : AmsLensItem.damage(be.inventory().getStackInSlot(0)));
        this.data = builder.build();
        addDataSlots(data);
        if (be != null) {
            addSlot(new SlotItemHandler(be.inventory(), 0, 80, 17));
        }
        addPlayerInventory(inventory, 84, 142);
    }

    @Override
    public boolean stillValid(Player player) {
        if (be == null || be.getLevel() == null) return false;
        return player.distanceToSqr(be.getBlockPos().getX() + 0.5D,
            be.getBlockPos().getY() + 0.5D, be.getBlockPos().getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null) return false;
        if (id == BUTTON_WATTS_UP) {
            be.cycleWatts(1);
            return true;
        }
        if (id == BUTTON_WATTS_DOWN) {
            be.cycleWatts(-1);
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
        if (index == 0) moved = moveItemStackTo(stack, 1, slots.size(), true);
        else moved = moveItemStackTo(stack, 0, 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long power() { return longAt(data, power.index()); }
    public int watts() { return data.get(watts.index()); }
    public long damage() { return longAt(data, damage.index()); }
}
