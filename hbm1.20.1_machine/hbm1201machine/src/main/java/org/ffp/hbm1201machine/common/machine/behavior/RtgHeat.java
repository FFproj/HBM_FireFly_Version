package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.item.RtgPelletItem;

/**
 * Shared RTG pellet heat lookup for the machines ported from {@code RTGUtil.updateRTGs}.
 *
 * <p>Old {@code updateRTGs} summed {@link RtgPelletItem#heat()} over a fixed slot range and also
 * advanced pellet decay. This port's pellets do not decay yet (see {@link RtgPelletItem}), so only
 * the heat sum is reproduced here.
 */
public final class RtgHeat {

    /** Sum of all RTG pellet heat values in {@code [from, toExclusive)}. */
    public static int sum(ItemStackHandler inventory, int from, int toExclusive) {
        int heat = 0;
        for (int slot = from; slot < toExclusive; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof RtgPelletItem pellet) {
                heat += pellet.heat();
            }
        }
        return heat;
    }

    public static boolean isPellet(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof RtgPelletItem;
    }

    private RtgHeat() {}
}
