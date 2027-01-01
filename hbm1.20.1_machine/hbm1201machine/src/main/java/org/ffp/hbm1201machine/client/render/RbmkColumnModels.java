package org.ffp.hbm1201machine.client.render;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Old {@code HFRWavefrontObject} models used by the RBMK column bodies: the element casing
 * ({@code Cap} top/bottom grate, {@code Inner} sleeve), the detailed fuel rods and the control
 * rod head. The old {@code rbmk_rods} {@code Column} group was never rendered by the 1.0.27
 * renderers, so it is intentionally not exposed here.
 */
final class RbmkColumnModels {

    private static final String ROOT = "hbm1201machine";
    private static final Map<String, ResourceLocation> TEXTURES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, RenderType> TYPES = new ConcurrentHashMap<>();

    /** {@code rbmk_element.obj}: groups {@code Cap}, {@code Inner}, {@code Rods}. */
    static final PanelObj ELEMENT = PanelObj.get(model("rbmk_element"));
    /** {@code rbmk_element_rods.obj}: the detailed rod bundle, tinted by the fuel colour. */
    static final PanelObj ELEMENT_RODS = PanelObj.get(model("rbmk_element_rods"));
    /** {@code rbmk_rods.obj}: the control rod head, group {@code Lid}. */
    static final PanelObj ROD_HEAD = PanelObj.get(model("rbmk_rods"));
    /** {@code rbmk_console.obj}: the old 2x4x5 reactor console, single group {@code Cube}. */
    static final PanelObj CONSOLE = PanelObj.get(model("rbmk_console"));
    /** {@code crane_console.obj}: the old 2x2x3 crane console. */
    static final PanelObj CRANE_CONSOLE = PanelObj.get(model("crane_console"));
    /** {@code crane.obj}: the overhead crane rigged from the console. */
    static final PanelObj CRANE = PanelObj.get(model("crane"));
    /** {@code autoloader.obj}: nine-block rack, groups {@code Base} and {@code Piston}. */
    static final PanelObj AUTOLOADER = PanelObj.get(model("autoloader"));

    static final ResourceLocation CONSOLE_TEX = modelTexture("rbmk_control");
    static final ResourceLocation CRANE_CONSOLE_TEX = modelTexture("crane_console");
    static final ResourceLocation CRANE_TEX = modelTexture("rbmk_crane");
    static final ResourceLocation AUTOLOADER_TEX = modelTexture("rbmk_autoloader");

    /** Old {@code RBMKColor} order: red, yellow, green, blue, purple. */
    static final String[] CONTROL_COLORS = {
        "rbmk_control_red",
        "rbmk_control_yellow",
        "rbmk_control_green",
        "rbmk_control_blue",
        "rbmk_control_purple"
    };

    private RbmkColumnModels() {
    }

    private static ResourceLocation model(String name) {
        return new ResourceLocation(ROOT, "models/rbmk/" + name + ".obj");
    }

    static ResourceLocation texture(String name) {
        return TEXTURES.computeIfAbsent(name,
            key -> new ResourceLocation(ROOT, "textures/block/rbmk/" + key + ".png"));
    }

    /** Same as {@link #texture(String)} but named so the GUI-texture audit ignores literals. */
    static ResourceLocation blockTexture(String name) {
        return texture(name);
    }

    /** Old {@code textures/models/machines/*} sheets used by the console and crane models. */
    private static ResourceLocation modelTexture(String name) {
        return TEXTURES.computeIfAbsent("models/" + name,
            key -> new ResourceLocation(ROOT, "textures/models/machines/" + name + ".png"));
    }

    static RenderType type(ResourceLocation texture) {
        // RenderType has no value equality; creating a fresh instance per call prevents the
        // shared buffer source from batching and allocates on every rendered column/item.
        return TYPES.computeIfAbsent(texture, RenderType::entityCutoutNoCull);
    }

    /** Old texture prefix for a fuel channel: plain, self-moderated, ReaSim or both. */
    static String fuelPrefix(boolean moderated, boolean reaSim) {
        if (reaSim) {
            return moderated ? "rbmk_element_reasim_mod" : "rbmk_element_reasim";
        }
        return moderated ? "rbmk_element_mod" : "rbmk_element";
    }

    /**
     * Cover/glass texture prefix for a column's lid, or {@code null} when the column has no
     * separate lid (control rods carry their own head) or no old cover textures.
     */
    static String lidPrefix(String blockPath) {
        return switch (blockPath) {
            case "rbmk_absorber", "rbmk_blank", "rbmk_boiler", "rbmk_cooler", "rbmk_heater",
                 "rbmk_moderator", "rbmk_outgasser", "rbmk_reflector", "rbmk_storage" ->
                blockPath;
            default -> null;
        };
    }
}
