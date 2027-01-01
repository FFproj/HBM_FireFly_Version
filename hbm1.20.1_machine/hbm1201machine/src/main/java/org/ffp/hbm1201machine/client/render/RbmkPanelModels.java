package org.ffp.hbm1201machine.client.render;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Old {@code HFRWavefrontObject} models and textures used by the RTTY panels. */
final class RbmkPanelModels {

    private static final String ROOT = "hbm1201machine";

    static final PanelObj GAUGE = PanelObj.get(model("gauge"));
    static final PanelObj INDICATOR = PanelObj.get(model("indicator"));
    static final PanelObj NUMITRON = PanelObj.get(model("numitron"));
    static final PanelObj KEYPAD = PanelObj.get(model("button"));
    static final PanelObj LEVER = PanelObj.get(model("lever"));

    static final ResourceLocation GAUGE_TEX = panelTexture("network/gauge");
    static final ResourceLocation INDICATOR_TEX = panelTexture("network/indicator");
    static final ResourceLocation NUMITRON_TEX = panelTexture("network/numitron");
    static final ResourceLocation NUMITRON_LIGHTS_TEX = panelTexture("network/numitron_lights");
    static final ResourceLocation KEYPAD_TEX = panelTexture("network/keypad");
    static final ResourceLocation LEVER_TEX = panelTexture("network/lever");

    static final RenderType GAUGE_TYPE = type(GAUGE_TEX);
    static final RenderType INDICATOR_TYPE = type(INDICATOR_TEX);
    static final RenderType NUMITRON_TYPE = type(NUMITRON_TEX);
    static final RenderType NUMITRON_LIGHTS_TYPE = type(NUMITRON_LIGHTS_TEX);
    static final RenderType KEYPAD_TYPE = type(KEYPAD_TEX);
    static final RenderType LEVER_TYPE = type(LEVER_TEX);

    private RbmkPanelModels() {
    }

    private static ResourceLocation model(String name) {
        return new ResourceLocation(ROOT, "models/rbmk/" + name + ".obj");
    }

    private static ResourceLocation panelTexture(String name) {
        return new ResourceLocation(ROOT, "textures/models/" + name + ".png");
    }

    private static RenderType type(ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }
}
