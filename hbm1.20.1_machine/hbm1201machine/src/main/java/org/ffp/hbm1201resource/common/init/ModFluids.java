package org.ffp.hbm1201resource.common.init;

import net.minecraft.world.level.block.Block;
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
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.common.fluid.FluidData;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.ResourceFluidType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers the ported legacy fluid types. Water/lava are intentionally left to vanilla; all other
 * legacy fluids get their own source + flowing Forge fluids.
 *
 * <p>No world fluid block/bucket is registered in this batch — tanks, pipes and
 * {@code IFluidHandler} interop work; placeable fluid blocks come later.
 */
public final class ModFluids {

    public static final DeferredRegister<FluidType> FLUID_TYPES =
        DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, Hbm1201resource.MODID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(ForgeRegistries.FLUIDS, Hbm1201resource.MODID);
    public static final DeferredRegister<Block> FLUID_BLOCKS_REG =
        DeferredRegister.create(ForgeRegistries.BLOCKS, Hbm1201resource.MODID);

    public static final Map<String, RegistryObject<FlowingFluid>> SOURCE = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<FlowingFluid>> FLOWING = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<LiquidBlock>> FLUID_BLOCKS = new LinkedHashMap<>();

    static {
        for (FluidInfo info : FluidData.ALL) {
            if (info.id().equals("water") || info.id().equals("lava")) continue;

            RegistryObject<ResourceFluidType> type = FLUID_TYPES.register(info.id() + "_type",
                () -> new ResourceFluidType(info));
            RegistryObject<LiquidBlock> block = FLUID_BLOCKS_REG.register(info.id() + "_fluid",
                () -> new LiquidBlock(() -> SOURCE.get(info.id()).get(), fluidBlockProps()));
            RegistryObject<FlowingFluid> source = FLUIDS.register(info.id(),
                () -> new ForgeFlowingFluid.Source(props(info.id(), type)));
            RegistryObject<FlowingFluid> flowing = FLUIDS.register(info.id() + "_flowing",
                () -> new ForgeFlowingFluid.Flowing(props(info.id(), type)));
            SOURCE.put(info.id(), source);
            FLOWING.put(info.id(), flowing);
            FLUID_BLOCKS.put(info.id(), block);
        }
    }

    private static ForgeFlowingFluid.Properties props(String id, RegistryObject<ResourceFluidType> type) {
        return new ForgeFlowingFluid.Properties(type,
            () -> SOURCE.get(id).get(),
            () -> FLOWING.get(id).get())
            .block(() -> FLUID_BLOCKS.get(id).get());
    }

    private static BlockBehaviour.Properties fluidBlockProps() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.WATER)
            .replaceable()
            .noCollission()
            .strength(100.0F)
            .noLootTable()
            .liquid()
            .pushReaction(PushReaction.DESTROY);
    }

    private ModFluids() {}

    public static void register(IEventBus bus) {
        FLUID_TYPES.register(bus);
        FLUIDS.register(bus);
        FLUID_BLOCKS_REG.register(bus);
    }
}
