package com.pipinha.cinematictoms.ship;

import com.playsi.aero_cam_sync.api.AcsHandle;
import com.playsi.aero_cam_sync.api.AeroCamSyncApi;
import net.neoforged.fml.ModList;

final class DeckTilt {
    private static final boolean INSTALLED = ModList.get().isLoaded("aero_cam_sync");

    private DeckTilt() {
    }

    // Aeronautics Camera Sync tilts the camera with the deck after Cinematic has placed it. The
    // scene's pose already carries the tilt, so it is held off while the scene owns the camera.
    static void hold() {
        if (INSTALLED) Lease.renew();
    }

    private static final class Lease {
        // Renewed every frame, so the tilt comes back by itself right after the scene.
        private static final long LEASE_MILLIS = 250L;
        private static final AcsHandle HANDLE = AeroCamSyncApi.forMod("pipinha_cinematic_toms");

        static void renew() {
            HANDLE.suppress(LEASE_MILLIS);
        }
    }
}
