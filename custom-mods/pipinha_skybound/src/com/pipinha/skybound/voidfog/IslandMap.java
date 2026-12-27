package com.pipinha.skybound.voidfog;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.logging.LogUtils;
import java.nio.FloatBuffer;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

/**
 * The height of the smoke around the player, on the graphics card: a fine square of 4 km and, under it in the same
 * texture, a coarse one of 16 km. Built in the background when the player moves or new islands load.
 */
final class IslandMap {
    /** Texture unit next to the one of SmokeVolume. */
    private static final int UNIT = 6;
    /** Cells of IslandHeights in each cell of the coarse square. */
    private static final int COARSE = 4;
    /** Cells the player moves before the squares follow. */
    private static final int MOVE = 16;
    private static final long REST_MILLIS = 1500L;

    private static final Logger LOGGER = LogUtils.getLogger();

    private static CompletableFuture<Built> building;
    private static Built shown;
    private static int texture = -1;
    private static int builtChanges = -1;
    private static long builtAt;
    private static int previousTexture;
    private static int previousSampler;
    private static boolean logged;

    private IslandMap() {
    }

    static void clear() {
        IslandHeights.clear();
        shown = null;
        building = null;
        builtChanges = -1;
        logged = false;
    }

    /** False until the first map is there. */
    static boolean update(Vec3 eye, float open) {
        if (building != null && building.isDone()) {
            if (building.isCompletedExceptionally()) {
                building.exceptionally(error -> {
                    LOGGER.error("[voidsmoke] the map of the islands failed", error);
                    return null;
                });
            } else {
                shown = building.join();
                upload(shown);
            }
            building = null;
        }
        int cellX = Math.floorDiv((int) Math.floor(eye.x), IslandHeights.CELL * MOVE) * MOVE;
        int cellZ = Math.floorDiv((int) Math.floor(eye.z), IslandHeights.CELL * MOVE) * MOVE;
        int changes = IslandHeights.changes();
        long now = Util.getMillis();
        boolean moved = shown == null || shown.cellX != cellX || shown.cellZ != cellZ;
        if (building == null && (moved || changes != builtChanges) && now - builtAt >= REST_MILLIS) {
            builtAt = now;
            builtChanges = changes;
            building = CompletableFuture.supplyAsync(() -> build(cellX, cellZ, open), Util.backgroundExecutor());
        }
        return shown != null;
    }

    private static Built build(int cellX, int cellZ, float open) {
        int half = IslandField.SIZE / 2;
        return new Built(cellX, cellZ, IslandHeights.field(cellX - half, cellZ - half, 1, open),
                IslandHeights.field(cellX - half * COARSE, cellZ - half * COARSE, COARSE, open));
    }

    /** Where the eyes are in each square, in cells, and the highest and lowest smoke relative to the eyes. */
    static void setUniforms(ShaderInstance shader, Vec3 eye) {
        double half = IslandField.SIZE / 2.0;
        double fine = IslandHeights.CELL;
        double coarse = fine * COARSE;
        double baseX = shown.cellX * fine;
        double baseZ = shown.cellZ * fine;
        shader.safeGetUniform("MapEye").set((float) ((eye.x - baseX) / fine + half),
                (float) ((eye.z - baseZ) / fine + half), (float) ((eye.x - baseX) / coarse + half),
                (float) ((eye.z - baseZ) / coarse + half));
        shader.safeGetUniform("EyeY").set((float) eye.y);
    }

    static float highest() {
        return shown.highest;
    }

    static float lowest() {
        return shown.lowest;
    }

    /** After the shader is applied and right before drawing, like SmokeVolume. */
    static void bind(int program, String sampler) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT);
        previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        previousSampler = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL33.glBindSampler(UNIT, 0);
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, sampler), UNIT);
        GL13.glActiveTexture(GlStateManager._getActiveTexture());
    }

    static void unbind() {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
        GL33.glBindSampler(UNIT, previousSampler);
        GL13.glActiveTexture(GlStateManager._getActiveTexture());
    }

    private static void upload(Built map) {
        int size = IslandField.SIZE;
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT);
        int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        if (texture < 0) {
            texture = GL11.glGenTextures();
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        // Every upload of the game sets these again, so they are not restored.
        GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        int unpackBuffer = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        FloatBuffer pixels = MemoryUtil.memAllocFloat(map.fine.length * 2);
        try {
            pixels.put(map.fine).put(map.coarse).flip();
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RG32F, size, size * 2, 0, GL30.GL_RG, GL11.GL_FLOAT,
                    pixels);
        } finally {
            MemoryUtil.memFree(pixels);
        }
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, unpackBuffer);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous);
        GL13.glActiveTexture(GlStateManager._getActiveTexture());
        if (!logged && map.land > 0) {
            logged = true;
            LOGGER.info("[voidsmoke] smoke follows the islands: {} land cells in 4 km, rims from {} to {}", map.land,
                    map.lowest, map.highest);
        }
    }

    private static final class Built {
        final int cellX;
        final int cellZ;
        final float[] fine;
        final float[] coarse;
        final float lowest;
        final float highest;
        final int land;

        Built(int cellX, int cellZ, float[] fine, float[] coarse) {
            this.cellX = cellX;
            this.cellZ = cellZ;
            this.fine = fine;
            this.coarse = coarse;
            float low = Float.MAX_VALUE;
            float high = -Float.MAX_VALUE;
            int cells = 0;
            for (float[] field : new float[][] {fine, coarse}) {
                for (int i = 0; i < field.length; i += 2) {
                    // Inland heights hold no visible smoke; without them the march starts closer to it.
                    if (field[i + 1] > -200.0F) {
                        low = Math.min(low, field[i]);
                        high = Math.max(high, field[i]);
                    }
                    if (field == fine && field[i + 1] < 0.0F) {
                        cells++;
                    }
                }
            }
            this.lowest = low;
            this.highest = high;
            this.land = cells;
        }
    }
}
