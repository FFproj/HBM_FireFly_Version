package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import com.fireflytech.core.api.recipe.ModuleSelection;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import org.ffp.hbm1201machine.client.network.RecipeCatalogClientHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server sends the recipe directory + current module selections once per GUI open. */
public record RecipeCatalogPacket(int containerId, RecipeCatalog catalog,
                                  List<ModuleSelection> selections) {

    public RecipeCatalogPacket {
        selections = selections == null ? List.of() : List.copyOf(selections);
    }

    public static void encode(RecipeCatalogPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        msg.catalog.write(buf);
        buf.writeVarInt(msg.selections.size());
        for (ModuleSelection selection : msg.selections) selection.write(buf);
    }

    public static RecipeCatalogPacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        RecipeCatalog catalog = RecipeCatalog.read(buf);
        int count = Math.min(16, buf.readVarInt());
        List<ModuleSelection> selections = new ArrayList<>(count);
        for (int i = 0; i < count; i++) selections.add(ModuleSelection.read(buf));
        return new RecipeCatalogPacket(containerId, catalog, selections);
    }

    public static void handle(RecipeCatalogPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> RecipeCatalogClientHandler.handleCatalog(msg)));
        context.setPacketHandled(true);
    }
}
