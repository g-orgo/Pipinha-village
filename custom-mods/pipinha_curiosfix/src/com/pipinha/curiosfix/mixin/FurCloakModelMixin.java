package com.pipinha.curiosfix.mixin;

import com.pipinha.curiosfix.client.WornPose;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wilder Nature's fur cloak copies the torso's rotation but sits at a fixed point, so it comes off the
 * shoulders when an animation moves or turns the torso. The offsets below give the mod's own position in
 * the vanilla standing and crouching poses.
 */
@Pseudo
@Mixin(targets = "net.satisfy.wildernature.client.model.armor.FurCloakModel")
public abstract class FurCloakModelMixin {

    @Shadow
    @Final
    private ModelPart chestplate;

    @Inject(method = "syncToBody(Lnet/minecraft/client/model/geom/ModelPart;Z)V", at = @At("TAIL"))
    private void pipinha$followBody(ModelPart body, boolean crouching, CallbackInfo ci) {
        if (crouching) {
            WornPose.placeOnBody(chestplate, body, 8.0F, 1.108F, -2.144F);
        } else {
            WornPose.placeOnBody(chestplate, body, 8.0F, 2.5F, -2.0F);
        }
        WornPose.logOnce("FurCloakModel");
    }
}
