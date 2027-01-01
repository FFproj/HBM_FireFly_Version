package org.ffp.hbmaddontemplate;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;

/**
 * Minimal behaviour for the Machine Kit template: counts server ticks, persists the counter and
 * reports it on sneak-right-click. The machine declares a {@code customMenu}, so a normal
 * right-click falls through to the addon's own menu/screen (analysis 241 P3 escape hatch).
 */
public final class DemoMachineBehavior implements MachineBehavior {

    /** One slot, used by the P2a face test: hoppers on the bottom face must not reach it. */
    private final ItemStackHandler inventory = new ItemStackHandler(1);

    private int ticks;

    @Override
    public void serverTick(MachineHost host) {
        ticks++;
    }

    @Override
    public boolean onUse(MachineHost host, Player player, InteractionHand hand, Direction side) {
        // Normal right-click opens the custom menu; sneak keeps the old text readout.
        if (!player.isShiftKeyDown()) return false;
        player.displayClientMessage(
            Component.literal("Demo machine — " + ticks + " server ticks"), false);
        return true;
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public void save(CompoundTag tag, MachineHost host) {
        tag.putInt("ticks", ticks);
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag, MachineHost host) {
        ticks = tag.getInt("ticks");
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
    }
}
