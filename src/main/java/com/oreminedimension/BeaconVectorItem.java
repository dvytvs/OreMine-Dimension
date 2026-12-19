package com.oreminedimension;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The Beacon Vector - a pocket beacon that is never placed as a block.
 *
 * <ul>
 *     <li>red (no {@link ModComponents#BEACON_BOUND} component): right click opens the planet selection GUI;</li>
 *     <li>blue (bound to a running expedition): right click opens the "leave the planet" confirmation GUI.</li>
 * </ul>
 *
 * <p>The GUIs are opened client side by {@code ClientBeaconEvents}; the server validates everything when a
 * button is pressed (see {@link ExpeditionManager}).</p>
 */
public class BeaconVectorItem extends Item {
    public BeaconVectorItem(Properties properties) {
        super(properties);
    }

    /** Blue lantern = bound to an expedition that is currently running. */
    public static boolean isBound(ItemStack stack) {
        return stack.has(ModComponents.BEACON_BOUND);
    }

    public static void bind(ItemStack stack) {
        stack.set(ModComponents.BEACON_BOUND, true);
    }

    public static void unbind(ItemStack stack) {
        stack.remove(ModComponents.BEACON_BOUND);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.oremine_dimension.beacon_vector")
                .withStyle(ChatFormatting.GRAY));
        if (isBound(stack)) {
            tooltip.accept(Component.translatable("tooltip.oremine_dimension.beacon_vector.bound")
                    .withStyle(ChatFormatting.AQUA));
        }
    }
}
