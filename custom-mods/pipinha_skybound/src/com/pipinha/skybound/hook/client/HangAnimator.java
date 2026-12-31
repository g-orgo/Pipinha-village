package com.pipinha.skybound.hook.client;

import com.mojang.logging.LogUtils;
import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.utils.PositionHelper;
import com.pipinha.skybound.hook.HookMove;
import com.pipinha.skybound.hook.mixin.SkyhookPoseInvoker;
import com.pipinha.skybound.stature.client.Stature;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.joml.Vector3f;
import org.slf4j.Logger;
import punchymoves.client.render.PlayerModelRoot;

/** Follows every player in view that hangs from hooks and drives its {@link HangPose}. Render thread only. */
public final class HangAnimator {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean PUNCHY = ModList.get().isLoaded("punchy_moves");
    private static final Map<Player, HangAnimator> ANIMATORS = new WeakHashMap<>();
    /** Every hook of this client's world: ReHooked only tells a client about the hooks of its own player. */
    private static final List<HookEntity> HOOKS = new ArrayList<>();

    private static final float BLEND_TICKS = 8.0F;
    private static final float BUSY_TICKS = 4.0F;
    /** Punchy Moves plays an attack for longer than the game swings the arm. */
    private static final float BUSY_LINGER = 8.0F;
    private static final float GRIP_FOLLOW_TICKS = 3.0F;
    private static final float SPEED_FOLLOW_TICKS = 5.0F;
    /** Blocks of chain per tick: under the first the player hangs still, and from the second on it is all moving. */
    private static final float STILL_SPEED = 0.02F;
    private static final float FULL_MOVE_SPEED = 0.12F;
    /** The model stands on y 24, and the game lifts it this much more. */
    private static final float FEET_Y = 24.016F;

    private static boolean inGui;

    private final HangPose pose = new HangPose();
    private final Map<HookEntity, Chain> chains = new HashMap<>();
    private int chainTick;
    private float time;
    private float progress;
    private float freeHandTime;
    private float busyHold;
    private float busy;
    private float bodyYaw;
    private boolean hanging;
    private Vec3 pull = new Vec3(0.0, 1.0, 0.0);
    @Nullable
    private Vector3f palm;

    /** The chain of one hook: its length, how much of it went by in the last tick, and the same followed smoothly. */
    private static final class Chain {
        double length;
        float change;
        float speed;
    }

    private HangAnimator(float time) {
        this.time = time;
    }

    static void setInGui(boolean gui) {
        inGui = gui;
    }

    static void track(HookEntity hook) {
        HOOKS.add(hook);
    }

    static void untrack(HookEntity hook) {
        HOOKS.removeIf(tracked -> tracked == hook);
    }

    static void forget(LevelAccessor level) {
        HOOKS.removeIf(tracked -> tracked.level() == level);
    }

    /** Runs with the yaw the body is about to be drawn with. A player drawn on a screen keeps the pose of the world. */
    public static void update(AbstractClientPlayer player, float time, float bodyYaw, float partial) {
        if (inGui) {
            return;
        }
        List<HookEntity> hooks = canHang(player) ? hooksOf(player) : List.of();
        HangAnimator animator = ANIMATORS.get(player);
        if (animator == null) {
            if (hooks.isEmpty()) {
                return;
            }
            animator = new HangAnimator(time);
            ANIMATORS.put(player, animator);
        }
        animator.advance(player, hooks, time, bodyYaw, partial);
        if (hooks.isEmpty() && animator.progress <= 0.0F) {
            ANIMATORS.remove(player);
        }
    }

    private static boolean canHang(Player player) {
        return !player.isPassenger() && !player.isSleeping() && !player.isSpectator() && !player.isDeadOrDying()
                && !player.isFallFlying() && !player.isVisuallySwimming() && !player.isAutoSpinAttack();
    }

    private static List<HookEntity> hooksOf(Player player) {
        List<HookEntity> own = new ArrayList<>();
        for (HookEntity hook : HOOKS) {
            if (hook.level() == player.level() && hook.getOwnerId() == player.getId() && !hook.isRemoved()) {
                own.add(hook);
            }
        }
        return HookMove.pulling(own);
    }

