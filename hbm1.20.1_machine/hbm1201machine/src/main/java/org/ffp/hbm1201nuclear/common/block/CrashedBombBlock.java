package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.phys.BlockHitResult;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import org.ffp.hbm1201nuclear.common.blockentity.CrashedBombBlockEntity;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code BlockCrashedBomb}: the four dud warheads ("Dud").
 *
 * <p>Each variant leaks its own radiation while it sits there and can be defused with the defuser,
 * which drops its remaining components. Without the defuser it cannot be broken, but a detonator
 * (or the old right-click trigger through {@link IBomb}) sets it off.</p>
 */
public class CrashedBombBlock extends BaseEntityBlock implements IBomb {

    public enum DudType {
        BALEFIRE,
        CONVENTIONAL,
        NUKE,
        SALTED
    }

    private final DudType type;

    public CrashedBombBlock(DudType type) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(-1.0F, 3_600_000.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
        this.type = type;
        registerDefaultState(stateDefinition.any());
    }

    public DudType type() {
        return type;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrashedBombBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof CrashedBombBlockEntity dud) {
                CrashedBombBlockEntity.tick(tickLevel, pos, tickState, dud);
            }
        };
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean defuser = held.is(ModItems.DEFUSER.get()) || held.is(ModItems.DEFUSER_DESH.get());
        if (!defuser) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        dropComponents(level, pos);
        level.removeBlock(pos, false);
        level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
            net.minecraft.sounds.SoundEvents.ITEM_PICKUP,
            net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, 1.6F);
        return InteractionResult.CONSUME;
    }

    private void dropComponents(Level level, BlockPos pos) {
        switch (type) {
            case BALEFIRE -> pop(level, pos, new ItemStack(ModItems.EGG_BALEFIRE_SHARD.get()));
            case CONVENTIONAL -> pop(level, pos, new ItemStack(Items.TNT, 16));
            case NUKE -> {
                pop(level, pos, new ItemStack(Items.TNT, 8));
                pop(level, pos, new ItemStack(resource("billet_plutonium"), 4));
            }
            case SALTED -> {
                pop(level, pos, new ItemStack(Items.TNT, 8));
                pop(level, pos, new ItemStack(resource("billet_plutonium"), 2));
                pop(level, pos, new ItemStack(resource("ingot_cobalt"), 12));
            }
        }
    }

    private static net.minecraft.world.item.Item resource(String id) {
        var material =
            org.ffp.hbm1201resource.common.init.ModItems.MATERIAL_ITEMS.get(id);
        if (material != null) return material.get();
        var legacy =
            org.ffp.hbm1201resource.common.init.ModItems.LEGACY_MATERIAL_ITEMS.get(id);
        return legacy == null ? Items.AIR : legacy.get();
    }

    private static void pop(Level level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) return;
        net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5D,
            pos.getY() + 0.5D, pos.getZ() + 0.5D, stack);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        level.removeBlock(pos, false);
        if (!(level instanceof ServerLevel server)) return BombReturnCode.DETONATED;
        switch (type) {
            case BALEFIRE -> ExplosionEngine.detonateScheduled(server, pos,
                ExplosionSpec.builder(ExplosionType.BALEFIRE)
                    .radius((int) (NuclearConfig.manRadius * 1.25F))
                    .entityDamage(12.5D)
                    .build());
            case CONVENTIONAL -> ExplosionEngine.detonateScheduled(server, pos,
                ExplosionSpec.builder(ExplosionType.STANDARD)
                    .radius(35.0F)
                    .entityDamage(5.0D)
                    .build());
            case NUKE -> ExplosionEngine.detonateScheduled(server, pos,
                ExplosionSpec.builder(ExplosionType.NUKE)
                    .radius(35.0F)
                    .radiation(350.0F)
                    .entityDamage(12.5D)
                    .build());
            case SALTED -> ExplosionEngine.detonateScheduled(server, pos,
                ExplosionSpec.builder(ExplosionType.NUKE)
                    .radius(25.0F)
                    .radiation(275.0F)
                    .entityDamage(12.5D)
                    .build());
        }
        return BombReturnCode.DETONATED;
    }
}
