package org.ffp.hbm1201machine.common.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.List;

/**
 * Adds one random item from a fixed pool to the listed chest tables with a chance.
 * Used for the collectible bobbleheads (old 1.7 placed them in generated structures;
 * the port's structures are not NBT-based, so chest loot is the survival source).
 */
public class AddRandomItemLootModifier extends LootModifier {

    public static final Codec<AddRandomItemLootModifier> CODEC = RecordCodecBuilder.create(inst ->
        codecStart(inst)
            .and(BuiltInRegistries.ITEM.byNameCodec().listOf().fieldOf("items")
                .forGetter(m -> m.items))
            .and(Codec.FLOAT.optionalFieldOf("chance", 1.0F).forGetter(m -> m.chance))
            .and(ResourceLocation.CODEC.listOf().optionalFieldOf("tables", List.of())
                .forGetter(m -> m.tables))
            .apply(inst, AddRandomItemLootModifier::new));

    private final List<Item> items;
    private final float chance;
    private final List<ResourceLocation> tables;

    public AddRandomItemLootModifier(LootItemCondition[] conditions, List<Item> items,
                                     float chance, List<ResourceLocation> tables) {
        super(conditions);
        this.items = List.copyOf(items);
        this.chance = Mth.clamp(chance, 0.0F, 1.0F);
        this.tables = List.copyOf(tables);
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot,
                                                 LootContext context) {
        if (this.items.isEmpty()) {
            return loot;
        }
        if (!this.tables.isEmpty() && !this.tables.contains(context.getQueriedLootTableId())) {
            return loot;
        }
        if (context.getRandom().nextFloat() >= this.chance) {
            return loot;
        }
        Item item = this.items.get(context.getRandom().nextInt(this.items.size()));
        loot.add(new ItemStack(item, 1));
        return loot;
    }
}
