package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pipinha.curiosfix.client.CuriosArmorLayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Etcetera's four armor models (cotton, tidal, adventurer, silk) ignore the buffer they receive and write
 * to the game's main one. In the Iris shadow pass that leaks the piece, posed for the sun, into the
 * normal view: a second copy of the clothing floats in front of the camera. They now write to the
 * buffer of the armor layer being drawn.
 */
@Pseudo
@Mixin(targets = {
        "com.ninni.etcetera.client.NeoForgeClientEvents$1$1",
        "com.ninni.etcetera.client.NeoForgeClientEvents$2$1",
        "com.ninni.etcetera.client.NeoForgeClientEvents$3$1",
        "com.ninni.etcetera.client.NeoForgeClientEvents$4$1"
})
public abstract class EtceteraArmorModelMixin {

    @WrapOperation(method = "renderToBuffer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer pipinha$useLayerBuffer(MultiBufferSource.BufferSource main, RenderType type,
            Operation<VertexConsumer> original) {
        MultiBufferSource layerBuffer = CuriosArmorLayer.armorPassBuffer(main);
        return layerBuffer != null ? layerBuffer.getBuffer(type) : original.call(main, type);
    }
}
