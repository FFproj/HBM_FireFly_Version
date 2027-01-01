package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.FlowControlPumpBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.jetbrains.annotations.Nullable;

/**
 * Menu for the active fluid pump (分析/210). No item slots: throughput, both pressure layers and
 * the two tank levels are synced through vanilla data slots. Buttons cycle throughput presets and
 * the input/output pressure layers (pressure changes are refused while the tank is not empty,
 * because {@link HbmFluidTank#setPressure} clears the tank).
 */
public class FlowControlPumpMenu extends BaseMenu {

    public static final int BUTTON_THROUGHPUT = 0;
    public static final int BUTTON_INPUT_PRESSURE = 1;
    public static final int BUTTON_OUTPUT_PRESSURE = 2;

    private final FlowControlPumpBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle throughput;
    private final MenuDataBuilder.Handle inputPressure;
    private final MenuDataBuilder.Handle outputPressure;
    private final MenuDataBuilder.Handle working;
    private final MenuDataBuilder.Handle powered;
    private final MenuDataBuilder.Handle inputAmount;
    private final MenuDataBuilder.Handle outputAmount;
    private final MenuDataBuilder.Handle inputFluid;
    private final MenuDataBuilder.Handle outputFluid;

    public FlowControlPumpMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, (FlowControlPumpBlockEntity) inventory.player.level()
            .getBlockEntity(buf.readBlockPos()));
    }

    public FlowControlPumpMenu(int containerId, Inventory inventory, FlowControlPumpBlockEntity be) {
        super(ModMenus.FLOW_CONTROL_PUMP.get(), containerId);
        this.be = be;
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.throughput = builder.intValue(be::throughput);
        this.inputPressure = builder.intValue(
            () -> be.inputTank() == null ? 0 : be.inputTank().getPressure());
        this.outputPressure = builder.intValue(() -> be.tank().getPressure());
        this.working = builder.intValue(() -> be.working() ? 1 : 0);
        this.powered = builder.intValue(() -> be.powered() ? 1 : 0);
        this.inputAmount = builder.intValue(
            () -> be.inputTank() == null ? 0 : be.inputTank().getAmount());
        this.outputAmount = builder.intValue(() -> be.tank().getAmount());
        this.inputFluid = builder.intValue(() -> fluidId(be.inputTank()));
        this.outputFluid = builder.intValue(() -> fluidId(be.tank()));
        this.data = builder.build();
        addDataSlots(data);
        addPlayerInventory(inventory);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        switch (id) {
            case BUTTON_THROUGHPUT -> be.cycleThroughput();
            case BUTTON_INPUT_PRESSURE -> be.cycleInputPressure(player);
            case BUTTON_OUTPUT_PRESSURE -> be.cycleOutputPressure(player);
            default -> {
                return false;
            }
        }
        return true;
    }

    public int throughput() { return data.get(throughput.index()); }
    public int inputPressure() { return data.get(inputPressure.index()); }
    public int outputPressure() { return data.get(outputPressure.index()); }
    public boolean working() { return data.get(working.index()) != 0; }
    public boolean powered() { return data.get(powered.index()) != 0; }
    public int inputAmount() { return data.get(inputAmount.index()); }
    public int outputAmount() { return data.get(outputAmount.index()); }
    public int capacity() { return FlowControlPumpBlockEntity.CAPACITY; }

    @Nullable
    public Fluid inputFluid() { return FluidIds.byId(data.get(inputFluid.index())); }

    @Nullable
    public Fluid outputFluid() { return FluidIds.byId(data.get(outputFluid.index())); }

    private static int fluidId(@Nullable HbmFluidTank tank) {
        if (tank == null || tank.getFluid() == null) return -1;
        return FluidIds.id(tank.getFluid());
    }
}
