package com.pipinha.society.mixin.memory;

import com.pipinha.society.memory.client.ModelNames;
import java.util.Set;
import net.minecraft.client.resources.model.ModelResourceLocation;
import org.embeddedt.modernfix.neoforge.dynresources.ModelBakeEventHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModelBakeEventHelper.class, remap = false)
public abstract class ModelBakeEventHelperMixin {
    @Shadow
    @Final
    private Set<ModelResourceLocation> topLevelModelLocations;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void pipinha$trackNames(CallbackInfo ci) {
        ModelNames.track(topLevelModelLocations);
    }
}
