package com.pipinha.skybound.voidfog;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.enums.config.EDhApiDepthRange;
import com.seibel.distanthorizons.api.methods.events.DhApiEventRegister;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeRenderCleanupEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiEventParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import org.joml.Matrix4f;

/** Depth of the Distant Horizons LODs, which are not in the game's own depth buffer. Only load it with DH installed. */
final class LodDepth {
    /** Clip space to camera-relative position, for the LODs of the current frame. */
    static final Matrix4f INVERSE = new Matrix4f();
    private static boolean drawn;

    private LodDepth() {
    }

    static void register() {
        DhApiEventRegister.on(DhApiBeforeRenderCleanupEvent.class, new Listener());
    }

    /** Texture with the LODs of this frame, or -1 if none were drawn. */
    static int takeTexture() {
        if (!drawn) {
            return -1;
        }
        drawn = false;
        var texture = DhApi.Delayed.renderProxy.getDhDepthTextureGlId();
        return texture.success ? texture.payload : -1;
    }

    static float farDepth() {
        return DhApi.Delayed.renderProxy.getDepthDirection().farDepth;
    }

    static boolean zeroToOne() {
        return DhApi.Delayed.renderProxy.getDepthRange() == EDhApiDepthRange.ZERO_TO_POS_ONE;
    }

    /** Shader packs also draw LODs in the shadow pass; it comes first, so the camera pass is the one that stays. */
    private static final class Listener extends DhApiBeforeRenderCleanupEvent {
        @Override
        public void beforeCleanup(DhApiEventParam<DhApiRenderParam> event) {
            INVERSE.setTransposed(event.value.dhInverseMvmProjectionMatrix.getValuesAsArray());
            drawn = true;
        }
    }
}
