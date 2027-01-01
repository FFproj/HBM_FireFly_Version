package org.ffp.hbm1201machine.common.reactor.pwr;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code pwr_block}: the placeholder that the assembled PWR controller writes over every
 * interior and casing cell. It stores the original block as a blockstate variant so the reactor
 * still looks like the blocks the player built it from, exactly like the old connected-texture
 * proxy did.
 */
public class PwrPartBlock extends Block implements EntityBlock {

    public enum Variant implements net.minecraft.util.StringRepresentable {
        CASING("casing", "pwr_casing"),
        REFLECTOR("reflector", "pwr_reflector"),
        PORT("port", "pwr_port"),
        FUEL("fuel", "pwr_fuel"),
        CONTROL("control", "pwr_control"),
        CHANNEL("channel", "pwr_channel"),
        HEATEX("heatex", "pwr_heatex"),
        HEATSINK("heatsink", "pwr_heatsink"),
        NEUTRON_SOURCE("neutron_source", "pwr_neutron_source");

        private final String id;
        private final String blockId;

        Variant(String id, String blockId) {
            this.id = id;
            this.blockId = blockId;
        }

        public String id() {
            return id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        /** The original block this variant restores to. */
        public BlockState state() {
            Block block = ForgeRegistries.BLOCKS.getValue(
                new ResourceLocation("hbm1201machine", blockId));
            if (block == null) return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            return block.defaultBlockState();
        }

        @Nullable
        public static Variant of(BlockState state) {
            Block block = state.getBlock();
            ResourceLocation key = ForgeRegistries.BLOCKS.getKey(block);
            if (key == null || !"hbm1201machine".equals(key.getNamespace())) return null;
            String path = key.getPath();
            for (Variant variant : values()) {
                if (variant.blockId.equals(path)) return variant;
            }
            return null;
        }

        public static Variant byId(String id) {
            for (Variant variant : values()) {
                if (variant.id.equals(id)) return variant;
            }
            return CASING;
        }
    }

    public static final EnumProperty<Variant> VARIANT =
        EnumProperty.create("variant", Variant.class);

    public PwrPartBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .pushReaction(PushReaction.BLOCK));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PwrPartBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof PwrPartBlockEntity part) part.serverTick();
        };
    }

    @Override
    @SuppressWarnings("deprecation")
    public List<net.minecraft.world.item.ItemStack> getDrops(BlockState state,
            net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return List.of();
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state,
                                  net.minecraft.world.entity.player.Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PwrPartBlockEntity part) {
            PwrControllerBlockEntity core = part.controller();
            if (core != null) core.disassembleExcept(pos);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    /** True when this state is the port variant (the only cell exposing item/fluid caps). */
    public static boolean isPort(BlockState state) {
        return state.getBlock() instanceof PwrPartBlock
            && state.getValue(VARIANT) == Variant.PORT;
    }
}
