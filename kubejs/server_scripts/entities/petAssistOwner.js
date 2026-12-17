console.info("[SOCIETY] petAssistOwner.js loaded");

// Pets fight for their owner like vanilla wolves, until the target dies. Two triggers:
// - the owner damages a mob: every fighting pet of the owner nearby goes after it, tamed targets
//   included (Redomesticate's TargetGoalMixin and vanilla Wolf.wantsToAttack refuse tamed ones);
// - a mob damages the owner: the same pets go after the attacker.
// The pet is locked on that target: every tick the lock puts the target back if anything cleared it
// (vanilla target goals drop it beyond the follow range or out of sight). The lock ends only when the
// target dies, the pet is told to sit/stay, or the target is lost (other dimension, unloaded, too far).
// Redomesticate's swingThroughPets cancels the owner's hit on an own pet without Shift, so a tamed
// animal of the owner is only a target when hit with Shift (no damage, no trigger).
(function () {
  const DEBUG = true;
  const TAMEABLE_UTILS = Java.loadClass("com.evandev.redomesticate.util.TameableUtils");
  const TAMABLE_ANIMAL = Java.loadClass("net.minecraft.world.entity.TamableAnimal");
  const MOB = Java.loadClass("net.minecraft.world.entity.Mob");
  const LIVING = Java.loadClass("net.minecraft.world.entity.LivingEntity");
  const PLAYER = Java.loadClass("net.minecraft.world.entity.player.Player");
  const OWNER_HURT_TARGET = Java.loadClass("net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal");
  const MELEE_ATTACK = Java.loadClass("net.minecraft.world.entity.ai.goal.MeleeAttackGoal");
  const CREEPER = Java.loadClass("net.minecraft.world.entity.monster.Creeper");
  const GHAST = Java.loadClass("net.minecraft.world.entity.monster.Ghast");
  const ARMOR_STAND = Java.loadClass("net.minecraft.world.entity.decoration.ArmorStand");
  // Pets that follow the owner stay well inside this box; vanilla OwnerHurtTargetGoal has no range.
  const SCAN_RADIUS = 24;
  // A target this far from its pet is lost (it fled or was carried away): the lock ends.
  const LOST_DISTANCE = 64;
  // Pet UUID string -> { pet, victim, owner (UUID string), retargets }.
  const locks = {};
  let errorLogged = false;

  const debug = (message) => {
    if (DEBUG) console.info(`[petassist] ${message}`);
  };

  const logError = (where, err) => {
    if (errorLogged) return;
    errorLogged = true;
    console.error(`[petassist] ${where} failed: ${err}`);
  };

  const hasGoal = (selector, goalClass) => {
    let iterator = selector.getAvailableGoals().iterator();
    while (iterator.hasNext()) {
      if (iterator.next().getGoal() instanceof goalClass) return true;
    }
    return false;
  };

  // A pet that can bite: the vanilla "owner hurt target" goal (wolf, mod dogs) or a melee attack
  // goal (fox, Wilder Nature dog, Redomesticate fighters). Ducks and sheep have neither.
  const isFighter = (pet) =>
    hasGoal(pet["redomesticate$getTargetSelector"](), OWNER_HURT_TARGET) ||
    hasGoal(pet["redomesticate$getGoalSelector"](), MELEE_ATTACK);

  // Sitting (vanilla order) or staying (Redomesticate command 1): these pets never fight.
  const isStaying = (pet) => {
    if (pet instanceof TAMABLE_ANIMAL && pet.isOrderedToSit()) return true;
    return !!pet["redomesticate$isStayingStill"]();
  };

  const isValidTarget = (target) =>
    target instanceof LIVING && target.isAlive() && !(target instanceof PLAYER) &&
    !(target instanceof CREEPER) && !(target instanceof GHAST) && !(target instanceof ARMOR_STAND);

  // Sends every fighting pet of the owner near the owner after the target and locks it there.
  const sendPets = (owner, target, why) => {
    let sent = 0;
    let skipped = [];
    owner.level.getEntitiesWithin(owner.boundingBox.inflate(SCAN_RADIUS)).forEach((pet) => {
      if (!(pet instanceof MOB) || pet === target || !pet.isAlive() || !TAMEABLE_UTILS.isPetOf(owner, pet)) return;
      if (isStaying(pet)) return skipped.push(`${pet.type}:sitting`);
      if (!isFighter(pet)) return;
      pet.setTarget(target);
      locks[String(pet.uuid)] = { pet: pet, victim: target, owner: String(owner.uuid), retargets: 0 };
      sent++;
      debug(`lock ${why}: pet=${pet.type} target=${target.type} owner=${owner.username}`);
    });
    if (sent === 0) debug(`no pet sent (${why}): target=${target.type} skipped=[${skipped.join(",")}]`);
  };

  EntityEvents.afterHurt((e) => {
    const victim = e.getEntity();
    let source = null;
    let attacker = null;
    try {
      // Environmental damage (walls, stalagmites) has no source entity, and the call must not throw.
      source = e.getSource();
      attacker = source && typeof source.getEntity === "function" ? source.getEntity() : null;
      if (!attacker || !victim || attacker === victim) return;
      if (attacker instanceof PLAYER) {
        if (!attacker.isSpectator() && isValidTarget(victim)) sendPets(attacker, victim, "owner_hit");
      } else if (victim instanceof PLAYER && victim.isAlive() && isValidTarget(attacker)) {
        // Never against the owner's own pet (a stray bite or a pet hit by a sweep).
        if (!TAMEABLE_UTILS.isPetOf(victim, attacker)) sendPets(victim, attacker, "owner_hurt");
      }
    } catch (err) {
      logError("afterHurt", err);
    }
  });

  // Why a lock ends now, or null while the pet must keep fighting.
  const releaseReason = (lock) => {
    let pet = lock.pet;
    let victim = lock.victim;
    if (!pet.isAlive()) return "pet_gone";
    if (!victim.isAlive()) return "target_dead";
    if (isStaying(pet)) return "sit";
    if (String(TAMEABLE_UTILS.getOwnerUUIDOf(pet)) !== lock.owner) return "owner_changed";
    if (String(pet.level.dimension) !== String(victim.level.dimension)) return "other_dimension";
    if (pet["distanceTo(net.minecraft.world.entity.Entity)"](victim) > LOST_DISTANCE) return "lost";
    return null;
  };

  ServerEvents.tick(() => {
    let key = null;
    let lock = null;
    let reason = null;
    let current = null;
    try {
      for (key in locks) {
        lock = locks[key];
        reason = releaseReason(lock);
        if (reason) {
          delete locks[key];
          // Told to sit mid-fight: drop the target like vanilla Wolf.mobInteract does.
          if (reason === "sit" && lock.pet.getTarget() === lock.victim) lock.pet.setTarget(null);
          debug(`release ${reason}: pet=${lock.pet.type} target=${lock.victim.type} retargets=${lock.retargets}`);
          continue;
        }
        current = lock.pet.getTarget();
        if (current === lock.victim) continue;
        lock.retargets++;
        if (lock.retargets === 1 || lock.retargets % 100 === 0) {
          debug(`retarget #${lock.retargets}: pet=${lock.pet.type} target=${lock.victim.type} had=${current ? current.type : "none"}`);
        }
        lock.pet.setTarget(lock.victim);
      }
    } catch (err) {
      logError("lock tick", err);
    }
  });
})();
