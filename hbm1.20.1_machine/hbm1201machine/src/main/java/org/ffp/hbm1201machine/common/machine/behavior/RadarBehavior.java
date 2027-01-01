package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.radar.IRadarCommandReceiver;
import com.fireflytech.core.api.radar.IRadarTurretReceiver;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.radar.RadarScanParams;
import com.fireflytech.core.api.radar.RadarService;
import com.fireflytech.core.api.radar.RadarTarget;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.network.Network;
import com.fireflytech.core.common.network.RadarDataPacket;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.item.RadarLinkerItem;
import org.ffp.hbm1201machine.common.menu.RadarMenu;
import org.ffp.hbm1201machine.common.network.RadarMapPacket;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Radar, ported from {@code TileEntityMachineRadarNT} (CMD-298). The minimal system keeps the old
 * detection core: power draw, altitude gate, target list, proximity/tier redstone output and the
 * push to radar screens. Settings (missile/shell/player/smart/redstone/map) persist, but there is
 * no GUI yet, so they stay at the old defaults for now.
 *
 * <p>Since CMD-303 the scan/broadcast/redstone math lives in the core {@link RadarService}, so
 * addon radars and addon detectable entities share exactly the same path as this machine.
 */
public class RadarBehavior
    implements MachineBehavior, MachineRenderStateSource, StatusLineProvider {

    public static final String MACHINE = "machine_radar";

    /** Old {@code maxPower}. */
    public static final long MAX_POWER = 100_000L;
    /** Old {@code consumption}, FE per tick. */
    public static final long CONSUMPTION = 500L;
    /** Old {@code radarBuffer}: minimum altitude above the radar. */
    public static final int RADAR_BUFFER = 30;
    /** Old {@code radarAltitude}: the radar must be above this Y to work. */
    public static final int RADAR_ALTITUDE = 55;

    /** One entity pass per half second; the core service caches the level list. */
    private static final int SCAN_INTERVAL = 10;
    /** Push the target list to linked screens once per second. */
    private static final int PUSH_INTERVAL = 20;

    /** Old slots 0..7: radar/satellite linkers, selected with the number keys 1..8. */
    public static final int LINK_SLOTS = 8;
    /** Old slot 8: a coordinate linker that points the radar at a screen (port links by range). */
    public static final int SLOT_SCREEN_LINKER = 8;
    /** Old slot 9: battery buffer, charged into the machine like {@code Library.chargeTEFromItems}. */
    public static final int SLOT_BATTERY = 9;
    public static final int SLOT_COUNT = 10;

    protected final List<RadarTarget> entries = new ArrayList<>();

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            // Old slots 0..8 took linkers and slot 9 the battery; slot 0 was also charged from
            // (Library.chargeTEFromItems(slots, 0, ...)), so energy items are accepted there.
            if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
                return true;
            }
            return slot != SLOT_BATTERY
                && (stack.is(ModItems.SAT_RELAY.get())
                    || stack.getItem() instanceof RadarLinkerItem);
        }
    };

    /** Old {@code map} byte array: 200x200 surface heights, clamped to 50..128. */
    public static final int MAP_SIZE = 200;
    public static final int MAP_CELLS = MAP_SIZE * MAP_SIZE;
    private final byte[] map = new byte[MAP_CELLS];
    private boolean clearFlag;
    private final Set<ServerPlayer> mapViewers = new HashSet<>();

    public boolean scanMissiles = true;
    public boolean scanShells = true;
    public boolean scanPlayers = true;
    public boolean smartMode = true;
    public boolean redMode = true;
    public boolean showMap = false;

    private int tickCounter;
    private int lastSignal;
    private boolean powered;
    /** Old {@code jammed}: a radioactive living entity inside the scan area blinds the radar. */
    private boolean jammed;
    /** Dev-only forced jam countdown (set by {@code /hbm radar jam}). */
    private int debugJamTicks;

    /** Old {@code getRange()}; the large radar overrides it. */
    public int range() {
        return 1_000;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        tickCounter++;

        // Old Library.chargeTEFromItems(slots, 9, ...) plus the second call for slot 0: the buffer
        // is filled up to capacity at the battery's rate (not limited to one tick of consumption),
        // so a charged battery visibly fills the 100k buffer.
        long missing = be.getMaxEnergyStoredLong() - be.getEnergyStoredLong();
        if (missing > 0) {
            int request = (int) Math.min(Integer.MAX_VALUE, missing);
            ItemStack battery = inventory.getStackInSlot(SLOT_BATTERY);
            if (!battery.isEmpty()) {
                MachineItemInteractions.dischargeItem(be, battery, request);
            }
            ItemStack bayZero = inventory.getStackInSlot(0);
            if (!bayZero.isEmpty()) {
                MachineItemInteractions.dischargeItem(be, bayZero, request);
            }
        }

        jammed = false;
        boolean altitudeOk = pos.getY() >= RADAR_ALTITUDE;
        long energy = be.getEnergyStoredLong();
        powered = altitudeOk && energy >= CONSUMPTION;

        if (!powered) {
            // Old allocateTargets cleared the list when below altitude or out of power.
            if (!entries.isEmpty()) entries.clear();
        } else {
            be.extractEnergyLong(CONSUMPTION);
            boolean jam = debugJamTicks > 0
                || RadarService.isJammed(level, pos, range(), RADAR_BUFFER);
            if (jam) {
                jammed = true;
                entries.clear();
            } else if (tickCounter % SCAN_INTERVAL == 0) {
                scan(level, pos);
            }
        }
        if (debugJamTicks > 0) {
            debugJamTicks--;
        }

        if (tickCounter % PUSH_INTERVAL == 0) {
            if (level instanceof ServerLevel server) {
                // GUI blip feed (old networkPackNT). Radar screens are only fed through an
                // explicit radar_linker in slot 8 (old behaviour), never by proximity.
                Network.sendToTracking(server, pos, new RadarDataPacket(pos, powered,
                    pos.getX(), pos.getY(), pos.getZ(), range(), entries));
            }
        }

        if (level instanceof ServerLevel server) {
            if (!mapViewers.isEmpty()) {
                updateMap(server, pos);
            }
            updateScreenLink(server, pos);
            updateCommandReceivers(server, pos);
        }

        int signal = redPower(pos);
        if (signal != lastSignal) {
            lastSignal = signal;
            level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
        }
    }

    private void scan(Level level, BlockPos pos) {
        entries.clear();
        entries.addAll(RadarService.scan(level, pos, range(), RADAR_BUFFER,
            new RadarScanParams(scanMissiles, scanShells, scanPlayers, smartMode)));
    }

    // --- radar_linker links (old slots 0..7 command receivers, slot 8 radar screen) ---

    /** Old slot 8: a linker pointing at a radar screen; the screen is refreshed every tick. */
    private void updateScreenLink(ServerLevel level, BlockPos pos) {
        ItemStack stack = inventory.getStackInSlot(SLOT_SCREEN_LINKER);
        if (!(stack.getItem() instanceof RadarLinkerItem)) {
            return;
        }
        BlockPos target = RadarLinkerItem.getPosition(stack);
        if (target == null || !level.isLoaded(target)) {
            return;
        }
        if (!(level.getBlockEntity(target) instanceof MachineBlockEntity machine)) {
            return;
        }
        if (machine.behavior() instanceof RadarScreenBehavior screen) {
            screen.acceptDirect(level, pos, entries, range());
        }
    }

    /**
     * Old slots 0..7 automatic push: only turret receivers (old
     * {@code TileEntityTurretRadarCommandBase}) are commanded every tick. Launch pads/tables are
     * manual-only, otherwise a linked launcher would fire once per tick.
     */
    private void updateCommandReceivers(ServerLevel level, BlockPos pos) {
        RadarTarget nearest = nearestEntry(level, pos);
        if (nearest == null) {
            return;
        }
        Entity entity = level.getEntity(nearest.entityId());
        if (entity == null || !entity.isAlive()) {
            return;
        }
        for (int i = 0; i < LINK_SLOTS; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!(stack.getItem() instanceof RadarLinkerItem)) {
                continue;
            }
            BlockPos target = RadarLinkerItem.getPosition(stack);
            if (target == null || !level.isLoaded(target)) {
                continue;
            }
            if (level.getBlockEntity(target) instanceof IRadarTurretReceiver receiver) {
                receiver.sendCommandEntity(entity);
            }
        }
    }

    /**
     * Old manual key 1..8 path: the player clicked a blip (entityId >= 0) or a map column.
     * Turrets are excluded because they are already driven automatically.
     */
    public boolean dispatchManualCommand(ServerLevel level, int slot, int x, int y, int z,
                                         int entityId) {
        if (slot < 0 || slot >= LINK_SLOTS) return false;
        ItemStack stack = inventory.getStackInSlot(slot);
        if (!(stack.getItem() instanceof RadarLinkerItem)) return false;
        BlockPos target = RadarLinkerItem.getPosition(stack);
        if (target == null || !level.isLoaded(target)) return false;
        BlockEntity be = level.getBlockEntity(target);
        if (!(be instanceof IRadarCommandReceiver receiver)) return false;
        if (receiver instanceof IRadarTurretReceiver) return false;
        if (entityId >= 0) {
            Entity entity = level.getEntity(entityId);
            if (entity == null) return false;
            return receiver.sendCommandEntity(entity);
        }
        return receiver.sendCommandPosition(x, y, z);
    }

    /** Old {@code getNearestEntry}: closest live blip within the radar range. */
    @Nullable
    public RadarTarget nearestEntry(ServerLevel level, BlockPos pos) {
        RadarTarget nearest = null;
        double best = (double) range() * range();
        for (RadarTarget entry : entries) {
            Entity entity = level.getEntity(entry.entityId());
            if (entity == null || !entity.isAlive()) {
                continue;
            }
            double dx = entry.x() - pos.getX();
            double dy = entry.y() - pos.getY();
            double dz = entry.z() - pos.getZ();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance <= best) {
                best = distance;
                nearest = entry;
            }
        }
        return nearest;
    }

    // --- terrain map (old showMap sweep) ---

    /**
     * Old per-tick sweep: 100 map cells per tick, row cycling over 400 steps (the 40,000-cell map
     * is fully refreshed every 20 seconds). Unloaded chunks are skipped instead of generated.
     */
    private void updateMap(ServerLevel level, BlockPos pos) {
        if (clearFlag) {
            clearFlag = false;
            Arrays.fill(map, (byte) 0);
            sendMap(level, pos, new RadarMapPacket(pos, true, 0, new byte[0]));
            return;
        }
        if (!showMap) {
            return;
        }
        int row = (int) (level.getGameTime() % 400L);
        int start = row * 100;
        int range = range();
        for (int i = 0; i < 100; i++) {
            int index = start + i;
            int sampleX = (index % MAP_SIZE) * range * 2 / MAP_SIZE;
            int sampleZ = (index / MAP_SIZE) * range * 2 / MAP_SIZE;
            int x = pos.getX() - range + sampleX;
            int z = pos.getZ() - range + sampleZ;
            if (!level.hasChunkAt(new BlockPos(x, pos.getY(), z))) {
                continue;
            }
            int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            map[index] = (byte) Math.max(50, Math.min(128, height));
        }
        byte[] slice = Arrays.copyOfRange(map, start, start + 100);
        sendMap(level, pos, new RadarMapPacket(pos, false, row, slice));
    }

    private void sendMap(ServerLevel level, BlockPos pos, RadarMapPacket packet) {
        for (ServerPlayer player : mapViewers) {
            if (player.level() == level) {
                Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
            }
        }
    }

    /** The radar menu registers itself while open; only viewers receive map slices. */
    public void addMapViewer(ServerPlayer player) {
        mapViewers.add(player);
    }

    public void removeMapViewer(ServerPlayer player) {
        mapViewers.remove(player);
    }

    /** Old {@code getRedPower()} via the shared core math. */
    public int redPower(BlockPos pos) {
        return RadarService.redstoneLevel(entries, pos, range(), redMode);
    }

    @Override
    public int analogOutputSignal(MachineHost be) {
        return redPower(be.getBlockPos());
    }

    // --- render state: the dish spins while powered (old client tick) ---

    @Override
    public boolean renderWorking() {
        return powered;
    }

    @Override
    public int renderProgress() {
        return 0;
    }

    @Override
    public int renderDuration() {
        return 0;
    }

    // --- status lines ---

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable("status.hbm1201machine.radar.line",
            entries.size(), redPower(host.getBlockPos())).getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        MachineStatus status = !powered ? MachineStatus.NO_ENERGY
            : entries.isEmpty() ? MachineStatus.IDLE : MachineStatus.WORKING;
        return new MachineStatusLine(status, Component.translatable(
            "status.hbm1201machine.radar.line", entries.size(), redPower(host.getBlockPos())));
    }

    // --- GUI (old ContainerMachineRadarNT / GUIMachineRadarNT, 216x234) ---

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new RadarMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public IItemHandler menuInventory() {
        return inventory;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    /**
     * Old GUI control keys, in texture order: missiles, shells, players, smart, red, map, clear.
     * Returns false for unknown ids so the menu can reject the click.
     */
    public boolean guiButton(int id) {
        switch (id) {
            case RadarMenu.BUTTON_MISSILES -> scanMissiles = !scanMissiles;
            case RadarMenu.BUTTON_SHELLS -> scanShells = !scanShells;
            case RadarMenu.BUTTON_PLAYERS -> scanPlayers = !scanPlayers;
            case RadarMenu.BUTTON_SMART -> smartMode = !smartMode;
            case RadarMenu.BUTTON_RED -> redMode = !redMode;
            case RadarMenu.BUTTON_MAP -> showMap = !showMap;
            case RadarMenu.BUTTON_CLEAR -> clearMap();
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Old {@code clear}: wipe the server map and tell open GUIs to reset their buffer. */
    public void clearMap() {
        clearFlag = true;
    }

    // --- persistence ---

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putBoolean("scanMissiles", scanMissiles);
        tag.putBoolean("scanShells", scanShells);
        tag.putBoolean("scanPlayers", scanPlayers);
        tag.putBoolean("smartMode", smartMode);
        tag.putBoolean("redMode", redMode);
        tag.putBoolean("showMap", showMap);
        tag.putByteArray("map", map);
    }


    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        scanMissiles = tag.getBoolean("scanMissiles");
        scanShells = tag.getBoolean("scanShells");
        scanPlayers = tag.getBoolean("scanPlayers");
        smartMode = tag.getBoolean("smartMode");
        redMode = tag.getBoolean("redMode");
        showMap = tag.getBoolean("showMap");
        byte[] storedMap = tag.getByteArray("map");
        if (storedMap.length == MAP_CELLS) {
            System.arraycopy(storedMap, 0, map, 0, MAP_CELLS);
        }
    }

    // --- dev harness (RadarCommandEvents) ---

    public List<RadarTarget> entries() {
        return List.copyOf(entries);
    }

    /** Test hook: inject a synthetic redstone-supplying blip and return the resulting signal. */
    public int debugAddTarget(BlockPos pos, BlockPos target) {
        entries.add(new RadarTarget("debug", RadarTarget.SPECIAL, target.getX(), pos.getY() + 1,
            target.getZ(), 0, -1, true));
        return redPower(pos);
    }

    public boolean isPowered() {
        return powered;
    }

    public boolean isJammed() {
        return jammed;
    }

    /** Dev harness: force the jam state for {@code ticks} (RCON smoke / GUI visual check). */
    public void debugJam(int ticks) {
        this.debugJamTicks = Math.max(this.debugJamTicks, ticks);
    }
}
