package com.pipinha.skybound.vacuum.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.skybound.vacuum.VacuumSky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Thunder is multiplied by this value, so it fades out as well. The server keeps its own weather. */
@Mixin(Level.class)
public abstract class ClientRainMixin {
    @ModifyReturnValue(method = "getRainLevel", at = @At("RETURN"))
    private float skybound$noWeatherInVacuum(float rain, float partialTick) {
        return rain > 0.0F && (Object) this instanceof ClientLevel ? rain * VacuumSky.weather(partialTick) : rain;
    }
}
