package com.pipinha.curiosfix.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;

/**
 * Immersive Interfaces draws the chest, barrel and similar art as a huge glyph inside the container title. The title
 * is drawn after the buttons, so the art covered Quark's sort, insert and extract buttons. Their icons are drawn
 * again right after the labels.
 */
public final class QuarkButtonsOnTop {

    private static boolean logged;

    private QuarkButtonsOnTop() {
    }

    @SubscribeEvent
    public static void onForeground(ContainerScreenEvent.Render.Foreground event) {
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        GuiGraphics graphics = event.getGuiGraphics();
        boolean started = false;
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof QuarkIconRedraw icon)) {
                continue;
            }
            if (!started) {
                started = true;
                graphics.flush();
                // Depth test on: a tooltip already drawn (z 400) stays above the icons.
                RenderSystem.enableDepthTest();
                graphics.pose().pushPose();
                graphics.pose().translate(-screen.getGuiLeft(), -screen.getGuiTop(), 1.0F);
            }
            icon.pipinha_curiosfix$redrawIcon(graphics);
        }
        if (!started) {
            return;
        }
        graphics.pose().popPose();
        // The container screen draws its foreground with the depth test off.
        RenderSystem.disableDepthTest();
        if (!logged) {
            logged = true;
            LogUtils.getLogger().info("[CuriosFix/Quark] inventory buttons redrawn over the title on {} (first occurrence)", screen.getClass().getName());
        }
    }
}
