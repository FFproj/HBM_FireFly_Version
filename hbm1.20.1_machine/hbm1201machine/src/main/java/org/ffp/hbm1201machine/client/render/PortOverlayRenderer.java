package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.machine.MachineRole;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.block.MachinePartBlock;
import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import com.fireflytech.core.common.machine.MachineBehaviors;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.SlicedMachinePartBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.init.MachinePortType;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.MachinePorts;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import org.ffp.hbm1201machine.common.init.SliceMultiblock;
import org.ffp.hbm1201machine.common.item.NetworkAnalyzerItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Client-only port overlay: while holding the network analyzer, look at a machine to outline its
 * network ports. Explicit port cells come from {@link MachinePorts}; machines without an explicit
 * table fall back by capability:
 *
 * <ul>
 *   <li>fluid behaviour — master + solid shell cells (legacy "any shell cell" rule);</li>
 *   <li>energy role — master + shell cells;</li>
 *   <li>item/heat-only or skeleton — a gray master box and a HUD reason instead of a blank screen.</li>
 * </ul>
 *
 * <p>Fluid ports are coloured by their declared role: blue for input, yellow for output, teal for
 * both-way (transceiver) and grey for a port switched off; energy ports stay green. Roles are read
 * from the machine behaviour, so a port re-configured in the overview updates within a second.
 *
 * <p>The cache avoids rebuilding the list every frame. The HUD line under the crosshair explains
 * which fallback is being used.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class PortOverlayRenderer {

    private enum PortKind {
        EXPLICIT, ENERGY_EXPLICIT, FLUID_EXPLICIT, BOTH_EXPLICIT,
        FLUID_FALLBACK, ENERGY_FALLBACK, NONE
    }

    private record PortMarker(BlockPos pos, List<Direction> directions, PortKind kind,
                              @Nullable FluidPortRole fluidRole,
                              Map<Direction, FluidPortRole> faceRoles,
                              Map<Direction, Float> insets) {
        PortMarker(BlockPos pos, List<Direction> directions, PortKind kind) {
            this(pos, directions, kind, null, Map.of(), Map.of());
        }

        PortMarker(BlockPos pos, List<Direction> directions, PortKind kind,
                   @Nullable FluidPortRole role) {
            this(pos, directions, kind, role, Map.of(), Map.of());
        }

        PortMarker(BlockPos pos, List<Direction> directions, PortKind kind,
                   @Nullable FluidPortRole role, Map<Direction, FluidPortRole> faceRoles) {
            this(pos, directions, kind, role, faceRoles, Map.of());
        }
    }

    private record Resolved(String machine, BlockPos master, Direction facing, @Nullable MachineRole role) {
    }

    private static final double MAX_DISTANCE_SQ = 32.0D * 32.0D;
    private static final int FALLBACK_CELL_LIMIT = 64;
    /** Attach hints only for ports within this distance of the looked-at block. */
    private static final double ATTACH_HINT_RADIUS_SQ = 2.5D * 2.5D;
    /** Upper bound so a 40-port machine does not fill the screen. */
    private static final int ATTACH_HINT_LIMIT = 8;
    private static final float[] EXPLICIT_COLOR = {1.0F, 0.75F, 0.2F};
    /**
     * Fluid face colours match the in-game face panel (分析/538): IN = green, OUT = orange,
     * BOTH = blue, OFF = grey. Energy keeps its bright green domain colour.
     */
    private static final float[] FLUID_COLOR = {0.18F, 0.44F, 0.25F};
    private static final float[] OUTPUT_COLOR = {0.60F, 0.42F, 0.06F};
    private static final float[] ENERGY_COLOR = {0.30F, 1.0F, 0.40F};
    private static final float[] BOTH_COLOR = {0.18F, 0.31F, 0.56F};
    private static final float[] NONE_COLOR = {0.44F, 0.44F, 0.44F};
    /** Per-face config can change while looking; rebuild the cache at least this often. */
    private static final int CACHE_TTL_TICKS = 5;

    private static BlockPos cachedTarget;
    private static BlockPos cachedMaster;
    private static Direction cachedFacing;
    private static String cachedMachine;
    private static long cachedAt;
    private static List<PortMarker> cachedPorts = List.of();

    private static BlockPos cachedHudTarget;
    private static String cachedHudText = "";

    private PortOverlayRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null || !holdingAnalyzer(player)) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

        BlockPos target = hit.getBlockPos();
        if (player.distanceToSqr(Vec3.atCenterOf(target)) > MAX_DISTANCE_SQ) return;

        List<PortMarker> ports = portsAt(level, target);
        if (ports.isEmpty()) return;

        PoseStack pose = event.getPoseStack();
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (PortMarker marker : ports) {
            BlockPos pos = marker.pos();
            float[] color = colorFor(marker, null);
            boolean explicit = isExplicit(marker.kind());
            if (explicit && marker.directions().isEmpty()) {
                // A declared port without direction data: draw plates on every face instead of a
                // centred box that would sit inside the model. Each face uses its own mode colour.
                for (Direction direction : Direction.values()) {
                    drawFacePlate(pose, lines, pos, direction,
                        colorFor(marker, direction),
                        marker.insets().getOrDefault(direction, -0.05F));
                }
            } else if (!explicit) {
                // Fallback/skeleton markers are not real attach points. Keep them on the cell
                // boundary (not the centre) so they are not buried in the model.
                LevelRenderer.renderLineBox(pose, lines,
                    pos.getX() + 0.02D, pos.getY() + 0.02D, pos.getZ() + 0.02D,
                    pos.getX() + 0.98D, pos.getY() + 0.98D, pos.getZ() + 0.98D,
                    color[0], color[1], color[2], 1.0F);
            }
            for (Direction direction : marker.directions()) {
                // Explicit port cells are body cells, so a centred box sits inside the model.
                // Draw the marker on the face the cable/pipe attaches through instead; the plate
                // and arrow follow that face's input/output/off mode.
                float[] faceColor = colorFor(marker, direction);
                if (explicit) {
                    drawFacePlate(pose, lines, pos, direction, faceColor,
                        marker.insets().getOrDefault(direction, -0.05F));
                }
                drawArrow(pose, lines, pos, direction, faceColor);
            }

            if (!explicit) continue;

            int hints = 0;
            for (Direction direction : marker.directions()) {
                if (hints >= ATTACH_HINT_LIMIT) break;
                BlockPos attach = marker.pos().relative(direction);
                if (attach.distSqr(target) > ATTACH_HINT_RADIUS_SQ) continue;
                if (!level.getBlockState(attach).canBeReplaced()) continue; // only air/replaceable
                LevelRenderer.renderLineBox(pose, lines,
                    attach.getX() + 0.35D, attach.getY() + 0.35D, attach.getZ() + 0.35D,
                    attach.getX() + 0.65D, attach.getY() + 0.65D, attach.getZ() + 0.65D,
                    color[0], color[1], color[2], 1.0F);
                hints++;
            }
        }
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    /** Explains the port situation under the crosshair; no line boxes required. */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) return;

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null || !holdingAnalyzer(player)) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

        String text = summaryAt(level, hit.getBlockPos());
        if (text.isEmpty()) return;

        GuiGraphics graphics = event.getGuiGraphics();
        int x = mc.getWindow().getGuiScaledWidth() / 2 + 12;
        int y = mc.getWindow().getGuiScaledHeight() / 2 + 12;
        graphics.drawString(mc.font, text, x, y, 0xFFFFFF, true);
    }

    private static float[] color(PortKind kind) {
        return switch (kind) {
            case EXPLICIT -> EXPLICIT_COLOR;
            case ENERGY_EXPLICIT -> ENERGY_COLOR;
            case FLUID_EXPLICIT -> FLUID_COLOR;
            case BOTH_EXPLICIT -> BOTH_COLOR;
            case FLUID_FALLBACK -> FLUID_COLOR;
            case ENERGY_FALLBACK -> ENERGY_COLOR;
            case NONE -> NONE_COLOR;
        };
    }

    /**
     * Colour of one marker face: a known fluid role wins (IN green, OUT orange, BOTH blue,
     * OFF grey — the same palette as the face panel); energy ports and machines without an
     * explicit role keep their kind colour. {@code face == null} uses the cell-wide fallback.
     */
    private static float[] colorFor(PortMarker marker, @Nullable Direction face) {
        FluidPortRole role = face == null ? null : marker.faceRoles().get(face);
        if (role == null) role = marker.fluidRole();
        if (role != null) {
            switch (role) {
                case INPUT: return FLUID_COLOR;
                case OUTPUT: return OUTPUT_COLOR;
                case BOTH: return BOTH_COLOR;
                case UNSPECIFIED: return NONE_COLOR;
            }
        }
        return color(marker.kind());
    }

    private static boolean isExplicit(PortKind kind) {
        return kind == PortKind.EXPLICIT
            || kind == PortKind.ENERGY_EXPLICIT
            || kind == PortKind.FLUID_EXPLICIT
            || kind == PortKind.BOTH_EXPLICIT;
    }

    /**
     * Draws a thin square plate straddling the cell face that {@code direction} points out of,
     * so the marker is visible on the machine surface even when the port cell is body geometry.
     * {@code inset} pulls the plate toward the cell centre onto the real model surface (生成表
     * {@link MachinePortVisuals}); 0 keeps it on the cell face.
     */
    private static void drawFacePlate(PoseStack pose, VertexConsumer lines, BlockPos pos,
                                      Direction direction, float[] color, float inset) {
        double x0 = pos.getX(), y0 = pos.getY(), z0 = pos.getZ();
        double x1 = x0 + 1.0D, y1 = y0 + 1.0D, z1 = z0 + 1.0D;
        double in = 0.15D;   // inset from the face border
        double t = 0.035D;   // half thickness, so the plate is visible from both sides
        // A tiny outward bias keeps the plate off the model skin (z-fighting) and exposes
        // overhang surfaces (negative generated inset) in front of the cell face.
        inset -= 0.01D;
        double minX = x0 + in, maxX = x1 - in;
        double minY = y0 + in, maxY = y1 - in;
        double minZ = z0 + in, maxZ = z1 - in;
        switch (direction) {
            case WEST -> { minX = x0 + inset - t; maxX = x0 + inset + t; }
            case EAST -> { minX = x1 - inset - t; maxX = x1 - inset + t; }
            case DOWN -> { minY = y0 + inset - t; maxY = y0 + inset + t; }
            case UP -> { minY = y1 - inset - t; maxY = y1 - inset + t; }
            case NORTH -> { minZ = z0 + inset - t; maxZ = z0 + inset + t; }
            case SOUTH -> { minZ = z1 - inset - t; maxZ = z1 - inset + t; }
        }
        LevelRenderer.renderLineBox(pose, lines, minX, minY, minZ, maxX, maxY, maxZ,
            color[0], color[1], color[2], 1.0F);
    }

    /** Draws a short bar from the cell face toward the attach cell, tinted by the face mode. */
    private static void drawArrow(PoseStack pose, VertexConsumer lines, BlockPos pos,
                                  Direction direction, float[] color) {
        double cx = pos.getX() + 0.5D + direction.getStepX() * 0.50D;
        double cy = pos.getY() + 0.5D + direction.getStepY() * 0.50D;
        double cz = pos.getZ() + 0.5D + direction.getStepZ() * 0.50D;
        double ex = cx + direction.getStepX() * 0.40D;
        double ey = cy + direction.getStepY() * 0.40D;
        double ez = cz + direction.getStepZ() * 0.40D;
        double t = 0.045D;
        LevelRenderer.renderLineBox(pose, lines,
            Math.min(cx, ex) - t, Math.min(cy, ey) - t, Math.min(cz, ez) - t,
            Math.max(cx, ex) + t, Math.max(cy, ey) + t, Math.max(cz, ez) + t,
            color[0], color[1], color[2], 1.0F);
    }

    private static boolean holdingAnalyzer(Player player) {
        return player.getMainHandItem().getItem() instanceof NetworkAnalyzerItem
            || player.getOffhandItem().getItem() instanceof NetworkAnalyzerItem;
    }

    private static List<PortMarker> portsAt(Level level, BlockPos target) {
        Resolved resolved = resolve(level, target);
        if (resolved == null) return List.of();

        if (target.equals(cachedTarget) && resolved.master().equals(cachedMaster)
            && resolved.facing() == cachedFacing && resolved.machine().equals(cachedMachine)
            && level.getGameTime() - cachedAt < CACHE_TTL_TICKS) {
            return cachedPorts;
        }

        List<PortMarker> explicit = explicitPorts(level, resolved);
        List<PortMarker> markers = explicit != null ? explicit
            : fallbackPorts(level, resolved);
        cache(target, resolved, markers);
        cachedAt = level.getGameTime();
        return markers;
    }

    @Nullable
    private static List<PortMarker> explicitPorts(Level level, Resolved resolved) {
        List<BlockPos> cells = MachinePorts.of(resolved.machine());
        if (cells == null || cells.isEmpty()) return null;

        Rotation rotation = MultiblockHelper.rotation(resolved.facing());
        List<PortMarker> world = new ArrayList<>(cells.size());
        for (BlockPos cell : cells) {
            BlockPos pos = resolved.master().offset(SliceMultiblock.worldOffset(cell, resolved.facing()));
            MachinePortType type = MachinePortViews.typeOf(resolved.machine(), cell);
            PortKind kind = switch (type) {
                case ENERGY -> PortKind.ENERGY_EXPLICIT;
                case FLUID -> PortKind.FLUID_EXPLICIT;
                case BOTH -> PortKind.BOTH_EXPLICIT;
            };
            FluidPortRole fluidRole = fluidRoleAt(level, resolved, cell, type);
            List<Direction> canonical = MachinePortDirections.of(resolved.machine(), cell);
            if (canonical == null || canonical.isEmpty()) {
                // No direction table: the renderer draws plates on every face, so collect every
                // face's effective role for the per-face colours.
                Map<Direction, FluidPortRole> everyFace = new EnumMap<>(Direction.class);
                if (type != MachinePortType.ENERGY) {
                    for (Direction direction : Direction.values()) {
                        FluidPortRole faceRole = fluidRoleAtFace(level, resolved, cell, direction);
                        if (faceRole != null) everyFace.put(direction, faceRole);
                    }
                }
                world.add(new PortMarker(pos, List.<Direction>of(), kind, fluidRole,
                    Map.copyOf(everyFace)));
                continue;
            }
            // Insets are authored in the canonical (SOUTH) frame, so look them up before the
            // facing rotation and re-key them by the rotated direction. Face roles use the
            // world face, matching MachineFaceConfig.
            Map<Direction, Float> insets = new EnumMap<>(Direction.class);
            Map<Direction, FluidPortRole> faceRoles = new EnumMap<>(Direction.class);
            List<Direction> rotated = new ArrayList<>(canonical.size());
            for (Direction direction : canonical) {
                Direction worldDir = rotation.rotate(direction);
                rotated.add(worldDir);
                float inset = MachinePortVisuals.inset(resolved.machine(), cell, direction);
                if (Math.abs(inset) > 1.0E-4F) insets.put(worldDir, inset);
                if (type != MachinePortType.ENERGY) {
                    FluidPortRole faceRole = fluidRoleAtFace(level, resolved, cell, worldDir);
                    if (faceRole != null) faceRoles.put(worldDir, faceRole);
                }
            }
            world.add(new PortMarker(pos, List.copyOf(rotated), kind, fluidRole,
                Map.copyOf(faceRoles), Map.copyOf(insets)));
        }
        return List.copyOf(world);
    }

    /**
     * Fluid role the machine's behaviour declares for this exact port cell (all of its faces
     * combined). Energy ports and machines without a behaviour report {@code null} and keep the
     * port-kind colour.
     */
    @Nullable
    private static FluidPortRole fluidRoleAt(Level level, Resolved resolved, BlockPos cell,
                                             MachinePortType type) {
        if (type == MachinePortType.ENERGY) return null;
        if (!(level.getBlockEntity(resolved.master()) instanceof MachineBlockEntity master)) return null;
        if (master.behavior() == null) return null;
        // Includes the player's per-port override (分析/221), which is what the colour shows.
        return master.portRole(cell, null);
    }

    /** Player-visible role of this exact world face (MachineFaceConfig override wins). */
    @Nullable
    private static FluidPortRole fluidRoleAtFace(Level level, Resolved resolved, BlockPos cell,
                                                 Direction face) {
        if (!(level.getBlockEntity(resolved.master()) instanceof MachineBlockEntity master)) return null;
        if (master.behavior() == null) return null;
        return master.portRole(cell, face);
    }

    private static List<PortMarker> fallbackPorts(Level level, Resolved resolved) {
        boolean fluid = !MachineBehaviors.fluidTypesOf(resolved.machine()).isEmpty();
        boolean energy = resolved.role() != null && resolved.role() != MachineRole.PASSIVE;
        PortKind kind = fluid ? PortKind.FLUID_FALLBACK
            : energy ? PortKind.ENERGY_FALLBACK : PortKind.NONE;

        BlockPos master = resolved.master();
        if (kind == PortKind.NONE) {
            // Item/heat-only or skeleton: still mark the master so the analyzer is not blank.
            return List.of(new PortMarker(master, List.of(), PortKind.NONE));
        }

        List<Direction> allSides = List.of(Direction.values());
        FluidPortRole role = null;
        Map<Direction, FluidPortRole> faceRoles = Map.of();
        if (kind == PortKind.FLUID_FALLBACK
            && level.getBlockEntity(master) instanceof MachineBlockEntity be
            && be.behavior() != null) {
            role = be.portRole(BlockPos.ZERO, null);
            Map<Direction, FluidPortRole> roles = new EnumMap<>(Direction.class);
            for (Direction face : allSides) {
                FluidPortRole faceRole = be.portRole(BlockPos.ZERO, face);
                if (faceRole != null) roles.put(face, faceRole);
            }
            faceRoles = Map.copyOf(roles);
        }

        List<BlockPos> solid = SliceManifests.SOLID.get(resolved.machine());
        if (solid == null || solid.isEmpty()) {
            return List.of(new PortMarker(master, allSides, kind, role, faceRoles));
        }

        List<PortMarker> markers = new ArrayList<>(Math.min(FALLBACK_CELL_LIMIT, solid.size() + 1));
        boolean masterAdded = false;
        for (BlockPos cell : solid) {
            if (markers.size() >= FALLBACK_CELL_LIMIT) break;
            BlockPos pos = master.offset(SliceMultiblock.worldOffset(cell, resolved.facing()));
            if (cell.equals(BlockPos.ZERO)) {
                markers.add(new PortMarker(pos, allSides, kind, role, faceRoles));
                masterAdded = true;
            } else {
                markers.add(new PortMarker(pos, List.of(), kind));
            }
        }
        if (!masterAdded) {
            markers.add(new PortMarker(master, allSides, kind, role, faceRoles));
        }
        return List.copyOf(markers);
    }

    @Nullable
    private static Resolved resolve(Level level, BlockPos target) {
        BlockState state = level.getBlockState(target);
        if (state.getBlock() instanceof SlicedMachinePartBlock part) {
            if (!(level.getBlockEntity(target) instanceof SlicedMachinePartBlockEntity be)) return null;
            BlockPos master = be.getMasterPos();
            if (master == null) return null;
            BlockState masterState = level.getBlockState(master);
            MachineRole role = masterState.getBlock() instanceof MachineBlock machineBlock
                ? machineBlock.def().role() : null;
            return new Resolved(part.machine(), master, state.getValue(SlicedMachinePartBlock.FACING), role);
        }
        if (state.getBlock() instanceof MachinePartBlock) {
            if (!(level.getBlockEntity(target) instanceof MachinePartBlockEntity be)) return null;
            BlockPos master = be.getMasterPos();
            if (master == null) return null;
            BlockState masterState = level.getBlockState(master);
            if (!(masterState.getBlock() instanceof MachineBlock machineBlock)) return null;
            Direction facing = masterState.hasProperty(MachineBlock.FACING)
                ? masterState.getValue(MachineBlock.FACING) : Direction.NORTH;
            return new Resolved(machineBlock.def().name(), master, facing, machineBlock.def().role());
        }
        if (state.getBlock() instanceof MachineBlock machineBlock) {
            if (!state.hasProperty(MachineBlock.FACING)) return null;
            return new Resolved(machineBlock.def().name(), target, state.getValue(MachineBlock.FACING),
                machineBlock.def().role());
        }
        return null;
    }

    private static String summaryAt(Level level, BlockPos target) {
        if (target.equals(cachedHudTarget)) return cachedHudText;
        Resolved resolved = resolve(level, target);
        String text = resolved == null ? "" : summary(resolved, target);
        cachedHudTarget = target.immutable();
        cachedHudText = text;
        return text;
    }

    private static String summary(Resolved resolved, BlockPos target) {
        List<BlockPos> cells = MachinePorts.of(resolved.machine());
        if (cells != null && !cells.isEmpty()) {
            int energy = 0, fluid = 0, both = 0;
            for (BlockPos cell : cells) {
                switch (MachinePortViews.typeOf(resolved.machine(), cell)) {
                    case ENERGY -> energy++;
                    case FLUID -> fluid++;
                    case BOTH -> both++;
                }
            }
            String text = resolved.machine() + " — " + cells.size() + " explicit port(s) [E="
                + energy + " F=" + fluid + " B=" + both + "]";
            BlockPos attach = nearestAttach(resolved, target);
            if (attach != null) {
                text += " | attach " + attach.getX() + "," + attach.getY() + "," + attach.getZ();
            }
            return text;
        }
        boolean fluid = !MachineBehaviors.fluidTypesOf(resolved.machine()).isEmpty();
        if (fluid) return resolved.machine() + " — fluid: legacy shell fallback";
        if (resolved.role() != null && resolved.role() != MachineRole.PASSIVE) {
            return resolved.machine() + " — energy: shell fallback";
        }
        return resolved.machine() + " — no network port (item/heat or decorative)";
    }

    /**
     * Cable/pipe cell just outside the port nearest to {@code target}: P+d with {@code d} rotated
     * by facing. Corner ports contribute their first direction only, keeping the HUD short.
     */
    @Nullable
    private static BlockPos nearestAttach(Resolved resolved, BlockPos target) {
        List<BlockPos> cells = MachinePorts.of(resolved.machine());
        if (cells == null || cells.isEmpty()) return null;
        Rotation rotation = MultiblockHelper.rotation(resolved.facing());
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos cell : cells) {
            BlockPos pos = resolved.master().offset(SliceMultiblock.worldOffset(cell, resolved.facing()));
            double dist = pos.distSqr(target);
            if (dist >= bestDist) continue;
            List<Direction> dirs = MachinePortDirections.of(resolved.machine(), cell);
            if (dirs == null || dirs.isEmpty()) continue;
            bestDist = dist;
            best = pos.relative(rotation.rotate(dirs.get(0)));
        }
        return best;
    }

    private static void cache(BlockPos target, Resolved resolved, List<PortMarker> ports) {
        cachedTarget = target.immutable();
        cachedMaster = resolved.master().immutable();
        cachedFacing = resolved.facing();
        cachedMachine = resolved.machine();
        cachedPorts = ports;
    }
}
