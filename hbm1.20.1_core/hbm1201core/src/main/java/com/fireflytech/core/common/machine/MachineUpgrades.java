package com.fireflytech.core.common.machine;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;

import java.util.EnumMap;
import java.util.Map;

/**
 * Shared upgrade scanning and the standard speed/energy formulas (分析/242 §1.3).
 *
 * <p>Recognition goes through {@link UpgradeItem}, which the resource module's
 * {@code LegacyUpgradeItem} implements. Each family is capped at {@link #MAX_LEVEL} (the old
 * upgrade manager capped at 3); the standard formulas mirror the assembly/chemical family:
 * {@code speed = 1 + SPEED/3 + OVERDRIVE} and
 * {@code energy = max(0.05, 1 - POWER*0.25 + SPEED + OVERDRIVE*10/3)}.
 */
public final class MachineUpgrades {

    public static final int MAX_LEVEL = 3;

    private MachineUpgrades() {
    }

    /** Aggregated levels of one machine's upgrade slots. */
    public record Levels(int speed, int power, int effect, int overdrive, int fortune,
                         int silkTouch, int afterburn) {

        public static final Levels NONE = new Levels(0, 0, 0, 0, 0, 0, 0);

        public int level(UpgradeType type) {
            return switch (type) {
                case SPEED -> speed;
                case POWER -> power;
                case EFFECT -> effect;
                case OVERDRIVE -> overdrive;
                case FORTUNE -> fortune;
                case SILK_TOUCH -> silkTouch;
                case AFTERBURN -> afterburn;
            };
        }

        /** Ticks of progress per server tick (1 + SPEED/3 + OVERDRIVE, at least 1). */
        public int workPerTick() {
            return Math.max(1, (int) Math.round(speedMultiplier()));
        }

        public double speedMultiplier() {
            return 1.0D + speed / 3.0D + overdrive;
        }

        public double energyMultiplier() {
            return Math.max(0.05D,
                1.0D - power * 0.25D + speed + overdrive * 10.0D / 3.0D);
        }
    }

    /** Scans the given slots of an inventory. Missing/invalid slots are ignored. */
    public static Levels scan(IItemHandler inventory, int... slots) {
        if (inventory == null || slots == null) return Levels.NONE;
        Map<UpgradeType, Integer> totals = new EnumMap<>(UpgradeType.class);
        for (int slot : slots) {
            if (slot < 0 || slot >= inventory.getSlots()) continue;
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            for (UpgradeType type : UpgradeType.values()) {
                int tier = tier(stack, type);
                if (tier > 0) totals.merge(type, tier, Integer::sum);
            }
        }
        return new Levels(
            cap(totals.get(UpgradeType.SPEED)),
            cap(totals.get(UpgradeType.POWER)),
            cap(totals.get(UpgradeType.EFFECT)),
            cap(totals.get(UpgradeType.OVERDRIVE)),
            cap(totals.get(UpgradeType.FORTUNE)),
            cap(totals.get(UpgradeType.SILK_TOUCH)),
            cap(totals.get(UpgradeType.AFTERBURN)));
    }

    /** Level of one family across the given slots. */
    public static int level(IItemHandler inventory, int[] slots, UpgradeType type) {
        return scan(inventory, slots == null ? new int[0] : slots).level(type);
    }

    /** True when the stack is recognised as any upgrade family (interface or item tag). */
    public static boolean isUpgrade(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() instanceof UpgradeItem) return true;
        for (UpgradeType type : UpgradeType.values()) {
            if (stack.is(type.tag())) return true;
        }
        return false;
    }

    /** Tier contribution of one stack to one family (interface first, then item tags). */
    private static int tier(ItemStack stack, UpgradeType type) {
        if (stack.getItem() instanceof UpgradeItem upgrade) {
            return type.matches(upgrade.upgradeType()) ? Math.max(0, upgrade.tier()) : 0;
        }
        return stack.is(type.tag()) ? 1 : 0;
    }

    private static int cap(Integer value) {
        return value == null ? 0 : Math.min(MAX_LEVEL, Math.max(0, value));
    }
}