    private void advance(AbstractClientPlayer player, List<HookEntity> hooks, float now, float yaw, float partial) {
        // The same frame may draw the player more than once (shadow pass), and a new life starts the clock again.
        float elapsed = now < this.time - 20.0F ? BLEND_TICKS : Math.max(0.0F, now - this.time);
        this.time = elapsed > 0.0F ? now : this.time;
        this.bodyYaw = yaw;
        boolean hangs = !hooks.isEmpty();
        boolean starts = hangs && this.progress <= 0.0F;
        if (hangs != this.hanging) {
            this.hanging = hangs;
            LOGGER.info("[hookPose] {} {} ({} hooks, holding with the {} hand)", player.getName().getString(),
                    hangs ? "hangs" : "lets go", hooks.size(), player.getMainArm().getOpposite());
        }
        this.progress = Mth.clamp(this.progress + (hangs ? elapsed : -elapsed) / BLEND_TICKS, 0.0F, 1.0F);
        this.pose.time = this.time;
        this.pose.side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        if (hangs) {
            this.follow(player, hooks, starts, elapsed, partial);
        }
    }

    private void follow(AbstractClientPlayer player, List<HookEntity> hooks, boolean starts, float elapsed,
            float partial) {
        Vec3 shoulder = player.getPosition(partial).add(0.0, 22.0 * Stature.playerPixel(player), 0.0);
        Vec3 toHooks = Vec3.ZERO;
        for (HookEntity hook : hooks) {
            toHooks = toHooks.add(hook.getPosition(partial).subtract(shoulder).normalize());
        }
        toHooks = toHooks.scale(1.0 / hooks.size());
        this.pull = starts ? toHooks : this.pull.lerp(toHooks, 1.0 - Math.exp(-elapsed / GRIP_FOLLOW_TICKS));
        this.measureChains(player, hooks, starts);

        float speed = 0.0F;
        float follow = 1.0F - (float) Math.exp(-elapsed / SPEED_FOLLOW_TICKS);
        for (Chain chain : this.chains.values()) {
            chain.speed = Mth.lerp(follow, chain.speed, chain.change);
            speed = Math.max(speed, Math.abs(chain.speed));
        }
        this.pose.moving = smooth(Mth.clamp((speed - STILL_SPEED) / (FULL_MOVE_SPEED - STILL_SPEED), 0.0F, 1.0F));
        this.reach();
    }

    /**
     * By the length of the chain and not by the place of the player, so that no contraption counts as movement, of Sable
     * or of Create, flying or turning with both.
     */
    private void measureChains(Player player, List<HookEntity> hooks, boolean starts) {
        int ticks = player.tickCount - this.chainTick;
        if (starts || ticks < 0) {
            this.chains.clear();
        } else if (ticks == 0) {
            return;
        }
        this.chainTick = player.tickCount;
        this.chains.keySet().retainAll(hooks);
        for (HookEntity hook : hooks) {
            double length = hook.position().distanceTo(player.position());
            Chain chain = this.chains.get(hook);
            if (chain == null) {
                chain = new Chain();
                this.chains.put(hook, chain);
            } else {
                chain.change = (float) (length - chain.length) / ticks;
            }
            chain.length = length;
        }
    }

    /** The hand goes to the chain, a little over the shoulder. */
    private void reach() {
        Vector3f grip = this.toModel(this.pull.add(0.0, 0.55, 0.0), this.pose.grip);
        float side = this.pose.side;
        grip.add(side * 0.15F, 0.0F, -0.2F).normalize();
        // An arm goes across the chest in front of the face, and hardly behind the back.
        float across = -0.25F - grip.x * side;
        if (across > 0.0F) {
            grip.x = -0.25F * side;
            grip.z -= 0.6F * across;
        }
        grip.z = Math.min(grip.z, 0.3F);
        grip.normalize();
    }

    /** A direction of the world as the model has it, x to its left, y down and -z forward. */
    private Vector3f toModel(Vec3 world, Vector3f into) {
        float yaw = this.bodyYaw * Mth.DEG_TO_RAD;
        float sin = Mth.sin(yaw);
        float cos = Mth.cos(yaw);
        return into.set((float) (world.x * cos + world.z * sin), (float) -world.y,
                (float) (world.x * sin - world.z * cos));
    }

    private Vec3 toWorld(Vector3f model) {
        float yaw = this.bodyYaw * Mth.DEG_TO_RAD;
        float sin = Mth.sin(yaw);
        float cos = Mth.cos(yaw);
        return new Vec3(model.x * cos + model.z * sin, -model.y, model.x * sin - model.z * cos);
    }

    /** Poses the player being drawn; the model is also used for the first person arm, which has another time. */
    public static void apply(AbstractClientPlayer player, PlayerModel<?> model, float time, float headYaw,
            float headPitch) {
        HangAnimator animator = drawn(player, time);
        if (animator != null) {
            animator.apply(player, model, headYaw, headPitch);
        }
    }

