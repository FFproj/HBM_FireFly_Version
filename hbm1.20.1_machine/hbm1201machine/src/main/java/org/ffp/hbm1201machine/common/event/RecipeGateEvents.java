package org.ffp.hbm1201machine.common.event;

import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.config.FeatureConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Removes recipes whose primary output is hidden by the feature gates (分析/1033).
 *
 * <p>{@link RecipeManager#replaceRecipes} is public in 1.20.1, so no access transformer is
 * needed. Filtering runs after the recipe reload:
 * <ul>
 *   <li>{@link ServerStartedEvent} for the initial server start (before players join);</li>
 *   <li>{@link OnDatapackSyncEvent} for {@code /reload}. The global (null-player) event is
 *       posted before vanilla builds the {@code ClientboundUpdateRecipesPacket}, so clients
 *       receive the filtered list too.</li>
 * </ul>
 *
 * <p>Only the primary result is checked: a recipe that merely <em>uses</em> a disabled
 * ingredient stays (removing it would cascade through the whole tech tree). The filter is
 * idempotent; a second pass over an already-filtered manager removes nothing.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RecipeGateEvents {

    private RecipeGateEvents() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        filter(event.getServer());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        filter(event.getPlayerList().getServer());
    }

    private static void filter(MinecraftServer server) {
        RecipeManager manager = server.getRecipeManager();
        RegistryAccess access = server.registryAccess();
        List<Recipe<?>> kept = new ArrayList<>();
        int removed = 0;
        for (Recipe<?> recipe : manager.getRecipes()) {
            if (isHidden(recipe, access)) {
                removed++;
            } else {
                kept.add(recipe);
            }
        }
        if (removed == 0) return;
        manager.replaceRecipes(kept);
        Hbm1201machine.LOGGER.info(
            "[hbm] feature gates removed {} recipe(s); {} remain", removed, kept.size());
    }

    private static boolean isHidden(Recipe<?> recipe, RegistryAccess access) {
        ItemStack result;
        try {
            result = recipe.getResultItem(access);
        } catch (RuntimeException ex) {
            // A custom recipe whose result cannot be resolved at this point; keep it.
            return false;
        }
        return result != null && !result.isEmpty()
            && !FeatureConfig.isCreativeVisible(result);
    }
}
