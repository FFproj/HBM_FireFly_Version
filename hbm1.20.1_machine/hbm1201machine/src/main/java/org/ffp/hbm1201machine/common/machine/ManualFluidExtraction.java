package org.ffp.hbm1201machine.common.machine;

import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Player-only manual extraction from machine tanks with an empty bucket or fluid container.
 *
 * <p>Most processing machines keep their input tanks in {@link HbmFluidTank.Mode#INPUT} or wrap
 * them in a composite whose {@code drain} only reaches the output side, so the normal
 * {@link FluidUtil} interaction cannot pull a wrong fluid back out. This helper collects every
 * {@link HbmFluidTank} owned by a behaviour and exposes a one-way drain view backed by
 * {@link HbmFluidTank#drainManual}; the caller uses it only as a fallback for an <em>empty</em>
 * container after the regular handler interaction failed. Tanks, modes and pipe behaviour are
 * unchanged.
 */
public final class ManualFluidExtraction {

    private ManualFluidExtraction() {
    }

    /**
     * Try to fill the player's held empty bucket/fluid container from the behaviour's tanks.
     * Returns true only when a transfer happened (the caller consumes the click).
     */
    public static boolean tryExtract(Player player, InteractionHand hand, @Nullable MachineBehavior behavior) {
        if (behavior == null) return false;
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return false;
        // Only an empty container: a filled bucket keeps its normal empty-into-machine behaviour.
        if (!FluidUtil.getFluidContained(held).isEmpty()) return false;
        IFluidHandler source = handler(behavior);
        if (source == null) return false;
        return FluidUtil.interactWithFluidHandler(player, hand, source);
    }

    /** One-way handler over all tanks of a behaviour, or null when it owns no tank. */
    @Nullable
    public static IFluidHandler handler(@Nullable MachineBehavior behavior) {
        if (behavior == null) return null;
        List<HbmFluidTank> tanks = tanks(behavior);
        if (tanks.isEmpty()) return null;
        return new ManualSource(tanks);
    }

    /** Public for the dev smoke probe: build the one-way handler from explicit tanks. */
    public static IFluidHandler handler(List<HbmFluidTank> tanks) {
        return new ManualSource(List.copyOf(tanks));
    }

    /** All {@link HbmFluidTank} fields of a behaviour, including inherited and array fields. */
    static List<HbmFluidTank> tanks(Object behavior) {
        List<HbmFluidTank> result = new ArrayList<>();
        for (Field field : TANK_FIELDS.get(behavior.getClass())) {
            try {
                Object value = field.get(behavior);
                if (value instanceof HbmFluidTank tank) {
                    addTank(result, tank);
                } else if (value instanceof HbmFluidTank[] array) {
                    for (HbmFluidTank tank : array) addTank(result, tank);
                } else if (value instanceof Iterable<?> list) {
                    for (Object element : list) {
                        if (element instanceof HbmFluidTank tank) addTank(result, tank);
                    }
                }
            } catch (IllegalAccessException ignored) {
                // A field we cannot read is simply skipped; other tanks still work.
            }
        }
        return result;
    }

    private static void addTank(List<HbmFluidTank> tanks, @Nullable HbmFluidTank tank) {
        if (tank != null && !tanks.contains(tank)) tanks.add(tank);
    }

    /** Field cache per behaviour class; only HbmFluidTank / HbmFluidTank[] / iterable fields. */
    private static final ClassValue<List<Field>> TANK_FIELDS = new ClassValue<>() {
        @Override
        protected List<Field> computeValue(Class<?> type) {
            List<Field> fields = new ArrayList<>();
            for (Class<?> current = type; current != null && current != Object.class;
                 current = current.getSuperclass()) {
                for (Field field : current.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())) continue;
                    Class<?> fieldType = field.getType();
                    boolean tank = HbmFluidTank.class.isAssignableFrom(fieldType);
                    boolean tankArray = fieldType.isArray()
                        && HbmFluidTank.class.isAssignableFrom(fieldType.getComponentType());
                    boolean maybeList = Iterable.class.isAssignableFrom(fieldType);
                    if (!tank && !tankArray && !maybeList) continue;
                    try {
                        field.setAccessible(true);
                    } catch (RuntimeException ignored) {
                        continue;
                    }
                    fields.add(field);
                }
            }
            return List.copyOf(fields);
        }
    };

    /** One-way drain handler: fill is always refused, drain ignores INPUT-only tank modes. */
    private static final class ManualSource implements IFluidHandler {

        private final List<HbmFluidTank> tanks;

        private ManualSource(List<HbmFluidTank> tanks) {
            this.tanks = tanks;
        }

        @Override
        public int getTanks() {
            return tanks.size();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tanks.get(tank).getFluidStack();
        }

        @Override
        public int getTankCapacity(int tank) {
            return tanks.get(tank).getCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource == null || resource.isEmpty() || resource.getAmount() <= 0) {
                return FluidStack.EMPTY;
            }
            int remaining = resource.getAmount();
            int total = 0;
            for (HbmFluidTank tank : tanks) {
                if (remaining <= 0) break;
                FluidStack part = new FluidStack(resource.getFluid(), remaining);
                FluidStack drained = tank.drainManual(part, action);
                if (drained.isEmpty()) continue;
                total += drained.getAmount();
                remaining -= drained.getAmount();
            }
            if (total <= 0) return FluidStack.EMPTY;
            return new FluidStack(resource.getFluid(), total);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) return FluidStack.EMPTY;
            HbmFluidTank chosen = null;
            HbmFluidTank fallback = null;
            for (HbmFluidTank tank : tanks) {
                if (tank.isEmpty() || tank.getFluid() == null) continue;
                if (tank.getAmount() >= 1000) {
                    chosen = tank;
                    break;
                }
                if (fallback == null) fallback = tank;
            }
            if (chosen == null) chosen = fallback;
            if (chosen == null) return FluidStack.EMPTY;
            return drain(new FluidStack(chosen.getFluid(), maxDrain), action);
        }
    }
}
