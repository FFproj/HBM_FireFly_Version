package org.ffp.hbm1201machine.common.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Nuclear waste item, ported from {@code ItemWasteLong}/{@code ItemWasteShort}. The old items used
 * metadata subtypes for the waste class; the port stores the class ordinal in NBT
 * ({@code WasteClass}) so one registry item covers every class.
 *
 * <p>Long-lived waste has 5 classes (U-235, U-233, Np-237, Th-232, Schrabidium-326), short-lived
 * waste has 8 (U-235, U-233, Np-237, Pu-239, Pu-240, Pu-241, Am-242, Schrabidium-326).
 */
public class WasteItem extends Item {

    public enum Family {
        LONG(new String[]{"Uranium-235", "Uranium-233", "Neptunium-237", "Thorium-232",
            "Schrabidium-326"}),
        SHORT(new String[]{"Uranium-235", "Uranium-233", "Neptunium-237", "Plutonium-239",
            "Plutonium-240", "Plutonium-241", "Americium-242", "Schrabidium-326"});

        private final String[] names;

        Family(String[] names) {
            this.names = names;
        }

        public String[] names() { return names; }

        public int classes() { return names.length; }
    }

    private final Family family;
    private final boolean tiny;
    private final boolean depleted;

    public WasteItem(Family family, boolean tiny, boolean depleted) {
        super(properties());
        this.family = family;
        this.tiny = tiny;
        this.depleted = depleted;
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Properties properties() {
        return new Item.Properties();
    }

    public Family family() { return family; }
    public boolean tiny() { return tiny; }
    public boolean depleted() { return depleted; }

    public int wasteClass(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        int value = tag == null ? 0 : tag.getInt("WasteClass");
        return Math.floorMod(value, family.classes());
    }

    public ItemStack withClass(int wasteClass) {
        ItemStack stack = new ItemStack(this);
        CompoundTag tag = new CompoundTag();
        tag.putInt("WasteClass", Math.floorMod(wasteClass, family.classes()));
        stack.setTag(tag);
        return stack;
    }

    public String className(ItemStack stack) {
        return family.names()[wasteClass(stack)];
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.literal("§7" + className(stack)
            + (depleted ? " (depleted)" : "")));
    }
}
