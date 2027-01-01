package org.ffp.hbm1201machine.common.reactor.fusion;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;

/** Old {@code BlockFusionComponent}: base block plus the three torus shell skins. */
public class FusionComponentBlock extends Block {

    public enum Variant implements StringRepresentable {
        BASE("base", "fusion_component"),
        BSCCO_WELDED("bscco_welded", "fusion_component_bscco_welded"),
        BLANKET("blanket", "fusion_component_blanket"),
        MOTOR("motor", "fusion_component_motor");

        private final String id;
        private final String texture;

        Variant(String id, String texture) {
            this.id = id;
            this.texture = texture;
        }

        public String id() {
            return id;
        }

        public String texture() {
            return texture;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        public static Variant byId(String id) {
            for (Variant variant : values()) {
                if (variant.id.equals(id)) return variant;
            }
            return BASE;
        }
    }

    public static final EnumProperty<Variant> VARIANT =
        EnumProperty.create("variant", Variant.class);

    public FusionComponentBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 30.0F));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT);
    }
}
