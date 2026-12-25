package com.pipinha.skybound.voiditem;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.slf4j.Logger;

/**
 * Items never get lost in the void: below the world they turn around, rise in the same column to the height of the
 * player who threw them (or of the nearest one) and float there until picked up, with the blue flames of the void
 * fishing rod of FTB Skies 2. The state is in the entity, never in the item stack.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID)
public final class VoidItems {
    /** Blocks under the bottom of the world where a falling item turns around. The game deletes it at 64. */
    private static final int CATCH_DEPTH = 20;
    /** From here every item turns around, even one lying on a contraption that sinks. */
    private static final int LAST_DEPTH = 56;
    /** Blocks per tick: a slower item is lying on a deck below the world, not falling. */
    private static final double FALLING = 0.5;
    private static final double PLAYER_FALLING = 0.6;
    private static final double MAX_SPEED = 1.2;
    private static final double MIN_SPEED = 0.1;
    private static final double SLOWDOWN = 0.08;
    /** Above the feet, inside the pickup box. */
    private static final double ABOVE_FEET = 0.5;
    private static final int SYNC_TICKS = 5;
    private static final int FLAME_TICKS = 20;

    private static final String STATE = "pipinhaVoidItem";
    private static final int FREE = 0;
    private static final int RISING = 1;
    private static final int FLOATING = 2;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean logged;

    private VoidItems() {
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !(item.level() instanceof ServerLevel level)) {
            return;
        }
        int bottom = level.getMinBuildHeight();
        // Only an item without gravity can be rising or floating, so the others cost two comparisons.
        int state = item.isNoGravity() ? item.getPersistentData().getInt(STATE) : FREE;
        if (state == RISING) {
            rise(item, level);
        } else if (state == FLOATING) {
            if (item.tickCount % FLAME_TICKS == 0) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, item.getX(), item.getY() + 0.1, item.getZ(),
                        1, 0.15, 0.05, 0.15, 0.01);
            }
        } else if (item.getY() < bottom - LAST_DEPTH
                || item.getY() < bottom - CATCH_DEPTH && item.getDeltaMovement().y < -FALLING) {
            turnAround(item, bottom);
        }
    }

    private static void turnAround(ItemEntity item, int bottom) {
        if (item.getY() < bottom - LAST_DEPTH) {
            item.setPos(item.getX(), bottom - LAST_DEPTH, item.getZ());
        }
        item.getPersistentData().putInt(STATE, RISING);
        item.setNoGravity(true);
        move(item, 0.0);
        item.hasImpulse = true;
    }

    private static void rise(ItemEntity item, ServerLevel level) {
        Player player = target(item, level);
        // Nobody to go to, or a player in the middle of a fall: wait.
        if (player == null || falling(player)) {
            move(item, 0.0);
            return;
        }
        double height = player.getY() + ABOVE_FEET;
        if (item.verticalCollision && !item.verticalCollisionBelow && !passCeiling(item, level, height)) {
            return;
        }
        double left = height - item.getY();
        if (left <= 0.05) {
            arrive(item, level);
            return;
        }
        move(item, Math.min(left, Math.clamp(left * SLOWDOWN, MIN_SPEED, MAX_SPEED)));
    }

    private static Player target(ItemEntity item, ServerLevel level) {
        if (item.getOwner() instanceof Player thrower && thrower.level() == level && thrower.isAlive()
                && !thrower.isSpectator()) {
            return thrower;
        }
        return level.getNearestPlayer(item, -1.0);
    }

    private static boolean falling(Player player) {
        return !player.onGround() && !player.isPassenger() && !player.getAbilities().flying
                && player.getKnownMovement().y < -PLAYER_FALLING;
    }

    /**
     * Something was built or drifted over the column: the item goes on from the first free block above it.
     * Returns false when that is over the height of the player: it is ground, and the item is left on it.
     */
    private static boolean passCeiling(ItemEntity item, ServerLevel level, double height) {
        BlockPos.MutableBlockPos pos = item.blockPosition().above().mutable();
        while (pos.getY() < level.getMaxBuildHeight() && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            pos.move(0, 1, 0);
        }
        item.setPos(item.getX(), pos.getY(), item.getZ());
        item.hasImpulse = true;
        if (pos.getY() <= height) {
            return true;
        }
        item.getPersistentData().remove(STATE);
        item.setNoGravity(false);
        item.setDeltaMovement(Vec3.ZERO);
        flames(item, level);
        return false;
    }

    private static void arrive(ItemEntity item, ServerLevel level) {
        item.getPersistentData().putInt(STATE, FLOATING);
        move(item, 0.0);
        item.hasImpulse = true;
        flames(item, level);
        if (!logged) {
            logged = true;
            LOGGER.info("[voiditem] first item back from the void: {} at y {}", item.getItem(), item.getY());
        }
    }

    /** Same burst and sound as the void fishing rod when its hook stops. */
    private static void flames(ItemEntity item, ServerLevel level) {
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, item.getX(), item.getY() + 0.1, item.getZ(),
                14, 0.25, 0.05, 0.25, 0.02);
        level.sendParticles(ParticleTypes.SOUL, item.getX(), item.getY() + 0.1, item.getZ(),
                6, 0.2, 0.05, 0.2, 0.01);
        level.playSound(null, item.getX(), item.getY(), item.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.NEUTRAL,
                0.6F, 0.85F);
    }

    private static void move(ItemEntity item, double speed) {
        item.setDeltaMovement(0.0, speed, 0.0);
        if (item.tickCount % SYNC_TICKS == 0) {
            item.hasImpulse = true;
        }
    }
}
