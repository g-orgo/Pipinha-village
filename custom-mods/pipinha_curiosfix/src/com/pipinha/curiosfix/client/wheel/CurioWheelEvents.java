package com.pipinha.curiosfix.client.wheel;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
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
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

/** Client events of the Curios wheel: ticking, mouse buttons and scroll, and drawing. */
public final class CurioWheelEvents {

    /** Create's icon sheet; the toolbox icon marks "return all" in the toolbox menu too. */
    private static final ResourceLocation ICONS =
            ResourceLocation.fromNamespaceAndPath("create", "textures/gui/icons.png");
    private static final ResourceLocation WHISTLE = WheelDraw.icon("whistle");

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

    /** Presses are swallowed and the right one leaves; releases go through, or a button could stay stuck down. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (CurioWheel.isActive() && event.getAction() == GLFW.GLFW_PRESS) {
            event.setCanceled(true);
            if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                CurioWheel.leave();
            }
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
        if (!CurioWheel.isActive()) {
            return;
        }
        List<CurioWheel.Entry> shown = CurioWheel.pageEntries();
        int slices = shown.size() + 1;
        boolean showsReturn = CurioWheel.showsReturn();
        GuiGraphics graphics = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        int hovered = CurioWheel.hovered();
        float centerX = graphics.guiWidth() / 2F;
        float centerY = graphics.guiHeight() / 2F;
        double slice = Math.PI * 2D / slices;
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        graphics.flush();
        // HUD layers are stacked at growing depths; without this they could hide the wheel.
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        for (int i = 0; i < slices; i++) {
            double middle = i * slice - Math.PI / 2D;
            double gap = slices > 1 ? WheelDraw.GAP : 0D;
            WheelDraw.drawArc(graphics, centerX, centerY, WheelDraw.INNER, WheelDraw.OUTER, middle - slice / 2D + gap, middle + slice / 2D - gap,
                    i == hovered ? WheelDraw.COLOR_HOVERED : WheelDraw.COLOR);
        }
        if (showsReturn) {
            WheelDraw.drawArc(graphics, centerX, centerY, 0F, WheelDraw.CENTER, 0D, Math.PI * 2D,
                    CurioWheel.returnHovered() ? WheelDraw.COLOR_HOVERED : WheelDraw.COLOR);
        }
        graphics.flush();
        for (int i = 0; i < shown.size(); i++) {
            double middle = i * slice - Math.PI / 2D;
            ItemStack stack = shown.get(i).stack();
            int x = Math.round(centerX + (float) Math.cos(middle) * WheelDraw.ITEM_RADIUS) - 8;
            int y = Math.round(centerY + (float) Math.sin(middle) * WheelDraw.ITEM_RADIUS) - 8;
            graphics.renderItem(stack, x, y);
            graphics.renderItemDecorations(font, stack, x, y);
        }
        double whistle = CurioWheel.whistleSlice() * slice - Math.PI / 2D;
        WheelDraw.drawIcon(graphics, WHISTLE, centerX + (float) Math.cos(whistle) * WheelDraw.ITEM_RADIUS,
                centerY + (float) Math.sin(whistle) * WheelDraw.ITEM_RADIUS);
        if (showsReturn) {
            graphics.blit(ICONS, Math.round(centerX) - 8, Math.round(centerY) - 8, 176, 48, 16, 16, 256, 256);
        }
        int textY = Math.round(centerY + WheelDraw.OUTER) + 6;
        if (hovered == CurioWheel.whistleSlice()) {
            graphics.drawCenteredString(font, Component.translatable("gui.pipinha_curiosfix.wheel.horse_whistle"),
                    Math.round(centerX), textY, 0xFFFFFF);
        } else if (hovered >= 0) {
            ItemStack stack = shown.get(hovered).stack();
            Component name = Component.empty().append(stack.getHoverName()).withStyle(stack.getRarity().getStyleModifier());
            graphics.drawCenteredString(font, name, Math.round(centerX), textY, 0xFFFFFF);
        } else if (CurioWheel.returnHovered()) {
            graphics.drawCenteredString(font, Component.translatable("gui.pipinha_curiosfix.wheel.return"),
                    Math.round(centerX), textY, 0xFFFFFF);
        }
        graphics.drawCenteredString(font, Component.translatable("gui.pipinha_curiosfix.wheel.hint",
                CurioWheel.KEY.getTranslatedKeyMessage()), Math.round(centerX), textY + 12, 0xAAAAAA);
        if (CurioWheel.pageCount() > 1) {
            graphics.drawCenteredString(font, Component.translatable("gui.pipinha_curiosfix.wheel.page",
                    CurioWheel.page() + 1, CurioWheel.pageCount()), Math.round(centerX), textY + 24, 0xAAAAAA);
        }
    }
}
