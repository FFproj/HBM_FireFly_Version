package org.ffp.hbm1201machine.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity;
import org.ffp.hbm1201machine.common.network.LauncherMissilePacket;

/** Client half of {@link LauncherMissilePacket}. */
public final class LauncherMissileClient {

    private LauncherMissileClient() {
    }

    public static void apply(LauncherMissilePacket msg) {
        if (Minecraft.getInstance().level == null) return;
        BlockEntity be = Minecraft.getInstance().level.getBlockEntity(msg.pos());
        ItemStack stack = stack(msg.itemId());
        if (be instanceof LaunchTableBlockEntity table) {
            table.setRenderMissile(stack);
        } else if (be instanceof LaunchPadRustedBlockEntity rusted) {
            rusted.setClientMissileLoaded(!stack.isEmpty());
        }
    }

    private static ItemStack stack(String id) {
        if (id == null || id.isEmpty()) return ItemStack.EMPTY;
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(location);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
}
