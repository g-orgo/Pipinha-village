package com.pipinha.skybound.helm.mixin;

import com.simibubi.create.AllSoundEvents;
import dev.simulated_team.simulated.content.blocks.steering_wheel.SteeringWheelBlockEntity;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes the steering wheel knock clearly when it reaches 0 degrees, from either side.
 * Simulated plays that knock at about 9% gain and, coming from the positive side, only when leaving 0.
 */
@Mixin(SteeringWheelBlockEntity.class)
public abstract class SteeringWheelCenterSoundMixin {
    /** Create scales the cranking sound by 0.075, so this lands on full gain (1.0). */
    @Unique
    private static final float PIPINHA$CENTER_VOLUME = 1.0F / 0.075F;
    /** Same pitch Simulated uses for the center knock. */
    @Unique
    private static final float PIPINHA$CENTER_PITCH = 0.5F;
    @Unique
    private static final double PIPINHA$CENTER_DEGREES = 0.5D;
    @Unique
    private static final int PIPINHA$UNKNOWN_SIDE = 2;

    /** -1 or 1 for each side, 0 at the center. */
    @Unique
    private int pipinha$side = PIPINHA$UNKNOWN_SIDE;

    // The second playAt is Simulated's own center knock, replaced by the one below.
    @Redirect(
        method = "tickAudio",
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/AllSoundEvents$SoundEntry;playAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Vec3i;FFZ)V",
            ordinal = 1
        )
    )
    private void pipinha$skipQuietCenter(AllSoundEvents.SoundEntry sound, Level level, Vec3i pos,
                                         float volume, float pitch, boolean fade) {
    }

    @Inject(method = "tickAudio", at = @At("TAIL"))
    private void pipinha$knockAtCenter(CallbackInfo ci) {
        SteeringWheelBlockEntity wheel = (SteeringWheelBlockEntity) (Object) this;
        double degrees = Math.toDegrees(wheel.getRenderAngle(1.0F));
        int side = Math.abs(degrees) < PIPINHA$CENTER_DEGREES ? 0 : (int) Math.signum(degrees);
        int previous = this.pipinha$side;
        this.pipinha$side = side;
        if (previous == PIPINHA$UNKNOWN_SIDE || previous == 0 || side == previous) {
            return;
        }
        AllSoundEvents.CRANKING.playAt(wheel.getLevel(), wheel.getBlockPos(),
            PIPINHA$CENTER_VOLUME, PIPINHA$CENTER_PITCH, true);
    }
}
