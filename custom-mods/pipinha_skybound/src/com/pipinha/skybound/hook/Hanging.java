package com.pipinha.skybound.hook;

import com.oe.rehooked.utils.HandlerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.living.LivingUseTotemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Hanging from ReHooked hooks takes the second hand, so whatever is in it can be neither used nor moved.
 * The item stays in its slot: only the actions are stopped, so nothing can be lost or duplicated.
 */
public final class Hanging {
    private Hanging() {
    }

    /** The server knows it of every player, and a client only of its own. */
    public static boolean isHanging(Player player) {
        return HandlerHelper.getHookHandler(player).filter(handler -> handler.countPulling() > 0).isPresent();
    }

    public static boolean isLocked(Player player, Slot slot) {
        return player != null && slot.container == player.getInventory()
                && slot.getContainerSlot() == Inventory.SLOT_OFFHAND
                && isHanging(player);
    }

    /** A shield already up, or food half eaten, stops as the hook catches. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND && isHanging(player)) {
            player.stopUsingItem();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        block(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        block(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseOnEntity(PlayerInteractEvent.EntityInteract event) {
        block(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseOnEntityPart(PlayerInteractEvent.EntityInteractSpecific event) {
        block(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSwapHands(LivingSwapItemsEvent.Hands event) {
        if (event.getEntity() instanceof Player player && isHanging(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseTotem(LivingUseTotemEvent event) {
        if (event.getHandHolding() == InteractionHand.OFF_HAND && event.getEntity() instanceof Player player
                && isHanging(player)) {
            event.setCanceled(true);
        }
    }

    private static <T extends PlayerInteractEvent & ICancellableEvent> void block(T event) {
        if (event.getHand() == InteractionHand.OFF_HAND && isHanging(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
