package com.pipinha.skybound.shipmap.mixin;

import com.leclowndu93150.create_aeronautics_ftb_chunks.client.map.ShipMapIcon;
import com.mojang.blaze3d.systems.RenderSystem;
import com.pipinha.skybound.biomemap.client.MapView;
import com.pipinha.skybound.shipmap.client.ShipDrawings;
import dev.ftb.mods.ftbchunks.api.client.icon.MapIcon;
import dev.ftb.mods.ftbchunks.client.gui.MapIconWidget;
import dev.ftb.mods.ftbchunks.client.gui.RegionMapPanel;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.Widget;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** On the large map the contraption itself is drawn in the place of its icon. */
@Mixin(value = MapIconWidget.class, remap = false)
public abstract class MapIconWidgetMixin extends Widget {
    private static final double REGION = 512.0;
    /** Smallest area under the mouse, so that the description of a tiny contraption can be read. */
    private static final int HOVER_PIXELS = 6;

    @Shadow
    @Final
    private MapIcon mapIcon;
    @Shadow
    @Final
    private RegionMapPanel regionMapPanel;

    private MapIconWidgetMixin(Panel panel) {
        super(panel);
    }

    @Shadow
    public abstract void updatePosition(float delta);

    @Inject(method = "draw", at = @At("HEAD"), cancellable = true)
    private void pipinha$drawContraption(GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        if (!(mapIcon instanceof ShipMapIcon icon)) {
            return;
        }
        ci.cancel();
        UUID ship = icon.data().subLevelId();
        ShipDrawings.Area area = ShipDrawings.areaOf(ship);
        if (area == null) {
            return;
        }
        MapView view = (MapView) regionMapPanel;
        double pixelsPerBlock = view.pipinha$regionPixels() / REGION;
        setSize(Math.max(HOVER_PIXELS, Mth.ceil(area.width() * pixelsPerBlock)),
                Math.max(HOVER_PIXELS, Mth.ceil(area.height() * pixelsPerBlock)));
        updatePosition(1.0F);
        graphics.flush();
        RenderSystem.disableDepthTest();
        // The corner of the panel is the corner of the smallest region, as for the map tiles.
        ShipDrawings.draw(ship, graphics.pose().last().pose(),
                regionMapPanel.getX() - view.pipinha$minRegionX() * REGION * pixelsPerBlock,
                regionMapPanel.getY() - view.pipinha$minRegionZ() * REGION * pixelsPerBlock, 0.0F, pixelsPerBlock, 255);
        RenderSystem.enableDepthTest();
    }
}
