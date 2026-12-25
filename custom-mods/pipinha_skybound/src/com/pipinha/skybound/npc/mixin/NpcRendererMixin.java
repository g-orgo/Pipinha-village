package com.pipinha.skybound.npc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.skybound.npc.client.NpcAvatar;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NPCs turn in place as players do with Punchy Moves. */
@Mixin(LivingEntityRenderer.class)
public abstract class NpcRendererMixin {
    @Unique
    private static final String SKYBOUND$RENDER = "render(Lnet/minecraft/world/entity/LivingEntity;FF"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @Shadow
    protected EntityModel<?> model;
    @Unique
    private NpcAvatar skybound$avatar;
    @Unique
    private float skybound$partial;

    @Inject(method = SKYBOUND$RENDER, at = @At("HEAD"))
    private void skybound$findAvatar(LivingEntity entity, float yaw, float partial, PoseStack stack,
            MultiBufferSource buffers, int light, CallbackInfo ci) {
        this.skybound$avatar = NpcAvatar.of(entity, this.model);
        this.skybound$partial = partial;
    }

    @ModifyArg(method = SKYBOUND$RENDER, index = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;setupRotations("
                    + "Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V"))
    private float skybound$bodyYaw(float yaw) {
        NpcAvatar avatar = this.skybound$avatar;
        return avatar == null ? yaw : avatar.bodyYaw(this.model, yaw, this.skybound$partial);
    }

    @ModifyArg(method = SKYBOUND$RENDER, index = 4, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"))
    private float skybound$headYaw(float yaw) {
        NpcAvatar avatar = this.skybound$avatar;
        return avatar == null ? yaw : avatar.headYaw(yaw);
    }
}
