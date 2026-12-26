package com.pipinha.deerfix;

import com.evandev.redomesticate.api.ICommandableMob;
import com.evandev.redomesticate.util.TameableUtils;
import com.mojang.logging.LogUtils;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;

/**
 * One follow behavior for every pet, whatever mod it comes from: beyond START blocks it walks back to its
 * owner, beyond TELEPORT blocks it teleports. A whistled pet comes on foot from farther away. The goals of
 * each mod stay, but none of them makes a pet slower to come back than this.
 */
public final class PetFollow {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final TagKey<EntityType<?>> COMMAND_WHITELIST = TagKey.create(Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("redomesticate", "command_whitelist"));
    private static final String WANDER_KEY = "pipinha_wander";
    private static final int INTERVAL = 10;
    private static final double SCAN = 48.0D;
    private static final double START = 5.0D;
    private static final double STOP = 3.0D;
    private static final double TELEPORT = 12.0D;
    private static final double TELEPORT_CALLED = 24.0D;
    private static final int CALL_TICKS = 200;
    private static final double SPEED = 1.0D;
    private static final double SPEED_FAR = 1.3D;
    /** Pets on their way to the owner, with the game time until which a whistle holds (0 without one). */
    private static final Map<Mob, Long> COMING = new WeakHashMap<>();

    private PetFollow() {
    }

    /** "Wander" for the TamableAnimals that Redomesticate does not command: they only know sitting. */
    public static void setWandering(Mob pet, boolean wandering) {
        if (wandering) {
            pet.getPersistentData().putBoolean(WANDER_KEY, true);
        } else {
            pet.getPersistentData().remove(WANDER_KEY);
        }
    }

    public static boolean isWandering(Mob pet) {
        return pet.getPersistentData().getBoolean(WANDER_KEY);
    }

    /** The whistle: the pet, already set to follow, walks up to its owner at once. */
    public static void call(Mob pet, ServerPlayer owner) {
        COMING.put(pet, pet.level().getGameTime() + CALL_TICKS);
        walkTo(pet, owner, SPEED_FAR);
        LOGGER.info("[PetFollow] {} called from {} blocks", pet.getType(), Math.round(pet.distanceTo(owner)));
    }

    /** While whistled, the follow goals of the mods wait: they would teleport the pet instead. */
    public static boolean isCalled(Mob pet) {
        Long until = COMING.get(pet);
        return until != null && until > pet.level().getGameTime();
    }

    public static boolean isFollowing(Mob pet) {
        if (pet instanceof AbstractHorse || !TameableUtils.isTamed(pet)) {
            return false;
        }
        if (pet instanceof TamableAnimal tamable && !pet.getType().is(COMMAND_WHITELIST)) {
            return !tamable.isOrderedToSit() && !isWandering(pet);
        }
        return pet instanceof ICommandableMob commandable && commandable.redomesticate$isFollowingOwner();
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer owner) || owner.tickCount % INTERVAL != 0
            || !owner.isAlive() || owner.isSpectator()) {
            return;
        }
        for (Mob pet : owner.level().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(SCAN),
                mob -> mob.isAlive() && isFollowing(mob) && owner.getUUID().equals(TameableUtils.getOwnerUUIDOf(mob)))) {
            follow(pet, owner);
        }
    }

    private static void follow(Mob pet, ServerPlayer owner) {
        if (pet.isLeashed() || pet.isPassenger() || pet.isVehicle() || PetStrike.isActive(pet)
            || WildPet.isFightingNearOwner(pet)) {
            COMING.remove(pet);
            return;
        }
        double distance = pet.distanceTo(owner);
        boolean coming = COMING.containsKey(pet);
        if (distance <= STOP) {
            if (coming) {
                COMING.remove(pet);
                pet.getNavigation().stop();
            }
        } else if (distance > (isCalled(pet) ? TELEPORT_CALLED : TELEPORT) && teleport(pet, owner)) {
            COMING.remove(pet);
        } else if (coming || distance > START) {
            COMING.putIfAbsent(pet, 0L);
            walkTo(pet, owner, isCalled(pet) || distance > TELEPORT / 2.0D + 2.0D ? SPEED_FAR : SPEED);
        }
    }

    /** Walks, swims or flies: brain mobs need the memory, and bats and squids do not use navigation. */
    static void walkTo(Mob pet, Entity target, double speed) {
        Vec3 way = target.getEyePosition().subtract(pet.position()).normalize();
        if (pet instanceof Bat bat) {
            bat.setResting(false);
            bat.setDeltaMovement(way.scale(0.5D));
        } else if (pet instanceof Squid squid) {
            squid.setMovementVector((float) way.x * 0.2F, (float) way.y * 0.2F, (float) way.z * 0.2F);
        } else {
            BehaviorUtils.setWalkAndLookTargetMemories(pet, target, (float) speed, 1);
            pet.getNavigation().moveTo(target, speed);
        }
    }

    private static boolean teleport(Mob pet, ServerPlayer owner) {
        BlockPos center = owner.blockPosition();
        for (int i = 0; i < 16; i++) {
            BlockPos pos = center.offset(pet.getRandom().nextInt(7) - 3, pet.getRandom().nextInt(3) - 1,
                pet.getRandom().nextInt(7) - 3);
            Vec3 spot = Vec3.atBottomCenterOf(pos);
            if (pos.distManhattan(center) >= 2 && canStandAt(pet, pos) && isFree(pet, spot)) {
                place(pet, spot);
                return true;
            }
        }
        // Decks and other floors that are not blocks of the world: the owner stands there, so it holds.
        if (owner.onGround() && !(pet instanceof WaterAnimal) && isFree(pet, owner.position())) {
            place(pet, owner.position());
            return true;
        }
        return false;
    }

    private static boolean canStandAt(Mob pet, BlockPos pos) {
        if (pet instanceof WaterAnimal) {
            return pet.level().getFluidState(pos).is(FluidTags.WATER);
        }
        return pet.level().getFluidState(pos).isEmpty()
            && pet.level().getBlockState(pos.below()).isFaceSturdy(pet.level(), pos.below(), Direction.UP);
    }

    private static boolean isFree(Mob pet, Vec3 spot) {
        AABB box = pet.getBoundingBox().move(spot.subtract(pet.position()));
        return pet.level().noCollision(pet, box);
    }

    private static void place(Mob pet, Vec3 spot) {
        pet.getNavigation().stop();
        pet.moveTo(spot.x, spot.y, spot.z, pet.getYRot(), pet.getXRot());
        pet.setDeltaMovement(Vec3.ZERO);
        pet.fallDistance = 0.0F;
    }
}
