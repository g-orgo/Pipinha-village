package com.pipinha.skybound.skyloop.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * One puff that climbs around a player, from the feet to the head. Hidden from the player's own first person view.
 * The place is worked out while drawing: Particle Core ticks particles in another thread, and the player falls fast.
 */
final class BodySmoke extends TextureSheetParticle {
    private static final int PUFFS = 72;
    /** The body is swallowed before the screen, so it can be seen in third person. */
    private static final float BODY_LEAD = 0.3F;
    private static final int MIN_SKY_LIGHT = 12;

    private final SkyLoopSmoke.Wrap wrap;
    private final float phase;
    private final float speed;
    private final float angle;
    private final float radius;
    private final float size;

    private BodySmoke(ClientLevel level, SkyLoopSmoke.Wrap wrap, int puff) {
        super(level, wrap.player.getX(), wrap.player.getY(), wrap.player.getZ());
        this.wrap = wrap;
        this.phase = SkyLoopSmoke.random(puff, 1);
        this.speed = 0.02F + 0.02F * SkyLoopSmoke.random(puff, 2);
        this.angle = Mth.TWO_PI * SkyLoopSmoke.random(puff, 3);
        this.radius = 0.15F + 0.5F * SkyLoopSmoke.random(puff, 4);
        this.size = 0.4F + 0.25F * SkyLoopSmoke.random(puff, 5);
        float shade = 0.82F + 0.18F * SkyLoopSmoke.random(puff, 6);
        this.setColor(shade, shade, shade);
        this.setSprite(SkyLoopSmoke.sprite(SkyLoopSmoke.random(puff, 7)));
        this.hasPhysics = false;
    }

    static List<BodySmoke> surround(ClientLevel level, SkyLoopSmoke.Wrap wrap) {
        List<BodySmoke> puffs = new ArrayList<>(PUFFS);
        for (int puff = 0; puff < PUFFS; puff++) {
            BodySmoke smoke = new BodySmoke(level, wrap, puff);
            puffs.add(smoke);
            Minecraft.getInstance().particleEngine.add(smoke);
        }
        return puffs;
    }

    /** Keeps the puff near the player, or particles far from the camera would be skipped after the teleport. */
    void follow() {
        this.setPos(this.wrap.player.getX(), this.wrap.player.getY(), this.wrap.player.getZ());
    }

    @Override
    public void tick() {
        if (this.wrap.over || this.wrap.amount(0.0F) <= 0.0F && this.wrap.amount(1.0F) <= 0.0F) {
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (camera.getEntity() == this.wrap.player && !camera.isDetached()
                || minecraft.player != null && this.wrap.player.isInvisibleTo(minecraft.player)) {
            return;
        }
        float body = Math.min(1.0F, this.wrap.amount(partialTick) / BODY_LEAD);
        float time = this.wrap.age + partialTick;
        float climb = Mth.frac(this.phase + time * this.speed);
        // Puffs higher than the smoke has reached are not there yet.
        float reached = SkyLoopSmoke.smooth((body * 1.3F - climb) / 0.3F);
        float ends = Math.min(1.0F, Math.min(climb, 1.0F - climb) * 6.0F);
        this.alpha = reached * ends;
        if (this.alpha < 0.02F) {
            return;
        }
        this.quadSize = this.size * (0.6F + 0.4F * reached);
        float turn = this.angle + time * 0.06F;
        this.x = Mth.lerp(partialTick, this.wrap.player.xOld, this.wrap.player.getX()) + Mth.cos(turn) * this.radius;
        this.y = Mth.lerp(partialTick, this.wrap.player.yOld, this.wrap.player.getY())
                + (climb * 1.25F - 0.1F) * this.wrap.player.getBbHeight();
        this.z = Mth.lerp(partialTick, this.wrap.player.zOld, this.wrap.player.getZ()) + Mth.sin(turn) * this.radius;
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        super.render(buffer, camera, partialTick);
    }

    @Override
    protected int getLightColor(float partialTick) {
        int light = super.getLightColor(partialTick);
        if (this.y >= this.level.getMinBuildHeight()) {
            return light;
        }
        // Below the world there is no light data under an island, and the smoke would be black.
        return LightTexture.pack(LightTexture.block(light), Math.max(LightTexture.sky(light), MIN_SKY_LIGHT));
    }

    @Override
    public AABB getRenderBoundingBox(float partialTick) {
        return this.wrap.player.getBoundingBox().inflate(4.0);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
