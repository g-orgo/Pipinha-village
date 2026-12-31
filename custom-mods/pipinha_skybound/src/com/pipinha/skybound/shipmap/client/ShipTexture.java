package com.pipinha.skybound.shipmap.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.shipmap.ShipPicture;
import dev.ftb.mods.ftbchunks.ColorMapLoader;
import dev.ftb.mods.ftbchunks.client.FTBChunksClientConfig;
import dev.ftb.mods.ftbchunks.client.map.color.BlockColor;
import dev.ftb.mods.ftbchunks.client.map.color.BlockColors;
import dev.ftb.mods.ftbchunks.client.map.color.ColorUtils;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/** A picture of a contraption as a texture, in the colors and with the shadows FTB Chunks gives to the terrain. */
final class ShipTexture {
    /** For the blocks the map leaves out of the terrain (bars, levers), so a contraption made of them still shows. */
    private static final Color4I LEFT_OUT = Color4I.rgb(0x8C8C8C);
    private static int count;

    final ShipPicture picture;
    final ResourceLocation location;

    /** @param place where the contraption is: grass and leaves have the color of the biome */
    ShipTexture(ShipPicture picture, BlockPos place) {
        this.picture = picture;
        this.location = ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "ship_map/" + count++);
        Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(paint(picture, place)));
    }

    void release() {
        Minecraft.getInstance().getTextureManager().release(location);
    }

    private static NativeImage paint(ShipPicture picture, BlockPos place) {
        Color4I[] colors = new Color4I[picture.palette().size()];
        for (int i = 0; i < colors.length; i++) {
            colors[i] = colorOf(picture.palette().get(i), place);
        }
        float shadows = FTBChunksClientConfig.SHADOWS.get().floatValue();
        int width = picture.width();
        short[][] cells = picture.unpack();
        NativeImage image = new NativeImage(width, picture.height(), true);
        for (int v = 0; v < picture.height(); v++) {
            for (int u = 0; u < width; u++) {
                int cell = u + v * width;
                int block = cells[0][cell] & 0xFFFF;
                if (block == 0) {
                    continue;
                }
                int depth = cells[1][cell];
                int before = u == 0 ? -1 : depthAt(cells, cell - 1);
                int above = v == 0 ? -1 : depthAt(cells, cell - width);
                float light = 0.0F;
                if (depth > above || depth > before) {
                    light += shadows;
                }
                if (depth < above || depth < before) {
                    light -= shadows;
                }
                Color4I color = colors[block - 1];
                if (light != 0.0F) {
                    color = ColorUtils.addBrightness(color, light);
                }
                image.setPixelRGBA(u, v, ColorUtils.convertToNative(0xFF000000 | color.rgb()));
            }
        }
        return image;
    }

    /** Outside of the contraption everything is lower. */
    private static int depthAt(short[][] cells, int cell) {
        return cells[0][cell] == 0 ? -1 : cells[1][cell];
    }

    /** Like RenderMapImageTask does for the terrain. */
    private static Color4I colorOf(Block block, BlockPos place) {
        BlockColor source = ColorMapLoader.getBlockColor(BuiltInRegistries.BLOCK.getKey(block));
        if (source.isIgnored()) {
            return LEFT_OUT;
        }
        Color4I color = source.getBlockColor(Minecraft.getInstance().level, place).withAlpha(255);
        if (source == BlockColors.FOLIAGE) {
            color = color.withTint(Color4I.BLACK.withAlpha(FTBChunksClientConfig.FOLIAGE_DARKNESS.get()));
        } else if (source == BlockColors.GRASS) {
            color = color.withTint(Color4I.BLACK.withAlpha(FTBChunksClientConfig.GRASS_DARKNESS.get()));
        }
        if (FTBChunksClientConfig.REDUCED_COLOR_PALETTE.get()) {
            color = ColorUtils.reduce(color);
        }
        float saturation = FTBChunksClientConfig.SATURATION.get().floatValue();
        if (saturation < 1.0F) {
            float[] hsb = new float[3];
            java.awt.Color.RGBtoHSB(color.redi(), color.greeni(), color.bluei(), hsb);
            color = Color4I.hsb(hsb[0], hsb[1] * saturation, hsb[2]);
        }
        return color;
    }
}
