package org.ffp.hbm1201machine.common.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/**
 * A 1.20.1 {@link Tier} carrying the old HBM tool-material stats.
 *
 * <p>The numbers come from the 1.7.10 {@code MainRegistry} ToolMaterial table:
 * level / uses / speed / attack damage bonus / enchantment value. Repair ingredients use the
 * port's common ingot tags, matching the old ore-dictionary repair rules.
 *
 * <p>1.20.1 still ranks custom tiers by {@link #getLevel()} unless they are registered with
 * {@code TierSortingRegistry}; the level therefore keeps the old harvest behaviour
 * (2 = iron, 3 = diamond). {@link #getTag()} is overridden because Forge's default
 * implementation only understands the vanilla {@code Tiers} enum.
 */
public final class ToolTier implements Tier {

    /** Old {@code tMatSteel}: HBM_STEEL. */
    public static final ToolTier STEEL =
        new ToolTier(3, 750, 8.0F, 2.0F, 10, "steel");
    /** Old {@code tMatTitan}: HBM_TITANIUM. */
    public static final ToolTier TITANIUM =
        new ToolTier(3, 1000, 9.0F, 2.5F, 15, "titanium");
    /** Old {@code tMatCMB}: HBM_CMB. */
    public static final ToolTier CMB =
        new ToolTier(3, 8500, 40.0F, 55.0F, 100, "combine_steel");
    /** Old {@code tMatDesh}: HBM_DESH. Durability 0 means unbreakable. */
    public static final ToolTier DESH =
        new ToolTier(2, 0, 7.5F, 2.0F, 10, "desh");
    /** Old {@code tMatSchrab}: SCHRABIDIUM. */
    public static final ToolTier SCHRABIDIUM =
        new ToolTier(3, 10000, 50.0F, 100.0F, 200, "schrabidium");
    /** Old {@code tMatCobalt}: HBM_COBALT. */
    public static final ToolTier COBALT =
        new ToolTier(3, 750, 9.0F, 2.5F, 60, "cobalt");
    /** Old {@code matDecCobalt}: HBM_COBALT2. */
    public static final ToolTier COBALT_DECORATED =
        new ToolTier(3, 2500, 15.0F, 2.5F, 75, "cobalt");
    /** Old {@code matStarmetal}: HBM_STARMETAL. */
    public static final ToolTier STARMETAL =
        new ToolTier(3, 3000, 20.0F, 2.5F, 100, "starmetal");
    /** Old {@code matBismuth}: HBM_BISMUTH. Unbreakable. */
    public static final ToolTier BISMUTH =
        new ToolTier(4, 0, 50.0F, 0.0F, 200, "bismuth");
    /** Old {@code matVolcano}: HBM_VOLCANIC. Repaired with bismuth ingots. */
    public static final ToolTier VOLCANIC =
        new ToolTier(4, 0, 50.0F, 0.0F, 200, "bismuth");
    /** Old {@code matChlorophyte}: HBM_CHLOROPHYTE. Unbreakable. */
    public static final ToolTier CHLOROPHYTE =
        new ToolTier(4, 0, 75.0F, 0.0F, 200, "dusts/chlorophyte");
    /** Old {@code matMese}: HBM_MESE. Repaired with PaA alloy plates. */
    public static final ToolTier MESE =
        new ToolTier(4, 0, 100.0F, 0.0F, 200, "plates/paa");
    /** Old {@code tMatElec}: HBM_ELEC. The powered tools use FE instead of durability. */
    public static final ToolTier ELEC =
        new ToolTier(3, 0, 30.0F, 12.0F, 2, Ingredient.EMPTY);
    /** Old {@code matDwarf}: HBM_DWARVEN. */
    public static final ToolTier DWARVEN =
        new ToolTier(2, 0, 4.0F, 0.0F, 10, "copper");
    /** Old {@code tMatChainsaw}: CHAINSAW. Uses 0 because the tool runs on fuel, not durability. */
    public static final ToolTier CHAINSAW =
        new ToolTier(3, 0, 50.0F, 22.0F, 0, Ingredient.EMPTY);

    private final int level;
    private final int uses;
    private final float speed;
    private final float attackDamageBonus;
    private final int enchantmentValue;
    private final Ingredient repairIngredient;
    private final TagKey<Block> tag;

    private ToolTier(int level, int uses, float speed, float attackDamageBonus,
                     int enchantmentValue, String ingot) {
        this(level, uses, speed, attackDamageBonus, enchantmentValue, repair(ingot));
    }

    private ToolTier(int level, int uses, float speed, float attackDamageBonus,
                     int enchantmentValue, Ingredient repairIngredient) {
        this.level = level;
        this.uses = uses;
        this.speed = speed;
        this.attackDamageBonus = attackDamageBonus;
        this.enchantmentValue = enchantmentValue;
        this.repairIngredient = repairIngredient;
        if (level >= 4) {
            this.tag = net.minecraftforge.common.Tags.Blocks.NEEDS_NETHERITE_TOOL;
        } else if (level >= 3) {
            this.tag = BlockTags.NEEDS_DIAMOND_TOOL;
        } else {
            this.tag = BlockTags.NEEDS_IRON_TOOL;
        }
    }

    private static Ingredient repair(String ingot) {
        String repairPath;
        if (ingot.contains("/")) {
            repairPath = ingot;
        } else {
            repairPath = "ingots/" + ingot;
        }
        TagKey<Item> repairTag = TagKey.create(Registries.ITEM,
            new ResourceLocation("forge", repairPath));
        return Ingredient.of(repairTag);
    }

    @Override
    public int getUses() {
        return uses;
    }

    @Override
    public float getSpeed() {
        return speed;
    }

    @Override
    public float getAttackDamageBonus() {
        return attackDamageBonus;
    }

    @Override
    public int getLevel() {
        return level;
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repairIngredient;
    }

    @Override
    public TagKey<Block> getTag() {
        return tag;
    }
}
