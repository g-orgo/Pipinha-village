package com.pipinha.skybound.shipmap.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.shipmap.ShipMapNetwork;
import com.pipinha.skybound.shipmap.ShipMapNetwork.Part;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import javax.annotation.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3d;

/** The contraptions drawn on the maps of FTB Chunks, from above, in their place, size and turn. */
@EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
public final class ShipDrawings {
    private static final Map<UUID, ShipPart> PARTS = new HashMap<>();
    private static final Map<UUID, List<ShipPart>> SHIPS = new HashMap<>();

    /** A rectangle of the world, in blocks. */
    public record Area(double minX, double minZ, double maxX, double maxZ) {
        public double middleX() {
            return (minX + maxX) / 2.0;
        }

        public double middleZ() {
            return (minZ + maxZ) / 2.0;
        }

        public double width() {
            return maxX - minX;
        }

        public double height() {
            return maxZ - minZ;
        }
    }

    private ShipDrawings() {
    }

    public static void accept(ShipMapNetwork.Places places) {
        Set<UUID> listed = new HashSet<>();
        SHIPS.clear();
        for (Part part : places.parts()) {
            listed.add(part.id());
            ShipPart known = PARTS.computeIfAbsent(part.id(), id -> new ShipPart());
            known.moveTo(part);
            SHIPS.computeIfAbsent(part.ship(), id -> new ArrayList<>()).add(known);
        }
        PARTS.entrySet().removeIf(entry -> {
            if (listed.contains(entry.getKey())) {
                return false;
            }
            entry.getValue().release();
            return true;
        });
    }

    public static void accept(ShipMapNetwork.Picture picture) {
        ShipPart part = PARTS.get(picture.part());
        if (part != null) {
            part.show(picture.picture());
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        PARTS.values().forEach(ShipPart::release);
        PARTS.clear();
        SHIPS.clear();
    }

    /** What the drawing of a contraption covers, with what is mounted on it. Null before its picture arrives. */
    @Nullable
    public static Area areaOf(UUID ship) {
        double minX = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (ShipPart part : SHIPS.getOrDefault(ship, List.of())) {
            ShipPart.Placed placed = part.placed();
            if (placed == null) {
                continue;
            }
            for (Vector3d corner : placed.corners()) {
                minX = Math.min(minX, corner.x);
                minZ = Math.min(minZ, corner.z);
                maxX = Math.max(maxX, corner.x);
                maxZ = Math.max(maxZ, corner.z);
            }
        }
        return minX > maxX ? null : new Area(minX, minZ, maxX, maxZ);
    }

    /**
     * Draws a contraption right away, over what is there. Depth test and function are the ones the caller set.
     *
     * @param x where the block column 0, 0 of the world would be, in the space of the matrix
     */
    public static void draw(UUID ship, Matrix4f matrix, double x, double y, float z, double pixelsPerBlock, int alpha) {
        for (ShipPart part : SHIPS.getOrDefault(ship, List.of())) {
            ShipPart.Placed placed = part.placed();
            if (placed == null) {
                continue;
            }
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.setShaderTexture(0, placed.texture().location);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            // Seen from its lower side the quad is turned over.
            RenderSystem.disableCull();
            BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            Vector3d[] corners = placed.corners();
            for (int i = 0; i < corners.length; i++) {
                buffer.addVertex(matrix, (float) (x + corners[i].x * pixelsPerBlock), (float) (y + corners[i].z * pixelsPerBlock), z)
                        .setUv(ShipPart.CORNER_U[i], ShipPart.CORNER_V[i])
                        .setColor(255, 255, 255, alpha);
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
            RenderSystem.enableCull();
        }
    }
}
