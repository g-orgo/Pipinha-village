package com.pipinha.skybound.npc.mixin;

import com.pipinha.skybound.npc.RiderSeat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Maria sits on the back of the horse. Both sides place the rider, so this one is not client only. */
@Mixin(Entity.class)
public abstract class RiderSeatMixin {
    @Inject(method = "getVehicleAttachmentPoint(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/Vec3;",
            at = @At("RETURN"), cancellable = true)
    private void skybound$sitOnHorse(Entity vehicle, CallbackInfoReturnable<Vec3> cir) {
        if ((Object) this instanceof PathfinderMob mob && RiderSeat.isOnHorse(mob)) {
            cir.setReturnValue(RiderSeat.point(mob));
        }
    }
}
