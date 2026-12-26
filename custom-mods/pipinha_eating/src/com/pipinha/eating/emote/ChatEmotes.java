package com.pipinha.eating.emote;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.Entity;
import punchymoves.client.PlayerAnimationEngine;
import punchymoves.client.emote.EmoteKeybindManager;

/**
 * Quark chat emotes shared with the Punchy! Moves emote menu.
 * The clips and the menu entries come from kubejs/assets/punchy_moves (tools/pack_tools/gen_chat_emotes.py).
 */
public final class ChatEmotes {

    private static final String ID = "quark_";
    private static final String KEY = "key.punchy_moves.emote." + ID;
    private static final String CLIP = "pipinha_emote_";
    /** Punchy! Moves only plays an emote on a player that is standing still. */
    private static final double STILL = 1.0E-4D;

    private ChatEmotes() {
    }

    /** Plays the Punchy version on the local player. False leaves the emote to Quark. */
    public static boolean play(Entity entity, String emote) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || entity != player || !PlayerAnimationEngine.hasPlayerAnimations()) {
            return false;
        }
        if (!player.onGround() || player.isPassenger() || player.isCrouching() || player.isVisuallySwimming()
                || player.getDeltaMovement().horizontalDistanceSqr() > STILL) {
            return false;
        }
        String key = KEY + emote;
        if (EmoteKeybindManager.shortcuts().stream().noneMatch(shortcut -> shortcut.mapping().getName().equals(key))) {
            return false;
        }
        PlayerAnimationEngine.triggerEmote(CLIP + emote);
        return true;
    }

    /** Name in the game language, the same one the chat button shows. */
    public static String name(String id, String fallback) {
        if (!id.startsWith(ID)) {
            return fallback;
        }
        String key = "quark.emote." + id.substring(ID.length());
        return I18n.exists(key) ? I18n.get(key) : fallback;
    }
}
