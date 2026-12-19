package com.pipinha.skybound;

import org.joml.Matrix3dc;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Damped spring that turns the local up axis of a body back to the world up axis.
 * Only pitch and roll are driven; the world Y part of the spin (yaw) is never touched.
 */
public final class LevelingController {
    private static final double REST = 1.0e-3;

    private LevelingController() {
    }

    /**
     * @param orientation     local to world rotation
     * @param angularVelocity world angular velocity [rad/s]
     * @param inertia         local inertia tensor
     * @param dest            receives the local angular impulse for this step
     * @return false when the body is already level and steady, so it may fall asleep
     */
    public static boolean impulse(Quaterniondc orientation, Vector3dc angularVelocity, Matrix3dc inertia,
                                  double stiffness, double damping, double maxAcceleration, double dt, Vector3d dest) {
        Vector3d up = orientation.transform(new Vector3d(0, 1, 0));
        // up x worldUp: horizontal axis that rotates the body back to level
        Vector3d axis = new Vector3d(-up.z, 0, up.x);
        double sin = axis.length();
        double angle = Math.atan2(sin, up.y);
        if (sin > 1.0e-6) {
            axis.div(sin);
        } else {
            // Level, or exactly upside down: any horizontal axis works
            axis.set(1, 0, 0);
        }

        double spinX = angularVelocity.x();
        double spinZ = angularVelocity.z();
        if (angle < REST && spinX * spinX + spinZ * spinZ < REST * REST) {
            dest.zero();
            return false;
        }

        dest.set(axis).mul(stiffness * angle).sub(damping * spinX, 0, damping * spinZ);
        double length = dest.length();
        if (length > maxAcceleration) {
            dest.mul(maxAcceleration / length);
        }
        orientation.transformInverse(dest);
        inertia.transform(dest).mul(dt);
        return dest.isFinite();
    }
}
