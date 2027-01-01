package org.ffp.hbm1201machine.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadLargeBlockEntity;
import org.ffp.hbm1201machine.common.network.LaunchPadLargePacket;

/** Client half of {@link LaunchPadLargePacket}. */
public final class LaunchPadLargeClient {

    private LaunchPadLargeClient() {
    }

    public static void apply(LaunchPadLargePacket msg) {
        if (Minecraft.getInstance().level == null) return;
        BlockEntity be = Minecraft.getInstance().level.getBlockEntity(msg.pos());
        if (be instanceof LaunchPadLargeBlockEntity pad) {
            pad.applyAnimation(msg.formFactor(), msg.lift(), msg.erector(), msg.erected(),
                msg.readyToLoad(), msg.state());
        }
    }
}
