package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import com.fireflytech.core.api.material.MaterialStack;
import org.ffp.hbm1201machine.client.network.RecipeCatalogClientHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Live molten contents for the crucible GUI (F9 UI pass): per-material stacks for both gauges plus
 * the ids of recipes currently satisfiable by the contents. Sent on catalog request and then at a
 * low rate (every 10 ticks) while the menu is open, so the segmented gauges and the recipe preview
 * stay in sync without a per-tick packet.
 */
public record CrucibleContentsPacket(int containerId, List<MaterialStack> recipe,
                                     List<MaterialStack> waste,
                                     List<ResourceLocation> craftable) {

    public CrucibleContentsPacket {
        recipe = recipe == null ? List.of() : List.copyOf(recipe);
        waste = waste == null ? List.of() : List.copyOf(waste);
        craftable = craftable == null ? List.of() : List.copyOf(craftable);
    }

    public static void encode(CrucibleContentsPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        writeStacks(buf, msg.recipe);
        writeStacks(buf, msg.waste);
        buf.writeVarInt(msg.craftable.size());
        for (ResourceLocation id : msg.craftable) buf.writeResourceLocation(id);
    }

    public static CrucibleContentsPacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        List<MaterialStack> recipe = readStacks(buf);
        List<MaterialStack> waste = readStacks(buf);
        int count = Math.min(64, buf.readVarInt());
        List<ResourceLocation> craftable = new ArrayList<>(count);
        for (int i = 0; i < count; i++) craftable.add(buf.readResourceLocation());
        return new CrucibleContentsPacket(containerId, recipe, waste, craftable);
    }

    private static void writeStacks(FriendlyByteBuf buf, List<MaterialStack> stacks) {
        int count = Math.min(32, stacks.size());
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            MaterialStack stack = stacks.get(i);
            buf.writeResourceLocation(stack.material());
            buf.writeVarInt(stack.amount());
        }
    }

    private static List<MaterialStack> readStacks(FriendlyByteBuf buf) {
        int count = Math.min(32, buf.readVarInt());
        List<MaterialStack> stacks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            stacks.add(new MaterialStack(buf.readResourceLocation(), buf.readVarInt()));
        }
        return stacks;
    }

    public static void handle(CrucibleContentsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> RecipeCatalogClientHandler.handleContents(msg)));
        context.setPacketHandled(true);
    }
}
