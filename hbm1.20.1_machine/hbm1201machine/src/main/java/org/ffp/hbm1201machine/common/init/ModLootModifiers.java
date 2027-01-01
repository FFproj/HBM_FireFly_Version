package org.ffp.hbm1201machine.common.init;

import com.mojang.serialization.Codec;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.loot.AddItemLootModifier;
import org.ffp.hbm1201machine.common.loot.AddRandomItemLootModifier;

/** Global loot modifier serializers (missile launch code/key and bobblehead chest loot). */
public final class ModLootModifiers {

    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> SERIALIZERS =
        DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
            Hbm1201machine.MODID);

    public static final RegistryObject<Codec<AddItemLootModifier>> ADD_ITEM =
        SERIALIZERS.register("add_item", () -> AddItemLootModifier.CODEC);

    public static final RegistryObject<Codec<AddRandomItemLootModifier>> ADD_RANDOM_ITEM =
        SERIALIZERS.register("add_random_item", () -> AddRandomItemLootModifier.CODEC);

    private ModLootModifiers() {}

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }
}
