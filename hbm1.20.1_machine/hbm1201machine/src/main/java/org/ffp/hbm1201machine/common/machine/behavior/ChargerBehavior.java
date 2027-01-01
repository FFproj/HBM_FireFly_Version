package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.util.StatusLines;

import java.util.ArrayList;
import java.util.List;

/**
 * Charger, ported from {@code TileEntityCharger}: it charges the battery items of players standing
 * on the block itself (old AABB = the block centre expanded 0.5 in X/Z and 0.5 tall).
 *
 * <p>The old tile summed the batteries' charge rate while the energy net pushed power into it and
 * only started transferring once it had been "on" for {@link #DELAY} ticks; that one-second ramp is
 * kept. Power is taken from the machine's own FE buffer (the energy net fills it), so the charger
 * works like any other consumer.
 *
 * <p>Not ported: the hiss/piston sounds and the magic-crit particles.
 */
public final class ChargerBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "charger";

    /** Old {@code TileEntityCharger.delay}: ramps for one second before it charges. */
    private static final int DELAY = 20;

    private int usingTicks;
    /** Players inside the charge volume, for the look overlay. */
    private int nearby;

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        BlockPos pos = be.getBlockPos();
        // The old tile scanned the block centre expanded 0.5 x/z and 0 tall, which only ever
        // contained a player standing *inside* the block cell — in this port the charger is a
        // normal solid block, so that box never matched anyone. Cover the block itself plus half a
        // block around it, from the floor to two blocks up (standing on top or next to it).
        AABB box = new AABB(
            pos.getX() - 0.5D, pos.getY(), pos.getZ() - 0.5D,
            pos.getX() + 1.5D, pos.getY() + 2.0D, pos.getZ() + 1.5D);
        List<Player> players = level.getEntitiesOfClass(Player.class, box);
        nearby = players.size();

        boolean demand = false;
        for (Player player : players) {
            if (chargeable(player)) {
                demand = true;
                break;
            }
        }
        if (demand && usingTicks < DELAY) {
            usingTicks++;
        } else if (!demand && usingTicks > 0) {
            usingTicks--;
        }
        if (!demand || usingTicks < DELAY) return;

        long power = be.getEnergyStoredLong();
        if (power <= 0) return;
        long moved = 0;
        for (Player player : players) {
            for (ItemStack stack : batteries(player)) {
                // Old rate: max(power / 5, 1), further capped by the remaining buffer.
                long limit = Math.min(Integer.MAX_VALUE, Math.max(power / 5L, 1L));
                int got = MachineItemInteractions.chargeItem(be, stack, (int) limit);
                if (got > 0) {
                    power -= got;
                    moved += got;
                }
            }
        }
        if (moved > 0) {
            be.extractEnergyLong(moved);
            be.setChanged();
        }
    }

    /** Held items plus the four armour slots, like the old {@code getEquipmentInSlot(0..4)}. */
    private static List<ItemStack> batteries(Player player) {
        List<ItemStack> stacks = new ArrayList<>(6);
        stacks.add(player.getMainHandItem());
        stacks.add(player.getOffhandItem());
        for (ItemStack armour : player.getArmorSlots()) stacks.add(armour);
        return stacks;
    }

    private static boolean chargeable(Player player) {
        for (ItemStack stack : batteries(player)) {
            IEnergyStorage battery = stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
            if (battery != null && battery.canReceive() && battery.receiveEnergy(1, true) > 0) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(4);
        lines.add("§bBuffered: §f" + be.getEnergyStoredLong() + " / "
            + be.getMaxEnergyStoredLong() + " FE");
        lines.add("§7Players in range: §f" + nearby);
        if (be.getEnergyStoredLong() <= 0) {
            lines.add("§7State: §8No power");
        } else if (nearby == 0) {
            lines.add("§7State: §8No player");
        } else if (usingTicks >= DELAY) {
            lines.add("§7State: §aCharging");
        } else {
            // Same bar grammar as the sawmill/cooling-tower batch (分析/232).
            lines.add(StatusLines.progress("Ramping", usingTicks, DELAY));
        }
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        if (be.getEnergyStoredLong() <= 0) return MachineStatusLine.of(MachineStatus.NO_ENERGY);
        if (nearby == 0) return MachineStatusLine.of(MachineStatus.IDLE);
        return MachineStatusLine.of(MachineStatus.WORKING);
    }
}
