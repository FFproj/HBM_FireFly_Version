package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.ffp.hbm1201nuclear.common.blockentity.VolcanoCoreBlockEntity;

/**
 * Old {@code BlockVolcano} (and its radioactive sibling metadata).
 *
 * <p>The old block had five metadata variants; 1.20 has no metadata, so each variant is its own
 * block id. All five share {@link VolcanoCoreBlockEntity}; the variant decides whether the core
 * grows, extinguishes or is a smouldering shield volcano.</p>
 */
public class VolcanoCoreBlock extends BaseEntityBlock {

    public enum Variant {
        STATIC_ACTIVE,
        STATIC_EXTINGUISHING,
        GROWING_ACTIVE,
        GROWING_EXTINGUISHING,
        SMOLDERING
    }

    private final Variant variant;

    public VolcanoCoreBlock(Variant variant) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_ORANGE)
            .strength(-1.0F, 10_000.0F)
            .sound(SoundType.STONE)
            .lightLevel(state -> 7));
        this.variant = variant;
        registerDefaultState(stateDefinition.any());
    }

    public Variant variant() {
        return variant;
    }

    public boolean isGrowing() {
        return variant == Variant.GROWING_ACTIVE
            || variant == Variant.GROWING_EXTINGUISHING;
    }

    public boolean isExtinguishing() {
        return variant == Variant.STATIC_EXTINGUISHING
            || variant == Variant.GROWING_EXTINGUISHING;
    }

    public boolean isSmoldering() {
        return variant == Variant.SMOLDERING;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VolcanoCoreBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof VolcanoCoreBlockEntity core) {
                VolcanoCoreBlockEntity.tick(tickLevel, pos, tickState, core);
            }
        };
    }
}
