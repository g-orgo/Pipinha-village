package com.pipinha.skybound.biomemap.client;

import com.pipinha.skybound.biomemap.BiomeForecast;
import com.pipinha.skybound.biomemap.BiomeMapNetwork;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.Widget;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** Names of the biomes over the large map, explored or not, below the waypoints and the other icons. */
public final class BiomeNames extends Widget {
    private static final int REGION = 512;
    /** The grid never has cells smaller than this many pixels. */
    private static final int CELL_PIXELS = 8;
    /** The grid grows by about this many pixels at a time, so the names stay still while the map is dragged. */
    private static final int SNAP_PIXELS = 64;
    private static final long POLL_MILLIS = 250L;
    private static final long RETRY_MILLIS = 5000L;
    private static final int COLOR = 0xFFFFFFFF;
    private static final int OUTLINE = 0xFF202020;
    private static final int LIGHT = 0xF000F0;

    private final MapView view;
    private Grid grid;
    private int changes;
    private List<LabelLayout.Label> labels = List.of();
    private long polled;
    private List<Long> asked = List.of();
    private long askedAt;

    public BiomeNames(Panel panel) {
        super(panel);
        view = (MapView) panel;
    }

    /** A rectangle of cells that covers the screen. */
    private record Grid(ResourceKey<Level> dimension, int step, int pixels, int x, int z, int width, int height) {
    }

    /** It has no size, so it is never under the mouse, but it is always drawn. */
    @Override
    public boolean collidesWith(int x, int y, int w, int h) {
        return true;
    }

    @Override
    public void draw(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
        Grid visible = visible();
        if (!visible.equals(grid)) {
            if (grid == null || grid.step != visible.step || grid.dimension != visible.dimension) {
                asked = List.of();
            }
            grid = visible;
            polled = 0L;
            changes = -1;
        }
        long now = System.currentTimeMillis();
        if (now - polled >= POLL_MILLIS) {
            polled = now;
            ExploredBiomes.read(grid.dimension, (long) grid.x * grid.step, (long) grid.z * grid.step,
                    (long) (grid.x + grid.width) * grid.step, (long) (grid.z + grid.height) * grid.step);
            askForMissing(now);
        }
        int newest = ForecastCache.changes() + ExploredBiomes.changes();
        if (newest != changes) {
            changes = newest;
            labels = LabelLayout.place(cells(), grid.width, grid.height, grid.pixels,
                    biome -> Minecraft.getInstance().font.width(name(biome)));
        }
        // This widget sits on the corner of the scrolled area, which is where the smallest region starts.
        double pixelsPerBlock = view.pipinha$regionPixels() / (double) REGION;
        int left = x + Mth.floor(((double) grid.x * grid.step - (double) view.pipinha$minRegionX() * REGION) * pixelsPerBlock);
        int top = y + Mth.floor(((double) grid.z * grid.step - (double) view.pipinha$minRegionZ() * REGION) * pixelsPerBlock);
        drawLabels(graphics, left, top);
    }

    private Grid visible() {
        int regionPixels = view.pipinha$regionPixels();
        int step = Mth.clamp(CELL_PIXELS * REGION / regionPixels, BiomeForecast.MIN_STEP, BiomeForecast.MAX_STEP);
        int pixels = Math.max(1, step * regionPixels / REGION);
        int snap = Mth.clamp(SNAP_PIXELS / pixels, 1, 8);
        double cornerX = parent.getScrollX() / pixels + (double) view.pipinha$minRegionX() * REGION / step;
        double cornerZ = parent.getScrollY() / pixels + (double) view.pipinha$minRegionZ() * REGION / step;
        int x = Mth.floor(cornerX / snap) * snap;
        int z = Mth.floor(cornerZ / snap) * snap;
        int endX = Mth.ceil((cornerX + (double) parent.width / pixels) / snap) * snap;
        int endZ = Mth.ceil((cornerZ + (double) parent.height / pixels) / snap) * snap;
        return new Grid(view.pipinha$dimension(), step, pixels, x, z, Math.max(1, endX - x), Math.max(1, endZ - z));
    }

