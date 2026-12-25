package com.pipinha.skybound.voidfog;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import java.io.IOException;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;

/**
 * Layer of fog over the void of the floating islands, always below the player. It is drawn over the finished image,
 * after the shader pack, because Iris turns the Distant Horizons fog off and each pack has its own.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
public final class VoidFog {
    /** Highest Y of the fog. Islands have their surface between 60 and 150 and nothing below -56. */
    private static final float TOP = 16.0F;
    /** The fog stays at least this many blocks below the eyes. */
    private static final float BELOW_PLAYER = 12.0F;
    /** One second from caves (no fog) to the open sky. */
    private static final float STEP = 1.0F / 20.0F;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Matrix4f INVERSE = new Matrix4f();

    private static ShaderInstance shader;
    private static boolean lods;
    private static int framebuffer = -1;
    private static float previous;
    private static float current;
    private static boolean logged;

    private VoidFog() {
    }

    /** Whether the player is in a floating islands dimension. */
    public static boolean inVoidWorld() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && VoidWorlds.known.contains(level.dimension());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        VoidWorlds.known = Set.of();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        previous = current;
        current = Mth.approach(current, inVoidWorld() && underOpenSky() ? 1.0F : 0.0F, STEP);
    }

    private static boolean underOpenSky() {
        Minecraft minecraft = Minecraft.getInstance();
        BlockPos eyes = minecraft.gameRenderer.getMainCamera().getBlockPosition();
        return eyes.getY() < minecraft.level.getMinBuildHeight()
                || minecraft.level.getBrightness(LightLayer.SKY, eyes) >= 4;
    }

    /** First of the listeners, so whatever other mods draw over the finished world is not covered. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        int lodDepth = lods ? LodDepth.takeTexture() : -1;
        Camera camera = event.getCamera();
        float strength = Mth.lerp(event.getPartialTick().getGameTimeDeltaPartialTick(false), previous, current);
        if (shader == null || strength <= 0.0F || !inVoidWorld() || camera.getFluidInCamera() != FogType.NONE
                || camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
            return;
        }
        draw(event, (float) camera.getPosition().y, strength, lodDepth);
        if (!logged) {
            logged = true;
            LOGGER.info("[voidfog] drawing, lod depth texture {}, gl error {}", lodDepth, GlStateManager._getError());
        }
    }

    private static void draw(RenderLevelStageEvent event, float eyeY, float strength, int lodDepth) {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        INVERSE.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix()).invert();
        shader.safeGetUniform("InverseView").set(INVERSE);
        shader.safeGetUniform("HasLods").set(lodDepth >= 0 ? 1.0F : 0.0F);
        if (lodDepth >= 0) {
            boolean zeroToOne = LodDepth.zeroToOne();
            shader.safeGetUniform("InverseLodView").set(LodDepth.INVERSE);
            shader.safeGetUniform("LodDepthRange")
                    .set(zeroToOne ? 1.0F : 2.0F, zeroToOne ? 0.0F : -1.0F, LodDepth.farDepth());
        }
        float[] color = RenderSystem.getShaderFogColor();
        shader.safeGetUniform("VoidColor").set(color[0], color[1], color[2]);
        shader.safeGetUniform("EyeY").set(eyeY);
        shader.safeGetUniform("Top").set(Math.min(TOP, eyeY - BELOW_PLAYER));
        shader.safeGetUniform("Strength").set(strength);

        // Only the color goes in this framebuffer: the depth is being read.
        if (framebuffer < 0) {
            framebuffer = GlStateManager.glGenFramebuffers();
        }
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL30.GL_TEXTURE_2D,
                target.getColorTextureId(), 0);
        GlStateManager._viewport(0, 0, target.width, target.height);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO,
                GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, target.getDepthTextureId());
        RenderSystem.setShaderTexture(1, lodDepth >= 0 ? lodDepth : target.getDepthTextureId());

        BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        quad.addVertex(-1.0F, -1.0F, 0.0F);
        quad.addVertex(1.0F, -1.0F, 0.0F);
        quad.addVertex(1.0F, 1.0F, 0.0F);
        quad.addVertex(-1.0F, 1.0F, 0.0F);
        BufferUploader.drawWithShader(quad.buildOrThrow());

        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        target.bindWrite(true);
    }

    @EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            if (ModList.get().isLoaded("distanthorizons")) {
                LodDepth.register();
                lods = true;
            }
        }

        @SubscribeEvent
        public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "void_fog"),
                    DefaultVertexFormat.POSITION), loaded -> shader = loaded);
        }
    }
}
