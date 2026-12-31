package com.pipinha.skybound.voidfog;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.SkyboundClientConfig;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.slf4j.Logger;

/**
 * Sea of smoke over the void: a veil around the near islands, solid clouds far away. void_smoke draws it in a smaller
 * image and void_smoke_blend brings it to the screen.
 */
final class VoidSmoke {
    /** Height that stands for the rim of an island where no island is known. */
    private static final float OPEN_RIM = 64.0F;
    /** How far the smoke goes above the rims, and below them before it is all the same. */
    private static final float ABOVE_RIMS = 36.0F;
    private static final float BELOW_RIMS = 130.0F;
    // Blocks per tile of the noise, the same numbers of void_smoke.fsh, and the wind of each layer in blocks per second.
    private static final double BROAD = 1450.0;
    private static final double CURL = 330.0;
    private static final double WISP = 97.0;
    private static final Vec3 BROAD_WIND = new Vec3(1.1, 0.0, 0.5);
    private static final Vec3 CURL_WIND = new Vec3(1.6, -0.35, 0.7);
    private static final Vec3 WISP_WIND = new Vec3(2.1, -0.9, 0.4);

    private static final Vector3f DAY_LIGHT = new Vector3f(0.81F, 0.84F, 0.89F);
    private static final Vector3f DAY_SHADE = new Vector3f(0.45F, 0.52F, 0.64F);
    private static final Vector3f DUSK_LIGHT = new Vector3f(0.84F, 0.61F, 0.47F);
    private static final Vector3f DUSK_SHADE = new Vector3f(0.32F, 0.28F, 0.39F);
    private static final Vector3f NIGHT_LIGHT = new Vector3f(0.17F, 0.21F, 0.31F);
    private static final Vector3f NIGHT_SHADE = new Vector3f(0.05F, 0.07F, 0.13F);

    /** Frame whose cost goes to the log, after the game settles, and how many frames the answer may take. */
    private static final int TIMED_FRAME = 600;
    private static final int TIMER_DELAY = 10;

    private static final Logger LOGGER = LogUtils.getLogger();

    private static ShaderInstance march;
    private static ShaderInstance blend;
    private static VertexBuffer screen;
    private static int smokeBuffer = -1;
    private static int screenBuffer;
    private static int smokeTexture;
    private static int width;
    private static int height;
    private static int frames;
    private static int[] timers;

    private VoidSmoke() {
    }

