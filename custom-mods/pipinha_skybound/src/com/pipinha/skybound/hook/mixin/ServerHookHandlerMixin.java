package com.pipinha.skybound.hook.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.oe.rehooked.data.IHookDataProvider;
import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.handlers.hook.server.SPlayerHookHandler;
import com.pipinha.skybound.hook.HookSwap;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** With every hook in use, ReHooked always released the first one shot. */
@Mixin(SPlayerHookHandler.class)
public abstract class ServerHookHandlerMixin {
    @Shadow
    @Final
    private List<HookEntity> hooks;

    @ModifyArg(
            method = "lambda$shootFromRotation$9",
            at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;"))
    private int pipinha$releaseClosest(
            int first,
            @Local(argsOnly = true) ServerPlayer player,
            @Local(argsOnly = true, ordinal = 0) float xRot,
            @Local(argsOnly = true, ordinal = 1) float yRot,
            @Local(argsOnly = true) IHookDataProvider data) {
        return HookSwap.pick(player, this.hooks, xRot, yRot, data.range());
    }
}
