package com.pipinha.freelook.shoulder;

import com.github.exopandora.shouldersurfing.api.math.Vec2f;
import com.github.exopandora.shouldersurfing.client.ShoulderSurfing;
import com.mojang.logging.LogUtils;
import com.pipinha.freelook.compat.SableCompat;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemSteerable;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

/**
 * Boats, cars, trains and contraptions turn the player that rides or stands on them. In first person the view
 * goes along, but the shoulder camera has a rotation of its own, so it gets the same turn here.
 */
public final class ShoulderRide {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Vehicles besides pigs and striders that go, or shoot, where the rider looks, up and down included. */
    private static final Set<String> LOOK_STEERED = Set.of("happy_ghast", "nautilus", "zombie_nautilus", "ground_cannon");

    private static Entity vehicle;
    private static float knownXRot;
    private static float knownYRot;
    /** The turn of the last tick, spread over the frames until the next one. */
    private static float tickXRot;
    private static float tickYRot;
    private static float frameYRot;

    private ShoulderRide() {
    }

    /** True for a vehicle that is steered by the rider's look, which then has to be the camera's. */
    public static boolean isSteeredByLook(Entity rider) {
        Entity ridden = rider == null ? null : rider.getVehicle();
        if (ridden == null || ridden.getControllingPassenger() != rider) {
            return false;
        }
        return ridden instanceof ItemSteerable
                || LOOK_STEERED.contains(BuiltInRegistries.ENTITY_TYPE.getKey(ridden.getType()).getPath());
    }

    /** True on a boat, car, seat, train or any other vehicle that the keys steer, whatever the rider faces. */
    public static boolean isSteeredByKeys(Entity rider) {
        Entity ridden = rider == null ? null : rider.getVehicle();
        return ridden != null && !(ridden instanceof LivingEntity) && !isSteeredByLook(rider);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTickStart(ClientTickEvent.Pre event) {
        follow();
        tickXRot = 0F;
        tickYRot = 0F;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTickEnd(ClientTickEvent.Post event) {
        Vec2f turn = follow();
        tickXRot = turn.x();
        tickYRot = turn.y();
    }

    /** What is left of the last tick's turn at this point between two ticks. */
    public static Vec2f pendingTurn(float partialTick) {
        return new Vec2f(tickXRot, tickYRot).scale(1F - partialTick);
    }

    /** Gives the camera every turn the vehicle gave the player since the last call. */
    public static Vec2f follow() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            vehicle = null;
            return Vec2f.ZERO;
        }
        ShoulderSurfing shoulder = ShoulderSurfing.getInstance();
        CameraTurn camera = (CameraTurn) (Object) shoulder.getCamera();
        Vec2f turn = Vec2f.ZERO;
        if (player.getVehicle() != vehicle) {
            changeVehicle(player, shoulder, camera);
        } else if (shoulder.isShoulderSurfing() && shoulder.isCameraDecoupled() && isSteeredByKeys(player)) {
            turn = new Vec2f(player.getXRot() - knownXRot, Mth.degreesDifference(knownYRot, player.getYRot()));
            if (turn.x() != 0F || turn.y() != 0F) {
                camera.pipinha$turnBy(turn.x(), turn.y());
            }
        }
        remember();
        return turn;
    }

    private static void changeVehicle(LocalPlayer player, ShoulderSurfing shoulder, CameraTurn camera) {
        Entity left = vehicle;
        vehicle = player.getVehicle();
        if (!shoulder.isShoulderSurfing()) {
            return;
        }
        if (SableCompat.isLoaded()) {
            camera.pipinha$setRotation(SableCompat.convertLook(player, left, vehicle, camera.pipinha$rotation()));
        }
        if (isSteeredByKeys(player)) {
            // Both start together, as in first person, so a seat that limits the rider limits them alike.
            Vec2f rotation = camera.pipinha$rotation();
            player.setXRot(rotation.x());
            player.setYRot(rotation.y());
            player.xRotO = rotation.x();
            player.yRotO = rotation.y();
        }
        LOGGER.info("[shoulder] vehicle {} -> {}: byKeys={} byLook={}",
                name(left), name(vehicle), isSteeredByKeys(player), isSteeredByLook(player));
    }

    private static String name(Entity entity) {
        return entity == null ? "none" : BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    /** Takes the player's current rotation as already seen, for turns the camera must not follow. */
    public static void remember() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            knownXRot = player.getXRot();
            knownYRot = player.getYRot();
        }
    }

    /** Before the frame: the mouse and the ticks are done with the player. */
    public static void beginFrame() {
        LocalPlayer player = Minecraft.getInstance().player;
        frameYRot = player == null ? 0F : player.getYRot();
    }

    /** Sable has turned the player with the deck they stand on by now, and nothing else has. */
    public static void followDeck() {
        LocalPlayer player = Minecraft.getInstance().player;
        ShoulderSurfing shoulder = ShoulderSurfing.getInstance();
        if (player == null || player.isPassenger() || !shoulder.isShoulderSurfing()) {
            return;
        }
        float turn = Mth.degreesDifference(frameYRot, player.getYRot());
        if (turn != 0F) {
            ((CameraTurn) (Object) shoulder.getCamera()).pipinha$turnBy(0F, turn);
        }
    }
}
