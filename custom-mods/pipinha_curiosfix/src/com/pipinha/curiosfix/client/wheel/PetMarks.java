package com.pipinha.curiosfix.client.wheel;

import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Icon above the mobs the player's pets were told to attack. */
public final class PetMarks {

    private static final RenderType TYPE = RenderType.textSeeThrough(WheelDraw.icon("mark"));
    private static final float HALF_SIZE = 0.3F;
    /** Clears the name tag, which sits half a block above the head. */
    private static final double ABOVE_HEAD = 1.1D;
    private static final Set<Integer> MARKED = ConcurrentHashMap.newKeySet();
    private static ClientLevel level;

    private PetMarks() {
    }

    /** Called by kubejs/client_scripts/petWheel.js when an attack order starts or ends. */
    public static void set(int entityId, boolean on) {
        syncLevel();
        if (on) {
            MARKED.add(entityId);
        } else {
            MARKED.remove(entityId);
        }
    }

    static void clear() {
        MARKED.clear();
    }

    /** Entity ids only mean something in their own level. */
    private static void syncLevel() {
        ClientLevel current = Minecraft.getInstance().level;
        if (level != current) {
            clear();
            level = current;
        }
    }

    /** After the whole level, so shader packs neither shade it nor cast its shadow. */
    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        syncLevel();
        if (MARKED.isEmpty() || mc.level == null || mc.options.hideGui) {
            return;
        }
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (Iterator<Integer> it = MARKED.iterator(); it.hasNext();) {
            Entity mob = mc.level.getEntity(it.next());
            if (mob == null) {
                continue;
            }
            if (!mob.isAlive()) {
                it.remove();
                continue;
            }
            Vec3 at = mob.getPosition(partial).subtract(camera);
            PoseStack pose = new PoseStack();
            pose.mulPose(event.getModelViewMatrix());
            pose.translate(at.x, at.y + mob.getBbHeight() + ABOVE_HEAD, at.z);
            pose.mulPose(event.getCamera().rotation());
            quad(buffers.getBuffer(TYPE), pose.last().pose());
        }
        buffers.endBatch(TYPE);
    }

    private static void quad(VertexConsumer buffer, Matrix4f pose) {
        vertex(buffer, pose, -HALF_SIZE, HALF_SIZE, 0F, 0F);
        vertex(buffer, pose, -HALF_SIZE, -HALF_SIZE, 0F, 1F);
        vertex(buffer, pose, HALF_SIZE, -HALF_SIZE, 1F, 1F);
        vertex(buffer, pose, HALF_SIZE, HALF_SIZE, 1F, 0F);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f pose, float x, float y, float u, float v) {
        buffer.addVertex(pose, x, y, 0F).setColor(-1).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }
}
