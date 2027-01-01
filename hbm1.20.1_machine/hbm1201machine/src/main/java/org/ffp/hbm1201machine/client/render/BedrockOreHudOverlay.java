package org.ffp.hbm1201machine.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201resource.common.item.BedrockOreBaseItem;
import org.ffp.hbm1201resource.common.item.OreDensityScannerItem;
import org.ffp.hbm1201resource.common.ore.BedrockOreData;
import org.ffp.hbm1201resource.common.ore.BedrockOreDensity;
import org.ffp.hbm1201resource.common.ore.BedrockOreDensity.BoreFluid;
import org.ffp.hbm1201resource.common.ore.BedrockOreDeposit;

/**
 * Old {@code ILookOverlay} readouts in the port's HUD style: the deposit readout when looking at
 * any vanilla bedrock block (resource / tier / acid) and the ore density scanner (six channels +
 * average tier + bore fluid).
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class BedrockOreHudOverlay {

    private BedrockOreHudOverlay() {}

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null) return;
        GuiGraphics graphics = event.getGuiGraphics();
        int x = mc.getWindow().getGuiScaledWidth() / 2 + 12;
        int y = mc.getWindow().getGuiScaledHeight() / 2 + 12;
        int lineHeight = mc.font.lineHeight + 1;

        // 1) Looking at any bedrock block: deposit readout derived from the block's coordinates.
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var hitPos = hit.getBlockPos();
            if (level.getBlockState(hitPos).is(Blocks.BEDROCK)) {
                BedrockOreDeposit.Deposit deposit = BedrockOreDeposit.at(level, hitPos);
                graphics.drawString(mc.font, Component.translatable("block.minecraft.bedrock"),
                    x, y, 0xFFFF55, true);
                y += lineHeight;
                ItemStack resource = deposit.resource();
                if (!resource.isEmpty()) {
                    graphics.drawString(mc.font, resource.getHoverName(), x, y, 0xFFFFFF, true);
                    y += lineHeight;
                }
                graphics.drawString(mc.font, Component.translatable("gui.hbm1201machine.bedrock.tier", deposit.tier()), x, y, 0xFFFFFF, true);
                y += lineHeight;
                var acid = deposit.acidRequirement();
                if (acid != null) {
                    graphics.drawString(mc.font, Component.translatable("gui.hbm1201machine.bedrock.requires",
                        Component.literal(acid.getAmount() + "mB ")
                            .append(acid.getFluid().getFluidType().getDescription())),
                    x, y, 0xFFFFFF, true);
                    y += lineHeight;
                }
            }
        }

        // 2) Density scanner anywhere in the inventory (old ItemOreDensityScanner).
        boolean hasScanner = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() instanceof OreDensityScannerItem) {
                hasScanner = true;
                break;
            }
        }
        if (!hasScanner) return;
        int px = (int) Math.floor(player.getX());
        int pz = (int) Math.floor(player.getZ());
        double total = 0D;
        for (BedrockOreData.Type type : BedrockOreData.ALL) {
            double density = BedrockOreDensity.getOreLevel(px, pz, type);
            total += density;
            Component line = Component.translatable(type.translationKey())
                .append(": " + (((int) (density * 100D)) / 100D) + " (")
                .append(Component.translatable(BedrockOreBaseItem.densityKey(density))
                    .withStyle(BedrockOreBaseItem.densityColor(density)))
                .append(")");
            graphics.drawString(mc.font, line, x, y, 0xFFFFFF, true);
            y += lineHeight;
        }
        double average = total / BedrockOreData.ALL.size();
        int tier = BedrockOreDensity.tierForDensity(average);
        BoreFluid fluid = BedrockOreDensity.boreFluidForDensity(average);
        Component footer = Component.translatable("gui.hbm1201machine.bedrock.tier_footer", tier);
        if (fluid != null) {
            footer = footer.copy().append(" - " + fluid.amount() + "mB ")
                .append(fluid.fluid().getFluidType().getDescription());
        }
        graphics.drawString(mc.font, footer, x, y, 0xFFFF55, true);
    }
}
