package org.ffp.hbm1201machine.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.MissileAssemblyBlockEntity;
import org.ffp.hbm1201machine.common.network.MissileVisualPacket;

/** Client half of {@link MissileVisualPacket}. */
public final class MissileVisualClient {

    private MissileVisualClient() {
    }

    public static void apply(MissileVisualPacket msg) {
        if (Minecraft.getInstance().level == null) return;
        BlockEntity be = Minecraft.getInstance().level.getBlockEntity(msg.pos());
        if (be instanceof MissileAssemblyBlockEntity bench) {
            bench.setVisualParts(msg.warhead(), msg.fuselage(), msg.stability(),
                msg.thruster());
        } else if (be instanceof LaunchTableBlockEntity table) {
            table.setVisualParts(msg.warhead(), msg.fuselage(), msg.stability(),
                msg.thruster());
        }
    }
}
