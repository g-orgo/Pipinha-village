package com.pipinha.freelook.mixin.ss;

import com.github.exopandora.shouldersurfing.api.client.world.phys.PickContext;
import com.github.exopandora.shouldersurfing.client.world.phys.ObjectPicker;
import com.pipinha.freelook.compat.SableCompat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A block of a contraption is hit in its plot, millions of blocks away. Measured from there, the aim reached
 * the entities behind the hull. Sable has this fix for the class Shoulder Surfing had before 5.3.
 */
@Mixin(value = ObjectPicker.class, remap = false)
public abstract class ObjectPickerMixin {

    @Redirect(
            method = "pick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
    private double pipinha$distanceInWorld(
            Vec3 from, Vec3 to, PickContext context, double interactionRange, float partialTick, Player player) {
        return SableCompat.isLoaded() ? SableCompat.distance(player.level(), from, to) : from.distanceTo(to);
    }
}
