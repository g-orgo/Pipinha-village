package com.pipinha.curiosfix.client.wheel;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

/** Client events of the Curios wheel: ticking, mouse buttons and scroll, and drawing. */
public final class CurioWheelEvents {

    private static final float INNER = 26F;
    private static final float OUTER = 62F;
    /** The "return all" button at the center, apart from the ring. */
    private static final float CENTER = 22F;
    private static final float ITEM_RADIUS = 44F;
    private static final double GAP = 0.03D;
    private static final double STEP = Math.PI / 48D;
    /** Same dark and light tones as the Tool Belt wheel, a bit stronger to read over bright terrain. */
    private static final int COLOR = 0x80000000;
    private static final int COLOR_HOVERED = 0x80FFFFFF;

    /** Create's icon sheet; the toolbox icon marks "return all" in the toolbox menu too. */
    private static final ResourceLocation ICONS =
            ResourceLocation.fromNamespaceAndPath("create", "textures/gui/icons.png");

    private CurioWheelEvents() {
    }

    public static void registerKey(RegisterKeyMappingsEvent event) {
        event.register(CurioWheel.KEY);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        CurioWheel.tick(Minecraft.getInstance());
    }

    /** Before every other wheel user (hotbar, pet mode, Create, Relics). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (CurioWheel.isActive()) {
            CurioWheel.scroll(event.getScrollDeltaY());
            event.setCanceled(true);
        }
    }

    /** Presses are swallowed; releases go through, or a button could stay stuck down. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (CurioWheel.isActive() && event.getAction() == GLFW.GLFW_PRESS) {
            event.setCanceled(true);
        }
    }

    /** The crosshair would show through the "return all" icon, which sits on the same spot. */
    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (CurioWheel.showsReturn() && event.getName().equals(VanillaGuiLayers.CROSSHAIR)) {
            event.setCanceled(true);
        }
    }

    /** Drawn after all HUD layers, so Auto Hide HUD does not fade it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderGui(RenderGuiEvent.Post event) {
        List<CurioWheel.Entry> shown = CurioWheel.isActive() ? CurioWheel.pageEntries() : List.of();
        boolean showsReturn = CurioWheel.showsReturn();
        if (shown.isEmpty() && !showsReturn) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        int hovered = CurioWheel.hovered();
        float centerX = graphics.guiWidth() / 2F;
        float centerY = graphics.guiHeight() / 2F;
        double slice = Math.PI * 2D / shown.size();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        graphics.flush();
        // HUD layers are stacked at growing depths; without this they could hide the wheel.
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        for (int i = 0; i < shown.size(); i++) {
            double middle = i * slice - Math.PI / 2D;
            double gap = shown.size() > 1 ? GAP : 0D;
            drawArc(graphics, centerX, centerY, INNER, OUTER, middle - slice / 2D + gap, middle + slice / 2D - gap,
                    i == hovered ? COLOR_HOVERED : COLOR);
        }
        if (showsReturn) {
            drawArc(graphics, centerX, centerY, 0F, CENTER, 0D, Math.PI * 2D,
                    CurioWheel.returnHovered() ? COLOR_HOVERED : COLOR);
        }
        graphics.flush();
        for (int i = 0; i < shown.size(); i++) {
            double middle = i * slice - Math.PI / 2D;
            ItemStack stack = shown.get(i).stack();
            int x = Math.round(centerX + (float) Math.cos(middle) * ITEM_RADIUS) - 8;
            int y = Math.round(centerY + (float) Math.sin(middle) * ITEM_RADIUS) - 8;
            graphics.renderItem(stack, x, y);
            graphics.renderItemDecorations(font, stack, x, y);
        }
        if (showsReturn) {
            graphics.blit(ICONS, Math.round(centerX) - 8, Math.round(centerY) - 8, 176, 48, 16, 16, 256, 256);
        }
        int textY = Math.round(centerY + OUTER) + 6;
        if (hovered >= 0) {
            ItemStack stack = shown.get(hovered).stack();
            Component name = Component.empty().append(stack.getHoverName()).withStyle(stack.getRarity().getStyleModifier());
            graphics.drawCenteredString(font, name, Math.round(centerX), textY, 0xFFFFFF);
        } else if (CurioWheel.returnHovered()) {
            graphics.drawCenteredString(font, Component.translatable("gui.pipinha_curiosfix.wheel.return"),
                    Math.round(centerX), textY, 0xFFFFFF);
        }
        if (CurioWheel.pageCount() > 1) {
            graphics.drawCenteredString(font, Component.translatable("gui.pipinha_curiosfix.wheel.page",
                    CurioWheel.page() + 1, CurioWheel.pageCount()), Math.round(centerX), textY + 12, 0xAAAAAA);
        }
    }

    /** Ring slice as GUI quads, wound like GuiGraphics.fill so face culling keeps them. */
    private static void drawArc(GuiGraphics graphics, float x, float y, float inner, float outer,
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
