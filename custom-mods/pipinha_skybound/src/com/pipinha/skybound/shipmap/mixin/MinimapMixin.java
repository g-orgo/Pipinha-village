package com.pipinha.skybound.shipmap.mixin;

import com.leclowndu93150.create_aeronautics_ftb_chunks.client.map.ShipMapIcon;
import com.llamalad7.mixinextras.sugar.Local;
import com.pipinha.skybound.shipmap.client.ShipDrawings;
import dev.ftb.mods.ftbchunks.client.FTBChunksClient;
import dev.ftb.mods.ftbchunks.client.map.MapDimension;
import java.util.UUID;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the contraptions on the minimap, right after the terrain: the same turn, and cut by the same round edge. */
@Mixin(value = FTBChunksClient.class, remap = false)
public abstract class MinimapMixin {
    /** A little behind the terrain, or rounding could hide it: the edge only lets through what is not in front of it. */
    private static final float BEHIND = -0.05F;

    /** The first drawing is the round mask, the second is the terrain. */
    @Inject(method = "renderHud", at = @At(value = "INVOKE", ordinal = 1, shift = At.Shift.AFTER,
            target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V"))
    private void pipinha$drawContraptions(GuiGraphics graphics, DeltaTracker tickDelta, CallbackInfo ci,
            @Local(name = "playerX") double playerX, @Local(name = "playerZ") double playerZ,
            @Local(name = "scale") float scale, @Local(name = "zoom") float zoom, @Local(name = "size") int size,
            @Local(name = "alpha") int alpha, @Local(name = "m") Matrix4f matrix, @Local(name = "dim") MapDimension dimension) {
        double pixelsPerBlock = scale * zoom;
        // The square minimap shows its corners too.
        double reach = size / pixelsPerBlock;
        for (ShipMapIcon icon : ShipIconsAccessor.pipinha$icons().values()) {
            if (!icon.data().dimension().equals(dimension.dimension.location())) {
                continue;
            }
            UUID ship = icon.data().subLevelId();
            ShipDrawings.Area area = ShipDrawings.areaOf(ship);
            if (area != null && area.maxX() > playerX - reach && area.minX() < playerX + reach
                    && area.maxZ() > playerZ - reach && area.minZ() < playerZ + reach) {
                ShipDrawings.draw(ship, matrix, -playerX * pixelsPerBlock, -playerZ * pixelsPerBlock, BEHIND, pixelsPerBlock, alpha);
            }
        }
    }
}
