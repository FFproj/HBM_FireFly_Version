package com.fireflytech.core.api.recipe;

/**
 * Server-side filter applied while building a recipe catalog. This is deliberately separate from
 * item/fluid logistics filters: it runs at selection time, not on every insert/fill.
 */
@FunctionalInterface
public interface RecipeFilter {

    RecipeFilter ALL = choice -> true;

    boolean test(RecipeChoice choice);
}
