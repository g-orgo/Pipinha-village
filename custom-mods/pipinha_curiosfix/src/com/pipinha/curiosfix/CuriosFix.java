package com.pipinha.curiosfix;

import com.pipinha.curiosfix.client.CuriosDynamicLight;
import com.pipinha.curiosfix.client.GliderSlotClient;
import com.pipinha.curiosfix.client.LanternRenderer;
import com.pipinha.curiosfix.client.PendulumKey;
import com.pipinha.curiosfix.client.QuarkButtonsOnTop;
import com.pipinha.curiosfix.client.TrashSlotCompat;
import com.pipinha.curiosfix.client.TrashSlotDiagnostics;
import com.pipinha.curiosfix.client.wheel.CurioWheelEvents;
import com.pipinha.curiosfix.client.wheel.HotbarMarks;
import com.pipinha.curiosfix.client.wheel.PetWheelEvents;
import com.pipinha.curiosfix.glide.GlideJumpPayload;
import com.pipinha.curiosfix.glide.GliderSlot;
import com.pipinha.curiosfix.wheel.CurioTakePayload;
import com.pipinha.curiosfix.wheel.HandLinks;
import com.pipinha.curiosfix.wheel.HorseWhistle;
import com.pipinha.curiosfix.wheel.ToolSlots;
import com.pipinha.curiosfix.wheel.WheelSounds;
import com.pipinha.curiosfix.worn.WornAttributes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod("pipinha_curiosfix")
public class CuriosFix {

    public CuriosFix(IEventBus modBus) {
        modBus.addListener(CurioTakePayload::register);
        HandLinks.register(modBus);
        WheelSounds.register(modBus);
        GlideJumpPayload.register(modBus);
        NeoForge.EVENT_BUS.register(ToolSlots.class);
        NeoForge.EVENT_BUS.register(HandLinks.class);
        NeoForge.EVENT_BUS.register(HorseWhistle.class);
        NeoForge.EVENT_BUS.register(WornAttributes.class);
        // Paraglider classes are only loaded when it is present.
        boolean paraglider = ModList.get().isLoaded("paraglider");
        if (paraglider) {
            NeoForge.EVENT_BUS.register(GliderSlot.class);
        }
        if (FMLEnvironment.dist == Dist.CLIENT) {
            modBus.addListener(CurioWheelEvents::registerKey);
            modBus.addListener(HotbarMarks::registerLayer);
            NeoForge.EVENT_BUS.register(CurioWheelEvents.class);
            // The pet orders run in the pack's KubeJS scripts, over Redomesticate pets.
            if (ModList.get().isLoaded("redomesticate") && ModList.get().isLoaded("kubejs")) {
                NeoForge.EVENT_BUS.register(PetWheelEvents.class);
            }
            if (paraglider) {
                NeoForge.EVENT_BUS.register(GliderSlotClient.class);
            }
            // ParCool classes are only loaded when it is present.
            if (ModList.get().isLoaded("parcool")) {
                modBus.addListener(PendulumKey::register);
                NeoForge.EVENT_BUS.register(PendulumKey.class);
            }
            modBus.addListener(this::onClientSetup);
        }
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(LanternRenderer::register);
        // TrashSlot classes are only loaded when both mods are present.
        if (ModList.get().isLoaded("trashslot") && ModList.get().isLoaded("curios")) {
            event.enqueueWork(TrashSlotCompat::register);
            // Temporary: remove with TrashSlotDiagnostics after the owner's test.
            NeoForge.EVENT_BUS.register(TrashSlotDiagnostics.class);
        }
        if (ModList.get().isLoaded("quark")) {
            NeoForge.EVENT_BUS.register(QuarkButtonsOnTop.class);
        }
        // Sodium Dynamic Lights classes are only loaded when it is present.
        if (ModList.get().isLoaded("sodiumdynamiclights")) {
            event.enqueueWork(CuriosDynamicLight::register);
        }
    }
}
