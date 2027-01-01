package org.ffp.hbm1201machine.common.reactor.dfc;

import net.minecraft.core.Direction;

/**
 * Old {@code ILaserable} plus the old emitter's pass-through rule: a DFC core does not absorb the
 * beam, it returns the amplified remainder so the emitter can keep traversing the line. Receivers
 * return 0 and reject lasers hitting a non-front face.
 */
public interface DfcLaserTarget {

    /**
     * @param joules        energy arriving at this block
     * @param beamDirection direction the beam is travelling
     * @return joules that continue along the beam (0 for an absorbing target)
     */
    long receiveLaser(long joules, Direction beamDirection);
}
