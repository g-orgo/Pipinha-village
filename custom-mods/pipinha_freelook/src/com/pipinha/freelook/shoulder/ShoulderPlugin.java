package com.pipinha.freelook.shoulder;

import com.github.exopandora.shouldersurfing.api.client.event.ComputeCameraCouplingEvent;
import com.github.exopandora.shouldersurfing.api.client.event.ComputePlayerInteractionStateEvent;
import com.github.exopandora.shouldersurfing.api.client.event.ForceVanillaPlayerInputEvent;
import com.github.exopandora.shouldersurfing.api.event.IEventBus;
import com.github.exopandora.shouldersurfing.api.plugin.IShoulderSurfingPlugin;
import com.pipinha.freelook.compat.HookCompat;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;

/** Entry point listed in shouldersurfing_plugin.json: when the body follows the camera, the keys or neither. */
public final class ShoulderPlugin implements IShoulderSurfingPlugin {

    /** After the mod's own handlers and before its elytra exceptions (2000). */
    private static final int PRIORITY = 1500;

    @Override
    public void register(IEventBus eventBus) {
        eventBus.register(PRIORITY, ShoulderPlugin::coupleWhenSteeredByLook);
        eventBus.register(PRIORITY, ShoulderPlugin::keepBodyWhenSteeredByKeys);
        if (ModList.get().isLoaded("rehooked")) {
            eventBus.register(PRIORITY, ShoulderPlugin::faceCrosshairOnRope);
        }
        NeoForge.EVENT_BUS.register(ShoulderRide.class);
    }

    private static void coupleWhenSteeredByLook(ComputeCameraCouplingEvent event) {
        if (ShoulderRide.isSteeredByLook(Minecraft.getInstance().player)) {
            event.setResult(true);
        }
    }

    /** W, A, S and D drive the boat, car or train: they must not spin its rider around in the seat. */
    private static void keepBodyWhenSteeredByKeys(ForceVanillaPlayerInputEvent event) {
        if (ShoulderRide.isSteeredByKeys(event.getCameraEntity())) {
            event.setResult(true);
        }
    }

    /** Between two hooks W and S mean toward and away from the hook under the crosshair, not walking. */
    private static void faceCrosshairOnRope(ComputePlayerInteractionStateEvent event) {
        if (event.getCameraEntity() == Minecraft.getInstance().player && HookCompat.isMovingOnRope()) {
            event.setResult(true);
        }
    }
}
