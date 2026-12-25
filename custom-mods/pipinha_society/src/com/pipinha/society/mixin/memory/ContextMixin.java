package com.pipinha.society.mixin.memory;

import com.pipinha.society.memory.SharedClassTable;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import java.util.Map;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Every thread that runs a script has its own Context, and each one described all the Java classes again
// (1.1 million method objects). Contexts of the same script type now share one table.
@Mixin(value = Context.class, remap = false)
public abstract class ContextMixin {
    @Shadow
    @Final
    public ContextFactory factory;

    @Inject(method = "getClassCacheMap", at = @At("HEAD"), cancellable = true)
    private void pipinha$shareClassTable(CallbackInfoReturnable<Map<?, ?>> cir) {
        cir.setReturnValue(((SharedClassTable) factory).pipinha$classTable());
    }
}
