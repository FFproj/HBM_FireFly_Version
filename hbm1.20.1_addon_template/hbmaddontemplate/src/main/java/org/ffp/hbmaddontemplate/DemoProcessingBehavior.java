package org.ffp.hbmaddontemplate;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineHost;
import net.minecraftforge.fluids.capability.IFluidHandler;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;

import java.util.List;

/**
 * Reference processing machine for the Machine Kit (分析/242 P0 / P2c): one input slot, one output
 * slot and two upgrade slots. Every input item becomes one output item after 100 ticks at 20 FE/t;
 * the shared base handles pause/energy/progress/output-blocking/status/upgrades/persistence.
 */
public final class DemoProcessingBehavior extends ProcessingMachineBehavior
    implements com.fireflytech.core.api.render.MachineRenderStateSource,
    com.fireflytech.core.api.machine.MachineGuiButtonHandler {

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int UPGRADE_A = 2;
    public static final int UPGRADE_B = 3;
    public static final int SLOT_COUNT = 4;

    /** Declarative toggle: push products into adjacent containers. */
    public static final int BUTTON_AUTO_OUTPUT = 0;

    private boolean autoOutput = true;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case INPUT -> true;
                case OUTPUT -> false;
                case UPGRADE_A, UPGRADE_B -> MachineUpgrades.isUpgrade(stack);
                default -> false;
            };
        }
    };

    /** Automation may only insert into the input and extract from the output. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT)
        .extractAllSides(OUTPUT)
        .build();

    /** Reference TankSpec target: a generic 8,000 mB buffer (no recipe uses it). */
    private final HbmFluidTank tank = new HbmFluidTank(8_000, 0);

    @Override
    public IFluidHandler fluidHandler() {
        return FluidHandlers.of(List.of(tank));
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return side == null ? inventory : sided.forSide(side);
    }

    @Override
    protected int baseDuration(MachineHost host) {
        return 100;
    }

    @Override
    protected double energyPerTick(MachineHost host) {
        return 20.0D;
    }

    @Override
    protected MachineUpgrades.Levels upgrades(MachineHost host) {
        return MachineUpgrades.scan(inventory, UPGRADE_A, UPGRADE_B);
    }

    @Override
    protected boolean canProcess(MachineHost host) {
        return !inventory.getStackInSlot(INPUT).isEmpty();
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        ItemStack input = inventory.getStackInSlot(INPUT);
        if (input.isEmpty()) return false;
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) return true;
        return ItemStack.isSameItemSameTags(output, input)
            && output.getCount() < Math.min(output.getMaxStackSize(), inventory.getSlotLimit(OUTPUT));
    }

    @Override
    public void serverTick(MachineHost host) {
        super.serverTick(host);
        // Reference use of the shared auto-output helper: every 10 ticks push the product into
        // an adjacent container while the declarative toggle is on. The smoke has no neighbour,
        // so the output slot keeps it.
        if (autoOutput && host.getLevel() instanceof net.minecraft.server.level.ServerLevel server
            && server.getGameTime() % 10 == 0) {
            com.fireflytech.core.common.machine.MachineAutoOutput.items(
                server, host.getBlockPos(), inventory, OUTPUT);
        }
    }

    @Override
    protected void finishProcess(MachineHost host) {
        ItemStack extracted = inventory.extractItem(INPUT, 1, false);
        if (extracted.isEmpty()) return;
        // setStackInSlot bypasses isItemValid, which deliberately rejects automation inserts on
        // the output slot; the product has to land there regardless.
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            inventory.setStackInSlot(OUTPUT, extracted);
        } else if (ItemStack.isSameItemSameTags(output, extracted)) {
            ItemStack grown = output.copy();
            grown.grow(extracted.getCount());
            inventory.setStackInSlot(OUTPUT, grown);
        } else {
            inventory.insertItem(INPUT, extracted, false);
        }
    }

    @Override
    public boolean onUse(MachineHost host, Player player, InteractionHand hand, Direction side) {
        // Normal right-click must fall through to the declarative GUI; only sneak shows the text
        // status (the old GUI-less demo behaviour).
        if (!player.isShiftKeyDown()) return false;
        MachineStatusLine line = statusLine(host);
        player.displayClientMessage(Component.literal("Demo processor — " + line.text().getString()
            + " (" + progress() + "/" + (duration() > 0 ? duration() : baseDuration(host)) + ")"), false);
        return true;
    }

    // --- P3 declarative GUI button: auto-output toggle ---------------------------------------

    @Override
    public boolean onGuiButton(MachineHost host, int buttonId) {
        if (buttonId != BUTTON_AUTO_OUTPUT) return false;
        autoOutput = !autoOutput;
        return true;
    }

    @Override
    public int guiButtonState(MachineHost host, int buttonId) {
        return buttonId == BUTTON_AUTO_OUTPUT && autoOutput ? 1 : 0;
    }

    // --- P4 render state: the Rotor group spins only while the machine is working ------------

    @Override
    public boolean renderWorking() {
        return status() == com.fireflytech.core.api.machine.MachineStatus.WORKING;
    }

    @Override
    public int renderProgress() {
        return progress();
    }

    @Override
    public int renderDuration() {
        return 100;
    }

    @Override
    public int renderSpeed() {
        return renderWorking() ? 1 : 0;
    }

    @Override
    public void save(CompoundTag tag, MachineHost host) {
        super.save(tag, host);
        tag.put("inventory", inventory.serializeNBT());
        tag.putBoolean("autoOutput", autoOutput);
        tank.writeTo(tag, "tank");
    }

    @Override
    public void load(CompoundTag tag, MachineHost host) {
        super.load(tag, host);
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        // Old saves have no flag: keep the previous always-on behaviour.
        if (tag.contains("autoOutput")) autoOutput = tag.getBoolean("autoOutput");
        tank.readFrom(tag, "tank");
    }
}
