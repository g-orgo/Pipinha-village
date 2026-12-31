package com.pipinha.skybound.hook.client;

import com.oe.rehooked.entities.hook.HookEntity;
import com.pipinha.skybound.hook.ShipHook;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

/** Where the block held by a hook is drawn in this frame, on Sable and on Create contraptions. */
public final class HookDraw {
    private HookDraw() {
    }

    /** Null when the hook is not on a contraption. */
    @Nullable
    public static Vec3 point(HookEntity hook, float partial) {
        Vec3 point = ((ShipHook) hook).pipinha$grip();
        if (point == null) {
            return null;
        }
        AbstractContraptionEntity contraption = ((ShipHook) hook).pipinha$contraption();
        if (contraption != null) {
            // Create turns by the partial tick, but moves by the whole one.
            Vec3 anchor = contraption.getAnchorVec();
            point = contraption.toGlobalVector(point, partial)
                    .add(contraption.getPrevAnchorVec().lerp(anchor, partial).subtract(anchor));
        }
        SubLevel ship = ((ShipHook) hook).pipinha$ship();
        if (ship instanceof ClientSubLevel drawn) {
            return drawn.renderPose(partial).transformPosition(point);
        }
        return contraption != null && ship == null ? point : null;
    }
}
