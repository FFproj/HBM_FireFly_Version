package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.DesignatorItem;

/**
 * Old {@code ContainerLaunchPadRusted}: output slot at (26,72), code/key at (116/134,45) and the
 * designator at (26,99). The release button (26,36) ejects the loaded missile into the output.
 */
public class LaunchPadRustedMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = LaunchPadRustedBlockEntity.SLOT_COUNT;
    public static final int BUTTON_RELEASE = 0;

    private final LaunchPadRustedBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle missileLoaded;

    public LaunchPadRustedMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (LaunchPadRustedBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public LaunchPadRustedMenu(int windowId, Inventory inventory,
                               LaunchPadRustedBlockEntity be) {
        super(ModMenus.LAUNCH_PAD_RUSTED.get(), windowId);
        this.be = be;
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.missileLoaded = builder.intValue(() -> be.isMissileLoaded() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new OutputSlot(be.inventory(), LaunchPadRustedBlockEntity.SLOT_MISSILE,
            26, 72));
        addSlot(new SlotItemHandler(be.inventory(), LaunchPadRustedBlockEntity.SLOT_CODE,
            116, 45));
        addSlot(new SlotItemHandler(be.inventory(), LaunchPadRustedBlockEntity.SLOT_KEY,
            134, 45));
        addSlot(new SlotItemHandler(be.inventory(),
            LaunchPadRustedBlockEntity.SLOT_DESIGNATOR, 26, 99));
        addPlayerInventory(inventory, 154, 212);
    }

    public boolean missileLoaded() {
        return data.get(missileLoaded.index()) != 0;
    }

    public net.minecraft.core.BlockPos position() {
        return be.getBlockPos();
    }

    public ItemStack stack(int index) {
        return index >= 0 && index < MENU_MACHINE_SLOTS
            ? be.inventory().getStackInSlot(index) : ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_RELEASE) {
            return be.releaseMissile();
        }
        return super.clickMenuButton(player, id);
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
        } else if (stack.getItem() instanceof DesignatorItem) {
            moved = moveItemStackTo(stack, LaunchPadRustedBlockEntity.SLOT_DESIGNATOR,
                LaunchPadRustedBlockEntity.SLOT_DESIGNATOR + 1, false);
        } else if (stack.is(ModItems.LAUNCH_CODE.get())) {
            moved = moveItemStackTo(stack, LaunchPadRustedBlockEntity.SLOT_CODE,
                LaunchPadRustedBlockEntity.SLOT_CODE + 1, false);
        } else if (stack.is(ModItems.LAUNCH_KEY.get())) {
            moved = moveItemStackTo(stack, LaunchPadRustedBlockEntity.SLOT_KEY,
                LaunchPadRustedBlockEntity.SLOT_KEY + 1, false);
        } else {
            return ItemStack.EMPTY;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Old {@code SlotCraftingOutput}: the ejected missile can only be taken out. */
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
