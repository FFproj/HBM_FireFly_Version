package com.fireflytech.core.common.menu;

import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.api.fluid.FluidIds;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Builds a {@link ContainerData} with automatic index allocation and the client-mirror
 * convention (分析/241 §3.11): the server evaluates suppliers, the client only reads the mirrored
 * values. Longs are split into low/high 16-bit halves (vanilla writes data slots as shorts), tanks
 * into amount + capacity + fluid id.
 */
public final class MenuDataBuilder {

    /** Index/length of a group of data slots. */
    public record Handle(int index, int length) {
    }

    private final boolean client;
    private final List<IntSupplier> servers = new ArrayList<>();
    private int[] mirror = new int[0];

    private MenuDataBuilder(boolean client) {
        this.client = client;
    }

    public static MenuDataBuilder of(boolean client) {
        return new MenuDataBuilder(client);
    }

    public Handle intValue(IntSupplier supplier) {
        int index = servers.size();
        servers.add(supplier);
        return new Handle(index, 1);
    }

    /** Adds a long as two slots (low 16 bits, high 16 bits). */
    public Handle longValue(LongSupplier supplier) {
        int index = servers.size();
        servers.add(() -> BaseMenu.longLow(supplier.getAsLong()));
        servers.add(() -> BaseMenu.longHigh(supplier.getAsLong()));
        return new Handle(index, 2);
    }

    /** Adds a tank as amount (low/high), capacity (low/high) and fluid registry id. */
    public Handle tank(Supplier<FluidStack> fluid, LongSupplier capacity) {
        int index = servers.size();
        servers.add(() -> {
            FluidStack stack = fluid.get();
            return BaseMenu.longLow(stack == null || stack.isEmpty() ? 0 : stack.getAmount());
        });
        servers.add(() -> {
            FluidStack stack = fluid.get();
            return BaseMenu.longHigh(stack == null || stack.isEmpty() ? 0 : stack.getAmount());
        });
        servers.add(() -> BaseMenu.longLow(capacity.getAsLong()));
        servers.add(() -> BaseMenu.longHigh(capacity.getAsLong()));
        servers.add(() -> {
            FluidStack stack = fluid.get();
            if (stack == null || stack.isEmpty()) return 0;
            Fluid stored = stack.getFluid();
            return FluidIds.id(stored);
        });
        return new Handle(index, 5);
    }

    /** Number of data slots allocated so far. */
    public int size() {
        return servers.size();
    }

    public ContainerData build() {
        this.mirror = new int[servers.size()];
        List<IntSupplier> suppliers = List.copyOf(servers);
        boolean mirrored = client;
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index < 0 || index >= suppliers.size()) return 0;
                if (mirrored) return mirror[index];
                return suppliers.get(index).getAsInt();
            }

            @Override
            public void set(int index, int value) {
                if (index >= 0 && index < mirror.length) mirror[index] = value;
            }

            @Override
            public int getCount() {
                return suppliers.size();
            }
        };
    }
}
