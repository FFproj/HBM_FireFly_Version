package com.fireflytech.core.common.network.nodes;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.fireflytech.core.api.fluid.FluidPortRole;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * One network node.
 *
 * @param pos     immutable world position
 * @param conduit true = connectivity only (cable/pipe/shell cell); false = terminal whose
 *                capability is queried during settlement
 * @param owner   identity used to merge cells that delegate to one storage/tank (ports of a
 *                multiblock machine all point at the master cell); ordinary terminals/conduits
 *                use their own position
 * @param side    preferred capability side for foreign terminals; {@code null} for HBM nodes
 * @param throughput FE/t cap for a cable conduit; 0 = uncapped (non-cable conduits/terminals)
 * @param role    declared fluid direction for this endpoint; {@link FluidPortRole#UNSPECIFIED}
 *                for cables, pipes, foreign blocks and legacy machines (probe fallback)
 * @param blockedSides bit mask ({@code 1 << Direction.ordinal()}) of sides this node refuses to
 *                connect through; used by fluid pipes whose player-configurable side is closed
 */
@ApiStatus.Internal
public record Node(BlockPos pos, boolean conduit, BlockPos owner, @Nullable Direction side,
                   long throughput, FluidPortRole role, int blockedSides) {

    public Node {
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(owner, "owner");
        role = role == null ? FluidPortRole.UNSPECIFIED : role;
        pos = pos.immutable();
        owner = owner.immutable();
    }

    public boolean blocks(Direction direction) {
        return (blockedSides & (1 << direction.ordinal())) != 0;
    }

    public static Node terminal(BlockPos pos, BlockPos owner) {
        return new Node(pos, false, owner, null, 0, FluidPortRole.UNSPECIFIED, 0);
    }

    public static Node terminal(BlockPos pos, BlockPos owner, FluidPortRole role) {
        return new Node(pos, false, owner, null, 0, role, 0);
    }

    public static Node conduit(BlockPos pos) {
        return new Node(pos, true, pos, null, 0, FluidPortRole.UNSPECIFIED, 0);
    }

    public static Node conduit(BlockPos pos, long throughput) {
        return new Node(pos, true, pos, null, Math.max(0, throughput),
            FluidPortRole.UNSPECIFIED, 0);
    }

    public static Node conduit(BlockPos pos, int blockedSides) {
        return new Node(pos, true, pos, null, 0, FluidPortRole.UNSPECIFIED, blockedSides);
    }

    public static Node foreign(BlockPos pos, Direction sideTowardNetwork) {
        return new Node(pos, false, pos, Objects.requireNonNull(sideTowardNetwork, "side"), 0,
            FluidPortRole.UNSPECIFIED, 0);
    }
}
