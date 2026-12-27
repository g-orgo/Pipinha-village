package com.pipinha.skybound.voidfog;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.compat.dh.DHCompatInternal;
import net.irisshaders.iris.uniforms.CapturedRenderingState;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Projection of the LODs while a shader pack draws them. Only load it with Iris and Distant Horizons installed. */
final class IrisLods {
    private IrisLods() {
    }

    /** Whether the shader pack draws the LODs. Packs without support for them leave it to Distant Horizons. */
    static boolean drawing() {
        var pipeline = Iris.getPipelineManager().getPipelineNullable();
        return pipeline != null && pipeline.getDHCompat() != null
                && pipeline.getDHCompat().getInstance() instanceof DHCompatInternal lods && lods.shouldOverride;
    }

    /**
     * The same matrix Iris gives to the LODs. Distant Horizons reports another one, with the near plane never past 7.5
     * blocks, while Iris uses the real one: read with it, every LOD looks several times closer than it is.
     */
    static void inverse(Matrix4f into, float near, float far) {
        Matrix4fc game = CapturedRenderingState.INSTANCE.getGbufferProjection();
        into.setPerspective(game.perspectiveFov(), game.m11() / game.m00(), near, far)
                .mul(CapturedRenderingState.INSTANCE.getGbufferModelView())
                .invert();
    }
}
