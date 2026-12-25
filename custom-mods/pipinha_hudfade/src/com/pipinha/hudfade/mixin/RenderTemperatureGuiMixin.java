package com.pipinha.hudfade.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes the hot temperature symbol sweat: right after Legendary Survival Overhaul draws the hot ball,
 * one frame of the drops is drawn at the same spot, so it follows the shake and the HUD fade.
 * The frames live in free space of the same sheet and are painted by tools/pack_tools/gen_hud_bars.py
 * (SWEAT_POS, SWEAT_FRAMES): one row for the warm ball, the next one for the hot ball.
 */
@Mixin(targets = "sfiomn.legendarysurvivaloverhaul.client.render.RenderTemperatureGui", remap = false)
public abstract class RenderTemperatureGuiMixin {

    @Unique
    private static final int PIPINHA$SWEAT_U = 128;
    @Unique
    private static final int PIPINHA$SWEAT_V = 144;
    @Unique
    private static final int PIPINHA$SWEAT_FRAMES = 8;
    @Unique
    private static final int PIPINHA$TICKS_PER_FRAME = 4;

    /** The first blit of the method is the symbol itself; the others are its holder and the arrows. */
    @Redirect(method = "drawTemperatureAsSymbol", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"))
    private static void pipinha$drawSweat(GuiGraphics target, ResourceLocation sheet, int x, int y, int u, int v,
            int width, int height, GuiGraphics graphics, Player player, int screenWidth, int screenHeight) {
        target.blit(sheet, x, y, u, v, width, height);
        int row = switch (u / 16) {
            case 9, 11 -> 0; // ABOVE_NORMAL and its flash
            case 4, 7 -> 1; // FIRE and its flash
            default -> -1;
        };
        if (row >= 0) {
            int frame = player.tickCount / PIPINHA$TICKS_PER_FRAME % PIPINHA$SWEAT_FRAMES;
            target.blit(sheet, x, y, PIPINHA$SWEAT_U + frame * 16, PIPINHA$SWEAT_V + row * 16, width, height);
        }
    }
}
