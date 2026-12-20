package com.pipinha.cinematictoms.mixin.ship;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface MainCameraAccessor {
    @Mutable
    @Accessor("mainCamera")
    void pipinha$setMainCamera(Camera camera);
}
