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
import org.ffp.hbm1201machine.common.rbmk.RbmkAutoloaderBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 176x182 autoloader GUI: 9 input / 9 output rods and the enrichment threshold. */
public class RbmkAutoloaderMenu extends BaseMenu {

    public static final int BUTTON_LESS = 0;
    public static final int BUTTON_MORE = 1;
    public static final int MACHINE_SLOTS = RbmkAutoloaderBlockEntity.TOTAL_SLOTS;

    private final RbmkAutoloaderBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle cycle;

    public RbmkAutoloaderMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkAutoloaderBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkAutoloaderMenu(int windowId, Inventory inventory,
                              @Nullable RbmkAutoloaderBlockEntity be) {
        super(ModMenus.RBMK_AUTOLOADER.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.cycle = builder.intValue(() -> be == null ? 0 : be.cycle());
        this.data = builder.build();
        addDataSlots(data);

        if (be != null) {
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    addSlot(new SlotItemHandler(be.inventory(), row * 3 + col,
                        17 + col * 18, 18 + row * 18));
                    addSlot(new SlotItemHandler(be.inventory(), 9 + row * 3 + col,
                        107 + col * 18, 18 + row * 18));
                }
            }
        }
        addPlayerInventory(inventory, 100, 158);
    }

    @Override
    public boolean stillValid(Player player) {
        return RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null) return false;
        if (id == BUTTON_LESS) be.setCycle(be.cycle() - 10);
        else if (id == BUTTON_MORE) be.setCycle(be.cycle() + 10);
        else return false;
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
        } else {
            moved = moveItemStackTo(stack, 0, RbmkAutoloaderBlockEntity.INPUT_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int cycle() { return data.get(cycle.index()); }
}
