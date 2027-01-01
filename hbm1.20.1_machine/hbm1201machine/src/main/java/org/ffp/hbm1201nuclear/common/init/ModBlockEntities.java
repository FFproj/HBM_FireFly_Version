package org.ffp.hbm1201nuclear.common.init;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;
import org.ffp.hbm1201nuclear.common.blockentity.BombMultiBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.ComponentNukeBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.CrashedBombBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.DeconBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.FireworksBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.FloodlightBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.PistonInserterBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.RefuelerBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.CargoElevatorBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.LandmineBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.NukeBoyBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.NukeCustomBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.NukeFstbmbBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.NukePrototypeBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.NukeN2BlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.NukeTsarBlockEntity;
import org.ffp.hbm1201nuclear.common.blockentity.VolcanoCoreBlockEntity;

/** Block entity registry for the nuclear module. Populated as reactors are added. */
public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Hbm1201nuclear.MODID);

    /** Old {@code TileEntityNukeGadget}. */
    public static final RegistryObject<BlockEntityType<ComponentNukeBlockEntity>> NUKE_GADGET =
        BLOCK_ENTITY_TYPES.register("nuke_gadget",
            () -> BlockEntityType.Builder.of(ComponentNukeBlockEntity::new,
                ModBlocks.NUKE_GADGET.get()).build(null));

    /** Old {@code TileEntityNukeMan}. */
    public static final RegistryObject<BlockEntityType<ComponentNukeBlockEntity>> NUKE_MAN =
        BLOCK_ENTITY_TYPES.register("nuke_man",
            () -> BlockEntityType.Builder.of(ComponentNukeBlockEntity::new,
                ModBlocks.NUKE_MAN.get()).build(null));

    /** Old {@code TileEntityNukeMike}. */
    public static final RegistryObject<BlockEntityType<ComponentNukeBlockEntity>> NUKE_MIKE =
        BLOCK_ENTITY_TYPES.register("nuke_mike",
            () -> BlockEntityType.Builder.of(ComponentNukeBlockEntity::new,
                ModBlocks.NUKE_MIKE.get()).build(null));

    /** Old {@code TileEntityNukeFleija}. */
    public static final RegistryObject<BlockEntityType<ComponentNukeBlockEntity>> NUKE_FLEIJA =
        BLOCK_ENTITY_TYPES.register("nuke_fleija",
            () -> BlockEntityType.Builder.of(ComponentNukeBlockEntity::new,
                ModBlocks.NUKE_FLEIJA.get()).build(null));

    /** Old {@code TileEntityNukeSolinium}. */
    public static final RegistryObject<BlockEntityType<ComponentNukeBlockEntity>> NUKE_SOLINIUM =
        BLOCK_ENTITY_TYPES.register("nuke_solinium",
            () -> BlockEntityType.Builder.of(ComponentNukeBlockEntity::new,
                ModBlocks.NUKE_SOLINIUM.get()).build(null));

    /** Old {@code TileEntityNukeBoy}. */
    public static final RegistryObject<BlockEntityType<NukeBoyBlockEntity>> NUKE_BOY =
        BLOCK_ENTITY_TYPES.register("nuke_boy",
            () -> BlockEntityType.Builder.of(NukeBoyBlockEntity::new, ModBlocks.NUKE_BOY.get())
                .build(null));

    /** Old {@code TileEntityNukeTsar}. */
    public static final RegistryObject<BlockEntityType<NukeTsarBlockEntity>> NUKE_TSAR =
        BLOCK_ENTITY_TYPES.register("nuke_tsar",
            () -> BlockEntityType.Builder.of(NukeTsarBlockEntity::new, ModBlocks.NUKE_TSAR.get())
                .build(null));

    /** Old {@code TileEntityNukeBalefire}. */
    public static final RegistryObject<BlockEntityType<NukeFstbmbBlockEntity>> NUKE_FSTBMB =
        BLOCK_ENTITY_TYPES.register("nuke_fstbmb",
            () -> BlockEntityType.Builder.of(NukeFstbmbBlockEntity::new,
                ModBlocks.NUKE_FSTBMB.get()).build(null));

    /** Old {@code TileEntityNukeN2}. */
    public static final RegistryObject<BlockEntityType<NukeN2BlockEntity>> NUKE_N2 =
        BLOCK_ENTITY_TYPES.register("nuke_n2",
            () -> BlockEntityType.Builder.of(NukeN2BlockEntity::new, ModBlocks.NUKE_N2.get())
                .build(null));

    /** Old {@code TileEntityNukeCustom}. */
    public static final RegistryObject<BlockEntityType<NukeCustomBlockEntity>> NUKE_CUSTOM =
        BLOCK_ENTITY_TYPES.register("nuke_custom",
            () -> BlockEntityType.Builder.of(NukeCustomBlockEntity::new,
                ModBlocks.NUKE_CUSTOM.get()).build(null));

    /** Old {@code TileEntityBombMulti}: four TNT charges + two modifier slots. */
    public static final RegistryObject<BlockEntityType<BombMultiBlockEntity>> BOMB_MULTI =
        BLOCK_ENTITY_TYPES.register("bomb_multi",
            () -> BlockEntityType.Builder.of(BombMultiBlockEntity::new,
                ModBlocks.BOMB_MULTI.get()).build(null));

    /** Old {@code TileEntityNukePrototype}: fourteen fixed-order components. */
    public static final RegistryObject<BlockEntityType<NukePrototypeBlockEntity>> NUKE_PROTOTYPE =
        BLOCK_ENTITY_TYPES.register("nuke_prototype",
            () -> BlockEntityType.Builder.of(NukePrototypeBlockEntity::new,
                ModBlocks.NUKE_PROTOTYPE.get()).build(null));

    /** Old {@code TileEntityCrashedBomb}: shared by the four dud warheads. */
    public static final RegistryObject<BlockEntityType<CrashedBombBlockEntity>> CRASHED_BOMB =
        BLOCK_ENTITY_TYPES.register("crashed_bomb",
            () -> BlockEntityType.Builder.of(CrashedBombBlockEntity::new,
                ModBlocks.CRASHED_BALEFIRE.get(), ModBlocks.CRASHED_BOMB_CONVENTIONAL.get(),
                ModBlocks.CRASHED_BOMB_NUKE.get(), ModBlocks.CRASHED_BOMB_SALTED.get())
                .build(null));

    /** Old {@code TileEntityVolcanoCore}: shared by the five core variants. */
    public static final RegistryObject<BlockEntityType<VolcanoCoreBlockEntity>> VOLCANO_CORE =
        BLOCK_ENTITY_TYPES.register("volcano_core",
            () -> BlockEntityType.Builder.of(VolcanoCoreBlockEntity::new,
                ModBlocks.VOLCANO_CORE.get(), ModBlocks.VOLCANO_CORE_EXTINGUISHING.get(),
                ModBlocks.VOLCANO_CORE_GROWING.get(),
                ModBlocks.VOLCANO_CORE_GROWING_EXTINGUISHING.get(),
                ModBlocks.VOLCANO_CORE_SMOLDERING.get()).build(null));

    /** Old {@code TileEntityFireworks}: the launch pad's charges, colour and message. */
    public static final RegistryObject<BlockEntityType<FireworksBlockEntity>> FIREWORKS =
        BLOCK_ENTITY_TYPES.register("fireworks",
            () -> BlockEntityType.Builder.of(FireworksBlockEntity::new,
                ModBlocks.FIREWORKS.get()).build(null));

    /** Old {@code TileEntityLandmine}: shared by all five mines. */
    public static final RegistryObject<BlockEntityType<LandmineBlockEntity>> LANDMINE =
        BLOCK_ENTITY_TYPES.register("landmine",
            () -> BlockEntityType.Builder.of(LandmineBlockEntity::new,
                ModBlocks.MINE_AP.get(), ModBlocks.MINE_HE.get(), ModBlocks.MINE_SHRAP.get(),
                ModBlocks.MINE_FAT.get(), ModBlocks.MINE_NAVAL.get()).build(null));

    /** Old {@code TileEntityDecon}: the player decontaminator. */
    public static final RegistryObject<BlockEntityType<DeconBlockEntity>> DECON =
        BLOCK_ENTITY_TYPES.register("decon",
            () -> BlockEntityType.Builder.of(DeconBlockEntity::new,
                ModBlocks.DECON.get()).build(null));

    /** Old {@code TileEntityFloodlight}: the powered beam light. */
    public static final RegistryObject<BlockEntityType<FloodlightBlockEntity>> FLOODLIGHT =
        BLOCK_ENTITY_TYPES.register("floodlight",
            () -> BlockEntityType.Builder.of(FloodlightBlockEntity::new,
                ModBlocks.FLOODLIGHT.get()).build(null));

    /** Old {@code TileEntityPistonInserter}: one stored item, redstone-triggered insert. */
    public static final RegistryObject<BlockEntityType<PistonInserterBlockEntity>> PISTON_INSERTER =
        BLOCK_ENTITY_TYPES.register("piston_inserter",
            () -> BlockEntityType.Builder.of(PistonInserterBlockEntity::new,
                ModBlocks.PISTON_INSERTER.get()).build(null));

    /** Old {@code TileEntityRefueler}: jetpack filling pedestal. */
    public static final RegistryObject<BlockEntityType<RefuelerBlockEntity>> REFUELER =
        BLOCK_ENTITY_TYPES.register("refueler",
            () -> BlockEntityType.Builder.of(RefuelerBlockEntity::new,
                ModBlocks.REFUELER.get()).build(null));

    /** Old {@code TileEntityCargoElevator}: toggleable lift platform. */
    public static final RegistryObject<BlockEntityType<CargoElevatorBlockEntity>> CARGO_ELEVATOR =
        BLOCK_ENTITY_TYPES.register("cargo_elevator",
            () -> BlockEntityType.Builder.of(CargoElevatorBlockEntity::new,
                ModBlocks.CARGO_ELEVATOR.get()).build(null));

    private ModBlockEntities() {}

    public static void register(IEventBus bus) {
        BLOCK_ENTITY_TYPES.register(bus);
    }
}
