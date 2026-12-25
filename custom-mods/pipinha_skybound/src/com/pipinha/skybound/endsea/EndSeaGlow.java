package com.pipinha.skybound.endsea;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import dev.simulated_team.simulated.content.end_sea.EndSeaPhysicsData;
import dev.simulated_team.simulated.content.end_sea.EndSeaRenderer;
import dev.simulated_team.simulated.content.end_sea.EndSeaShadowRenderer;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

/**
 * Blue flames under a contraption held by the sea of the void. Simulated draws them near the end of the world
 * rendering, where the final pass of a shader pack erases them and the void fog covers them. They are drawn here
 * instead, over the finished image. EndSeaRendererMixin holds the original call.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
public final class EndSeaGlow {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean drawing;
    private static boolean logged;

    private EndSeaGlow() {
    }

    public static boolean isDrawing() {
        return drawing;
    }

    /** After the void fog (HIGHEST). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL
                || minecraft.level == null || EndSeaPhysicsData.of(minecraft.level) == null
                || EndSeaShadowRenderer.getShadowsFramebuffer() == null) {
            return;
        }
        minecraft.getMainRenderTarget().bindWrite(true);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        drawing = true;
        try {
            EndSeaRenderer.render(event.getCamera(), minecraft.gameRenderer);
        } finally {
            drawing = false;
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            RenderSystem.enableDepthTest();
        }
        if (!logged) {
            logged = true;
            LOGGER.info("[endsea] drawing in {}, gl error {}", minecraft.level.dimension().location(), GL11.glGetError());
        }
    }
}
