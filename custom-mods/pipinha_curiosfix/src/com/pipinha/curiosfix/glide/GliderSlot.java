package com.pipinha.curiosfix.glide;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;
import tictim.paraglider.ParagliderUtils;
import tictim.paraglider.api.movement.Movement;
import tictim.paraglider.contents.ParagliderTags;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/**
 * The "paraglider" Curios slot (data/pipinha_curiosfix/curios). A paraglider worn there opens while the
 * jump key is held in the air, whatever the hotbar has selected. The hotbar is never changed, but its
 * items cannot be used while the hands are on the paraglider. One held in the hand works as before and
 * goes first. Only touched when Paraglider is installed.
 */
public final class GliderSlot {

    public static final String ID = "paraglider";

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final double CLEAR_BELOW = 3.0;
    private static final double CLEAR_SIDEWAYS = 0.5;
    private static final double EPSILON = 1.0E-4;
    private static final boolean SABLE = ModList.get().isLoaded("sable");
    private static final boolean CREATE = ModList.get().isLoaded("create");
    private static boolean logged;
    private static boolean loggedBlocked;

    private GliderSlot() {
    }

    /** The paraglider worn in the slot, or an empty stack. */
    public static ItemStack equipped(Player player) {
        IDynamicStackHandler stacks = CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.getStacksHandler(ID))
                .map(handler -> handler.getStacks())
                .orElse(null);
        if (stacks != null) {
            for (int i = 0; i < stacks.getSlots(); i++) {
                ItemStack stack = stacks.getStackInSlot(i);
                if (stack.is(ParagliderTags.PARAGLIDERS)) {
                    return stack;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    /** Reads the hotbar itself, since the client shows the worn paraglider as the held item. */
    private static boolean holdsParaglider(Player player) {
        return player.getInventory().getSelected().is(ParagliderTags.PARAGLIDERS);
    }

    /** Asked by Paraglider every tick on the server, next to its own check of the held item. */
    static boolean wantsToGlide(Player player) {
        if (!GlideJumpPayload.isHeld(player) || holdsParaglider(player)) {
            return false;
        }
        ItemStack stack = equipped(player);
        if (stack.isEmpty() || !ParagliderUtils.getCaps(stack).canDoParagliding(player, stack)) {
            return false;
        }
        if (hasCollisionNear(player)) {
            if (!loggedBlocked) {
                loggedBlocked = true;
                LOGGER.info("[gliderSlot] collision within {} blocks below or {} to the sides, not opening",
                        CLEAR_BELOW, CLEAR_SIDEWAYS);
            }
            return false;
        }
        return true;
    }

    /**
     * The slot paraglider only opens in clear air: no block collision within 3 blocks below the
     * player's body or half a block to the sides. The blocks of contraptions, of Sable and of
     * Create, count as ground too.
     * The held paraglider skips this check.
     */
    private static boolean hasCollisionNear(Player player) {
        AABB area = new AABB(
                player.getX() - CLEAR_SIDEWAYS - EPSILON, player.getY() - CLEAR_BELOW - EPSILON,
                player.getZ() - CLEAR_SIDEWAYS - EPSILON,
                player.getX() + CLEAR_SIDEWAYS + EPSILON, player.getY() + player.getBbHeight() + EPSILON,
                player.getZ() + CLEAR_SIDEWAYS + EPSILON);
        for (VoxelShape shape : player.level().getBlockCollisions(null, area)) {
            if (!shape.isEmpty()) {
                return true;
            }
        }
        return SABLE && SableGround.hasCollision(player, area)
                || CREATE && CreateGround.hasCollision(player, area, SABLE);
    }

    /** The worn paraglider in use right now, or an empty stack. Works on both sides. */
    public static ItemStack inUse(Player player) {
        return Movement.get(player).state().paragliding() && !holdsParaglider(player)
                ? equipped(player) : ItemStack.EMPTY;
    }

    public static boolean isGliding(Player player) {
        return !inUse(player).isEmpty();
    }

    /** Paraglider only looks for wind near players that hold one; a worn one counts in the air. */
    public static ItemStack forWind(Player player, ItemStack held) {
        if (player.onGround() || held.is(ParagliderTags.PARAGLIDERS)) {
            return held;
        }
        ItemStack stack = equipped(player);
        return stack.isEmpty() ? held : stack;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (Movement.get(player).state().paragliding()) {
            ItemStack stack = inUse(player);
            if (!stack.isEmpty()) {
                // Paraglider itself only wears out the held one.
                ParagliderUtils.getCaps(stack).damageParaglider(player, stack);
                if (!logged) {
                    logged = true;
                    LOGGER.info("[gliderSlot] gliding with the paraglider of the Curios slot");
                }
            }
        } else if (player.tickCount % 20 == 0) {
            // Moved to the slot in mid-air: Paraglider only closes the ones in the inventory.
            ItemStack stack = equipped(player);
            if (!stack.isEmpty()) {
                ParagliderUtils.getCaps(stack).setParagliding(stack, false);
            }
        }
    }

    // Paraglider already blocks the clicks of the local player and items in continuous use. These also
    // stop mods that attack or use the held item without going through the click.

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseOnEntity(PlayerInteractEvent.EntityInteract event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseOnEntityPart(PlayerInteractEvent.EntityInteractSpecific event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSwapHands(LivingSwapItemsEvent.Hands event) {
        if (event.getEntity() instanceof Player player) {
            block(player, event);
        }
    }

    private static void block(Player player, ICancellableEvent event) {
        if (isGliding(player)) {
            event.setCanceled(true);
        }
    }
}
