package org.ffp.hbm1201nuclear.client.armor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.EntityRenderersEvent;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.item.GasMaskItem;

/**
 * Layer definitions and per-item model selection for the ported mask/goggles models.
 *
 * <p>Baked lazily on first render: the item's {@code initializeClient} runs before the client
 * model set exists.</p>
 */
public final class MaskArmorLayers {

    public static final ModelLayerLocation GAS_MASK = layer("gas_mask");
    public static final ModelLayerLocation M65 = layer("m65");
    public static final ModelLayerLocation GOGGLES = layer("goggles");

    private static GasMaskModel gasMaskModel;
    private static M65Model m65Model;
    private static GogglesModel gogglesModel;
    private static M65Model attachmentMask;
    private static M65Model attachmentMaskMono;

    private MaskArmorLayers() {}

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(
            new ResourceLocation(Hbm1201machine.MODID, name), "main");
    }

    public static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GAS_MASK, GasMaskModel::create);
        event.registerLayerDefinition(M65, M65Model::create);
        event.registerLayerDefinition(GOGGLES, GogglesModel::create);
    }

    /** Eager bake after the layer definitions exist; also lets the client gate catch bad models. */
    public static void bake(net.minecraft.client.model.geom.EntityModelSet models) {
        if (gasMaskModel == null) gasMaskModel = new GasMaskModel(models.bakeLayer(GAS_MASK));
        if (m65Model == null) m65Model = new M65Model(models.bakeLayer(M65));
        if (gogglesModel == null) gogglesModel = new GogglesModel(models.bakeLayer(GOGGLES));
    }

    /** Returns the mask model for the stack, or {@code null} to keep the vanilla armor model. */
    public static HumanoidModel<?> modelFor(ItemStack stack) {
        Item item = stack.getItem();
        if (item == ModItems.GAS_MASK.get()) return gasMask();
        if (item == ModItems.GAS_MASK_M65.get() || item == ModItems.GAS_MASK_MONO.get()
            || item == ModItems.LIQUIDATOR_HELMET.get()) {
            M65Model model = m65();
            model.setFilterVisible(!GasMaskItem.readFilter(stack).isEmpty());
            return model;
        }
        if (item == ModItems.GOGGLES.get() || item == ModItems.ASHGLASSES.get()) {
            return goggles();
        }
        return null;
    }

    private static GasMaskModel gasMask() {
        if (gasMaskModel == null) {
            gasMaskModel = new GasMaskModel(
                Minecraft.getInstance().getEntityModels().bakeLayer(GAS_MASK));
        }
        return gasMaskModel;
    }

    private static M65Model m65() {
        if (m65Model == null) {
            m65Model = new M65Model(
                Minecraft.getInstance().getEntityModels().bakeLayer(M65));
        }
        return m65Model;
    }

    /**
     * Old {@code ItemModGasmask.modRender}: the attachment draws the M65 model on top of whatever
     * helmet it is installed on, with its own texture (mono uses the mono PNG).
     */
    public static M65Model attachmentMask(boolean mono) {
        if (mono) {
            if (attachmentMaskMono == null) {
                attachmentMaskMono = new M65Model(
                    Minecraft.getInstance().getEntityModels().bakeLayer(M65))
                    .withTexture(new ResourceLocation("hbm1201nuclear",
                        "textures/models/model_m65_mono.png"));
            }
            return attachmentMaskMono;
        }
        if (attachmentMask == null) {
            attachmentMask = new M65Model(
                Minecraft.getInstance().getEntityModels().bakeLayer(M65))
                .withTexture(new ResourceLocation("hbm1201nuclear",
                    "textures/models/model_m65.png"));
        }
        return attachmentMask;
    }

    private static GogglesModel goggles() {
        if (gogglesModel == null) {
            gogglesModel = new GogglesModel(
                Minecraft.getInstance().getEntityModels().bakeLayer(GOGGLES));
        }
        return gogglesModel;
    }
}
