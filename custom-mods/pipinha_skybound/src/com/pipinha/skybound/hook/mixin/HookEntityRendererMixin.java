package com.pipinha.skybound.hook.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.entities.hook.HookEntityRenderer;
import com.pipinha.skybound.hook.ShipHook;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

/** Draws the hook where the contraption is drawn in this frame, so it does not shake on the block. */
@Mixin(HookEntityRenderer.class)
public abstract class HookEntityRendererMixin {
    @WrapMethod(method = "render(Lcom/oe/rehooked/entities/hook/HookEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V")
    private void pipinha$drawOnShip(HookEntity hook, float yaw, float partial, PoseStack pose, MultiBufferSource buffer,
            int light, Operation<Void> original) {
        Vec3 grip = ((ShipHook) hook).pipinha$grip();
        if (grip == null || !(((ShipHook) hook).pipinha$ship() instanceof ClientSubLevel ship)) {
            original.call(hook, yaw, partial, pose, buffer, light);
            return;
        }
        Vec3 point = ship.renderPose(partial).transformPosition(grip);
        pose.pushPose();
        pose.translate(
                point.x - Mth.lerp(partial, hook.xOld, hook.getX()),
                point.y - Mth.lerp(partial, hook.yOld, hook.getY()),
                point.z - Mth.lerp(partial, hook.zOld, hook.getZ()));
        original.call(hook, yaw, partial, pose, buffer, light);
        pose.popPose();
    }
}
