package org.ffp.hbm1201nuclear;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModCreativeTabs;
import org.ffp.hbm1201nuclear.common.init.ModEffects;
import org.ffp.hbm1201nuclear.common.init.ModEntities;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.init.NuclearFluids;
import org.slf4j.Logger;

/**
 * Nuclear content, merged into {@code hbm1201machine} in 2026-11-12.
 *
 * <p>{@link #MODID} is kept as the registry/resource namespace ({@code hbm1201nuclear:}) so
 * existing worlds and data keep resolving; the mod id itself is now {@code hbm1201machine}.
 * {@link #init(IEventBus)} is called from the machine mod constructor.
 */
public final class Hbm1201nuclear {

    /** Registry and asset namespace; no longer a mod id after the merge. */
    public static final String MODID = "hbm1201nuclear";
    public static final Logger LOGGER = LogUtils.getLogger();

    private Hbm1201nuclear() {
    }

    public static void init(IEventBus modEventBus) {
        ModBlocks.register(modEventBus);
        NuclearFluids.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModEffects.register(modEventBus);
        ModEntities.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
    }
}
