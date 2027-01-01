package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkHooks;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;

import java.util.List;

/**
 * Blast-furnace extension, ported from the deprecated {@code MachineDiFurnaceExtension}. The old
 * proxy block sat on top of the blast furnace core and forwarded right-clicks to the core's GUI. The
 * port keeps that behaviour (right-click opens the machine below) and a status line.
 */
public final class DifurnaceExtensionBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_difurnace_extension";

    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        if (player.isShiftKeyDown() || !(player instanceof ServerPlayer serverPlayer)) return false;
        BlockEntity below = be.getLevel().getBlockEntity(be.getBlockPos().below());
        if (below instanceof MachineBlockEntity machine && machine.hasMenu()) {
            NetworkHooks.openScreen(serverPlayer, machine,
                buf -> buf.writeBlockPos(machine.getBlockPos()));
            return true;
        }
        return false;
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable("status.hbm1201machine.machine_difurnace_extension.line")
            .getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(MachineStatus.IDLE,
            Component.translatable("status.hbm1201machine.machine_difurnace_extension.line"));
    }
}
