package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.network.ItemEndpoint;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.network.nodes.ItemNet;
import org.ffp.hbm1201machine.common.block.ItemEndpointBlock;
import org.ffp.hbm1201machine.common.block.ItemPipeBlock;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Item endpoint (N1). Extractor endpoints pull from an adjacent container and push to connected
 * inserter endpoints; inserter endpoints only receive. Each endpoint has six filter slots, an
 * allow/deny filter mode, a priority (higher first) and a throughput tier. Transfer is
 * endpoint-driven, one stack per send, with a short cooldown.
 */
public class ItemEndpointBlockEntity extends BlockEntity implements ItemEndpoint {

    private static final int SEND_INTERVAL_TICKS = 5;
    /**
     * Safe mode: the endpoint UI/configuration is deferred to a dedicated UI phase. Filters are
     * disabled and priority/tier stay at defaults (0 / max) until then.
     */
    private static final boolean FILTERS_ENABLED = false;
    public static final int FILTER_SLOTS = 15;
    public static final int MAX_PRIORITY = 4;
    public static final int MAX_TIER = 3;
    /** Items moved per send by tier (0..3); the top tier matches the old 64 default. */
    public static final int[] TIER_AMOUNTS = {8, 16, 32, 64};
    /** Old pneumatic pressure ranges (10/25/100/250 m) mapped onto our four tiers. */
    public static final int[] TIER_RANGES = {10, 25, 100, 250};

    public enum FilterMode implements StringRepresentable {
        ALLOW("allow"),
        DENY("deny");

        private final String name;

        FilterMode(String name) {
            this.name = name;
        }

        public FilterMode next() {
            return this == ALLOW ? DENY : ALLOW;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** Source-slot scan order (old {@code SEND_FIRST/LAST/RANDOM}). */
    public enum SendOrder {
        FIRST,
        LAST,
        RANDOM;

        public SendOrder next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    /** Target selection order (old {@code RECEIVE_ROBIN/RANDOM}); priority always wins first. */
    public enum ReceiveOrder {
        ROBIN,
        RANDOM;

        public ReceiveOrder next() {
            return this == ROBIN ? RANDOM : ROBIN;
        }
    }

    private final ItemStackHandler filters = new ItemStackHandler(FILTER_SLOTS) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private FilterMode filterMode = FilterMode.ALLOW;
    private SendOrder sendOrder = SendOrder.FIRST;
    private ReceiveOrder receiveOrder = ReceiveOrder.ROBIN;
    private int priority;
    private int tier = MAX_TIER;

    private int cooldown;
    private int targetCursor;

    public ItemEndpointBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ITEM_ENDPOINT.get(), pos, state);
    }

    @Override
    public BlockPos networkPosition() {
        return worldPosition;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            ItemNet.registerEndpoint(level.dimension(), worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
            ItemNet.unregister(level.dimension(), worldPosition);
        }
    }

    public ItemEndpointBlock.Mode mode() {
        BlockState state = getBlockState();
        return state.hasProperty(ItemEndpointBlock.MODE)
            ? state.getValue(ItemEndpointBlock.MODE)
            : ItemEndpointBlock.Mode.EXTRACT;
    }

    public ItemStackHandler filters() {
        return filters;
    }

    public FilterMode filterMode() {
        return filterMode;
    }

    public void cycleFilterMode() {
        filterMode = filterMode.next();
        setChanged();
    }

    public SendOrder sendOrder() {
        return sendOrder;
    }

    public void cycleSendOrder() {
        sendOrder = sendOrder.next();
        setChanged();
    }

    public ReceiveOrder receiveOrder() {
        return receiveOrder;
    }

    public void cycleReceiveOrder() {
        receiveOrder = receiveOrder.next();
        setChanged();
    }

    /** Maximum source-to-target distance for the current tier, in blocks. */
    public int range() {
        return TIER_RANGES[tier];
    }

    public int priority() {
        return priority;
    }

    public void cyclePriority(int delta) {
        priority = Math.max(0, Math.min(MAX_PRIORITY, priority + delta));
        setChanged();
    }

    public int tier() {
        return tier;
    }

    public void cycleTier(int delta) {
        tier = Math.max(0, Math.min(MAX_TIER, tier + delta));
        setChanged();
    }

    /**
     * Filter check: no filter entries = accept all; otherwise allow/deny list. A filter matches by
     * exact item or by a shared item tag (the modern replacement for the old OreDictionary mode).
     */
    public boolean accepts(ItemStack stack) {
        if (!FILTERS_ENABLED) return true;
        boolean hasFilter = false;
        boolean matches = false;
        for (int i = 0; i < filters.getSlots(); i++) {
            ItemStack filter = filters.getStackInSlot(i);
            if (filter.isEmpty()) continue;
            hasFilter = true;
            if (filterMatches(filter, stack)) {
                matches = true;
                break;
            }
        }
        if (!hasFilter) return true;
        return filterMode == FilterMode.ALLOW ? matches : !matches;
    }

    private static boolean filterMatches(ItemStack filter, ItemStack stack) {
        if (filter.getItem() == stack.getItem()) return true;
        return filter.getTags().anyMatch(stack::is);
    }

    /** Called by the block ticker on the server only. */
    public void serverTick() {
        if (mode() != ItemEndpointBlock.Mode.EXTRACT) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        cooldown = SEND_INTERVAL_TICKS;
        pushItems();
    }

