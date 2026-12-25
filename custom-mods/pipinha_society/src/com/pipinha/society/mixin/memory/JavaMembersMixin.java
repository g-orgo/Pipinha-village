package com.pipinha.society.mixin.memory;

import dev.latvian.mods.rhino.JavaMembers;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Calls with an explicit signature, like obj["name(java.lang.String)"], add entries while scripts run,
// so the maps must be safe now that threads share them.
@Mixin(value = JavaMembers.class, remap = false)
public abstract class JavaMembersMixin {
    @Shadow
    @Final
    @Mutable
    private Map<String, Object> members;
    @Shadow
    @Final
    @Mutable
    private Map<String, Object> staticMembers;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void pipinha$concurrentMembers(CallbackInfo ci) {
        members = new ConcurrentHashMap<>(members);
        staticMembers = new ConcurrentHashMap<>(staticMembers);
    }
}
