package com.pipinha.freelook.compat;

import com.oe.rehooked.handlers.hook.def.IClientPlayerHookHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;

/** The only class that asks ReHooked about its hooks. Only call when the mod is loaded. */
public final class HookCompat {

    private HookCompat() {
    }

    /** True while W or S slides the player along the ropes of two or more hooks. */
    public static boolean isMovingOnRope() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        Options options = minecraft.options;
        return player != null && options.keyUp.isDown() != options.keyDown.isDown()
                && IClientPlayerHookHandler.fromPlayer(player).filter(handler -> handler.countPulling() > 1).isPresent();
    }
}
