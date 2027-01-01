package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import org.ffp.hbm1201machine.common.machine.behavior.FluidTankBehavior;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Fluid filter / identifier (the old {@code ItemFluidIdentifier}, modernised).
 *
 * <p>One item covers both jobs: it stores a spec — {@code fluid:<id>} for one fluid or
 * {@code tag:<id>} for a fluid class — and it is configured through a small UI (right-click air,
 * handled client-side by {@code FluidFilterScreen}) instead of cycling through the fluid table.
 *
 * <ul>
 *   <li>right-click air: open the selection UI (or, holding a filled container in the other hand,
 *       copy that fluid directly);</li>
 *   <li>right-click a fluid pipe: the pipe only carries the selected fluid/tag;</li>
 *   <li>right-click an empty tank: set its type (fluids only; a tag spec is refused).</li>
 * </ul>
 */
public class FluidIdentifierItem extends Item {

    /** Spec NBT key, the same one the pipe stores. */
    public static final String FILTER_TAG = "Filter";
    /** Legacy key (a bare fluid id) written by older builds. */
    private static final String LEGACY_TAG = "Fluid";

    public FluidIdentifierItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Nullable
    public static String spec(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return null;
        if (tag.contains(FILTER_TAG)) {
            String value = tag.getString(FILTER_TAG);
            return value.isBlank() ? null : value;
        }
        if (tag.contains(LEGACY_TAG)) {
            String legacy = tag.getString(LEGACY_TAG);
            return legacy.isBlank() ? null : "fluid:" + legacy;
        }
        return null;
    }

    public static void setSpec(ItemStack stack, @Nullable String spec) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.remove(LEGACY_TAG);
        if (spec == null || spec.isBlank()) tag.remove(FILTER_TAG);
        else tag.putString(FILTER_TAG, spec);
    }

    /** Selected fluid for tank typing; {@code null} when the spec is a tag or unset. */
    @Nullable
    public static Fluid selectedFluid(ItemStack stack) {
        String spec = spec(stack);
        if (spec == null || !spec.startsWith("fluid:")) return null;
        String key = spec.substring("fluid:".length());
        // Single typed core call: devmonitor instrumentation mangles multi-branch generic registry
        // returns at the areturn site (see 分析/待办/2026-10-22_devmonitor插桩泛型VerifyError.md).
        return FluidIds.byNameOrWaterWithNamespace(key, Hbm1201resource.MODID);
    }

    /** Legacy accessor used by container slots: selected fluid with a water fallback. */
    public Fluid selected(ItemStack stack) {
        Fluid fluid = selectedFluid(stack);
        // Separate returns: the dev instrumenter merges the ternary to Object and the verifier
        // rejects it (see hbm-devmonitor-verifyerror).
        if (fluid == null) return Fluids.WATER;
        return fluid;
    }

    public boolean hasExplicitFluid(ItemStack stack) {
        return selectedFluid(stack) != null;
    }

    /** Human readable current setting. */
    public static Component describe(ItemStack stack) {
        String spec = spec(stack);
        if (spec == null) {
            return Component.translatable("item.hbm1201machine.fluid_filter.off")
                .withStyle(ChatFormatting.GRAY);
        }
        String id = spec.substring(spec.indexOf(':') + 1);
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        return Component.translatable("item.hbm1201machine.fluid_filter.spec", path)
            .withStyle(ChatFormatting.AQUA);
    }

    /** Copies the fluid of {@code handler} into the item; returns false when it holds nothing. */
    public boolean copyFrom(ItemStack stack, IFluidHandler handler, Player player) {
        if (handler == null) return false;
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack content = handler.getFluidInTank(tank);
            if (content.isEmpty()) continue;
            ResourceLocation id = ForgeRegistries.FLUIDS.getKey(content.getFluid());
            if (id == null) continue;
            setSpec(stack, "fluid:" + id);
            player.displayClientMessage(Component.translatable("message.hbm1201machine.identifier.copied",
                content.getDisplayName()), true);
            return true;
        }
        player.displayClientMessage(Component.translatable("message.hbm1201machine.identifier.copy_empty"),
            true);
        return false;
    }

    /** Applies the spec to an empty tank; a tag spec cannot type a tank. */
    public boolean applyTo(ItemStack stack, FluidTankBehavior tank, Player player) {
        Fluid fluid = selectedFluid(stack);
        if (fluid == null) {
            player.displayClientMessage(Component.translatable(
                "message.hbm1201machine.identifier.tag_not_fluid"), true);
            return false;
        }
        boolean ok = tank.setFluidType(fluid);
        player.displayClientMessage(Component.translatable(ok
            ? "message.hbm1201machine.identifier.set"
            : "message.hbm1201machine.identifier.empty",
            new FluidStack(fluid, 1).getDisplayName()), true);
        return ok;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionHand other = hand == InteractionHand.MAIN_HAND
            ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack otherStack = player.getItemInHand(other);
        IFluidHandlerItem otherHandler = otherStack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
            .orElse(null);

        if (level.isClientSide) {
            // A filled container in the other hand is copied directly; otherwise open the picker.
            if (otherHandler == null || otherHandler.getFluidInTank(0).isEmpty()) {
                org.ffp.hbm1201machine.client.screen.FluidFilterScreen.open(hand);
            }
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (otherHandler != null && copyFrom(stack, otherHandler, player)) {
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(describe(stack));
        tooltip.add(Component.translatable("item.hbm1201machine.fluid_filter.hint")
            .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("item.hbm1201machine.fluid_filter.hint2")
            .withStyle(ChatFormatting.DARK_GRAY));
    }
}
