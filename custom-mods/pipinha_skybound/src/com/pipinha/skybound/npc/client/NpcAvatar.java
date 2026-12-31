package com.pipinha.skybound.npc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.pipinha.skybound.npc.Station;
import com.pipinha.skybound.npc.StationSync;
import de.markusbordihn.easynpc.data.model.ModelPose;
import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Animates the EasyNPC people as Punchy Moves animates other players, plus the pose of the block they stand at.
 * Everything here runs on the render thread.
 */
public final class NpcAvatar {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean HAS_NPCS = ModList.get().isLoaded("easy_npc");
    private static final Map<Entity, NpcAvatar> AVATARS = new WeakHashMap<>();
    private static final float STATION_STEP = 1.0F / 8.0F;
    private static final float PET_FOLLOW = 0.25F;
    private static final int LONG_UNSEEN_TICKS = 10;

    private static boolean punchy = ModList.get().isLoaded("punchy_moves");
    private static boolean inGui;

    private final WeakReference<PathfinderMob> npc;
    @Nullable
    private AvatarPlayer player;
    @Nullable
    private Station station;
    private int stationSince;
    private float stationWeight;
    private float oldStationWeight;
    private int lastTick = Integer.MIN_VALUE;
    private float vanillaBodyYaw;
    private float shownBodyYaw;

    private NpcAvatar(PathfinderMob npc) {
        this.npc = new WeakReference<>(npc);
    }

    /** NPCs drawn on a screen are turned by hand, so there the turn in place and the station are left out. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> inGui = false);
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Pre event) -> inGui = true);
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Pre event) -> inGui = true);
    }

    /** Null for whatever is not an NPC with the model of a player, or has a pose of its own. */
    @Nullable
    public static NpcAvatar of(LivingEntity entity, EntityModel<?> model) {
        if (!HAS_NPCS || !(model instanceof PlayerModel<?>) || !(entity instanceof PathfinderMob mob)
                || !(entity instanceof EasyNPC<?> npc) || !(entity.level() instanceof ClientLevel)
                || entity.isPassenger() || entity.isSleeping() || entity.isDeadOrDying() || entity.isBaby()
                || npc.getEasyNPCModelData() == null
                || npc.getEasyNPCModelData().getModelPose() == ModelPose.CUSTOM) {
            return null;
        }
        NpcAvatar avatar = AVATARS.get(entity);
        // Entities with the same id are equal, even the ones of another world.
        if (avatar == null || avatar.npc.get() != mob) {
            AVATARS.remove(entity);
            avatar = new NpcAvatar(mob);
            AVATARS.put(entity, avatar);
        }
        avatar.tick(mob);
        return avatar;
    }

    private void tick(PathfinderMob mob) {
        if (mob.tickCount == this.lastTick || inGui && this.lastTick != Integer.MIN_VALUE) {
            return;
        }
        int elapsed = this.lastTick == Integer.MIN_VALUE ? LONG_UNSEEN_TICKS : Math.abs(mob.tickCount - this.lastTick);
        this.lastTick = mob.tickCount;
        Station wanted = StationSync.of(mob);
        boolean sameAnimal = wanted != null && this.station != null && wanted.motion() == Station.Motion.PET
                && this.station.motion() == Station.Motion.PET;
        if (sameAnimal && this.stationWeight > 0.0F) {
            // It moves a little under the hand.
            this.station = this.station.follow(wanted, PET_FOLLOW);
        }
        // The arms leave one block before they go to another.
        if (wanted != null && (this.stationWeight <= 0.0F
                || elapsed >= LONG_UNSEEN_TICKS && !wanted.equals(this.station))) {
            this.station = wanted;
            this.stationSince = mob.tickCount;
            LOGGER.info("[npcAnim] {}: {}", mob.getName().getString(), wanted);
        }
        boolean stays = wanted != null && (sameAnimal || wanted.equals(this.station));
        float step = elapsed >= LONG_UNSEEN_TICKS ? 1.0F : STATION_STEP;
        this.oldStationWeight = this.stationWeight;
        this.stationWeight = Mth.clamp(this.stationWeight + (stays ? step : -step), 0.0F, 1.0F);
        if (punchy) {
            try {
                if (this.player == null) {
                    this.player = new AvatarPlayer((ClientLevel) mob.level(), mob);
                    LOGGER.info("[npcAnim] {}: animated by Punchy Moves", mob.getName().getString());
                }
                this.player.copyTick(mob, wanted != null);
            } catch (RuntimeException | LinkageError e) {
                giveUp(e);
            }
        }
    }

    /** NPCs keep the plain walk of the game when Punchy Moves does not take them, instead of crashing it. */
    private static void giveUp(Throwable e) {
        punchy = false;
        LOGGER.error("[npcAnim] Punchy Moves cannot animate the NPCs, back to the animations of the game", e);
    }

    private float weight(float partial) {
        return inGui ? 0.0F : StationPose.smooth(Mth.lerp(partial, this.oldStationWeight, this.stationWeight));
    }

    public float bodyYaw(EntityModel<?> model, float vanilla, float partial) {
        this.vanillaBodyYaw = vanilla;
        this.shownBodyYaw = vanilla;
        if (punchy && this.player != null && !inGui) {
            try {
                float turned = PunchyDriver.bodyYaw(this.player, (PlayerModel<?>) model, partial);
                // At a station the body faces the block, whatever the head does.
                this.shownBodyYaw = Mth.rotLerp(this.weight(partial), turned, vanilla);
            } catch (RuntimeException | LinkageError e) {
                giveUp(e);
            }
        }
        return this.shownBodyYaw;
    }

    /** The head keeps looking at the same place when the body does not turn as the game says. */
    public float headYaw(float vanilla) {
        return Mth.wrapDegrees(vanilla + this.vanillaBodyYaw - this.shownBodyYaw);
    }

    public void pose(PlayerModel<?> model, PathfinderMob mob, float age, float headYaw, float pitch) {
        float partial = Mth.clamp(age - mob.tickCount, 0.0F, 1.0F);
        float weight = this.weight(partial);
        if (punchy && this.player != null) {
            try {
                PunchyDriver.pose(this.player, model, partial, headYaw, pitch);
                PunchyDriver.straighten(model, weight);
            } catch (RuntimeException | LinkageError e) {
                giveUp(e);
            }
        }
        if (this.station != null && weight > 0.0F) {
            StationPose.apply(model, this.station, age, age - this.stationSince, weight,
                    mob.getMainArm() == HumanoidArm.LEFT, !mob.getMainHandItem().isEmpty());
        }
    }

    public void moveItem(PoseStack stack, boolean leftHand, float partial) {
        if (punchy && this.player != null) {
            try {
                PunchyDriver.moveItem(this.player, stack, leftHand, 1.0F - this.weight(partial));
            } catch (RuntimeException | LinkageError e) {
                giveUp(e);
            }
        }
    }
}
