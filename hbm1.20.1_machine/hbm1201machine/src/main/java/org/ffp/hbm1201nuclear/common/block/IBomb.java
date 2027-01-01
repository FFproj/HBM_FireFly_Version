package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Old {@code com.hbm.interfaces.IBomb}: the contract every remotely triggerable bomb exposes.
 *
 * <p>The old enum is kept verbatim (including the {@code UNDEFINED} client placeholder) because
 * the detonator shows one chat line per code and future warheads will reuse it.</p>
 */
public interface IBomb {

    /** Triggers the bomb. Server side only; the return code is meant for the triggering player. */
    BombReturnCode explode(Level level, BlockPos pos);

    enum BombReturnCode {
        /** Non-null placeholder for the client, which ignores the code. */
        UNDEFINED(false, ""),
        DETONATED(true, "bomb.hbm1201nuclear.detonated"),
        TRIGGERED(true, "bomb.hbm1201nuclear.triggered"),
        LAUNCHED(true, "bomb.hbm1201nuclear.launched"),
        ERROR_MISSING_COMPONENT(false, "bomb.hbm1201nuclear.missing_component"),
        ERROR_INCOMPATIBLE(false, "bomb.hbm1201nuclear.incompatible"),
        ERROR_NO_BOMB(false, "bomb.hbm1201nuclear.no_bomb");

        private final boolean success;
        private final String translationKey;

        BombReturnCode(boolean success, String translationKey) {
            this.success = success;
            this.translationKey = translationKey;
        }

        public boolean wasSuccessful() {
            return success;
        }

        public String translationKey() {
            return translationKey;
        }
    }
}
