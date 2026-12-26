package com.pipinha.curiosfix.client.wheel;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

/** Client events of the pet wheel, the attack aim and the marks. */
public final class PetWheelEvents {

    private static final ResourceLocation HEART_BACK = ResourceLocation.withDefaultNamespace("hud/heart/container");
    private static final ResourceLocation HEART = ResourceLocation.withDefaultNamespace("hud/heart/full");
    private static final ResourceLocation AFFECTION_FULL = WheelDraw.icon("affection_full");
    private static final ResourceLocation AFFECTION_EMPTY = WheelDraw.icon("affection_empty");
    private static final int COLOR_CURRENT = 0x80406030;
    private static final float TEXT_SCALE = 0.75F;

    private PetWheelEvents() {
    }

    /** Before the game handles its keys, so a swallowed click never reaches the world. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClientTick(ClientTickEvent.Pre event) {
        PetWheel.tick(Minecraft.getInstance());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (PetWheel.isOpen()) {
            event.setCanceled(true);
        }
    }

    /** Presses are swallowed and the right one leaves; releases go through, or a button could stay stuck down. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (PetWheel.isOpen() && event.getAction() == GLFW.GLFW_PRESS) {
            event.setCanceled(true);
            if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                PetWheel.leave();
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if ((PetWheel.isOpen() || PetAim.isActive()) && event.getName().equals(VanillaGuiLayers.CROSSHAIR)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        PetMarks.clear();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            PetMarks.render(event);
        }
    }

    /** Drawn after all HUD layers, so Auto Hide HUD does not fade it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (PetWheel.isOpen()) {
            drawWheel(event.getGuiGraphics(), PetWheel.pet());
        } else if (PetAim.isActive()) {
            PetAim.render(event.getGuiGraphics());
        }
    }

    private static void drawWheel(GuiGraphics graphics, LivingEntity pet) {
        Font font = Minecraft.getInstance().font;
        PetOption hovered = PetWheel.hovered();
        float centerX = graphics.guiWidth() / 2F;
        float centerY = graphics.guiHeight() / 2F;
        double slice = Math.PI * 2D / PetWheel.SLICES;
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        graphics.flush();
        // HUD layers are stacked at growing depths; without this they could hide the wheel.
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        for (int i = 0; i < PetWheel.SLICES; i++) {
            double middle = i * slice - Math.PI / 2D;
            WheelDraw.drawArc(graphics, centerX, centerY, WheelDraw.INNER, WheelDraw.OUTER,
                    middle - slice / 2D + WheelDraw.GAP, middle + slice / 2D - WheelDraw.GAP,
                    color(PetOption.RING[i], hovered));
        }
        WheelDraw.drawArc(graphics, centerX, centerY, 0F, WheelDraw.CENTER, 0D, Math.PI * 2D,
                color(PetOption.WHISTLE, hovered));
        graphics.flush();
        for (int i = 0; i < PetWheel.SLICES; i++) {
            double middle = i * slice - Math.PI / 2D;
            float x = centerX + (float) Math.cos(middle) * WheelDraw.ITEM_RADIUS;
            float y = centerY + (float) Math.sin(middle) * WheelDraw.ITEM_RADIUS;
            PetOption option = PetOption.RING[i];
            if (option == PetOption.HEALTH) {
                drawHealth(graphics, font, pet, Math.round(x), Math.round(y));
            } else if (option == PetOption.AFFECTION) {
                drawAffection(graphics, Math.round(x), Math.round(y));
            } else {
                drawIcon(graphics, option, x, y);
            }
        }
        drawIcon(graphics, PetOption.WHISTLE, centerX, centerY);
        int textX = Math.round(centerX);
        graphics.drawCenteredString(font, pet.getDisplayName(), textX, Math.round(centerY - WheelDraw.OUTER) - 14, 0xFFFFFF);
        if (hovered != null) {
            graphics.drawCenteredString(font, hovered.label(), textX, Math.round(centerY + WheelDraw.OUTER) + 6, 0xFFFFFF);
        }
        Component hint = Component.translatable("gui.pipinha_curiosfix.wheel.pet.hint",
                Minecraft.getInstance().options.keyShift.getTranslatedKeyMessage());
        graphics.drawCenteredString(font, hint, textX, Math.round(centerY + WheelDraw.OUTER) + 18, 0xAAAAAA);
    }

    private static int color(PetOption option, PetOption hovered) {
        if (option == hovered && option.isButton()) {
            return WheelDraw.COLOR_HOVERED;
        }
        return option.isCurrentMode() ? COLOR_CURRENT : WheelDraw.COLOR;
    }

    private static void drawIcon(GuiGraphics graphics, PetOption option, float x, float y) {
        RenderSystem.enableBlend();
        WheelDraw.drawIcon(graphics, option.icon, x, y);
    }

    private static void drawHealth(GuiGraphics graphics, Font font, LivingEntity pet, int x, int y) {
        graphics.blitSprite(HEART_BACK, x - 4, y - 9, 9, 9);
        graphics.blitSprite(HEART, x - 4, y - 9, 9, 9);
        String text = Mth.ceil(pet.getHealth()) + "/" + Mth.ceil(pet.getMaxHealth());
        graphics.pose().pushPose();
        graphics.pose().translate(x + 0.5F, y + 2F, 0F);
        graphics.pose().scale(TEXT_SCALE, TEXT_SCALE, 1F);
        graphics.drawString(font, text, -font.width(text) / 2, 0, 0xFFFFFF);
        graphics.pose().popPose();
    }

    /** Ten small hearts, two rows of five. */
    private static void drawAffection(GuiGraphics graphics, int x, int y) {
        for (int i = 0; i < 10; i++) {
            graphics.blit(i < PetWheel.hearts ? AFFECTION_FULL : AFFECTION_EMPTY,
                    x - 14 + i % 5 * 6, y - 6 + i / 5 * 6, 0F, 0F, 5, 5, 5, 5);
        }
    }
}
