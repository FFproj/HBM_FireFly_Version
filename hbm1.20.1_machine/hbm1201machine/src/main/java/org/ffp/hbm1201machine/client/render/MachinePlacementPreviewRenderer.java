package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import org.ffp.hbm1201machine.common.init.SliceMultiblock;
import org.ffp.hbm1201machine.common.machine.MachinePlacement;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Client-only placement preview for sliced multi-block machines (分析/260 follow-up).
 *
 * <p>While the player holds a machine block item, the outline of the whole volume that
 * {@link SliceMultiblock} will fill is drawn at the position the block would be placed. The
 * preview uses the exact same master position and facing as
 * {@code AbstractMachineBlock.getStateForPlacement}, and the same cell list/rotation as the
 * server-side formation, so it matches what appears after the click.
 *
 * <p>Green = every cell is free; red = the master cell is occupied or
 * {@link SliceMultiblock#blockedCells} reports a hard obstruction. The master cell is drawn in a
 * brighter colour so the anchor is visible inside a large footprint. Single-block machines keep
 * the vanilla selection box and are not previewed.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class MachinePlacementPreviewRenderer {

    private static final float[] CLEAR_COLOR = {0.25F, 0.95F, 0.35F};
    private static final float[] BLOCKED_COLOR = {1.0F, 0.25F, 0.20F};
    private static final float[] MASTER_COLOR = {1.0F, 0.95F, 0.45F};

    /** Re-check obstructions at least this often (the player can clear a cell while aiming). */
    private static final int CACHE_TTL_TICKS = 10;

    @Nullable
    private static CacheKey cachedKey;
    private static long cachedAt;
    private static boolean cachedBlocked;
    private static int cachedMinX;
    private static int cachedMinY;
    private static int cachedMinZ;
    private static int cachedMaxX;
    private static int cachedMaxY;
    private static int cachedMaxZ;

    private record CacheKey(String machine, BlockPos master, Direction facing) {
    }

    private MachinePlacementPreviewRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null || player.isSpectator()) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }

        InteractionHand hand = previewHand(player);
        if (hand == null) return;
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof BlockItem blockItem)) return;

        int launcherRadius = launcherRadius(blockItem.getBlock());
        if (launcherRadius >= 0) {
            renderLauncher(event, level, hit.getBlockPos(), launcherRadius);
            return;
        }

        String machine = MachinePlacement.machineName(blockItem.getBlock());
        if (machine == null) return;
        List<BlockPos> cells = SliceManifests.CELLS.get(machine);
        if (cells == null || cells.isEmpty()) return;

        BlockPlaceContext context = new BlockPlaceContext(player, hand, held, hit);
        // Same anchor as MachineBlockItem: slices with cells below the master are raised so the
        // lowest layer lands on the clicked position.
        BlockPos master = MachinePlacement.masterPos(context, machine);
        Direction facing = context.getHorizontalDirection().getOpposite();

        CacheKey key = new CacheKey(machine, master, facing);
        long now = level.getGameTime();
        if (!key.equals(cachedKey) || now - cachedAt >= CACHE_TTL_TICKS) {
            refresh(level, key, cells);
        }

        PoseStack pose = event.getPoseStack();
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        float[] color = cachedBlocked ? BLOCKED_COLOR : CLEAR_COLOR;
        LevelRenderer.renderLineBox(pose, lines,
            master.getX() + cachedMinX, master.getY() + cachedMinY, master.getZ() + cachedMinZ,
            master.getX() + cachedMaxX + 1, master.getY() + cachedMaxY + 1,
            master.getZ() + cachedMaxZ + 1,
            color[0], color[1], color[2], 1.0F);
        // Anchor: the block that is actually placed (and where the GUI is opened from).
        LevelRenderer.renderLineBox(pose, lines,
            master.getX() + 0.02D, master.getY() + 0.02D, master.getZ() + 0.02D,
            master.getX() + 0.98D, master.getY() + 0.98D, master.getZ() + 0.98D,
            MASTER_COLOR[0], MASTER_COLOR[1], MASTER_COLOR[2], 1.0F);
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    /** 9x9 pad/table footprints return 4, the 3x3 silo/compact return 1, others -1. */
    private static int launcherRadius(net.minecraft.world.level.block.Block block) {
        if (block instanceof org.ffp.hbm1201machine.common.block.LaunchPadLargeBlock
            || block instanceof org.ffp.hbm1201machine.common.block.LaunchTableBlock) {
            return 4;
        }
        if (block instanceof org.ffp.hbm1201machine.common.block.LaunchPadBlock
            || block instanceof org.ffp.hbm1201machine.common.block.LaunchPadRustedBlock
            || block instanceof org.ffp.hbm1201machine.common.block.CompactLauncherBlock) {
            return 1;
        }
        return -1;
    }

    /** Launchers always place the core on the clicked cell and fill a square deck around it. */
    private static void renderLauncher(RenderLevelStageEvent event, Level level,
                                       BlockPos master, int radius) {
        boolean blocked = false;
        for (int dx = -radius; dx <= radius && !blocked; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx == 0 && dz == 0) continue;
                if (!level.getBlockState(master.offset(dx, 0, dz)).canBeReplaced()) {
                    blocked = true;
                    break;
                }
            }
        }

        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = event.getPoseStack();
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        float[] color = blocked ? BLOCKED_COLOR : CLEAR_COLOR;
        LevelRenderer.renderLineBox(pose, lines,
            master.getX() - radius, master.getY(), master.getZ() - radius,
            master.getX() + radius + 1, master.getY() + 1,
            master.getZ() + radius + 1,
            color[0], color[1], color[2], 1.0F);
        LevelRenderer.renderLineBox(pose, lines,
            master.getX() + 0.02D, master.getY() + 0.02D, master.getZ() + 0.02D,
            master.getX() + 0.98D, master.getY() + 0.98D, master.getZ() + 0.98D,
            MASTER_COLOR[0], MASTER_COLOR[1], MASTER_COLOR[2], 1.0F);
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    private static void refresh(Level level, CacheKey key, List<BlockPos> cells) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos cell : cells) {
            BlockPos offset = SliceMultiblock.worldOffset(cell, key.facing());
            minX = Math.min(minX, offset.getX());
            minY = Math.min(minY, offset.getY());
            minZ = Math.min(minZ, offset.getZ());
            maxX = Math.max(maxX, offset.getX());
            maxY = Math.max(maxY, offset.getY());
            maxZ = Math.max(maxZ, offset.getZ());
        }
        cachedMinX = minX;
        cachedMinY = minY;
        cachedMinZ = minZ;
        cachedMaxX = maxX;
        cachedMaxY = maxY;
        cachedMaxZ = maxZ;

        boolean blocked = !level.getBlockState(key.master()).canBeReplaced();
        if (!blocked) {
            RegistryObject<SlicedMachinePartBlock> part =
                ModBlocks.SLICED_PARTS.get(key.machine());
            if (part != null) {
                blocked = !SliceMultiblock.blockedCells(level, key.master(), key.facing(),
                    cells, part.get()).isEmpty();
            }
        }
        cachedBlocked = blocked;
        cachedKey = key;
        cachedAt = level.getGameTime();
    }

    /** Main hand wins; the offhand only previews when the main hand is empty. */
    @Nullable
    private static InteractionHand previewHand(Player player) {
        if (isSlicedMachineItem(player.getMainHandItem())) return InteractionHand.MAIN_HAND;
        if (player.getMainHandItem().isEmpty() && isSlicedMachineItem(player.getOffhandItem())) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    private static boolean isSlicedMachineItem(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem blockItem)) return false;
        return MachinePlacement.machineName(blockItem.getBlock()) != null;
    }
}
