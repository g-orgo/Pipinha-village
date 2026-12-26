package com.pipinha.deerfix;

import com.evandev.redomesticate.api.ICommandableMob;
import com.evandev.redomesticate.util.TameableUtils;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.animal.Bee;

/** Shared rules for the Wilder Nature defensive animals (lion, elephant, bison, hippo, cassowary). */
public final class WildPet {
    /** Ticks between two warning calls of the same group: 10 to 15 seconds. */
    private static final int WARN_INTERVAL = 200;
    private static final int WARN_INTERVAL_SPREAD = 100;
    /** Animals of the same type this close share the interval, so a pride does not roar all at once. */
    private static final double GROUP_RANGE = 24.0D;
    /** A fighting pet farther than this from its owner goes back to following. */
    private static final double FIGHT_RANGE = 24.0D;
    private static final Map<Entity, Long> NEXT_WARN = new WeakHashMap<>();

    private WildPet() {
    }

    /** Has a Redomesticate owner: it must obey its command instead of guarding a territory. */
    public static boolean isTamed(Entity entity) {
        return TameableUtils.isTamed(entity);
    }

    public static boolean isFollowing(Entity entity) {
        return isTamed(entity) && entity instanceof ICommandableMob pet && pet.redomesticate$isFollowingOwner();
    }

    /**
     * True while a pet that can bite has a living target and its owner is near. Babies do not bite, and
     * bees only sting when angry, so both keep following.
     */
    public static boolean isFightingNearOwner(Mob pet) {
        LivingEntity target = pet.getTarget();
        if (target == null || !target.isAlive() || pet.isBaby() || pet instanceof Bee) {
            return false;
        }
        Entity owner = TameableUtils.getOwnerOf(pet);
        return owner != null
            && pet.distanceToSqr(owner) < FIGHT_RANGE * FIGHT_RANGE
            && pet.goalSelector.getAvailableGoals().stream().anyMatch(wrapped -> wrapped.getGoal() instanceof MeleeAttackGoal);
    }

    /** True when the animal may make its warning call now; it then starts the interval for its group. */
    public static boolean tryWarnCall(Mob mob) {
        if (mob.level().isClientSide()) {
            return false;
        }
        long now = mob.level().getGameTime();
        Long next = NEXT_WARN.get(mob);
        // A value too far ahead comes from another world opened in the same session.
        if (next != null && now < next && next - now <= WARN_INTERVAL + WARN_INTERVAL_SPREAD) {
            return false;
        }
        long until = now + WARN_INTERVAL + mob.getRandom().nextInt(WARN_INTERVAL_SPREAD);
        for (Mob other : mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(GROUP_RANGE))) {
            if (other.getType() == mob.getType()) {
                NEXT_WARN.put(other, until);
            }
        }
        NEXT_WARN.put(mob, until);
        return true;
    }
}
