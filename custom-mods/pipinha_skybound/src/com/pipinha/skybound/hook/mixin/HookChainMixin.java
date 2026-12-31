package com.pipinha.skybound.hook.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.entities.hook.HookEntityRenderer;
import com.pipinha.skybound.hook.client.HangAnimator;
import com.pipinha.skybound.hook.client.HookDraw;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Ends the chain in the hand that holds it. ReHooked ends it at the waist. */
@Mixin(HookEntityRenderer.class)
public abstract class HookChainMixin {
    @Shadow
    protected float lastDelta;

    @WrapOperation(method = "handleChain", at = @At(value = "INVOKE", target = "Lcom/oe/rehooked/utils/PositionHelper;"
            + "getWaistPosition(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 pipinha$endInHand(Entity owner, Operation<Vec3> original, @Local(argsOnly = true) HookEntity hook,
            @Local(argsOnly = true, ordinal = 1) float partial) {
        Vec3 end = owner instanceof Player player ? HangAnimator.chainEnd(player, partial) : null;
        if (end == null) {
            return original.call(owner);
        }
        // Keeps the last link from being cut at the length another chain had.
        this.lastDelta = 0.0F;
        // The chain is measured from the tick position of the hook, but drawn from where the hook is in this frame.
        Vec3 drawn = HookDraw.point(hook, partial);
        return end.subtract(drawn != null ? drawn : hook.getPosition(partial)).add(hook.position());
    }
}
