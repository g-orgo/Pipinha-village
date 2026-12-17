package com.pipinha.curiosfix.mixin;

import com.pipinha.curiosfix.client.ParticleTrace;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Temporary: feeds ParticleTrace. Remove with it after the owner's test session. */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {

    @Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"))
    private void pipinha$traceParticle(Particle particle, CallbackInfo ci) {
        ParticleTrace.onAdd(particle);
    }
}
