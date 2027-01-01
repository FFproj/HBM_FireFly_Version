package org.ffp.hbm1201nuclear.common.nuke;

import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

/**
 * Data description of one classic component-filling warhead (old {@code NukeGadget},
 * {@code NukeMan}, {@code NukeMike}, {@code NukeFleija}, {@code NukeSolinium}).
 *
 * <p>All five share the same loop: right-click opens a schematic GUI, every required slot must
 * hold its exact item, and a redstone pulse (or the remote detonator) consumes the bomb. Only the
 * slot layout, the readiness pattern and the yield differ, so they share one block, block entity,
 * menu and screen implementation and only supply this spec.</p>
 *
 * <p>Michael's old {@code isReady()}/{@code isFilled()} pair is expressed as two slot maps:
 * {@link #isReady} lists the mandatory components, {@link #isFilled} the extra optional load
 * (Ivy Mike's deuterium stage). The radii are read from {@code NuclearConfig} lazily so config
 * reloads take effect without rebuilding the spec.</p>
 */
public final class ComponentNukeSpec {

    /** Which blast path the warhead uses. */
    public enum BlastStyle {
        /** Old {@code EntityNukeExplosionMK5}: crater, fallout and the standard cloud. */
        NUKE,
        /** Old {@code EntityNukeExplosionMK3.makeSol}: vegetation-only sphere, radiation, no crater. */
        SOLINIUM,
        /**
         * Old {@code EntityNukeExplosionMK3.statFacFleija} ({@code waste = false}): no airburst
         * radiation and no fallout rain. The terrain and cloud were Fleija-specific as well; the
         * port is restoring those in separate steps.
         */
        FLEIJA
    }

    private final String id;
    private final int guiWidth;
    private final int guiHeight;
    private final int inventoryY;
    private final int[][] layout;
    private final Map<Integer, RegistryObject<Item>> ready;
    private final Map<Integer, RegistryObject<Item>> filled;
    private final IntSupplier readyRadius;
    private final IntSupplier filledRadius;
    private final BlastStyle style;

    /**
     * @param id          block/menu id, e.g. {@code nuke_gadget}; also the container lang suffix
     * @param guiWidth    old GUI sheet width
     * @param guiHeight   old GUI sheet height
     * @param inventoryY  y of the first player-inventory row (the hotbar is 58 px below)
     * @param layout      {@code {x, y}} per component slot, in old container order
     * @param ready       slot index -> required item for {@code isReady()}
     * @param filled      slot index -> extra required item for {@code isFilled()}; may be empty
     */
    public ComponentNukeSpec(String id, int guiWidth, int guiHeight, int inventoryY, int[][] layout,
                             Map<Integer, RegistryObject<Item>> ready,
                             Map<Integer, RegistryObject<Item>> filled,
                             IntSupplier readyRadius, IntSupplier filledRadius) {
        this(id, guiWidth, guiHeight, inventoryY, layout, ready, filled,
            readyRadius, filledRadius, BlastStyle.NUKE);
    }

    public ComponentNukeSpec(String id, int guiWidth, int guiHeight, int inventoryY, int[][] layout,
                             Map<Integer, RegistryObject<Item>> ready,
                             Map<Integer, RegistryObject<Item>> filled,
                             IntSupplier readyRadius, IntSupplier filledRadius,
                             BlastStyle style) {
        this.id = id;
        this.guiWidth = guiWidth;
        this.guiHeight = guiHeight;
        this.inventoryY = inventoryY;
        this.layout = layout;
        this.ready = Map.copyOf(ready);
        this.filled = Map.copyOf(filled);
        this.readyRadius = readyRadius;
        this.filledRadius = filledRadius;
        this.style = style;
    }

    public String id() {
        return id;
    }

    public int slots() {
        return layout.length;
    }

    public int slotX(int index) {
        return layout[index][0];
    }

    public int slotY(int index) {
        return layout[index][1];
    }

    public int guiWidth() {
        return guiWidth;
    }

    public int guiHeight() {
        return guiHeight;
    }

    public int inventoryY() {
        return inventoryY;
    }

    /** Old {@code BombConfig.*Radius} for the mandatory load. */
    public int readyRadius() {
        return readyRadius.getAsInt();
    }

    /** Old {@code BombConfig.mikeRadius} for the optional load; equal to the ready radius otherwise. */
    public int filledRadius() {
        return filledRadius.getAsInt();
    }

    public boolean hasFilled() {
        return !filled.isEmpty();
    }

    public BlastStyle style() {
        return style;
    }

    public String titleKey() {
        return "container.hbm1201nuclear." + id;
    }

    /** Old {@code TileEntityNuke*#isReady}. */
    public boolean isReady(Container container) {
        return matches(container::getItem, ready);
    }

    /** Old {@code TileEntityNuke*#isFilled}; always false for warheads without an optional stage. */
    public boolean isFilled(Container container) {
        return isFilled(container::getItem);
    }

    /** Client-side variant: the menu reads the synced slot stacks instead of the container. */
    public boolean isReady(IntFunction<ItemStack> getter) {
        return matches(getter, ready);
    }

    public boolean isFilled(IntFunction<ItemStack> getter) {
        return hasFilled() && matches(getter, ready) && matches(getter, filled);
    }

    private static boolean matches(IntFunction<ItemStack> getter,
                                   Map<Integer, RegistryObject<Item>> pattern) {
        for (Map.Entry<Integer, RegistryObject<Item>> entry : pattern.entrySet()) {
            ItemStack stack = getter.apply(entry.getKey());
            if (!stack.is(entry.getValue().get())) return false;
        }
        return true;
    }
}
