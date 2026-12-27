package com.pipinha.curiosfix.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import punchymoves.client.render.PlayerModelRoot;
import tictim.paraglider.ParagliderUtils;

/**
 * Third person pose of a gliding player: both hands on the paraglider overhead, legs swinging a little and
 * the body leaning towards where it moves. Paraglider only raises the arms, and Punchy! Moves then replaces
 * that with its falling pose, so this runs after both. The lean goes on the whole player, so everything worn
 * leans too; arms and legs are model parts, which worn pieces copy.
 */
public final class GlidePose {

    /** Arm angle the paraglider item model was made for (the mod's own), a little past straight up. */
    private static final float ARMS_UP = 3.3831854F;
    private static final float BLEND_TICKS = 5.0F;
    private static final float DRIFT_TICKS = 4.0F;
    /** Horizontal speed, in blocks per tick, that gives the full lean. */
    private static final float FULL_SPEED = 0.25F;
    private static final float LEAN_FORWARD = 0.24F;
    private static final float LEAN_SIDE = 0.17F;
    private static final float WAIST = 0.75F;

    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

    /** Mod checks live here so the mods' classes are only touched when present. */
    private static final class Mods {
        static final boolean PARAGLIDER = ModList.get().isLoaded("paraglider");
        static final boolean PUNCHY_MOVES = ModList.get().isLoaded("punchy_moves");
    }

    private static final class State {
        float time;
        float progress;
        double driftX;
        double driftZ;
        float forward;
        float side;

        float weight() {
            return progress * progress * (3.0F - 2.0F * progress);
        }
    }

    private GlidePose() {
    }

    /** Runs with the player already turned to its body yaw, before the model is flipped upright. */
    public static void lean(Player player, PoseStack poseStack, float time, float bodyYaw) {
        boolean gliding = Mods.PARAGLIDER && isGliding(player);
        State state = STATES.get(player);
        if (state == null) {
            if (!gliding) {
                return;
            }
            state = new State();
            state.time = time;
            STATES.put(player, state);
            WornPose.logOnce("Paraglider pose");
        }
        // The same frame may draw the player more than once (shadow pass, inventory).
        float elapsed = Math.max(0.0F, time - state.time);
        state.time = Math.max(state.time, time);
        state.progress = Mth.clamp(state.progress + (gliding ? elapsed : -elapsed) / BLEND_TICKS, 0.0F, 1.0F);
        if (!gliding && state.progress <= 0.0F) {
            STATES.remove(player);
            return;
        }
        // Position change instead of velocity: other players' velocity is not kept up to date on the client.
        double follow = 1.0 - Math.exp(-elapsed / DRIFT_TICKS);
        state.driftX += (player.getX() - player.xo - state.driftX) * follow;
        state.driftZ += (player.getZ() - player.zo - state.driftZ) * follow;
        float sin = Mth.sin(bodyYaw * Mth.DEG_TO_RAD);
        float cos = Mth.cos(bodyYaw * Mth.DEG_TO_RAD);
        state.forward = Mth.clamp((float) (state.driftZ * cos - state.driftX * sin) / FULL_SPEED, -0.6F, 1.0F);
        state.side = Mth.clamp((float) (-state.driftX * cos - state.driftZ * sin) / FULL_SPEED, -1.0F, 1.0F);
        lean(poseStack, state.weight(), state.forward, state.side, time);
    }

    static void lean(PoseStack poseStack, float weight, float forward, float side, float time) {
        float pitch = LEAN_FORWARD * forward + 0.025F * Mth.sin(time * 0.09F);
        float roll = LEAN_SIDE * side + 0.03F * Mth.sin(time * 0.065F);
        poseStack.translate(0.0F, WAIST, 0.0F);
        poseStack.mulPose(Axis.XP.rotation(-pitch * weight));
        poseStack.mulPose(Axis.ZP.rotation(-roll * weight));
        poseStack.translate(0.0F, -WAIST, 0.0F);
    }

    /** Poses the limbs of the player being drawn; other uses of the model (first person arm) are left alone. */
    public static void apply(LivingEntity entity, PlayerModel<?> model, float time) {
        State state = drawn(entity, time);
        if (state == null) {
            return;
        }
        float weight = state.weight();
        if (Mods.PUNCHY_MOVES) {
            Punchy.settleRoot(model, weight);
        }
        pose(model, weight, state.forward, state.side, time);
    }

    /** True while the glide pose is on this entity's model in the current frame. */
    public static boolean isPosed(LivingEntity entity, float time) {
        return drawn(entity, time) != null;
    }

    private static State drawn(LivingEntity entity, float time) {
        State state = STATES.get(entity);
        return state != null && state.progress > 0.0F && Math.abs(state.time - time) < 1.0F ? state : null;
    }

    static void pose(PlayerModel<?> model, float weight, float forward, float side, float time) {
        float swing = Mth.sin(time * 0.13F);
        float lateSwing = Mth.sin(time * 0.13F + 2.6F);
        float trail = 0.1F + 0.18F * forward;
        float hands = 0.02F * Mth.sin(time * 0.09F);

        blend(model.body, weight, 0.0F, 0.0F, 0.0F);
        blend(model.rightArm, weight, ARMS_UP, 0.0F, hands);
        blend(model.leftArm, weight, ARMS_UP, 0.0F, hands);
        blend(model.rightLeg, weight, trail + 0.17F * swing, 0.0F, 0.04F - 0.1F * side);
        blend(model.leftLeg, weight, trail + 0.17F * lateSwing, 0.0F, -0.04F - 0.1F * side);
        // The head keeps looking where the player looks, whatever the body leans.
        blend(model.head, weight, model.head.xRot - LEAN_FORWARD * forward, model.head.yRot, 0.0F);

        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
    }

    /** Moves a part to its resting point with the given rotation, turning the short way around. */
    private static void blend(ModelPart part, float weight, float xRot, float yRot, float zRot) {
        PartPose rest = part.getInitialPose();
        part.x = Mth.lerp(weight, part.x, rest.x);
        part.y = Mth.lerp(weight, part.y, rest.y);
        part.z = Mth.lerp(weight, part.z, rest.z);
        part.xRot = turn(weight, part.xRot, xRot);
        part.yRot = turn(weight, part.yRot, yRot);
        part.zRot = turn(weight, part.zRot, zRot);
    }

    private static float turn(float weight, float from, float to) {
        return Mth.rotLerp(weight, from * Mth.RAD_TO_DEG, to * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }

    private static boolean isGliding(Player player) {
        return ParagliderUtils.getCaps(player.getMainHandItem()).isParagliding(player.getMainHandItem());
    }

    /** Punchy! Moves also turns and shifts the whole model through a root part of its own. */
    private static final class Punchy {
        static void settleRoot(PlayerModel<?> model, float weight) {
            blend(PlayerModelRoot.root(model), weight, 0.0F, 0.0F, 0.0F);
        }
    }
}
