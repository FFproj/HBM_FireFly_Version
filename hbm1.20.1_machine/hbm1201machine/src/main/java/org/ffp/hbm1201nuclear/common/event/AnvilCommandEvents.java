package org.ffp.hbm1201nuclear.common.event;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.recipe.AnvilConstructionCrafting;
import org.ffp.hbm1201machine.common.recipe.AnvilConstructionRecipe;
import org.ffp.hbm1201machine.common.recipe.AnvilSmithingRecipe;
import org.ffp.hbm1201nuclear.common.block.AnvilBlock;
import org.ffp.hbm1201nuclear.common.menu.AnvilMenu;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

/** {@code /hbm anvil selftest <pos>} — rename smithing recipe and anvil block check. */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AnvilCommandEvents {

    private AnvilCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("anvil")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("selftest")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(AnvilCommandEvents::selftest)))));
    }

    private static int selftest(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        if (!(level.getBlockState(pos).getBlock() instanceof AnvilBlock anvil)) {
            source.sendFailure(Component.literal("[anvil] FAIL no anvil at " + pos));
            return 0;
        }

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        CompoundTag display = new CompoundTag();
        display.putString("Name", "Test");
        CompoundTag tagNbt = new CompoundTag();
        tagNbt.put("display", display);
        tag.setTag(tagNbt);

        ItemStack renamed = AnvilMenu.rename(sword, tag);
        boolean named = !renamed.isEmpty()
            && renamed.getHoverName().getString().equals("§rTest");
        boolean plainRejected = AnvilMenu.rename(sword, new ItemStack(Items.NAME_TAG)).isEmpty();

        List<AnvilSmithingRecipe> smithing = level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.ANVIL_SMITHING.get());
        AnvilSmithingRecipe plateRecipe = null;
        AnvilSmithingRecipe gunmetalRecipe = null;
        AnvilSmithingRecipe moldRecipe = null;
        AnvilSmithingRecipe hotRecipe = null;
        AnvilSmithingRecipe decoRecipe = null;
        for (AnvilSmithingRecipe recipe : smithing) {
            String out = recipe.result().getDescriptionId();
            if (out.endsWith(".plate_iron") && recipe.inputs().size() == 1) plateRecipe = recipe;
            if (out.endsWith(".ingot_gunmetal") && recipe.inputs().size() == 2) {
                gunmetalRecipe = recipe;
            }
            if (out.endsWith(".mold_plate") && recipe.inputs().size() == 2) moldRecipe = recipe;
            if (out.endsWith(".ingot_meteorite_forged") && recipe.inputs().size() == 2) {
                hotRecipe = recipe;
            }
            if (out.endsWith(".deco_beryllium") && recipe.inputs().size() == 1) decoRecipe = recipe;
        }

        List<AnvilConstructionRecipe> construction = level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.ANVIL_CONSTRUCTION.get());
        AnvilConstructionRecipe furnaceRecipe = null;
        for (AnvilConstructionRecipe recipe : construction) {
            if (recipe.getResultItem(level.registryAccess()).getDescriptionId()
                .endsWith(".machine_blast_furnace")) {
                furnaceRecipe = recipe;
                break;
            }
        }
        boolean constructionOk = construction.size() >= 6 && furnaceRecipe != null
            && furnaceRecipe.isTierValid(1) && !furnaceRecipe.isTierValid(0)
            && furnaceRecipe.inputs().size() >= 3;

        boolean constructionCraftOk = false;
        if (furnaceRecipe != null) {
            GameProfile profile = new GameProfile(UUID.randomUUID(), "anvil-selftest");
            Player fake = net.minecraftforge.common.util.FakePlayerFactory.get(level, profile);
            fake.getInventory().clearContent();
            for (AnvilConstructionRecipe.Input input : furnaceRecipe.inputs()) {
                ItemStack[] items = input.ingredient().getItems();
                if (items.length == 0) continue;
                ItemStack stack = items[0].copy();
                stack.setCount(input.count());
                fake.getInventory().add(stack);
            }
            boolean canBefore = AnvilConstructionCrafting.canCraft(fake, furnaceRecipe);
            int crafted = AnvilConstructionCrafting.craft(fake, furnaceRecipe, 0,
                net.minecraft.util.RandomSource.create(1L));
            boolean consumed = !AnvilConstructionCrafting.canCraft(fake, furnaceRecipe);
            boolean gotFurnace = false;
            for (int i = 0; i < fake.getInventory().getContainerSize(); i++) {
                if (fake.getInventory().getItem(i).getDescriptionId()
                    .endsWith(".machine_blast_furnace")) {
                    gotFurnace = true;
                    break;
                }
            }
            constructionCraftOk = canBefore && crafted == 1 && consumed && gotFurnace;
        }

        boolean plateOk = false;
        boolean tierGate = false;
        if (plateRecipe != null
            && plateRecipe.inputs().get(0).ingredient().getItems().length > 0) {
            ItemStack in = plateRecipe.inputs().get(0).ingredient().getItems()[0].copy();
            ItemStack out = AnvilMenu.smith(level, in, ItemStack.EMPTY, 8);
            plateOk = out.getDescriptionId().endsWith(".plate_iron");
            tierGate = AnvilMenu.smith(level, in, ItemStack.EMPTY, 1).isEmpty();
        }

        boolean gunmetalOk = false;
        if (gunmetalRecipe != null
            && gunmetalRecipe.inputs().get(0).ingredient().getItems().length > 0
            && gunmetalRecipe.inputs().get(1).ingredient().getItems().length > 0) {
            ItemStack a = gunmetalRecipe.inputs().get(0).ingredient().getItems()[0].copy();
            ItemStack b = gunmetalRecipe.inputs().get(1).ingredient().getItems()[0].copy();
            ItemStack out = AnvilMenu.smith(level, a, b, 1);
            gunmetalOk = out.getDescriptionId().endsWith(".ingot_gunmetal");
        }

        boolean moldOk = false;
        if (moldRecipe != null
            && moldRecipe.inputs().get(0).ingredient().getItems().length > 0
            && moldRecipe.inputs().get(1).ingredient().getItems().length > 0) {
            ItemStack a = moldRecipe.inputs().get(0).ingredient().getItems()[0].copy();
            ItemStack b = moldRecipe.inputs().get(1).ingredient().getItems()[0].copy();
            ItemStack out = AnvilMenu.smith(level, a, b, 2);
            moldOk = out.getDescriptionId().endsWith(".mold_plate");
        }

        boolean hotOk = false;
        if (hotRecipe != null
            && hotRecipe.inputs().get(0).ingredient().getItems().length > 0
            && hotRecipe.inputs().get(1).ingredient().getItems().length > 0) {
            ItemStack a = hotRecipe.inputs().get(0).ingredient().getItems()[0].copy();
            ItemStack b = hotRecipe.inputs().get(1).ingredient().getItems()[0].copy();
            ItemStack out = AnvilMenu.smith(level, a, b, 8);
            hotOk = out.getDescriptionId().endsWith(".ingot_meteorite_forged");
        }

        boolean decoOk = false;
        if (decoRecipe != null
            && decoRecipe.inputs().get(0).ingredient().getItems().length > 0) {
            ItemStack in = decoRecipe.inputs().get(0).ingredient().getItems()[0].copy();
            ItemStack out = AnvilMenu.smith(level, in, ItemStack.EMPTY, 2);
            decoOk = out.getDescriptionId().endsWith(".deco_beryllium") && out.getCount() == 4;
        }

        if (named && plainRejected && plateOk && tierGate && gunmetalOk && moldOk
            && hotOk && decoOk && constructionOk && constructionCraftOk) {
            final boolean platePass = plateOk;
            final boolean gunmetalPass = gunmetalOk;
            final boolean moldPass = moldOk;
            final boolean hotPass = hotOk;
            final boolean decoPass = decoOk;
            final int constructionCount = construction.size();
            final boolean craftPass = constructionCraftOk;
            source.sendSuccess(() -> Component.literal(
                "[anvil] PASS tier=" + anvil.tier() + " rename=§rTest smithing="
                    + smithing.size() + " plate=" + platePass
                    + " gunmetal=" + gunmetalPass + " mold=" + moldPass
                    + " hot=" + hotPass + " deco=" + decoPass
                    + " construction=" + constructionCount + " craft=" + craftPass), false);
            return 1;
        }
        source.sendFailure(Component.literal(
            "[anvil] FAIL named=" + named + " plainRejected=" + plainRejected
                + " plate=" + plateOk + " tierGate=" + tierGate
                + " gunmetal=" + gunmetalOk + " mold=" + moldOk
                + " hot=" + hotOk + " deco=" + decoOk
                + " construction=" + constructionOk
                + " craft=" + constructionCraftOk
                + " recipes=" + smithing.size()));
        return 0;
    }
}
