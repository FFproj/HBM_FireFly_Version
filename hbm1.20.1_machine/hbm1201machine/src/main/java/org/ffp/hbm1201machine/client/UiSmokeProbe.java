package org.ffp.hbm1201machine.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.client.screen.BatteryScreen;
import org.ffp.hbm1201machine.client.screen.BlastFurnaceScreen;
import org.ffp.hbm1201machine.client.screen.CrystallizerScreen;
import org.ffp.hbm1201machine.client.screen.RefineryScreen;
import org.ffp.hbm1201machine.client.screen.RockMillScreen;
import org.ffp.hbm1201machine.client.screen.SupercomputerScreen;
import org.ffp.hbm1201machine.client.screen.FlowControlPumpScreen;
import org.ffp.hbm1201machine.client.screen.FluidPortScreen;
import org.ffp.hbm1201machine.client.screen.FurnaceIronScreen;
import org.ffp.hbm1201machine.client.screen.MachineFaceConfigScreen;
import org.ffp.hbm1201machine.client.screen.ReactorControlScreen;
import org.ffp.hbm1201machine.common.blockentity.FlowControlPumpBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.BatteryMenu;
import org.ffp.hbm1201machine.common.menu.BlastFurnaceMenu;
import org.ffp.hbm1201machine.common.menu.CrystallizerMenu;
import org.ffp.hbm1201machine.common.menu.RefineryMenu;
import org.ffp.hbm1201machine.common.menu.RockMillMenu;
import org.ffp.hbm1201machine.common.menu.SupercomputerMenu;
import org.ffp.hbm1201machine.common.menu.FlowControlPumpMenu;
import org.ffp.hbm1201machine.common.menu.FluidPortMenu;
import org.ffp.hbm1201machine.common.menu.FurnaceIronMenu;
import org.ffp.hbm1201machine.common.menu.MachineFaceConfigMenu;
import org.ffp.hbm1201machine.common.menu.ReactorControlMenu;

import java.io.File;
import java.util.List;
import java.util.function.Supplier;

