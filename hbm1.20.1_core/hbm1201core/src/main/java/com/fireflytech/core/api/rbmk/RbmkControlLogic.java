package com.fireflytech.core.api.rbmk;

/**
 * Automatic control-rod behaviour (PID, redstone, computer, load-following). Register an
 * implementation with {@link RbmkControlLogics#register} and return it from
 * {@link RbmkControlRod#logic()}; the reactor manager runs it once per tick before applying the
 * rod's absorption.
 */
public interface RbmkControlLogic {

    /**
     * @param view current reactor state
     * @param rod  the rod this logic controls
     */
    void tick(RbmkReactorView view, RbmkControlRod rod);
}
