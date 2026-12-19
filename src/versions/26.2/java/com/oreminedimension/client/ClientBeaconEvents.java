package com.oreminedimension.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import com.oreminedimension.BeaconVectorItem;
import com.oreminedimension.ModDimensions;
import com.oreminedimension.ModItems;
import com.oreminedimension.OreMineDimension;

/**
 * Client only: opens the Beacon Vector screens when the player right clicks with the lantern in hand.
 */
@EventBusSubscriber(modid = OreMineDimension.MODID, value = Dist.CLIENT)
public final class ClientBeaconEvents {
    private ClientBeaconEvents() {
    }

    /** Right click in the air. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (openBeaconScreen(event.getEntity(), event.getItemStack())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    /** Right click while pointing at a block - the beacon wins over the block. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (openBeaconScreen(event.getEntity(), event.getItemStack())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean openBeaconScreen(Player player, ItemStack stack) {
        if (!player.level().isClientSide() || !stack.is(ModItems.BEACON_VECTOR.get())) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (BeaconVectorItem.isBound(stack)) {
            minecraft.gui.setScreen(new LeaveConfirmScreen(planetName(player.level().dimension())));
        } else {
            minecraft.gui.setScreen(new PlanetSelectScreen());
        }
        return true;
    }

    private static Component planetName(ResourceKey<Level> dimension) {
        if (ModDimensions.MOON.equals(dimension)) {
            return Component.translatable("dimension.oremine_dimension.moon");
        }
        return Component.translatable("dimension.oremine_dimension.mars");
    }
}
