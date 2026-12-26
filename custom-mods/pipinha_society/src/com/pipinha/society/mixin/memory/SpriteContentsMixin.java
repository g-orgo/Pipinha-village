package com.pipinha.society.mixin.memory;

import com.mojang.blaze3d.platform.NativeImage;
import com.pipinha.society.memory.client.SmallerCopies;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(SpriteContents.class)
public abstract class SpriteContentsMixin implements SmallerCopies {
    @Shadow
    NativeImage[] byMipLevel;

    @Shadow
    private int getFrameCount() {
        throw new AssertionError();
    }

    // The full-size image stays: mods read its pixels. An animated sprite uploads every level each frame.
    @Override
    public long pipinha$dropSmallerCopies() {
        if (byMipLevel.length < 2 || getFrameCount() > 1 || (Object) this.getClass() != SpriteContents.class) return 0;
        NativeImage[] all = byMipLevel;
        byMipLevel = new NativeImage[] {all[0]};
        long freed = 0;
        for (int i = 1; i < all.length; i++) {
            if (all[i] == null || all[i] == all[0]) continue;
            freed += 4L * all[i].getWidth() * all[i].getHeight();
            all[i].close();
        }
        return freed;
    }
}
