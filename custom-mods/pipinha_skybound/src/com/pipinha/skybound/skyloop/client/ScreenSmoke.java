package com.pipinha.skybound.skyloop.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.pipinha.skybound.PipinhaSkybound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.joml.Matrix4f;

/** The player's own screen filled with campfire smoke, from the borders to the center. Drawn under the HUD. */
@EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
public final class ScreenSmoke {
    private static final int LAYERS = 4;
    private static final int ROWS = 7;
    /** The screen starts after the body and is full a little before the teleport. */
    private static final float START = 0.25F;
    private static final float FULL = 0.95F;

    private ScreenSmoke() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        SkyLoopSmoke.Wrap wrap = SkyLoopSmoke.of(minecraft.player);
        if (wrap == null || minecraft.level == null) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float cover = Math.min(1.0F, (wrap.amount(partialTick) - START) / (FULL - START));
        if (cover > 0.0F) {
            // At night the smoke is as dark as the world around it.
            float light = 0.35F + 0.65F * minecraft.level.getSkyDarken(partialTick);
            draw(event.getGuiGraphics(), cover, wrap.age + partialTick, light);
        }
    }

    private static void draw(GuiGraphics graphics, float cover, float time, float light) {
        graphics.flush();
        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_TEX_COLOR);
        float middleX = graphics.guiWidth() / 2.0F;
        float middleY = graphics.guiHeight() / 2.0F;
        float cell = graphics.guiHeight() / 5.0F;
        int columns = Mth.ceil(graphics.guiWidth() / cell) + 2;
        int puffs = LAYERS * ROWS * columns;
        for (int puff = 0; puff < puffs; puff++) {
            float column = puff % columns - (columns - 1) / 2.0F + (SkyLoopSmoke.random(puff, 1) - 0.5F) * 0.7F;
            float row = puff / columns % ROWS - (ROWS - 1) / 2.0F + (SkyLoopSmoke.random(puff, 2) - 0.5F) * 0.7F;
            float sideX = column * cell / middleX;
            float sideY = row * cell / middleY;
            float border = Math.min(1.0F, Math.max(Math.abs(sideX), Math.abs(sideY)));
            float arrival = (1.0F - border) * 0.7F + SkyLoopSmoke.random(puff, 3) * 0.12F - 0.06F;
            float here = SkyLoopSmoke.smooth((cover - arrival) / 0.18F);
            if (here <= 0.0F) {
                continue;
            }
            // Each puff comes in from outside and then keeps swaying.
            float away = (1.0F - here) * cell * 1.6F / Math.max(0.001F, Mth.sqrt(sideX * sideX + sideY * sideY));
            float x = middleX + column * cell + sideX * away + Mth.sin(time * 0.06F + puff) * cell * 0.12F;
            float y = middleY + row * cell + sideY * away - Mth.sin(time * 0.045F + puff * 1.7F) * cell * 0.16F;
            float half = cell * (1.0F + 0.5F * SkyLoopSmoke.random(puff, 4)) * (0.6F + 0.4F * here);
            float shade = light * (0.82F + 0.18F * SkyLoopSmoke.random(puff, 6));
            quad(buffer, pose, SkyLoopSmoke.sprite(SkyLoopSmoke.random(puff, 5)), x, y, half, shade, here * 0.92F);
        }
        MeshData mesh = buffer.build();
        if (mesh == null) {
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        BufferUploader.drawWithShader(mesh);
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    private static void quad(BufferBuilder buffer, Matrix4f pose, TextureAtlasSprite sprite, float x, float y,
            float half, float shade, float alpha) {
        buffer.addVertex(pose, x - half, y - half, 0.0F).setUv(sprite.getU0(), sprite.getV0())
                .setColor(shade, shade, shade, alpha);
        buffer.addVertex(pose, x - half, y + half, 0.0F).setUv(sprite.getU0(), sprite.getV1())
                .setColor(shade, shade, shade, alpha);
        buffer.addVertex(pose, x + half, y + half, 0.0F).setUv(sprite.getU1(), sprite.getV1())
                .setColor(shade, shade, shade, alpha);
        buffer.addVertex(pose, x + half, y - half, 0.0F).setUv(sprite.getU1(), sprite.getV0())
                .setColor(shade, shade, shade, alpha);
    }
}
