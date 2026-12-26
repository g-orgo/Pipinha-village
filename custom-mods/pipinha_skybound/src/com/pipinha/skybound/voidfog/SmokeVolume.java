package com.pipinha.skybound.voidfog;

import com.mojang.blaze3d.platform.GlStateManager;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

/** SmokeNoise on the graphics card. The game only handles 2D textures, so this one is bound by hand. */
final class SmokeVolume {
    /** Texture unit, one the game does not use together with its first three. */
    private static final int UNIT = 7;

    private static CompletableFuture<byte[]> baking;
    private static int texture = -1;
    private static int previousTexture;
    private static int previousSampler;

    private SmokeVolume() {
    }

    /** The first call starts the work in the background; true once the texture is there. */
    static boolean ready() {
        if (texture >= 0) {
            return true;
        }
        if (baking == null) {
            baking = CompletableFuture.supplyAsync(SmokeNoise::bake, Util.backgroundExecutor());
        }
        if (!baking.isDone() || baking.isCompletedExceptionally()) {
            return false;
        }
        upload(baking.join());
        baking = null;
        return true;
    }

    /**
     * Binds the noise and points the sampler of the program to it. To be called after the shader is applied, right
     * before drawing: other rendering mods change the units behind the back of the game, whose record of the active
     * one cannot be trusted here.
     */
    static void bind(int program, String sampler) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT);
        previousTexture = GL11.glGetInteger(GL12.GL_TEXTURE_BINDING_3D);
        previousSampler = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, texture);
        GL33.glBindSampler(UNIT, 0);
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, sampler), UNIT);
        GL13.glActiveTexture(GlStateManager._getActiveTexture());
    }

    static void unbind() {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, previousTexture);
        GL33.glBindSampler(UNIT, previousSampler);
        GL13.glActiveTexture(GlStateManager._getActiveTexture());
    }

    /** For the log, between bind and unbind: a mean of 0 or a unit without the texture is a sea with no shape. */
    static String describe(int program, String sampler) {
        int location = GL20.glGetUniformLocation(program, sampler);
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT);
        int bound = GL11.glGetInteger(GL12.GL_TEXTURE_BINDING_3D);
        float[] mean = new float[1];
        int packBuffer = GL11.glGetInteger(GL21.GL_PIXEL_PACK_BUFFER_BINDING);
        GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
        GL11.glGetTexImage(GL12.GL_TEXTURE_3D, Integer.numberOfTrailingZeros(SmokeNoise.SIZE), GL11.GL_RED,
                GL11.GL_FLOAT, mean);
        GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, packBuffer);
        GL13.glActiveTexture(GlStateManager._getActiveTexture());
        return "noise texture " + texture + " (bound " + bound + ", mean " + mean[0] + "), sampler " + location
                + " on unit " + (location < 0 ? -1 : GL20.glGetUniformi(program, location)) + ", program " + program
                + " (current " + GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) + ")";
    }

    private static void upload(byte[] noise) {
        texture = GL11.glGenTextures();
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT);
        int previous = GL11.glGetInteger(GL12.GL_TEXTURE_BINDING_3D);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, texture);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        // Every upload of the game sets these again, so they are not restored.
        GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 1);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GlStateManager._pixelStore(GL12.GL_UNPACK_IMAGE_HEIGHT, 0);
        GlStateManager._pixelStore(GL12.GL_UNPACK_SKIP_IMAGES, 0);
        int unpackBuffer = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        ByteBuffer pixels = MemoryUtil.memAlloc(noise.length);
        try {
            pixels.put(noise).flip();
            GL12.glTexImage3D(GL12.GL_TEXTURE_3D, 0, GL30.GL_R8, SmokeNoise.SIZE, SmokeNoise.SIZE, SmokeNoise.SIZE, 0,
                    GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, pixels);
        } finally {
            MemoryUtil.memFree(pixels);
        }
        GL30.glGenerateMipmap(GL12.GL_TEXTURE_3D);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, unpackBuffer);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, previous);
        GL13.glActiveTexture(GlStateManager._getActiveTexture());
    }
}
