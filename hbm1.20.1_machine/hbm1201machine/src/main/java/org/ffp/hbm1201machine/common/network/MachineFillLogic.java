package org.ffp.hbm1201machine.common.network;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared item-moving logic for the JEI "fill machine" transfer (count-based recipes).
 *
 * <p>Works on copies of the given slots first, so a failed plan never leaves a half-filled
 * machine. {@code apply=false} is the client-side feasibility check, {@code apply=true} writes
 * the planned stacks back through the slots (server side).
 */
public final class MachineFillLogic {

    /** One required ingredient from a recipe. */
    public record Spec(Ingredient ingredient, int count) {
    }

    private MachineFillLogic() {
    }

    public static boolean fill(List<Slot> craft, List<Slot> inventory, List<Spec> specs,
                               boolean apply) {
        List<ItemStack> craftSim = copies(craft);
        List<ItemStack> invSim = copies(inventory);
        for (Spec spec : specs) {
            int need = spec.count();
            for (ItemStack stack : craftSim) {
                if (!stack.isEmpty() && spec.ingredient().test(stack)) {
                    need -= stack.getCount();
                }
            }
            if (need <= 0) continue;

            int itemMax = 64;
            for (ItemStack stack : invSim) {
                if (!stack.isEmpty() && spec.ingredient().test(stack)) {
                    itemMax = Math.min(64, stack.getMaxStackSize());
                    break;
                }
            }
            int capacity = 0;
            for (ItemStack stack : craftSim) {
                if (stack.isEmpty()) {
                    capacity += itemMax;
                } else if (spec.ingredient().test(stack)) {
                    capacity += Math.max(0,
                        Math.min(itemMax, stack.getMaxStackSize()) - stack.getCount());
                }
            }
            if (capacity < need) return false;
            int available = 0;
            for (ItemStack stack : invSim) {
                if (!stack.isEmpty() && spec.ingredient().test(stack)) {
                    available += stack.getCount();
                }
            }
            if (available < need) return false;

            int remaining = need;
            for (ItemStack stack : invSim) {
                if (remaining <= 0) break;
                if (stack.isEmpty() || !spec.ingredient().test(stack)) continue;
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
            remaining = need;
            for (ItemStack stack : craftSim) {
                if (remaining <= 0) break;
                if (stack.isEmpty() || !spec.ingredient().test(stack)) continue;
                int room = Math.min(itemMax, stack.getMaxStackSize()) - stack.getCount();
                int add = Math.min(room, remaining);
                if (add > 0) {
                    stack.grow(add);
                    remaining -= add;
                }
            }
            for (int i = 0; i < craftSim.size() && remaining > 0; i++) {
                if (!craftSim.get(i).isEmpty()) continue;
                ItemStack[] candidates = spec.ingredient().getItems();
                if (candidates.length == 0) return false;
                int add = Math.min(itemMax, remaining);
                ItemStack placed = candidates[0].copy();
                placed.setCount(add);
                craftSim.set(i, placed);
                remaining -= add;
            }
            if (remaining > 0) return false;
        }
        if (!apply) return true;
        for (int i = 0; i < craft.size(); i++) {
            craft.get(i).set(craftSim.get(i));
        }
        for (int i = 0; i < inventory.size(); i++) {
            inventory.get(i).set(invSim.get(i));
        }
        return true;
    }

    private static List<ItemStack> copies(List<Slot> slots) {
        List<ItemStack> stacks = new ArrayList<>(slots.size());
        for (Slot slot : slots) {
            stacks.add(slot.getItem().copy());
        }
        return stacks;
    }
}
