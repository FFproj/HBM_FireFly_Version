package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.ror.RadioTorchCounterBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Three filter slots + three RTTY channels, old {@code ContainerCounterTorch} layout. */
public class RadioTorchCounterMenu extends BaseMenu {

    private final RadioTorchCounterBlockEntity be;

    public RadioTorchCounterMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RadioTorchCounterBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RadioTorchCounterMenu(int windowId, Inventory inventory,
                                 @Nullable RadioTorchCounterBlockEntity be) {
        super(ModMenus.RADIO_TORCH_COUNTER.get(), windowId);
        this.be = be;
        if (be != null) {
            for (int i = 0; i < RadioTorchCounterBlockEntity.CHANNEL_COUNT; i++) {
                addSlot(new SlotItemHandler(be.inventory(), i, 138, 18 + 44 * i));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 12 + col * 18,
                    156 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 12 + col * 18, 214));
        }
    }

    public @Nullable RadioTorchCounterBlockEntity counter() { return be; }

    public BlockPos position() { return be == null ? BlockPos.ZERO : be.getBlockPos(); }

    @Override
    public boolean stillValid(Player player) {
        return be != null && RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
