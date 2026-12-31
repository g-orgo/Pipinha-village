package com.pipinha.skybound.hook.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "dev.matejhozlar.climbableropes.client.ride.RopeRideDispatcher", remap = false)
public interface RopeRideDispatcherInvoker {
    @Invoker("leaveActiveRides")
    static void pipinha$leaveActiveRides() {
        throw new AssertionError();
    }
}