    private void pushItems() {
        if (!(level instanceof ServerLevel server)) return;
        IItemHandler source = adjacentHandler();
        if (source == null) return;

        int range = range();
        int rangeSq = range * range;
        List<BlockPos> terminals = ItemNet.connectedTerminals(server, worldPosition);
        if (terminals.isEmpty()) return;

        int amount = Math.min(Config.networkItemTransferAmount, TIER_AMOUNTS[tier]);
        int attempts = Math.max(1, Config.networkItemMaxAttempts);
        int slots = source.getSlots();
        int slotStart = switch (sendOrder) {
            case FIRST -> 0;
            case LAST -> slots - 1;
            case RANDOM -> level.random.nextInt(Math.max(1, slots));
        };
        int slotStep = sendOrder == SendOrder.LAST ? -1 : 1;

        for (int visited = 0; visited < slots; visited++) {
            int slot = Math.floorMod(slotStart + slotStep * visited, slots);
            ItemStack simulated = source.extractItem(slot, amount, true);
            if (simulated.isEmpty() || !accepts(simulated)) continue;

            List<ItemEndpointBlockEntity> targets = new ArrayList<>();
            for (BlockPos targetPos : terminals) {
                if (worldPosition.distSqr(targetPos) > rangeSq) continue;
                BlockEntity targetBe = server.getBlockEntity(targetPos);
                if (targetBe instanceof ItemEndpointBlockEntity target
                    && target.mode() == ItemEndpointBlock.Mode.INSERT
                    && target.accepts(simulated)) {
                    targets.add(target);
                }
            }
            if (targets.isEmpty()) continue;
            orderTargets(targets);

            int tries = Math.min(attempts, targets.size());
            int start = receiveOrder == ReceiveOrder.ROBIN ? targetCursor % targets.size() : 0;
            for (int attempt = 0; attempt < tries; attempt++) {
                int index = (start + attempt) % targets.size();
                ItemEndpointBlockEntity target = targets.get(index);
                IItemHandler dest = target.adjacentHandler();
                if (dest == null || dest == source) continue;

                ItemStack simulatedLeft = insertAll(dest, simulated, true);
                int accepted = simulated.getCount() - simulatedLeft.getCount();
                if (accepted <= 0) continue;

                ItemStack extracted = source.extractItem(slot, accepted, false);
                if (extracted.isEmpty()) continue;

                ItemStack leftover = insertAll(dest, extracted, false);
                if (!leftover.isEmpty()) {
                    ItemStack stillLeft = insertAll(source, leftover, false);
                    if (!stillLeft.isEmpty()) Block.popResource(server, worldPosition, stillLeft);
                }
                ItemNet.recordTransfer(server.dimension(), accepted);
                if (receiveOrder == ReceiveOrder.ROBIN) targetCursor = (index + 1) % targets.size();
                return;
            }
        }
    }

    /**
     * Priority always wins. For ROBIN, equal priorities are ordered by distance (old
     * {@code ReceiverComparator}); for RANDOM they are shuffled (priority order kept stable).
     */
    private void orderTargets(List<ItemEndpointBlockEntity> targets) {
        Comparator<ItemEndpointBlockEntity> byPriority =
            (a, b) -> Integer.compare(b.priority(), a.priority());
        if (receiveOrder == ReceiveOrder.RANDOM) {
            // Fisher-Yates on RandomSource; priority sorting afterwards is stable.
            for (int i = targets.size() - 1; i > 0; i--) {
                Collections.swap(targets, i, level.random.nextInt(i + 1));
            }
            targets.sort(byPriority);
            return;
        }
        targets.sort(byPriority
            .thenComparingDouble(target -> worldPosition.distSqr(target.worldPosition))
            .thenComparingLong(target -> target.worldPosition.asLong()));
    }

    /** First adjacent non-pipe container capability, or null. */
    private IItemHandler adjacentHandler() {
        Level level = getLevel();
        if (level == null) return null;
        for (Direction direction : Direction.values()) {
            BlockPos neighbour = worldPosition.relative(direction);
            if (!level.isLoaded(neighbour)) continue;
            BlockState state = level.getBlockState(neighbour);
            if (state.getBlock() instanceof ItemPipeBlock || state.getBlock() instanceof ItemEndpointBlock) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(neighbour);
            if (be == null) continue;
            IItemHandler handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite())
                .orElse(null);
            if (handler != null) return handler;
        }
        return null;
    }

    private static ItemStack insertAll(IItemHandler handler, ItemStack stack, boolean simulate) {
        ItemStack remaining = stack.copy();
        for (int slot = 0; slot < handler.getSlots() && !remaining.isEmpty(); slot++) {
            remaining = handler.insertItem(slot, remaining.copy(), simulate);
        }
        return remaining;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("filters", filters.serializeNBT());
        tag.putString("filterMode", filterMode.getSerializedName());
        tag.putByte("sendOrder", (byte) sendOrder.ordinal());
        tag.putByte("receiveOrder", (byte) receiveOrder.ordinal());
        tag.putInt("priority", priority);
        tag.putInt("tier", tier);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("filters")) filters.deserializeNBT(tag.getCompound("filters"));
        if (tag.contains("filterMode")) {
            filterMode = "deny".equals(tag.getString("filterMode")) ? FilterMode.DENY : FilterMode.ALLOW;
        }
        int send = tag.getByte("sendOrder");
        sendOrder = send >= 0 && send < SendOrder.values().length
            ? SendOrder.values()[send] : SendOrder.FIRST;
        int receive = tag.getByte("receiveOrder");
        receiveOrder = receive >= 0 && receive < ReceiveOrder.values().length
            ? ReceiveOrder.values()[receive] : ReceiveOrder.ROBIN;
        priority = Math.max(0, Math.min(MAX_PRIORITY, tag.getInt("priority")));
        tier = Math.max(0, Math.min(MAX_TIER, tag.getInt("tier")));
    }
}
