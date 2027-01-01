package com.fireflytech.core.client.render.state;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import com.fireflytech.core.api.render.MachineRenderState;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side snapshot of the semantic render state sent by {@link MachineRenderStatePacket}.
 * Continuous interpolation stays in the BER/controllers; this cache only holds the last values.
 */
public final class MachineRenderStateCache {

    private static final Map<BlockPos, State> STATES = new ConcurrentHashMap<>();

    private MachineRenderStateCache() {}

    public static void put(BlockPos pos, boolean working, int progress, int duration, float lid,
                           int speed, int[] aux, ItemStack displayItem,
                           @Nullable ResourceLocation fluidType, float fill, int fluidColor) {
        STATES.put(pos.immutable(), new State(working, progress, duration, lid, speed,
            aux == null ? new int[0] : aux.clone(),
            displayItem == null ? ItemStack.EMPTY : displayItem.copy(),
            fluidType, fill, fluidColor));
    }

    public static MachineRenderState get(BlockPos pos) {
        return STATES.getOrDefault(pos, State.EMPTY);
    }

    public static void clear() {
        STATES.clear();
    }

    public static int size() {
        return STATES.size();
    }

    private record State(boolean working, int progress, int duration, float lid, int speed,
                         int[] aux, ItemStack displayItem,
                         @Nullable ResourceLocation fluidType, float fill, int fluidColor)
        implements MachineRenderState {

        private static final State EMPTY = new State(false, 0, 0, 0.0F, 0, new int[0],
            ItemStack.EMPTY, null, 0.0F, 0xFFFFFF);

        @Override public boolean working() { return working; }
        @Override public int progress() { return progress; }
        @Override public int duration() { return duration; }
        @Override public int speed() { return speed; }
        @Override public float lid() { return lid; }
        @Override public int aux(int index) {
            return index >= 0 && index < aux.length ? aux[index] : 0;
        }
        @Override public ItemStack item(String key) {
            return "display".equals(key) ? displayItem : ItemStack.EMPTY;
        }
        @Override public @Nullable ResourceLocation fluidType() { return fluidType; }
        @Override public float fill() { return fill; }
        @Override public int fluidColor() { return fluidColor; }
    }
}
