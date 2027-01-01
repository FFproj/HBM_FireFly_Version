package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 176x186 fuel-channel GUI: one rod slot plus the old depletion/xenon bars. */
public class RbmkFuelMenu extends BaseMenu {

    private static final int MACHINE_SLOTS = 1;

    private final RbmkFuelRodBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle flux;
    private final MenuDataBuilder.Handle depletion;
    private final MenuDataBuilder.Handle hull;
    private final MenuDataBuilder.Handle poison;
    private final MenuDataBuilder.Handle hasRod;

    public RbmkFuelMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkFuelRodBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkFuelMenu(int windowId, Inventory inventory, @Nullable RbmkFuelRodBlockEntity be) {
        super(ModMenus.RBMK_ROD.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.heat = builder.intValue(() -> be == null ? 0 : (int) be.heat());
        this.flux = builder.intValue(() -> be == null ? 0
            : (int) Math.min(Integer.MAX_VALUE, be.receivedFlux().quantity() * 100.0D));
        this.depletion = builder.intValue(() -> be == null ? 0
            : (int) ((1.0D - be.enrichment()) * 1000.0D));
        this.hull = builder.intValue(() -> be == null ? 0 : (int) be.hullHeat());
        this.poison = builder.intValue(() -> be == null ? 0 : (int) (be.poison() * 10.0D));
        this.hasRod = builder.intValue(() -> be != null && be.hasFuel() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        if (be != null) {
            addSlot(new SlotItemHandler(be.inventory(), 0, 80, 45) {
                @Override
                public boolean mayPickup(Player player) {
                    return be.canManuallyExtract();
                }
            });
        }
        addPlayerInventory(inventory, 104, 162);
    }

    @Override
    public boolean stillValid(Player player) {
        return RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        if (index < MACHINE_SLOTS && be != null && !be.canManuallyExtract()) {
            return ItemStack.EMPTY;
        }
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
    public int depletion() { return data.get(depletion.index()); }
    public int hull() { return data.get(hull.index()); }
    public int poison() { return data.get(poison.index()); }
    public boolean hasRod() { return data.get(hasRod.index()) != 0; }
}