    private int[] cells() {
        int[] cells = new int[grid.width * grid.height];
        int size = BiomeForecast.CELLS;
        for (int tileZ = Math.floorDiv(grid.z, size); tileZ * size < grid.z + grid.height; tileZ++) {
            for (int tileX = Math.floorDiv(grid.x, size); tileX * size < grid.x + grid.width; tileX++) {
                short[] tile = ForecastCache.tile(grid.dimension, grid.step, tileX, tileZ);
                for (int z = Math.max(grid.z, tileZ * size); z < Math.min(grid.z + grid.height, (tileZ + 1) * size); z++) {
                    for (int x = Math.max(grid.x, tileX * size); x < Math.min(grid.x + grid.width, (tileX + 1) * size); x++) {
                        int seen = ExploredBiomes.at(grid.dimension, x * grid.step + grid.step / 2,
                                z * grid.step + grid.step / 2);
                        cells[x - grid.x + (z - grid.z) * grid.width] = seen != ExploredBiomes.UNKNOWN ? seen
                                : tile == null ? ForecastCache.NOTHING
                                : tile[Math.floorMod(x, size) + Math.floorMod(z, size) * size];
                    }
                }
            }
        }
        return cells;
    }

    /** Asks for the tiles of the screen that did not arrive, from the middle of the screen out. */
    private void askForMissing(long now) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null || !connection.hasChannel(BiomeMapNetwork.Request.TYPE)) {
            return;
        }
        int size = BiomeForecast.CELLS;
        List<Long> missing = new ArrayList<>();
        for (int z = Math.floorDiv(grid.z, size); z * size < grid.z + grid.height; z++) {
            for (int x = Math.floorDiv(grid.x, size); x * size < grid.x + grid.width; x++) {
                if (ForecastCache.tile(grid.dimension, grid.step, x, z) == null) {
                    missing.add(BiomeMapNetwork.tileKey(x, z));
                }
            }
        }
        // Nothing new to ask for while the last request is being answered.
        if (missing.isEmpty() || now - askedAt < RETRY_MILLIS && asked.containsAll(missing)) {
            return;
        }
        double middleX = (grid.x + grid.width / 2.0) / size - 0.5;
        double middleZ = (grid.z + grid.height / 2.0) / size - 0.5;
        missing.sort(Comparator.comparingDouble(tile ->
                Math.hypot(BiomeMapNetwork.tileX(tile) - middleX, BiomeMapNetwork.tileZ(tile) - middleZ)));
        asked = List.copyOf(missing.subList(0, Math.min(missing.size(), BiomeMapNetwork.MAX_TILES)));
        askedAt = now;
        PacketDistributor.sendToServer(new BiomeMapNetwork.Request(grid.dimension, grid.step, asked));
    }

    /** Without a depth test and without writing depth: over the map, and the icons drawn later go over the names. */
    private void drawLabels(GuiGraphics graphics, int left, int top) {
        graphics.flush();
        Font font = Minecraft.getInstance().font;
        for (LabelLayout.Label label : labels) {
            Component name = name(label.biome());
            int x = left + label.x() - font.width(name) / 2;
            int y = top + label.y() - LabelLayout.LINE / 2;
            drawText(graphics, font, name, x - 1, y, OUTLINE);
            drawText(graphics, font, name, x + 1, y, OUTLINE);
            drawText(graphics, font, name, x, y - 1, OUTLINE);
            drawText(graphics, font, name, x, y + 1, OUTLINE);
            drawText(graphics, font, name, x, y, COLOR);
        }
        graphics.flush();
    }

    private static void drawText(GuiGraphics graphics, Font font, Component text, int x, int y, int color) {
        font.drawInBatch(text, x, y, color, false, graphics.pose().last().pose(), graphics.bufferSource(),
                Font.DisplayMode.SEE_THROUGH, 0, LIGHT);
    }

    private static Component name(int biome) {
        return Component.translatable(ForecastCache.biome(biome).toLanguageKey("biome"));
    }
}