    private void apply(AbstractClientPlayer player, PlayerModel<?> model, float headYaw, float headPitch) {
        float weight = smooth(this.progress);
        this.freeHand(player, model);
        if (PUNCHY) {
            Punchy.settleRoot(model, weight);
        }
        this.ride(player, model, headYaw, headPitch);
        Vector3f hand = this.pose.apply(model, weight, headYaw, headPitch);
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
        if (!inGui) {
            this.palm = hand;
        }
    }

    /** The pose Create gives to who rides a rope of Simulated, asked of Create itself and put aside. */
    private void ride(AbstractClientPlayer player, PlayerModel<?> model, float headYaw, float headPitch) {
        // Create poses nobody while the game is paused: the last pose stays.
        if (this.pose.moving <= 0.0F || Minecraft.getInstance().isPaused()) {
            return;
        }
        ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        ModelPart[] before = new ModelPart[parts.length];
        for (int i = 0; i < parts.length; i++) {
            before[i] = new ModelPart(List.of(), Map.of());
            before[i].copyFrom(parts[i]);
        }
        model.head.resetPose();
        model.head.setRotation(headPitch * Mth.DEG_TO_RAD, headYaw * Mth.DEG_TO_RAD, 0.0F);
        SkyhookPoseInvoker.pipinha$setHangingPose(player.getMainArm() == HumanoidArm.RIGHT, model);
        this.pose.ride(model);
        for (int i = 0; i < parts.length; i++) {
            parts[i].copyFrom(before[i]);
        }
    }

    private void freeHand(AbstractClientPlayer player, PlayerModel<?> model) {
        ArmPose armPose = this.pose.side > 0.0F ? model.rightArmPose : model.leftArmPose;
        boolean acts = model.attackTime > 0.0F || player.swinging || player.isUsingItem()
                || armPose != ArmPose.EMPTY && armPose != ArmPose.ITEM;
        float elapsed = Math.max(0.0F, this.time - this.freeHandTime);
        this.freeHandTime = this.time;
        this.busyHold = acts ? BUSY_LINGER : Math.max(0.0F, this.busyHold - elapsed);
        this.busy = Mth.clamp(this.busy + (this.busyHold > 0.0F ? elapsed : -elapsed) / BUSY_TICKS, 0.0F, 1.0F);
        this.pose.busy = smooth(this.busy);
        this.pose.holdsItem = !player.getMainHandItem().isEmpty();
        this.pose.attack = model.attackTime;
    }

    @Nullable
    private static HangAnimator drawn(Player player, float time) {
        HangAnimator animator = ANIMATORS.get(player);
        return animator != null && animator.progress > 0.0F && Math.abs(animator.time - time) < 1.0F ? animator : null;
    }

    /** The hand on the chain shows nothing else. */
    public static boolean holdsChain(Player player, HumanoidArm arm) {
        HangAnimator animator = ANIMATORS.get(player);
        return animator != null && animator.progress > 0.5F && arm == player.getMainArm().getOpposite();
    }

    /** Where the chains of this player end in this frame, or null to leave them at the waist. */
    @Nullable
    public static Vec3 chainEnd(Player owner, float partial) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(owner instanceof AbstractClientPlayer player)
                || player == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
            return null;
        }
        HangAnimator animator = drawn(player, player.tickCount + partial);
        if (animator == null || animator.palm == null) {
            return null;
        }
        Vec3 feet = player.getPosition(partial);
        Vec3 waist = PositionHelper.getWaistPosition(player).add(feet).subtract(player.position());
        Vector3f fromFeet = new Vector3f(animator.palm).sub(0.0F, FEET_Y, 0.0F).mul(Stature.playerPixel(player));
        Vec3 hand = feet.add(minecraft.getEntityRenderDispatcher().getRenderer(player).getRenderOffset(player, partial))
                .add(animator.toWorld(fromFeet));
        return waist.lerp(hand, smooth(animator.progress));
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    /** Punchy Moves also turns and shifts the whole model through a root part of its own. */
    private static final class Punchy {
        static void settleRoot(PlayerModel<?> model, float weight) {
            ModelPart root = PlayerModelRoot.root(model);
            float kept = 1.0F - weight;
            root.setPos(root.x * kept, root.y * kept, root.z * kept);
            root.setRotation(root.xRot * kept, root.yRot * kept, root.zRot * kept);
        }
    }
}
