package com.pipinha.freelook.shoulder;

import com.github.exopandora.shouldersurfing.api.math.Vec2f;

/** Turning the Shoulder Surfing camera from outside, without the player and at once. */
public interface CameraTurn {

    void pipinha$turnBy(float xRot, float yRot);

    Vec2f pipinha$rotation();

    void pipinha$setRotation(Vec2f rotation);
}
