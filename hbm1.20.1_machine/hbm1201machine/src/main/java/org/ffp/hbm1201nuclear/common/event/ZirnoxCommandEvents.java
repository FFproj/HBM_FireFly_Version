package org.ffp.hbm1201nuclear.common.event;

import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.SlicedMachinePartBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePorts;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201nuclear.common.machine.ZirnoxBehavior;

/**
 * {@code /hbm zirnox debug selftest} — headless check of the Z3 reactor GUI/container/redstone/
 * meltdown contract at a fixed high position. RCON/console friendly; the machine is destroyed by
 * the meltdown step, so nothing is left behind.
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ZirnoxCommandEvents {

    /** Air above any normal terrain, away from the smoke's own reactor at (32,200,32). */
    private static final BlockPos CENTER = new BlockPos(48, 200, 48);

    private ZirnoxCommandEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("zirnox")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("debug")
                    .then(Commands.literal("selftest").executes(ZirnoxCommandEvents::selftest)))));
    }

    private static int selftest(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        int fails = 0;

        level.setBlockAndUpdate(CENTER,
            ModBlocks.MACHINES.get(ZirnoxBehavior.MACHINE).get().defaultBlockState());
        if (!(level.getBlockEntity(CENTER) instanceof MachineBlockEntity be)
            || !(be.behavior() instanceof ZirnoxBehavior zirnox)) {
            source.sendFailure(Component.literal("[zirnox] FAIL block entity/behaviour missing"));
            return 1;
        }

        // 1. GUI: menu type registered, the block opens it and the machine exposes 28 slots.
        if (!be.hasMenu() || !ModMenus.ZIRNOX.isPresent()
            || zirnox.inventory().getSlots() != ZirnoxBehavior.SLOT_COUNT) {
            source.sendFailure(Component.literal(
                "[zirnox] FAIL menu hasMenu=" + be.hasMenu()
                    + " registered=" + ModMenus.ZIRNOX.isPresent()
                    + " slots=" + zirnox.inventory().getSlots()));
            fails++;
        }

        // 2. Redstone: a signal on a shell cell forces the reactor on, losing it turns it off.
        // The power source sits outside the 5x5 shell (x+3 touches the x+2 body cell), like a
        // player would place it; replacing a shell cell would dismantle the machine.
        BlockPos redstonePos = CENTER.east(3);
        level.setBlockAndUpdate(redstonePos, Blocks.REDSTONE_BLOCK.defaultBlockState());
        zirnox.serverTick(be);
        boolean onByRedstone = zirnox.isOn();
        level.removeBlock(redstonePos, false);
        zirnox.serverTick(be);
        boolean offAfterRedstone = !zirnox.isOn() && !zirnox.redstonePowered();
        if (!onByRedstone || !offAfterRedstone) {
            source.sendFailure(Component.literal("[zirnox] FAIL redstone on=" + onByRedstone
                + " offAfter=" + offAfterRedstone));
            fails++;
        }

        // 3. Fluid containers: a water bucket fills the tank and returns an empty bucket.
        zirnox.waterTank().setAmount(0);
        zirnox.inventory().insertItem(ZirnoxBehavior.WATER_IN,
            new ItemStack(Items.WATER_BUCKET), false);
        zirnox.serverTick(be);
        boolean tankFilled = zirnox.waterTank().getAmount() == 1_000;
        boolean bucketReturned = zirnox.inventory()
            .getStackInSlot(ZirnoxBehavior.WATER_OUT).is(Items.BUCKET);
        if (!tankFilled || !bucketReturned) {
            source.sendFailure(Component.literal("[zirnox] FAIL water="
                + zirnox.waterTank().getAmount() + " bucket=" + bucketReturned));
            fails++;
        }

        // 4. Ports: only the old declared cells carry fluid; the rest of the shell is decoration.
        boolean portsDeclared = MachinePorts.of(ZirnoxBehavior.MACHINE) != null
            && MachinePorts.of(ZirnoxBehavior.MACHINE).size() == 5;
        BlockPos portPos = null;
        boolean decorHasCapability = false;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -1; dy <= 5; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    BlockPos probe = CENTER.offset(dx, dy, dz);
                    if (!(level.getBlockEntity(probe) instanceof SlicedMachinePartBlockEntity part)
                        || part.getOffset() == null) {
                        continue;
                    }
                    if (part.isPort()) {
                        if (portPos == null) portPos = probe;
                    } else if (!decorHasCapability) {
                        decorHasCapability = level.getBlockEntity(probe)
                            .getCapability(ForgeCapabilities.FLUID_HANDLER, null).isPresent();
                    }
                }
            }
        }
        if (!portsDeclared || portPos == null || decorHasCapability) {
            source.sendFailure(Component.literal("[zirnox] FAIL ports declared=" + portsDeclared
                + " portPos=" + portPos + " decorCap=" + decorHasCapability));
            fails++;
        }

        // 5. Port I/O: CO2 and water go in, steam cannot be inserted but drains back out.
        int co2In = 0;
        int waterIn = 0;
        int steamIn = 0;
        int steamOut = 0;
        if (portPos != null) {
            var opt = level.getBlockEntity(portPos)
                .getCapability(ForgeCapabilities.FLUID_HANDLER, null);
            IFluidHandler handler = opt.resolve().orElse(null);
            if (handler != null) {
                co2In = handler.fill(new FluidStack(zirnox.co2Tank().getFluid(), 500),
                    IFluidHandler.FluidAction.EXECUTE);
                waterIn = handler.fill(new FluidStack(Fluids.WATER, 500),
                    IFluidHandler.FluidAction.EXECUTE);
                steamIn = handler.fill(new FluidStack(zirnox.steamTank().getFluid(), 500),
                    IFluidHandler.FluidAction.EXECUTE);
                zirnox.steamTank().setFluid(zirnox.steamTank().getFluid());
                zirnox.steamTank().setAmount(500);
                steamOut = handler.drain(500, IFluidHandler.FluidAction.EXECUTE).getAmount();
            }
        }
        if (co2In != 500 || waterIn != 500 || steamIn != 0 || steamOut != 500) {
            source.sendFailure(Component.literal("[zirnox] FAIL port io co2=" + co2In
                + " water=" + waterIn + " steamIn=" + steamIn + " steamOut=" + steamOut));
            fails++;
        }

        // 6. Meltdown: removes the master, the linked shell parts and drops debris.
        // Placement auto-places the sliced shell parts (ManualSliceManifests), so this also checks
        // that the 5x5 body is not just a visual model. North, not east: step 2 briefly put the
        // redstone block in the east cell.
        BlockPos partPos = CENTER.north();
        boolean partLinked =
            level.getBlockEntity(partPos) instanceof SlicedMachinePartBlockEntity part
                && CENTER.equals(part.getMasterPos());
        // Old meltdown does not destroy the foundation: the blast-resistant wreck is placed
        // before the y+3 explosion and shields the block underneath.
        level.setBlockAndUpdate(CENTER.below(), Blocks.DIRT.defaultBlockState());
        zirnox.meltdown(be);
        boolean foundationAlive = level.getBlockState(CENTER.below()).is(Blocks.DIRT);
        boolean wreckPlaced = level.getBlockState(CENTER).is(
            ModBlocks.MACHINES.get("machine_zirnox_destroyed").get())
            && level.getBlockEntity(CENTER) instanceof MachineBlockEntity wreck
            && wreck.behavior()
                instanceof org.ffp.hbm1201nuclear.common.machine.ZirnoxDestroyedBehavior;
        boolean shellReplaced = level.getBlockState(partPos).getBlock()
            == org.ffp.hbm1201machine.common.init.ModBlocks.SLICED_PARTS
                .get("machine_zirnox_destroyed").get();
        java.util.List<org.ffp.hbm1201nuclear.common.entity.EntityZirnoxDebris> pieces =
            level.getEntitiesOfClass(org.ffp.hbm1201nuclear.common.entity.EntityZirnoxDebris.class,
                new AABB(CENTER).inflate(8.0D));
        int debris = pieces.size();
        boolean allTypes = true;
        for (org.ffp.hbm1201nuclear.common.entity.EntityZirnoxDebris.DebrisType type
            : org.ffp.hbm1201nuclear.common.entity.EntityZirnoxDebris.DebrisType.values()) {
            boolean found = false;
            for (var piece : pieces) {
                if (piece.getDebrisType() == type) {
                    found = true;
                    break;
                }
            }
            if (!found) allTypes = false;
        }
        if (!partLinked || !wreckPlaced || !shellReplaced || !foundationAlive
            || debris < 60 || !allTypes) {
            source.sendFailure(Component.literal("[zirnox] FAIL shellLinked=" + partLinked
                + " wreck=" + wreckPlaced + " wreckShell=" + shellReplaced
                + " foundation=" + foundationAlive
                + " debris=" + debris + " allTypes=" + allTypes));
            fails++;
        }

        if (fails == 0) {
            source.sendSuccess(() -> Component.literal(
                "[zirnox] PASS checks=6 debris=" + debris), false);
        } else {
            source.sendFailure(Component.literal("[zirnox] FAIL fails=" + fails));
        }
        return fails;
    }
}
