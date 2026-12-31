package com.pipinha.skybound.hook.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.logging.LogUtils;
import com.oe.rehooked.data.IHookDataProvider;
import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.handlers.hook.server.SPlayerHookHandler;
import com.pipinha.skybound.hook.HookReplace;
import com.pipinha.skybound.hook.HookSwap;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Shots without Shift keep the old hooks in the air and replace them once the new hook holds. */
@Mixin(SPlayerHookHandler.class)
public abstract class ServerHookHandlerMixin {
    @Unique
    private static final Logger PIPINHA$LOGGER = LogUtils.getLogger();

    @Shadow
    @Final
    private List<HookEntity> hooks;

    @WrapOperation(
            method = "lambda$shootFromRotation$9",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/oe/rehooked/handlers/hook/server/SPlayerHookHandler;removeHook(Lcom/oe/rehooked/entities/hook/HookEntity;)V"))
    private void pipinha$releaseOrKeepOld(
            SPlayerHookHandler handler,
            HookEntity first,
            Operation<Void> original,
            @Local(argsOnly = true) ServerPlayer player,
            @Local(argsOnly = true, ordinal = 0) float xRot,
            @Local(argsOnly = true, ordinal = 1) float yRot,
            @Local(argsOnly = true) IHookDataProvider data) {
        if (!player.isShiftKeyDown()) {
            PIPINHA$LOGGER.info("[hookSwap] shot without Shift, old hooks stay until it catches");
            return;
        }
        int picked = HookSwap.pick(player, this.hooks, xRot, yRot, data.range());
        original.call(handler, this.hooks.get(picked));
    }

    @WrapOperation(
            method = "lambda$shootFromRotation$9",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/oe/rehooked/handlers/hook/server/SPlayerHookHandler;addHook(Lcom/oe/rehooked/entities/hook/HookEntity;)V"))
    private void pipinha$markShot(
            SPlayerHookHandler handler,
            HookEntity hook,
            Operation<Void> original,
            @Local(argsOnly = true) ServerPlayer player) {
        original.call(handler, hook);
        boolean replace = !player.isShiftKeyDown();
        ((HookReplace) (Object) hook).pipinha$setReplaceOnCatch(replace);
        PIPINHA$LOGGER.info("[hookSwap] shot #{} {}", hook.getId(),
                replace ? "replaces old hooks when it catches" : "keeps old hooks (Shift)");
    }
}
