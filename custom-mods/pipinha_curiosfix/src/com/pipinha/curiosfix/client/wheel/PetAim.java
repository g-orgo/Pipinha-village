package com.pipinha.curiosfix.client.wheel;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * "Attack target": the crosshair turns into an X. Each left click on a mob sends an order, which the
 * server queues, until a right click leaves the aim.
 */
final class PetAim {

    private static final ResourceLocation CROSS = WheelDraw.icon("crosshair_x");
    private static final int CROSS_SIZE = 15;

    private static Entity pet;
    private static Entity target;

    private PetAim() {
    }

    static boolean isActive() {
        return pet != null;
    }

    static void start(Entity attacker) {
        pet = attacker;
        target = null;
    }

    static void stop() {
        pet = null;
        target = null;
    }

    /** Once per tick, before the game reads its keys. The flags are fresh presses. */
    static void tick(LocalPlayer player, boolean attackPressed, boolean usePressed) {
        if (!PetWheel.canPlay(Minecraft.getInstance(), player) || !pet.isAlive() || pet.level() != player.level()) {
            PetWheel.LOGGER.info("[PetWheel] aim closed");
            stop();
            return;
        }
        Entity aimed = PetRules.pick(player, pet);
        target = aimed != null && PetRules.isAttackTarget(aimed) ? aimed : null;
        if (usePressed) {
            PetWheel.LOGGER.info("[PetWheel] aim left");
            stop();
            PetWheel.drain();
        } else if (attackPressed && target != null) {
            PetWheel.LOGGER.info("[PetWheel] attack sent: pet={} target={}", pet.getType(), target.getType());
            PetWheel.send("attack", pet, target.getId());
        } else if (attackPressed) {
            player.displayClientMessage(Component.translatable("message.pipinha_curiosfix.wheel.no_target",
                    (int) PetRules.RANGE), true);
        }
    }

    static void render(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        int centerX = graphics.guiWidth() / 2;
        int y = (graphics.guiHeight() - CROSS_SIZE) / 2;
        graphics.flush();
        RenderSystem.enableBlend();
        if (target == null) {
            // Inverts what is behind it, like the vanilla crosshair.
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE,
                    GlStateManager.DestFactor.ZERO);
        } else {
            RenderSystem.setShaderColor(1F, 0.25F, 0.25F, 1F);
        }
        graphics.blit(CROSS, (graphics.guiWidth() - CROSS_SIZE) / 2, y, 0F, 0F, CROSS_SIZE, CROSS_SIZE,
                CROSS_SIZE, CROSS_SIZE);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.defaultBlendFunc();
        if (target != null) {
            graphics.drawCenteredString(font, target.getDisplayName(), centerX, y + CROSS_SIZE + 6, 0xFF6060);
        }
        graphics.drawCenteredString(font, Component.translatable("gui.pipinha_curiosfix.wheel.aim_hint"),
                centerX, y + CROSS_SIZE + 18, 0xFFFFFF);
    }
}
