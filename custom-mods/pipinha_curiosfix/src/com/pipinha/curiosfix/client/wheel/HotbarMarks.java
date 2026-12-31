package com.pipinha.curiosfix.client.wheel;

import com.pipinha.curiosfix.wheel.HandLinks;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Marks the hotbar slots in use by the Curios wheel with the same art and position Create gives to
 * toolbox items (ToolboxHandlerClient.renderOverlay). Always the lit version: the Curios slot is never
 * out of range. The layer id is listed in autohidehud-client.toml, so it hides with the hotbar.
 */
public final class HotbarMarks {

    /** Holds Create's TOOLBELT_HOTBAR_ON and TOOLBELT_SELECTED_ON. */
    private static final ResourceLocation WIDGETS =
            ResourceLocation.fromNamespaceAndPath("create", "textures/gui/widgets.png");

    private HotbarMarks() {
    }

    public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath("pipinha_curiosfix", "hotbar_marks"), HotbarMarks::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR
                || !HandLinks.hasLinks(player)) {
            return;
        }
        int left = graphics.guiWidth() / 2 - 90;
        int top = graphics.guiHeight() - 23;
        for (int i = 0; i < 9; i++) {
            if (!HandLinks.isLocked(player, i)) {
                continue;
            }
            if (player.getInventory().selected == i) {
                graphics.blit(WIDGETS, left + 20 * i - 1, top + 1, 22, 155, 22, 22);
            } else {
                graphics.blit(WIDGETS, left + 20 * i, top, 20, 130, 20, 24);
            }
        }
    }
}
