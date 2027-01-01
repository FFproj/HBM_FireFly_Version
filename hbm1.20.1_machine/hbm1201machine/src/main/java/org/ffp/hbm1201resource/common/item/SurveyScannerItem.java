package org.ffp.hbm1201resource.common.item;

import com.fireflytech.core.common.network.Network;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.PacketDistributor;
import org.ffp.hbm1201machine.common.network.SurveyMarkerPacket;
import org.ffp.hbm1201resource.common.init.ModBlocks;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code ItemSurveyScanner} (survey scanner). Right-click scans 121 columns on a 5-block grid
 * around the player (11x11, +-25 blocks), from {@code playerY + 15} down to the dimension floor in
 * steps of 2. It reports nearby legacy ores in chat and sends a 15 second, 300 block marker for
 * every bedrock-oil block it hits, exactly like the old tool.
 */
public class SurveyScannerItem extends Item {

    private static final int GRID_RANGE = 5;
    private static final int GRID_STEP = 5;
    private static final int VERTICAL_UP = 15;
    private static final int VERTICAL_STEP = 2;
    private static final int MARKER_COLOR = 0x000000;
    private static final int MARKER_EXPIRES_MS = 15_000;
    private static final double MARKER_MAX_DIST = 300.0D;
    private static final String MARKER_LABEL = "Bedrock Oil";

    public SurveyScannerItem(Properties properties) {
        super(properties);
    }

    public record Marker(BlockPos pos, int color, int expiresMillis, double maxDist,
                         String label) {
    }

    public record Result(boolean oil, boolean bedrockOil, boolean coltan, boolean depth,
                         boolean schist, boolean australium, List<Marker> markers) {
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel server
            && player instanceof ServerPlayer serverPlayer) {
            Result result = scan(server, BlockPos.containing(player.getX(), player.getY(),
                player.getZ()));
            // Old ItemSurveyScanner chat messages and colours.
            if (result.oil()) {
                player.displayClientMessage(Component.translatable("message.hbm1201resource.survey_scanner.oil")
                    .withStyle(ChatFormatting.BLACK), false);
            }
            if (result.bedrockOil()) {
                player.displayClientMessage(Component.translatable("message.hbm1201resource.survey_scanner.bedrock_oil")
                    .withStyle(ChatFormatting.BLACK), false);
            }
            if (result.coltan()) {
                player.displayClientMessage(Component.translatable("message.hbm1201resource.survey_scanner.coltan")
                    .withStyle(ChatFormatting.GOLD), false);
            }
            if (result.depth()) {
                player.displayClientMessage(Component.translatable("message.hbm1201resource.survey_scanner.depth")
                    .withStyle(ChatFormatting.GRAY), false);
            }
            if (result.schist()) {
                player.displayClientMessage(Component.translatable("message.hbm1201resource.survey_scanner.schist")
                    .withStyle(ChatFormatting.DARK_AQUA), false);
            }
            if (result.australium()) {
                player.displayClientMessage(Component.translatable("message.hbm1201resource.survey_scanner.australium")
                    .withStyle(ChatFormatting.YELLOW), false);
            }
            for (Marker marker : result.markers()) {
                Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new SurveyMarkerPacket(marker.pos(), marker.color(), marker.expiresMillis(),
                        marker.maxDist(), marker.label()));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /**
     * Server-side scan shared by {@link #use} and the dev command probe. Position is the player's
     * block position (old channel cast: floor of player X/Y/Z).
     */
    public static Result scan(ServerLevel level, BlockPos position) {
        Block oreOil = ModBlocks.ORES.get("ore_oil").get();
        Block oreColtan = ModBlocks.ORES.get("ore_coltan").get();
        Block oreBedrockOil = ModBlocks.ORES.get("ore_bedrock_oil").get();
        Block oreAustralium = ModBlocks.ORES.get("ore_australium").get();
        Block stoneDepth = ModBlocks.STONE_DEPTH.get();
        Block stoneDepthNether = ModBlocks.STONE_DEPTH_NETHER.get();
        Block stoneGneiss = ModBlocks.STONE_GNEISS.get();

        int x = position.getX();
        int y = position.getY();
        int z = position.getZ();
        int startY = Math.min(level.getMaxBuildHeight() - 1, y + VERTICAL_UP);
        int minY = level.getMinBuildHeight();

        boolean hasOil = false;
        boolean hasBedrockOil = false;
        boolean hasColtan = false;
        boolean hasDepth = false;
        boolean hasSchist = false;
        boolean hasAussie = false;
        List<Marker> markers = new ArrayList<>();

        for (int a = -GRID_RANGE; a <= GRID_RANGE; a++) {
            for (int b = -GRID_RANGE; b <= GRID_RANGE; b++) {
                int sx = x + a * GRID_STEP;
                int sz = z + b * GRID_STEP;
                if (!level.hasChunkAt(new BlockPos(sx, minY, sz))) continue;
                for (int sy = startY; sy >= minY; sy -= VERTICAL_STEP) {
                    BlockState state = level.getBlockState(new BlockPos(sx, sy, sz));
                    Block block = state.getBlock();
                    if (block == oreOil) {
                        hasOil = true;
                    } else if (block == oreColtan) {
                        hasColtan = true;
                    } else if (block == stoneDepth || block == stoneDepthNether) {
                        hasDepth = true;
                    } else if (block == stoneGneiss) {
                        hasSchist = true;
                    } else if (block == oreAustralium) {
                        hasAussie = true;
                    } else if (block == oreBedrockOil) {
                        hasBedrockOil = true;
                        markers.add(new Marker(new BlockPos(sx, sy, sz), MARKER_COLOR,
                            MARKER_EXPIRES_MS, MARKER_MAX_DIST, MARKER_LABEL));
                        // Old scanner stopped descending this column at the first bedrock oil hit.
                        break;
                    }
                }
            }
        }
        return new Result(hasOil, hasBedrockOil, hasColtan, hasDepth, hasSchist, hasAussie,
            List.copyOf(markers));
    }
}
