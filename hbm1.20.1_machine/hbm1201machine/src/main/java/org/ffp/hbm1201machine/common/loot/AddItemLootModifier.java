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
 * Small data-driven loot modifier for the missile progression items: adds {@code item} to the
 * listed vanilla chest tables with a chance. Used for {@code launch_code_piece} and
 * {@code launch_key}, which the reference port only provides through dungeon loot.
 */
public class AddItemLootModifier extends LootModifier {

    public static final Codec<AddItemLootModifier> CODEC = RecordCodecBuilder.create(inst ->
        codecStart(inst)
            .and(BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(m -> m.item))
            .and(Codec.INT.optionalFieldOf("min", 1).forGetter(m -> m.min))
            .and(Codec.INT.optionalFieldOf("max", 1).forGetter(m -> m.max))
            .and(Codec.FLOAT.optionalFieldOf("chance", 1.0F).forGetter(m -> m.chance))
            .and(ResourceLocation.CODEC.listOf().optionalFieldOf("tables", List.of())
                .forGetter(m -> m.tables))
            .apply(inst, AddItemLootModifier::new));

    private final Item item;
    private final int min;
    private final int max;
    private final float chance;
    private final List<ResourceLocation> tables;

    public AddItemLootModifier(LootItemCondition[] conditions, Item item, int min, int max,
                               float chance, List<ResourceLocation> tables) {
        super(conditions);
        this.item = item;
        this.min = Math.max(1, Math.min(min, max));
        this.max = Math.max(this.min, max);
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
        if (!this.tables.isEmpty() && !this.tables.contains(context.getQueriedLootTableId())) {
            return loot;
        }
        if (context.getRandom().nextFloat() >= this.chance) {
            return loot;
        }
        int count = this.min + context.getRandom().nextInt(this.max - this.min + 1);
        loot.add(new ItemStack(this.item, count));
        return loot;
    }
}
