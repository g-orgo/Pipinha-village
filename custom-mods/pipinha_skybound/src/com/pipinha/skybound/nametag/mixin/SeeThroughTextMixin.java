package com.pipinha.skybound.nametag.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.fml.ModList;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Keeps the names of entities behind blocks readable with a shader pack on.
 * The game writes the see-through text first and its translucent background after it, without a
 * depth test. Shader packs that draw entities without blending (Bliss) turn that background into
 * an opaque black box over the letters. Here the background goes first, and the text is full
 * bright, as the vanilla see-through shader ignores light.
 */
@Mixin(Font.class)
public abstract class SeeThroughTextMixin {
    @Shadow
    abstract FontSet getFontSet(ResourceLocation id);

    @Shadow
    public abstract int width(String text);

    @Shadow
    public abstract int width(FormattedCharSequence text);

    @WrapMethod(method = "renderText(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)F")
    private float pipinha$backgroundFirst(String text, float x, float y, int color, boolean shadow,
            Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light,
            Operation<Float> original) {
        if (!pipinha$needsReorder(mode, background)) {
            return original.call(text, x, y, color, shadow, pose, buffers, mode, background, light);
        }
        pipinha$drawBackground(x, y, width(text), pose, buffers, mode, background);
        return original.call(text, x, y, color, shadow, pose, buffers, mode, 0, LightTexture.FULL_BRIGHT);
    }

    @WrapMethod(method = "renderText(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)F")
    private float pipinha$backgroundFirst(FormattedCharSequence text, float x, float y, int color, boolean shadow,
            Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light,
            Operation<Float> original) {
        if (!pipinha$needsReorder(mode, background)) {
            return original.call(text, x, y, color, shadow, pose, buffers, mode, background, light);
        }
        pipinha$drawBackground(x, y, width(text), pose, buffers, mode, background);
        return original.call(text, x, y, color, shadow, pose, buffers, mode, 0, LightTexture.FULL_BRIGHT);
    }

    @Unique
    private static boolean pipinha$needsReorder(Font.DisplayMode mode, int background) {
        return mode == Font.DisplayMode.SEE_THROUGH && background != 0
                && ModList.get().isLoaded("iris") && IrisApi.getInstance().isShaderPackInUse();
    }

    /** Same rectangle as Font.StringRenderOutput.finish. */
    @Unique
    private void pipinha$drawBackground(float x, float y, float width, Matrix4f pose,
            MultiBufferSource buffers, Font.DisplayMode mode, int background) {
        BakedGlyph white = getFontSet(Style.DEFAULT_FONT).whiteGlyph();
        VertexConsumer buffer = buffers.getBuffer(white.renderType(mode));
        white.renderEffect(new BakedGlyph.Effect(x - 1.0F, y + 9.0F, x + width + 1.0F, y - 1.0F, 0.01F,
                (background >> 16 & 255) / 255.0F, (background >> 8 & 255) / 255.0F,
                (background & 255) / 255.0F, (background >>> 24) / 255.0F),
                pose, buffer, LightTexture.FULL_BRIGHT);
    }
}
