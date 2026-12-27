package com.pipinha.freelook.mixin.freecam;

import com.pipinha.freelook.compat.FreecamCompat;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.StatsCounter;
import net.xolt.freecam.config.ModConfig;
import net.xolt.freecam.util.FreeCamera;
import net.xolt.freecam.util.Motion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Freecam's camera is a LocalPlayer that runs the whole player tick, so mods treat it as a real body. Sable
 * collides it with airships (its own collision, which Freecam's "ignore all" does not cover) and plays the fall
 * sound on impact. Here the camera becomes a silent spectator that only follows the movement keys.
 */
@Mixin(FreeCamera.class)
public abstract class FreeCameraMixin extends LocalPlayer {

    private FreeCameraMixin(Minecraft minecraft, ClientLevel level, ClientPacketListener connection, StatsCounter stats,
                            ClientRecipeBook recipeBook, boolean wasShiftKeyDown, boolean wasSprinting) {
        super(minecraft, level, connection, stats, recipeBook, wasShiftKeyDown, wasSprinting);
    }

    @Override
    public void tick() {
        FreecamCompat.setCameraReading(true);
        try {
            this.pipinha$moveCamera();
        } finally {
            FreecamCompat.setCameraReading(false);
        }
    }

    @Unique
    private void pipinha$moveCamera() {
        ModConfig.MovementConfig movement = ModConfig.INSTANCE.movement;
        if (movement.flightMode != ModConfig.FlightMode.DEFAULT) {
            // The "creative" flight needs the vanilla tick, which is free of collision for spectators.
            super.tick();
            return;
        }
        this.noPhysics = true;
        // Reads the movement keys and turns them into this tick's displacement.
        Motion.doMotion((FreeCamera) (Object) this, movement.horizontalSpeed, movement.verticalSpeed);
        this.setPos(this.position().add(this.getDeltaMovement()));
        this.setSprinting(this.input.hasForwardImpulse()
                && (this.isSprinting() || this.minecraft.options.keySprint.isDown()));

        // Hand sway, visible only with Freecam's "show hand".
        this.xBobO = this.xBob;
        this.yBobO = this.yBob;
        this.xBob += (this.getXRot() - this.xBob) * 0.5F;
        this.yBob += (this.getYRot() - this.yBob) * 0.5F;
    }

    @Override
    public boolean isSpectator() {
        return true;
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
    }
}
