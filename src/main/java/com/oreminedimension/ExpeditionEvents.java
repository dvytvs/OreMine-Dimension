package com.oreminedimension;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Game bus events of the mod (fired on both sides, the logic inside only reacts to server players).
 */
@EventBusSubscriber(modid = OreMineDimension.MODID)
public final class ExpeditionEvents {
    private ExpeditionEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ExpeditionManager.tick(player);
        }
    }

    /**
     * The Beacon Vector is a "remote control": while it is in hand, blocks must not react to the
     * right click (no chests, doors, crafting tables...). The GUI itself is opened client side.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (holdsBeacon(event.getItemStack())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (holdsBeacon(event.getItemStack())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean holdsBeacon(ItemStack stack) {
        return stack.is(ModItems.BEACON_VECTOR.get());
    }
}
