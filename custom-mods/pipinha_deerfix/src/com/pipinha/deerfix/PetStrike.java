package com.pipinha.deerfix;

import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Attack order for the pets that have no attack of their own (cow, duck, rabbit, bee...). Called by
 * kubejs/server_scripts/entities/petAssistOwner.js. It is not a MeleeAttackGoal on purpose: that is how
 * the script tells the pets that join fights by themselves.
 */
public final class PetStrike extends Goal {
    /** Before every goal of the animal: running away, following, eating. */
    private static final int PRIORITY = -1;
    private static final double SPEED = 1.3D;
    private static final int PATH_INTERVAL = 5;
    private static final int HIT_INTERVAL = 20;
    private static final double MIN_DAMAGE = 2.0D;
    private static final Map<Mob, PetStrike> STRIKES = new WeakHashMap<>();

    private final Mob pet;
    private LivingEntity victim;
    private int pathDelay;
    private int hitDelay;

    private PetStrike(Mob pet) {
        this.pet = pet;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static void start(Mob pet, LivingEntity victim) {
        PetStrike strike = STRIKES.get(pet);
        if (strike == null) {
            strike = new PetStrike(pet);
            STRIKES.put(pet, strike);
            pet.goalSelector.addGoal(PRIORITY, strike);
        }
        strike.victim = victim;
    }

    public static void stop(Mob pet) {
        PetStrike strike = STRIKES.get(pet);
        if (strike != null) {
            strike.victim = null;
        }
    }

    public static boolean isActive(Mob pet) {
        PetStrike strike = STRIKES.get(pet);
        return strike != null && strike.canUse();
    }

    @Override
    public boolean canUse() {
        return this.victim != null && this.victim.isAlive() && this.victim.level() == this.pet.level();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.pathDelay = 0;
        this.hitDelay = 0;
    }

    @Override
    public void stop() {
        this.pet.getNavigation().stop();
    }

    @Override
    public void tick() {
        this.pet.getLookControl().setLookAt(this.victim, 30.0F, 30.0F);
        if (--this.pathDelay <= 0) {
            this.pathDelay = PATH_INTERVAL;
            PetFollow.walkTo(this.pet, this.victim, SPEED);
        }
        if (--this.hitDelay <= 0 && this.pet.isWithinMeleeAttackRange(this.victim)
            && this.pet.getSensing().hasLineOfSight(this.victim)) {
            this.hitDelay = HIT_INTERVAL;
            double damage = this.pet.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
                ? this.pet.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0.0D;
            this.victim.hurt(this.pet.damageSources().mobAttack(this.pet), (float) Math.max(damage, MIN_DAMAGE));
        }
    }
}
