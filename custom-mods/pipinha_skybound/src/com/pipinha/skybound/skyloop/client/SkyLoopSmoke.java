package com.pipinha.skybound.skyloop.client;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.voidfog.VoidWorlds;
import com.pipinha.skybound.hull.CreateDecks;
import dev.ryanhcode.sable.Sable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

/**
 * Campfire smoke of the Sky Loop (kubejs voidFall.js): it swallows whoever falls into the void and
 * lets go at the top of the sky. Read only from the positions the client already has, for every player in sight.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
public final class SkyLoopSmoke {
    /** Same depth as VOID_FALL_DEPTH in voidFall.js: the smoke is complete when the teleport comes. */
    private static final double RESCUE_DEPTH = 56.0;
    /** Blocks above the bottom of the world where a free fall starts to smoke. In the islands, y 40. */
    private static final double ISLANDS_START = 104.0;
    private static final double OTHER_START = 40.0;
    /** Blocks per tick. Slower than this (gliding, creative flight) only smokes below the world. */
    private static final double FREE_FALL = 1.0;
    private static final double RESCUE_JUMP = 40.0;
    private static final double RESCUE_DRIFT = 48.0;
    /** A jump on a deck leaves the ground for about 12 ticks. */
    private static final int ABOARD_TICKS = 20;
    private static final float GATHER = 0.1F;
    private static final float RELEASE = 1.0F / 40.0F;
    private static final int SPRITES = 12;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<UUID, Wrap> WRAPS = new HashMap<>();
    private static ClientLevel lastLevel;

    private SkyLoopSmoke() {
    }

    /** Smoke around one player, from 0 (none) to 1 (swallowed). */
    static final class Wrap {
        final AbstractClientPlayer player;
        volatile boolean over;
        int age;
        private Vec3 last;
        private int sinceAboard = ABOARD_TICKS;
        private boolean onCreate;
        private float previous;
        private float current;
        private List<BodySmoke> puffs = List.of();

        Wrap(AbstractClientPlayer player) {
            this.player = player;
            this.last = player.position();
        }

        float amount(float partialTick) {
            return Mth.lerp(partialTick, this.previous, this.current);
        }
    }

    static Wrap of(AbstractClientPlayer player) {
        return player == null ? null : WRAPS.get(player.getUUID());
    }

    /** One of the 12 textures of the vanilla campfire smoke. */
    static TextureAtlasSprite sprite(float random) {
        TextureAtlas atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager()
                .getTexture(TextureAtlas.LOCATION_PARTICLES);
        return atlas.getSprite(ResourceLocation.withDefaultNamespace("big_smoke_" + Math.min(SPRITES - 1, (int) (random * SPRITES))));
    }

    /** Fixed random number from 0 to 1 for each puff. */
    static float random(int puff, int salt) {
        return (float) Mth.frac(Math.sin(puff * 12.9898 + salt * 78.233) * 43758.5453);
    }

    static float smooth(float value) {
        float x = Mth.clamp(value, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != lastLevel) {
            WRAPS.values().forEach(wrap -> wrap.over = true);
            WRAPS.clear();
            lastLevel = level;
        }
        if (level == null || minecraft.isPaused()) {
            return;
        }
        WRAPS.values().removeIf(wrap -> {
            wrap.over = wrap.player.isRemoved() || !wrap.player.isAlive();
            return wrap.over;
        });
        for (AbstractClientPlayer player : level.players()) {
            if (player.isAlive() && !player.isRemoved()) {
                tick(level, WRAPS.computeIfAbsent(player.getUUID(), id -> new Wrap(player)));
            }
        }
    }

    private static void tick(ClientLevel level, Wrap wrap) {
        Vec3 now = wrap.player.position();
        Vec3 moved = now.subtract(wrap.last);
        boolean rescued = wrap.last.y < level.getMinBuildHeight() && moved.y > RESCUE_JUMP
                && moved.horizontalDistance() < RESCUE_DRIFT && !wrap.player.isSpectator();
        wrap.last = now;
        wrap.age++;
        wrap.previous = wrap.current;
        if (rescued) {
            LOGGER.info("[skyloop] {} rescued, smoke {} at the teleport", wrap.player.getScoreboardName(), wrap.current);
            wrap.current = 1.0F;
        } else {
            float target = target(level, wrap, now, -moved.y);
            wrap.current = Mth.clamp(target, wrap.current - RELEASE, wrap.current + GATHER);
        }
        if (wrap.current <= 0.0F && wrap.previous <= 0.0F) {
            wrap.puffs = List.of();
        } else if (wrap.puffs.isEmpty()) {
            wrap.puffs = BodySmoke.surround(level, wrap);
        }
        wrap.puffs.forEach(BodySmoke::follow);
    }

    private static float target(ClientLevel level, Wrap wrap, Vec3 at, double fall) {
        AbstractClientPlayer player = wrap.player;
        double bottom = level.getMinBuildHeight();
        double start = bottom + (VoidWorlds.isIslands(level.dimension()) ? ISLANDS_START : OTHER_START);
        boolean free = fall > FREE_FALL;
        wrap.sinceAboard++;
        if (at.y >= start || !free && at.y >= bottom || player.isSpectator() || player.getAbilities().flying
                || !free && player.isCreative() && !player.isLocalPlayer() || aboard(wrap)) {
            return 0.0F;
        }
        if (!free) {
            return (float) Math.min(1.0, (bottom - at.y) / RESCUE_DEPTH);
        }
        // An island, water or a ship in the way: the Loop does not catch this fall.
        if (at.y > bottom && level.clip(new ClipContext(at, new Vec3(at.x, bottom - 1.0, at.z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player)).getType() != HitResult.Type.MISS
                || at.y > bottom && CreateDecks.pick(player, at, new Vec3(at.x, bottom - 1.0, at.z)) != null) {
            return 0.0F;
        }
        return (float) Math.min(1.0, (start - at.y) / (start - bottom + RESCUE_DEPTH));
    }

    /** On the deck or on a seat of a contraption the player is not falling, whatever the height. */
    private static boolean aboard(Wrap wrap) {
        AbstractClientPlayer player = wrap.player;
        if (CreateDecks.aboard(player) != null) {
            wrap.sinceAboard = 0;
            wrap.onCreate = true;
            return true;
        }
        if (Sable.HELPER.getTrackingOrVehicleSubLevel(player) == null) {
            // Create forgets who jumps, so the last contraption counts for as long as a jump takes.
            return wrap.onCreate && wrap.sinceAboard <= ABOARD_TICKS;
        }
        wrap.onCreate = false;
        if (player.onGround() || player.isPassenger() || player.onClimbable()) {
            wrap.sinceAboard = 0;
        }
        return wrap.sinceAboard <= ABOARD_TICKS;
    }
}
