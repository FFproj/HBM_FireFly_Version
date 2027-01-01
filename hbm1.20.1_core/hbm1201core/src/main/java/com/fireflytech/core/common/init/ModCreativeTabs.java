package com.fireflytech.core.common.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import com.fireflytech.core.FireFlyTechCore;

/** Creative tab registry for the core. */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FireFlyTechCore.MODID);

    public static final RegistryObject<CreativeModeTab> CORE = CREATIVE_MODE_TABS.register("core",
        () -> CreativeModeTab.builder()
            .title(Component.literal("HBM Core"))
            .icon(() -> ModItems.TEST_ENERGY_BLOCK_ITEM.get().getDefaultInstance())
            .displayItems((params, output) -> output.accept(ModItems.TEST_ENERGY_BLOCK_ITEM.get()))
            .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus bus) {
        CREATIVE_MODE_TABS.register(bus);
    }
}
