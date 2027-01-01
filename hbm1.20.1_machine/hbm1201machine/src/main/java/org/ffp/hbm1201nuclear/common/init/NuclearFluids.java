package org.ffp.hbm1201nuclear.common.init;

import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;
import org.ffp.hbm1201nuclear.common.fluid.CoriumFluidType;
import org.ffp.hbm1201nuclear.common.fluid.CoriumLiquidBlock;

/** Nuclear fluids; currently only the old corium. */
public final class NuclearFluids {

    public static final DeferredRegister<FluidType> FLUID_TYPES =
        DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, Hbm1201nuclear.MODID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(ForgeRegistries.FLUIDS, Hbm1201nuclear.MODID);
    public static final DeferredRegister<net.minecraft.world.level.block.Block> FLUID_BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, Hbm1201nuclear.MODID);

    public static final RegistryObject<FluidType> CORIUM_TYPE =
        FLUID_TYPES.register("corium_type", CoriumFluidType::new);
    public static final RegistryObject<FlowingFluid> CORIUM =
        FLUIDS.register("corium", () -> new ForgeFlowingFluid.Source(props()));
    public static final RegistryObject<FlowingFluid> CORIUM_FLOWING =
        FLUIDS.register("corium_flowing", () -> new ForgeFlowingFluid.Flowing(props()));
    public static final RegistryObject<LiquidBlock> CORIUM_BLOCK = FLUID_BLOCKS.register(
        "corium", () -> new CoriumLiquidBlock(() -> CORIUM.get(), fluidBlockProps()));

    private NuclearFluids() {}

    private static ForgeFlowingFluid.Properties props() {
        return new ForgeFlowingFluid.Properties(CORIUM_TYPE,
            () -> CORIUM.get(), () -> CORIUM_FLOWING.get())
            .block(() -> CORIUM_BLOCK.get());
    }

    private static BlockBehaviour.Properties fluidBlockProps() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.FIRE)
            .replaceable()
            .noCollission()
            .strength(100.0F)
            .noLootTable()
            .liquid()
            .randomTicks()
            .pushReaction(PushReaction.DESTROY);
    }

    public static void register(IEventBus bus) {
        FLUID_TYPES.register(bus);
        FLUIDS.register(bus);
        FLUID_BLOCKS.register(bus);
    }
}
