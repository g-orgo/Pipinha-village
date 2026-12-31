package com.pipinha.skybound.voiditem;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.hull.CreateDecks;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.slf4j.Logger;

/**
 * Items that came from a player never get lost in the void: after a short fall with nothing below, they turn around, come back to the player
 * who threw them (or to the nearest one) and float beside them until picked up, with the blue flames of the void
 * fishing rod of FTB Skies 2. Whatever the world drops by itself (leaves that decay, gravel that falls off an island)
 * is left to fall. The state is in the entity, never in the item stack.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID)
public final class VoidItems {
    /** Blocks an item falls, with only void below, before it turns around. */
    private static final float CATCH_FALL = 5.0F;
    /** The same under the bottom of the world, however it got there. The game deletes it at 64. */
    private static final int CATCH_DEPTH = 5;
    /** From here every item turns around, even one lying on a contraption that sinks. */
    private static final int LAST_DEPTH = 56;
    /** Blocks per tick: a slower item is lying on a deck below the world, not falling. */
    private static final double FALLING = 0.5;
    private static final double PLAYER_FALLING = 0.6;
    /** Blocks per tick on the way back: a slow drift, slower still at the end. */
    private static final double DRIFT_SPEED = 0.2;
    private static final double MIN_SPEED = 0.08;
    private static final double SLOWDOWN = 0.04;
    /** Beyond this many blocks the item hurries, up to MAX_SPEED, so it never loses a moving boat. */
    private static final double FAR = 16.0;
    private static final double HURRY = 0.1;
    private static final double MAX_SPEED = 2.0;
    /** Speed gained per tick, so the item sets off gently. */
    private static final double ACCELERATION = 0.02;
    /** Above the feet, inside the pickup box. */
    private static final double ABOVE_FEET = 0.5;
    /** Blocks from the player where the item stops: just outside the pickup box. */
    private static final double BESIDE = 1.5;
    /** The item only moves sideways once it is this close to the height of the player, clear of the island. */
    private static final double LEVEL_WITH = 0.5;
    private static final double ARRIVED = 0.1;
    private static final int SYNC_TICKS = 5;
    private static final int FLAME_TICKS = 20;

    private static final String STATE = "pipinhaVoidItem";
    private static final String SPEED = "pipinhaVoidItemSpeed";
    private static final String FROM_PLAYER = "pipinhaVoidItemFromPlayer";
    /** Blocks around what a player just broke, hit or used where the items that show up are theirs. */
    private static final double HAND_REACH = 3.0;
    /** Around the body of a player: thrown, dropped on death or given with the inventory full. */
    private static final double BODY_REACH = 0.3;
    private static final int FREE = 0;
    private static final int RISING = 1;
    private static final int FLOATING = 2;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean logged;
    private static boolean loggedLeft;
    private static boolean loggedTree;
    private static boolean loggedGroup;

    /**
     * Everything players broke, hit or used in this tick: what it drops shows up in the same tick. All the spots, not
     * just the last: FTB Ultimine breaks a whole group and then drops it as new items at the first block.
     */
    private static final List<HandSpot> HAND_SPOTS = new ArrayList<>();
    private static long handTick;

    private record HandSpot(ServerLevel level, Vec3 spot, Player player) {
    }

    private VoidItems() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        remember(event.getPlayer(), Vec3.atCenterOf(event.getPos()));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        remember(event.getEntity(), Vec3.atCenterOf(event.getPos()));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        remember(event.getEntity(), event.getTarget().position());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        remember(event.getEntity(), event.getTarget().position());
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        if (isPlayer(event.getBreaker())) {
            event.getDrops().forEach(VoidItems::mark);
            // Wood goes back to whoever cut it, not to the nearest player.
            if (event.getState().is(BlockTags.LOGS)) {
                event.getDrops().forEach(item -> item.setThrower(event.getBreaker()));
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.isRecentlyHit() || isPlayer(event.getSource().getEntity()) || isPlayer(event.getEntity())) {
            event.getDrops().forEach(VoidItems::mark);
        }
    }

    @SubscribeEvent
    public static void onItemJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Entity cutter = FelledTrees.cutter(level);
        if (isPlayer(cutter)) {
            item.setThrower(cutter);
            mark(item);
            if (!loggedTree) {
                loggedTree = true;
                LOGGER.info("[voiditem] first felled tree, its items belong to {}: {} at {}", cutter.getScoreboardName(),
                        item.getItem(), item.position());
            }
        } else if (!fromPlayer(item)) {
            Player hand = event.loadedFromDisk() ? null : hand(item, level);
            if (hand != null || isPlayer(item.getOwner()) || item.getTarget() != null
                    || !event.loadedFromDisk() && atBody(item, level)) {
                mark(item);
            }
            // Same rule as in onBlockDrops, for wood that was gathered and dropped again.
            if (hand != null && item.getOwner() == null && item.getItem().is(ItemTags.LOGS)) {
                item.setThrower(hand);
            }
            if (hand != null && HAND_SPOTS.size() > 1 && !loggedGroup) {
                loggedGroup = true;
                LOGGER.info("[voiditem] first item from a group of {} blocks, it belongs to {}: {} at {}",
                        HAND_SPOTS.size(), hand.getScoreboardName(), item.getItem(), item.position());
            }
        }
    }

    private static void remember(Player player, Vec3 spot) {
        if (isPlayer(player) && player.level() instanceof ServerLevel level) {
            if (handTick != level.getGameTime()) {
                handTick = level.getGameTime();
                HAND_SPOTS.clear();
            }
            // Blocks of a contraption live far away, but their items show up in the world.
            HAND_SPOTS.add(new HandSpot(level, Sable.HELPER.projectOutOfSubLevel(level, spot), player));
        }
    }

    /** The player whose hand made this item show up, or null. */
    private static Player hand(ItemEntity item, ServerLevel level) {
        if (HAND_SPOTS.isEmpty() || handTick != level.getGameTime()) {
            return null;
        }
        Vec3 position = Sable.HELPER.projectOutOfSubLevel(level, item.position());
        for (HandSpot hand : HAND_SPOTS) {
            if (hand.level() == level && position.closerThan(hand.spot(), HAND_REACH)) {
                return hand.player();
            }
        }
        return null;
    }

    private static boolean atBody(ItemEntity item, ServerLevel level) {
        for (Player player : level.players()) {
            if (player.getBoundingBox().inflate(BODY_REACH).contains(item.position())) {
                return true;
            }
        }
        return false;
    }

    /** Machines act through fake players. */
    private static boolean isPlayer(Entity entity) {
        return entity instanceof Player && !(entity instanceof FakePlayer);
    }

    private static void mark(ItemEntity item) {
        item.getPersistentData().putBoolean(FROM_PLAYER, true);
    }

    private static boolean fromPlayer(ItemEntity item) {
        return item.getPersistentData().getBoolean(FROM_PLAYER);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HAND_SPOTS.clear();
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
                smallFlame(item, level);
            }
        } else if (item.getY() < bottom - LAST_DEPTH
                || item.getY() < bottom - CATCH_DEPTH && item.getDeltaMovement().y < -FALLING
                || item.fallDistance >= CATCH_FALL && item.getDeltaMovement().y < 0.0 && fromPlayer(item)
                && overVoid(item, level, bottom)) {
            if (fromPlayer(item)) {
                turnAround(item, bottom);
            } else if (!loggedLeft) {
                loggedLeft = true;
                LOGGER.info("[voiditem] first item left to the void, not from a player: {} at {}", item.getItem(),
                        item.position());
            }
        }
    }

    /** No block and no contraption from the item down to the end of the world. */
    private static boolean overVoid(ItemEntity item, ServerLevel level, int bottom) {
        BlockPos.MutableBlockPos pos = item.blockPosition().mutable();
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ());
        if (surface > bottom) {
            if (surface <= pos.getY()) {
                return false;
            }
            // The surface is above the item (a bridge, the edge of an island): look below it.
            for (; pos.getY() >= bottom; pos.move(0, -1, 0)) {
                if (!level.getBlockState(pos).isAir()) {
                    return false;
                }
            }
        }
        BoundingBox3d below = new BoundingBox3d(item.getX() - 0.5, bottom - LAST_DEPTH, item.getZ() - 0.5,
                item.getX() + 0.5, item.getY(), item.getZ() + 0.5);
        return !Sable.HELPER.getAllIntersecting(level, below).iterator().hasNext()
                && CreateDecks.intersecting(level, new AABB(below.minX(), below.minY(), below.minZ(),
                        below.maxX(), below.maxY(), below.maxZ())).isEmpty();
    }

    private static void turnAround(ItemEntity item, int bottom) {
        if (item.getY() < bottom - LAST_DEPTH) {
            item.setPos(item.getX(), bottom - LAST_DEPTH, item.getZ());
        }
        item.getPersistentData().putInt(STATE, RISING);
        item.getPersistentData().putDouble(SPEED, 0.0);
        item.setNoGravity(true);
        move(item, Vec3.ZERO);
        item.hasImpulse = true;
    }

    private static void rise(ItemEntity item, ServerLevel level) {
        Player player = target(item, level);
        // Nobody to go to, or a player in the middle of a fall: wait.
        if (player == null || falling(player)) {
            item.getPersistentData().putDouble(SPEED, 0.0);
            move(item, Vec3.ZERO);
            return;
        }
        if (item.tickCount % FLAME_TICKS == 0) {
            smallFlame(item, level);
        }
        Vec3 way = spotBeside(item, player, level).subtract(item.position());
        if (way.y > LEVEL_WITH) {
            way = new Vec3(0.0, way.y, 0.0);
        }
        double left = way.length();
        if (left <= ARRIVED) {
            arrive(item, level);
            return;
        }
        double speed = Math.min(left, speed(item, left));
        // Blocks on the way are crossed: the game would stop the item or push it out of them (see onEntityTicked).
        if (item.horizontalCollision || item.verticalCollision || !level.noCollision(item)) {
            Vec3 next = item.position().add(way.scale(speed / left));
            item.setPos(next.x, next.y, next.z);
            move(item, Vec3.ZERO);
            item.hasImpulse = true;
            return;
        }
        move(item, way.scale(speed / left));
    }

    /** Kept in the entity: friction and the blocks on the way change its movement. */
    private static double speed(ItemEntity item, double left) {
        double wanted = left > FAR
                ? Math.min(DRIFT_SPEED + (left - FAR) * HURRY, MAX_SPEED)
                : Math.clamp(left * SLOWDOWN, MIN_SPEED, DRIFT_SPEED);
        double speed = Math.min(wanted, item.getPersistentData().getDouble(SPEED) + ACCELERATION);
        item.getPersistentData().putDouble(SPEED, speed);
        return speed;
    }

    /** Inside a block the game pushes the item to the nearest gap, faster than it drifts: undo the push. */
    @SubscribeEvent
    public static void onEntityTicked(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof ItemEntity item && item.noPhysics && item.isNoGravity()
                && !item.isRemoved() && item.level() instanceof ServerLevel
                && item.getPersistentData().getInt(STATE) == RISING) {
            item.setPos(item.xo, item.yo, item.zo);
            item.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** A step away from the player, on the side the item comes from, or the player itself when a block is there. */
    private static Vec3 spotBeside(ItemEntity item, Player player, ServerLevel level) {
        Vec3 center = player.position().add(0.0, ABOVE_FEET, 0.0);
        Vec3 side = new Vec3(item.getX() - center.x, 0.0, item.getZ() - center.z);
        double distance = side.length();
        Vec3 spot = distance <= BESIDE ? center.add(side) : center.add(side.scale(BESIDE / distance));
        return level.noCollision(item, item.getBoundingBox().move(spot.subtract(item.position()))) ? spot : center;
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

    private static void arrive(ItemEntity item, ServerLevel level) {
        item.getPersistentData().putInt(STATE, FLOATING);
        move(item, Vec3.ZERO);
        item.hasImpulse = true;
        flames(item, level);
        if (!logged) {
            logged = true;
            LOGGER.info("[voiditem] first item back from the void: {} at {}, {} ticks after it dropped", item.getItem(),
                    item.position(), item.tickCount);
        }
    }

    private static void smallFlame(ItemEntity item, ServerLevel level) {
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, item.getX(), item.getY() + 0.1, item.getZ(),
                1, 0.15, 0.05, 0.15, 0.01);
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

    private static void move(ItemEntity item, Vec3 speed) {
        item.setDeltaMovement(speed);
        if (item.tickCount % SYNC_TICKS == 0) {
            item.hasImpulse = true;
        }
    }
}
