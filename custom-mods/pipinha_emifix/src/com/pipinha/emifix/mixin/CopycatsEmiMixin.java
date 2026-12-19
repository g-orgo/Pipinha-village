package com.pipinha.emifix.mixin;

import com.copycatsplus.copycats.compat.recipe_viewers.CopycatsEMI;
import com.pipinha.emifix.DisabledCopycats;
import com.mojang.logging.LogUtils;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.runtime.EmiReloadManager;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CopycatsEMI.refreshItemList runs on the render thread (config sync) and edits EMI's stack list while
 * the EMI worker iterates it, which throws ConcurrentModificationException. Stacks are now hidden once in
 * register(), and refreshItemList only reloads EMI when the disabled set really changed.
 */
@Mixin(targets = "com.copycatsplus.copycats.compat.recipe_viewers.CopycatsEMI", remap = false)
public abstract class CopycatsEmiMixin {
    @Unique
    private static final Logger PIPINHA_LOGGER = LogUtils.getLogger();

    @Inject(method = "register", at = @At("TAIL"), remap = false)
    private void hideDisabledCopycats(EmiRegistry emiRegistry, CallbackInfo ci) {
        DisabledCopycats.refresh();
        emiRegistry.removeEmiStacks(stack -> DisabledCopycats.isHidden(stack.getId()));
        PIPINHA_LOGGER.info("[emifix] Copycats hidden stacks registered: {}", DisabledCopycats.snapshot().size());
    }

    @Inject(method = "refreshItemList", at = @At("HEAD"), cancellable = true, remap = false)
    private static void skipUnsafeRefreshItemList(CallbackInfo ci) {
        boolean changed = CopycatsEMI.REGISTRY != null && DisabledCopycats.refresh();
        if (changed) {
            EmiReloadManager.reload();
        }
        PIPINHA_LOGGER.info("[emifix] refreshItemList replaced by safe path, EMI reload: {}", changed);
        ci.cancel();
    }
}
