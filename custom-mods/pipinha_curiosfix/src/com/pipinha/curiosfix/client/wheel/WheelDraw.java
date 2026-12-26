package com.pipinha.curiosfix.client.wheel;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** Shape and colors shared by the Curios wheel and the pet wheel. */
final class WheelDraw {

    static final float INNER = 26F;
    static final float OUTER = 62F;
    /** The button at the center, apart from the ring. */
    static final float CENTER = 22F;
    static final float ITEM_RADIUS = 44F;
    static final double GAP = 0.03D;
    /** Same dark and light tones as the Tool Belt wheel, a bit stronger to read over bright terrain. */
    static final int COLOR = 0x80000000;
    static final int COLOR_HOVERED = 0x80FFFFFF;
    private static final double STEP = Math.PI / 48D;

    private WheelDraw() {
    }

    static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath("pipinha_curiosfix", "textures/gui/wheel/" + name + ".png");
    }

    /** One 16x16 icon centered on a point. */
    static void drawIcon(GuiGraphics graphics, ResourceLocation icon, float centerX, float centerY) {
        graphics.blit(icon, Math.round(centerX) - 8, Math.round(centerY) - 8, 0F, 0F, 16, 16, 16, 16);
    }

    /** Ring slice as GUI quads, wound like GuiGraphics.fill so face culling keeps them. */
    static void drawArc(GuiGraphics graphics, float x, float y, float inner, float outer,
            double from, double to, int color) {
        Matrix4f pose = graphics.pose().last().pose();
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        int steps = Math.max(1, (int) Math.ceil((to - from) / STEP));
        for (int i = 0; i < steps; i++) {
            double a = from + (to - from) * i / steps;
            double b = from + (to - from) * (i + 1) / steps;
            vertex(buffer, pose, x, y, a, outer, color);
            vertex(buffer, pose, x, y, a, inner, color);
            vertex(buffer, pose, x, y, b, inner, color);
            vertex(buffer, pose, x, y, b, outer, color);
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f pose, float x, float y, double angle, float radius, int color) {
        buffer.addVertex(pose, x + (float) Math.cos(angle) * radius, y + (float) Math.sin(angle) * radius, 0F)
                .setColor(color);
    }
}