    static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "void_smoke"),
                DefaultVertexFormat.POSITION), loaded -> march = loaded);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "void_smoke_blend"),
                DefaultVertexFormat.POSITION), loaded -> blend = loaded);
    }

    static boolean ready() {
        return march != null && blend != null && SmokeVolume.ready()
                && IslandMap.update(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), OPEN_RIM);
    }

    static void draw(RenderLevelStageEvent event, float strength, int lodDepth) {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        SkyboundClientConfig.Quality quality = SkyboundClientConfig.QUALITY.get();
        resize(Mth.positiveCeilDiv(target.width, quality.scale), Mth.positiveCeilDiv(target.height, quality.scale));
        startTimer();

        Vec3 eye = event.getCamera().getPosition();
        for (ShaderInstance shader : new ShaderInstance[] {march, blend}) {
            VoidFog.setDepth(shader, event, lodDepth);
            shader.safeGetUniform("Top").set((float) (IslandMap.highest() + ABOVE_RIMS - eye.y));
            shader.safeGetUniform("Scale").set((float) quality.scale);
        }
        blend.safeGetUniform("Strength").set(strength);
        march.safeGetUniform("Bottom").set((float) Math.min(IslandMap.lowest() - BELOW_RIMS - eye.y, -30.0));
        IslandMap.setUniforms(march, eye);
        march.safeGetUniform("Steps").set((float) quality.steps);
        march.safeGetUniform("Footprint")
                .set(2.0F * quality.scale / (Math.abs(event.getProjectionMatrix().m11()) * target.height));
        setMotion(eye, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        setColors(event.getPartialTick().getGameTimeDeltaPartialTick(false));

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        VoidFog.bindColor(smokeBuffer, smokeTexture, width, height);
        drawMarch(target, lodDepth);

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO,
                GlStateManager.DestFactor.ONE);
        VoidFog.bindColor(screenBuffer, target.getColorTextureId(), target.width, target.height);
        RenderSystem.setShaderTexture(2, smokeTexture);
        VoidFog.fillScreen(blend, target, lodDepth);

        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        target.bindWrite(true);
        stopTimer(quality, lodDepth);
    }

    /** Drawn by hand, not by BufferUploader, so nothing runs between binding the noise and the draw. */
    private static void drawMarch(RenderTarget target, int lodDepth) {
        if (screen == null) {
            screen = new VertexBuffer(VertexBuffer.Usage.STATIC);
            screen.bind();
            screen.upload(VoidFog.screenQuad());
        } else {
            screen.bind();
        }
        march.setSampler("Sampler0", target.getDepthTextureId());
        march.setSampler("Sampler1", lodDepth >= 0 ? lodDepth : target.getDepthTextureId());
        march.apply();
        SmokeVolume.bind(march.getId(), "Noise");
        IslandMap.bind(march.getId(), "Islands");
        if (frames == 1) {
            LOGGER.info("[voidsmoke] {}", SmokeVolume.describe(march.getId(), "Noise"));
        }
        screen.draw();
        IslandMap.unbind();
        SmokeVolume.unbind();
        march.clear();
        VertexBuffer.unbind();
    }

    private static void setMotion(Vec3 eye, float partialTick) {
        double seconds = (Minecraft.getInstance().level.getGameTime() + (double) partialTick) / 20.0;
        Vec3 broad = eye.add(BROAD_WIND.scale(seconds)).scale(1.0 / BROAD);
        Vec3 curl = eye.add(CURL_WIND.scale(seconds)).scale(1.0 / CURL);
        Vec3 wisp = eye.add(WISP_WIND.scale(seconds)).scale(1.0 / WISP);
        // Only the fraction matters, and a float has no room for the rest. The shader reads the wisps as z, x, y.
        march.safeGetUniform("BroadOffset").set(fraction(broad.x), 0.37F, fraction(broad.z));
        march.safeGetUniform("CurlOffset").set(fraction(curl.x), fraction(curl.y), fraction(curl.z));
        march.safeGetUniform("WispOffset").set(fraction(wisp.z), fraction(wisp.x), fraction(wisp.y));
    }

    private static float fraction(double value) {
        return (float) Mth.frac(value);
    }

    private static void setColors(float partialTick) {
        ClientLevel level = Minecraft.getInstance().level;
        float angle = level.getSunAngle(partialTick);
        float sunHeight = Mth.cos(angle);
        float day = Mth.clamp(sunHeight * 2.0F + 0.5F, 0.0F, 1.0F);
        float[] sunrise = level.effects().getSunriseColor(level.getTimeOfDay(partialTick), partialTick);
        float dusk = sunrise == null ? 0.0F : sunrise[3];
        float dim = 1.0F - 0.4F * level.getRainLevel(partialTick);
        float[] fog = RenderSystem.getShaderFogColor();
        // Under the sky the sea is matte: the full fog color glares when the void fills the screen.
        Vector3f haze = new Vector3f(fog[0], fog[1], fog[2]).mul(0.9F);

        set("LightColor", new Vector3f(NIGHT_LIGHT).lerp(DAY_LIGHT, day).lerp(DUSK_LIGHT, dusk).mul(dim));
        // A little of the fog color in the hollows ties the sea to the sky of the moment.
        set("ShadeColor", new Vector3f(NIGHT_SHADE).lerp(DAY_SHADE, day).lerp(DUSK_SHADE, dusk).mul(dim)
                .lerp(haze, 0.15F));
        set("HazeColor", haze);
        // The moon is opposite to the sun. Never flat, or the smoke loses its relief at the change of the two.
        float side = sunHeight >= 0.0F ? 1.0F : -1.0F;
        set("LightDirection", new Vector3f(-Mth.sin(angle) * side, Math.max(sunHeight * side, 0.25F), -0.25F)
                .normalize());
    }

    private static void set(String uniform, Vector3f value) {
        march.safeGetUniform(uniform).set(value.x, value.y, value.z);
    }

    private static void resize(int newWidth, int newHeight) {
        if (smokeBuffer < 0) {
            smokeBuffer = GlStateManager.glGenFramebuffers();
            screenBuffer = GlStateManager.glGenFramebuffers();
            smokeTexture = GlStateManager._genTexture();
        }
        if (width == newWidth && height == newHeight) {
            return;
        }
        width = newWidth;
        height = newHeight;
        RenderSystem.bindTexture(smokeTexture);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, width, height, 0, GL11.GL_RGBA,
                GL11.GL_FLOAT, null);
    }

    private static void startTimer() {
        if (++frames == TIMED_FRAME) {
            timers = new int[] {GL33.glGenQueries(), GL33.glGenQueries()};
            GL33.glQueryCounter(timers[0], GL33.GL_TIMESTAMP);
        }
    }

    private static void stopTimer(SkyboundClientConfig.Quality quality, int lodDepth) {
        if (frames == 1) {
            LOGGER.info("[voidsmoke] drawing {}x{} at {}, lod depth texture {}, gl error {}", width, height, quality,
                    lodDepth, GlStateManager._getError());
        } else if (frames == TIMED_FRAME) {
            GL33.glQueryCounter(timers[1], GL33.GL_TIMESTAMP);
        } else if (timers != null && frames >= TIMED_FRAME + TIMER_DELAY) {
            long nanos = GL33.glGetQueryObjecti64(timers[1], GL33.GL_QUERY_RESULT)
                    - GL33.glGetQueryObjecti64(timers[0], GL33.GL_QUERY_RESULT);
            LOGGER.info("[voidsmoke] cost of one frame: {} ms at {}", nanos / 1.0e6, quality);
            GL33.glDeleteQueries(timers);
            timers = null;
        }
    }
}
