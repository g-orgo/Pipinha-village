package com.pipinha.skybound.hook.mixin;

import com.simibubi.create.foundation.render.PlayerSkyhookRenderer;
import net.minecraft.client.model.HumanoidModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The pose of who rides a rope of Simulated, which has none of its own and uses the one of Create's chains. */
@Mixin(value = PlayerSkyhookRenderer.class, remap = false)
public interface SkyhookPoseInvoker {
    @Invoker("setHangingPose")
    static void pipinha$setHangingPose(boolean leftHand, HumanoidModel<?> model) {
        throw new AssertionError();
    }
}
