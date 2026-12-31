package com.pipinha.skybound.rope.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.skybound.rope.client.RopeRenderer;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.content.blocks.rope.strand.client.RopeStrandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RopeStrandRenderer.class)
public abstract class RopeStrandRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static void pipinha$renderAll(
            SmartBlockEntity be,
            RopeStrandHolderBehavior ropeHolder,
            float partialTick,
            PoseStack ps,
            MultiBufferSource buffer,
            CallbackInfo ci) {
        RopeRenderer.renderAll(be, ropeHolder, partialTick, ps, buffer);
        ci.cancel();
    }
}
