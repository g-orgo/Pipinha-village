package com.pipinha.skybound.kinetic.mixin;

import com.simibubi.create.content.kinetics.KineticNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = KineticNetwork.class, remap = false)
public interface KineticNetworkAccessor {
    @Accessor("unloadedStress")
    float pipinha$getUnloadedStress();

    @Accessor("unloadedStress")
    void pipinha$setUnloadedStress(float stress);

    @Accessor("unloadedCapacity")
    float pipinha$getUnloadedCapacity();

    @Accessor("unloadedCapacity")
    void pipinha$setUnloadedCapacity(float capacity);

    @Accessor("unloadedMembers")
    void pipinha$setUnloadedMembers(int members);
}
