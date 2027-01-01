package com.fireflytech.core.api.rbmk;

/**
 * Implemented by a column block entity that wants to drive the shared machine renderer. The
 * renderer reads this state on the client; the server-side column remains authoritative.
 */
public interface RbmkRenderStateSource {

    /** Current visual state; must be cheap and side-effect free. */
    RbmkColumnRenderState rbmkRenderState();
}
