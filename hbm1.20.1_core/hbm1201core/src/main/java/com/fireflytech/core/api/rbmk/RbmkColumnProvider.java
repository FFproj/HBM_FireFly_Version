package com.fireflytech.core.api.rbmk;

/**
 * Implemented by a block entity that acts as one RBMK column. The block entity must call
 * {@link RbmkReactors#register(net.minecraft.server.level.ServerLevel, RbmkColumn)} when it is
 * loaded/placed and {@link RbmkReactors#unregister(net.minecraft.world.level.Level,
 * net.minecraft.core.BlockPos)} when it is removed or unloaded.
 *
 * <p>The provider indirection lets a block entity expose a short-lived column view without the
 * block entity class itself being part of the public API.</p>
 */
public interface RbmkColumnProvider {

    /** The column this block entity currently represents. */
    RbmkColumn rbmkColumn();
}
