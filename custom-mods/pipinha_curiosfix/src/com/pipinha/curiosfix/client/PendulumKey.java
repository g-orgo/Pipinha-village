package com.pipinha.curiosfix.client;

import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.ParCoolActions;
import com.alrex.parcool.common.item.misc.GrapplingHookItem;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.pipinha.curiosfix.pendulum.PendulumSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.slf4j.Logger;

/** Throws and lets go of the worn pendulum hook, so the hand stays with whatever it holds. */
public final class PendulumKey {

    /** In ReHooked's category: the player finds every hook together, and the free camera mutes that category. */
    public static final KeyMapping KEY = new KeyMapping("key.pipinha_curiosfix.pendulum_hook",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_X, "key.categories.rehooked");

    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean wasDown;
    private static boolean justPressed;

    private PendulumKey() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    /** True for the single tick in which the key goes down, like ParCool's own inputs. */
    public static boolean isJustPressed() {
        return justPressed;
    }

    /** Same event as ParCool's inputs, before the players tick. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClientTick(ClientTickEvent.Pre event) {
        boolean down = KEY.isDown();
        justPressed = down && !wasDown;
        wasDown = down;
        LocalPlayer player = Minecraft.getInstance().player;
        if (justPressed && player != null) {
            LOGGER.info("[pendulum] key pressed, worn={} held={} deployed={}", PendulumSlot.isWorn(player),
                    GrapplingHookItem.isHeld(player), GrapplingHookItem.isDeployed(player));
        }
    }

    /** Holding use hauls the player along the rope: it must not also place blocks or eat what is in the hand. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !event.isUseItem()) {
            return;
        }
        Parkourability parkourability = Parkourability.get(player);
        if (parkourability != null && parkourability.get(ParCoolActions.GRAPPLE).isAttached()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().getItem() instanceof GrapplingHookItem) {
            event.getToolTip().add(1, Component.translatable("tooltip.pipinha_curiosfix.pendulum_hook",
                    KEY.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GRAY));
        }
    }
}
