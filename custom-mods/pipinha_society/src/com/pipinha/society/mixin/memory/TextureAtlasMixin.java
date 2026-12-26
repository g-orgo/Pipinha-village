package com.pipinha.society.mixin.memory;

import com.pipinha.society.memory.client.SmallerCopies;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public abstract class TextureAtlasMixin {
    @Shadow
    @Final
    private ResourceLocation location;

    @Inject(method = "upload", at = @At("RETURN"))
    private void pipinha$dropSmallerCopies(SpriteLoader.Preparations preparations, CallbackInfo ci) {
        long freed = 0;
        for (TextureAtlasSprite sprite : preparations.regions().values()) {
            if ((Object) sprite.contents() instanceof SmallerCopies copies) freed += copies.pipinha$dropSmallerCopies();
        }
        if (freed >= 1 << 20) {
            LoggerFactory.getLogger("pipinha_society").info("[memFix] {}: {} MB of reduced textures freed after upload", location, freed >> 20);
        }
    }
}
