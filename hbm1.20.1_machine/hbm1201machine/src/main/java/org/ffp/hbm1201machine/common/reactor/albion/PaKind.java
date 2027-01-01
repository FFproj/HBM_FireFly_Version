package org.ffp.hbm1201machine.common.reactor.albion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiFunction;

/** The six old {@code pa_*} dummyable components, one block id each in the port. */
public enum PaKind {
    SOURCE("pa_source", PaSourceBlockEntity::new),
    BEAMLINE("pa_beamline", PaBeamlineBlockEntity::new),
    RFC("pa_rfc", PaRfcBlockEntity::new),
    QUADRUPOLE("pa_quadrupole", PaQuadrupoleBlockEntity::new),
    DIPOLE("pa_dipole", PaDipoleBlockEntity::new),
    DETECTOR("pa_detector", PaDetectorBlockEntity::new);

    private final String id;
    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;

    PaKind(String id, BiFunction<BlockPos, BlockState, BlockEntity> factory) {
        this.id = id;
        this.factory = factory;
    }

    public String id() {
        return id;
    }

    public BlockEntity create(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }
}
