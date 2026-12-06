console.info("[SOCIETY] petAssistOwner.js loaded");

// Pets attack a tamed animal their owner attacks. Vanilla and Redomesticate already make a pet
// with an "owner hurt target" goal (wolf, mod dogs, fox, any Redomesticate fighter) attack what
// the owner hits, but both skip tamed targets: Redomesticate's TargetGoalMixin (canAttack) refuses
// any mob of the same owner for every pet in redomesticate:command_whitelist, and vanilla
// Wolf.wantsToAttack refuses any tamed TamableAnimal or horse. Since every animal of the pack can be
// tamed by petting, an animal tamed by mistake (duck, chicken, sheep) became untouchable for the
// owner's dogs. Here the owner's hit sets the target directly, with the same gates the goals use
// (the pet has the goal, is tamed by this player, is not sitting or staying).
(function () {
  const DEBUG = true;
  const TAMEABLE_UTILS = Java.loadClass("com.evandev.redomesticate.util.TameableUtils");
  const TAMABLE_ANIMAL = Java.loadClass("net.minecraft.world.entity.TamableAnimal");
  const MOB = Java.loadClass("net.minecraft.world.entity.Mob");
  const PLAYER = Java.loadClass("net.minecraft.world.entity.player.Player");
  const OWNER_HURT_TARGET = Java.loadClass("net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal");
  const OWNER_HURT_TARGET_2 = Java.loadClass("com.evandev.redomesticate.content.entity.ai.goal.OwnerHurtTarget2Goal");
  const MELEE_ATTACK = Java.loadClass("net.minecraft.world.entity.ai.goal.MeleeAttackGoal");
  const CREEPER = Java.loadClass("net.minecraft.world.entity.monster.Creeper");
  const GHAST = Java.loadClass("net.minecraft.world.entity.monster.Ghast");
  const ARMOR_STAND = Java.loadClass("net.minecraft.world.entity.decoration.ArmorStand");
  // Pets that follow the owner stay well inside this box; vanilla OwnerHurtTargetGoal has no range.
  const SCAN_RADIUS = 24;
  let errorLogged = false;

  const debug = (message) => {
    if (!DEBUG) return;
    try {
      console.info(`[petassist] ${message}`);
    } catch (err) {
      console.error(`[petassist] debug log failed: ${err}`);
    }
  };

  const hasGoal = (selector, classes) => {
    let iterator = selector.getAvailableGoals().iterator();
    let goal = null;
    let i = 0;
    while (iterator.hasNext()) {
      goal = iterator.next().getGoal();
      for (i = 0; i < classes.length; i++) {
        if (goal instanceof classes[i]) return true;
      }
    }
    return false;
  };

  // HELP_TAMED: the pet has the "owner hurt target" goal, which already covers untamed targets,
  // so it only needs help against tamed ones. HELP_ALL: a TamableAnimal that can bite but has no
  // such goal (Wilder Nature dog), so it never helped its owner; it follows every owner hit.
  const HELP_NONE = 0;
  const HELP_TAMED = 1;
  const HELP_ALL = 2;
  const helpMode = (pet) => {
    if (hasGoal(pet["redomesticate$getTargetSelector"](), [OWNER_HURT_TARGET, OWNER_HURT_TARGET_2])) return HELP_TAMED;
    if (pet instanceof TAMABLE_ANIMAL && hasGoal(pet["redomesticate$getGoalSelector"](), [MELEE_ATTACK])) return HELP_ALL;
    return HELP_NONE;
  };

  // Sitting (vanilla order) or staying (Redomesticate command): the goals skip these pets too.
  const isStaying = (pet) => {
    if (pet instanceof TAMABLE_ANIMAL && pet.isOrderedToSit()) return true;
    return !!pet["redomesticate$isStayingStill"]();
  };

  // Sends one nearby mob after the victim when it is a fighting pet of the attacker. Returns 1 when sent.
  const sendPet = (pet, victim, owner, victimTamed) => {
    let mode = HELP_NONE;
    if (!(pet instanceof MOB) || pet === victim || !pet.isAlive() || pet.getTarget() === victim) return 0;
    if (!TAMEABLE_UTILS.isPetOf(owner, pet) || isStaying(pet)) return 0;
    mode = helpMode(pet);
    if (mode === HELP_NONE || (mode === HELP_TAMED && !victimTamed)) return 0;
    pet.setTarget(victim);
    debug(`target set: pet=${pet.type} victim=${victim.type} owner=${owner.username}`);
    return 1;
  };

  EntityEvents.afterHurt((e) => {
    const victim = e.getEntity();
    let sent = 0;
    let victimTamed = false;
    let source = null;
    let attacker = null;
    try {
      // Environmental damage (walls, stalagmites) has no source entity, and the call must not throw.
      source = e.getSource();
      attacker = source && typeof source.getEntity === "function" ? source.getEntity() : null;
      if (!(attacker instanceof PLAYER) || attacker.isSpectator()) return;
      if (!victim || !victim.isAlive() || victim instanceof PLAYER) return;
      // Same exclusions as vanilla Wolf.wantsToAttack (a tamed creeper would blow up the pets).
      if (victim instanceof CREEPER || victim instanceof GHAST || victim instanceof ARMOR_STAND) return;
      victimTamed = !!TAMEABLE_UTILS.isTamed(victim);
      victim.getLevel().getEntitiesWithin(attacker.boundingBox.inflate(SCAN_RADIUS)).forEach((pet) => {
        sent += sendPet(pet, victim, attacker, victimTamed);
      });
      if (sent === 0 && victimTamed) debug(`no pet sent: victim=${victim.type} owner=${attacker.username}`);
    } catch (err) {
      if (!errorLogged) {
        errorLogged = true;
        console.error(`[petassist] afterHurt failed: ${err}`);
      }
    }
  });
})();