/**
 * Dev-only client UI smoke (U3): enabled only when a {@code ui-smoke.flag} file exists in the
 * run directory. Opens a representative set of screens against real client block entities in a
 * quick-play world, renders each for a few ticks, grabs a screenshot, and logs
 * {@code [hbm-ui-smoke] done count=N} so {@code smoke_ui_client.sh} can assert no screen crashed.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class UiSmokeProbe {

    private static final BlockPos BATTERY_POS = new BlockPos(2, -60, 4);
    private static final BlockPos CONTROLLER_POS = new BlockPos(6, -60, 4);
    private static final BlockPos TANK_POS = new BlockPos(10, -60, 4);
    private static final BlockPos FURNACE_POS = new BlockPos(14, -60, 4);
    private static final BlockPos FLOW_PUMP_POS = new BlockPos(18, -60, 4);
    private static final BlockPos BLAST_FURNACE_POS = new BlockPos(22, -60, 4);
    private static final BlockPos CRYSTALLIZER_POS = new BlockPos(30, -60, 4);
    private static final BlockPos REFINERY_POS = new BlockPos(40, -60, 4);
    private static final BlockPos SUPERCOMPUTER_POS = new BlockPos(60, -60, 4);
    private static final BlockPos ROCKMILL_POS = new BlockPos(72, -60, 4);

    private static boolean active;
    private static boolean initialized;
    private static int waitTicks;
    private static int index;
    private static int holdTicks;
    private static String currentName = "";
    private static boolean screenshotTaken;

    private UiSmokeProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!initialized) {
            initialized = true;
            active = !FMLEnvironment.production && new File("ui-smoke.flag").isFile();
        }
        if (!active) return;
        if (mc.player == null || mc.level == null) return;

        if (mc.screen != null) {
            holdTicks++;
            if (holdTicks == 15 && !screenshotTaken) {
                screenshotTaken = true;
                try {
                    Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), message -> { });
                } catch (Throwable t) {
                    Hbm1201machine.LOGGER.warn("[hbm-ui-smoke] screenshot {} failed: {}",
                        currentName, t.toString());
                }
            }
            if (holdTicks >= 30) {
                Hbm1201machine.LOGGER.info("[hbm-ui-smoke] closed {}", currentName);
                mc.setScreen(null);
                waitTicks = 0;
            }
            return;
        }

        if (waitTicks++ < (index == 0 ? 120 : 12)) return;

        List<Object[]> steps = buildSteps(mc);
        if (index >= steps.size()) {
            Hbm1201machine.LOGGER.info("[hbm-ui-smoke] done count={}", steps.size());
            active = false;
            return;
        }
        Object[] step = steps.get(index++);
        String name = (String) step[0];
        @SuppressWarnings("unchecked")
        Supplier<Screen> factory = (Supplier<Screen>) step[1];
        try {
            Screen screen = factory.get();
            if (screen == null) {
                Hbm1201machine.LOGGER.error("[hbm-ui-smoke] FAIL {} returned null screen", name);
                active = false;
                return;
            }
            currentName = name;
            holdTicks = 0;
            screenshotTaken = false;
            mc.setScreen(screen);
            Hbm1201machine.LOGGER.info("[hbm-ui-smoke] opened {}", name);
        } catch (Throwable t) {
            Hbm1201machine.LOGGER.error("[hbm-ui-smoke] FAIL opening {}: {}", name, t.toString());
            t.printStackTrace();
            active = false;
        }
    }

    private static List<Object[]> buildSteps(Minecraft mc) {
        Inventory inv = mc.player.getInventory();
        return List.of(
            new Object[]{"BatteryScreen", (Supplier<Screen>) () -> {
                MachineBlockEntity be = machine(mc, BATTERY_POS);
                return new BatteryScreen(new BatteryMenu(0, inv, be), inv,
                    Component.translatable("block.hbm1201machine.machine_battery"));
            }},
            new Object[]{"ReactorControlScreen", (Supplier<Screen>) () -> {
                MachineBlockEntity be = machine(mc, CONTROLLER_POS);
                return new ReactorControlScreen(new ReactorControlMenu(0, inv, be), inv,
                    Component.translatable("block.hbm1201machine.machine_controller"));
            }},
            new Object[]{"FluidPortScreen", (Supplier<Screen>) () -> {
                MachineBlockEntity be = machine(mc, TANK_POS);
                return new FluidPortScreen(new FluidPortMenu(0, inv, be), inv,
                    Component.translatable("block.hbm1201machine.machine_fluidtank"));
            }},
            new Object[]{"MachineFaceConfigScreen", (Supplier<Screen>) () -> {
                MachineBlockEntity be = machine(mc, FURNACE_POS);
                return new MachineFaceConfigScreen(
                    new MachineFaceConfigMenu(0, inv, be, null, -1), inv,
                    Component.translatable("block.hbm1201machine.furnace_iron"));
            }},
            new Object[]{"FurnaceIronScreen", (Supplier<Screen>) () -> {
                MachineBlockEntity be = machine(mc, FURNACE_POS);
                return new FurnaceIronScreen(new FurnaceIronMenu(0, inv, be), inv,
                    Component.translatable("block.hbm1201machine.furnace_iron"));
            }},
            new Object[]{"FlowControlPumpScreen", (Supplier<Screen>) () -> {
                BlockEntity be = mc.level.getBlockEntity(FLOW_PUMP_POS);
                if (!(be instanceof FlowControlPumpBlockEntity pump)) {
                    throw new IllegalStateException("missing flow pump at " + FLOW_PUMP_POS);
                }
                return new FlowControlPumpScreen(new FlowControlPumpMenu(0, inv, pump), inv,
                    Component.translatable("block.hbm1201machine.flow_control_pump"));
            }},
            new Object[]{"BlastFurnaceScreen", (Supplier<Screen>) () -> {
                MachineBlockEntity be = machine(mc, BLAST_FURNACE_POS);
                return new BlastFurnaceScreen(new BlastFurnaceMenu(0, inv, be), inv,
                    Component.translatable("block.hbm1201machine.machine_blast_furnace"));
            }},
            new Object[]{"CrystallizerScreen", (Supplier<Screen>) () -> {
                MachineBlockEntity be = machine(mc, CRYSTALLIZER_POS);
                return new CrystallizerScreen(new CrystallizerMenu(0, inv, be), inv,
                    Component.translatable("block.hbm1201machine.machine_crystallizer"));
            }},
            new Object[]{"RefineryScreen", (Supplier<Screen>) () -> {
                MachineBlockEntity be = machine(mc, REFINERY_POS);
                return new RefineryScreen(new RefineryMenu(0, inv, be), inv,
                    Component.translatable("block.hbm1201machine.machine_refinery"));
            }},
            new Object[]{"SupercomputerScreen", (Supplier<Screen>) () -> {
                MachineBlockEntity be = machine(mc, SUPERCOMPUTER_POS);
                return new SupercomputerScreen(new SupercomputerMenu(0, inv, be), inv,
                    Component.translatable("block.hbm1201machine.machine_supercomputer"));
            }},
            new Object[]{"RockMillScreen", (Supplier<Screen>) () -> {
                MachineBlockEntity be = machine(mc, ROCKMILL_POS);
                return new RockMillScreen(new RockMillMenu(0, inv, be), inv,
                    Component.translatable("block.hbm1201machine.machine_rockmill"));
            }},
            new Object[]{"CreativeScreen", (Supplier<Screen>) () ->
                new CreativeModeInventoryScreen(mc.player,
                    mc.player.connection.enabledFeatures(),
                    mc.options.operatorItemsTab().get())}
        );
    }

    private static MachineBlockEntity machine(Minecraft mc, BlockPos pos) {
        BlockEntity be = mc.level.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)) {
            throw new IllegalStateException("missing machine block entity at " + pos);
        }
        return machine;
    }
}
