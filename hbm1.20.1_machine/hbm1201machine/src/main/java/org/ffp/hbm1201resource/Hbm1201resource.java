package org.ffp.hbm1201resource;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import org.ffp.hbm1201resource.common.init.ModBlockEntities;
import org.ffp.hbm1201resource.common.init.ModBlocks;
import org.ffp.hbm1201resource.common.init.ModCreativeTabs;
import org.ffp.hbm1201resource.common.init.ModFeatures;
import org.ffp.hbm1201resource.common.init.ModFluids;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.slf4j.Logger;

/**
 * Resource &amp; materials content, merged into {@code hbm1201machine} in 2026-11-12.
 *
 * <p>{@link #MODID} is kept as the registry/resource namespace ({@code hbm1201resource:}) so
 * existing worlds, recipes and tags keep resolving; the mod id itself is now
 * {@code hbm1201machine}. {@link #init(IEventBus)} is called from the machine mod constructor.
 */
public final class Hbm1201resource {

    /** Registry and asset namespace; no longer a mod id after the merge. */
    public static final String MODID = "hbm1201resource";
    public static final Logger LOGGER = LogUtils.getLogger();

    private Hbm1201resource() {
    }

    public static void init(IEventBus modEventBus) {
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModFluids.register(modEventBus);
        ModFeatures.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
    }
}
