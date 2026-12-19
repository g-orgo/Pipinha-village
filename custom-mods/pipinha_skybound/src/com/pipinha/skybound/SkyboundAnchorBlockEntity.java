package com.pipinha.skybound;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

public class SkyboundAnchorBlockEntity extends BlockEntity implements BlockEntitySubLevelActor {
    // One working anchor per ship: several springs on one body would add up and shake it
    private static final Map<ServerSubLevel, WeakReference<SkyboundAnchorBlockEntity>> ACTIVE = new WeakHashMap<>();

    private final Vector3d angularVelocity = new Vector3d();
    private final Vector3d impulse = new Vector3d();

    public SkyboundAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(PipinhaSkybound.SKYBOUND_ANCHOR_ENTITY.get(), pos, state);
    }

    @Override
    public void sable$physicsTick(ServerSubLevel ship, RigidBodyHandle body, double dt) {
        if (!isWorkingAnchor(ship)) {
            return;
        }
        MassData mass = ship.getMassTracker();
        if (mass == null || mass.isInvalid()) {
            return;
        }
        body.getAngularVelocity(angularVelocity);
        if (LevelingController.impulse(ship.logicalPose().orientation(), angularVelocity, mass.getInertiaTensor(),
                SkyboundConfig.STIFFNESS.get(), SkyboundConfig.DAMPING.get(),
                SkyboundConfig.MAX_ACCELERATION.get(), dt, impulse)) {
            body.applyAngularImpulse(impulse);
        }
    }

    private boolean isWorkingAnchor(ServerSubLevel ship) {
        synchronized (ACTIVE) {
            WeakReference<SkyboundAnchorBlockEntity> ref = ACTIVE.get(ship);
            SkyboundAnchorBlockEntity current = ref == null ? null : ref.get();
            if (current == null || current.isRemoved()) {
                ACTIVE.put(ship, new WeakReference<>(this));
                return true;
            }
            return current == this;
        }
    }
}
