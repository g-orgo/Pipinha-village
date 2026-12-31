console.info("[SOCIETY] petAssistOwner.js loaded");

// Pets fight for their owner like vanilla wolves, until the target dies. Every pet does it by itself,
// except ranch animals (RANCH_ANIMALS and the horse family). Three automatic triggers:
// - the owner damages a mob: every such pet of the owner nearby goes after it, tamed targets
//   included (Redomesticate's TargetGoalMixin and vanilla Wolf.wantsToAttack refuse tamed ones);
// - a mob damages the owner: the same pets go after the attacker;
// - a mob is coming after the owner (the owner is its target): pets that are not fighting yet go
//   after it before the first hit.
// The owner can also command a pet from the pet wheel (global.runtime.petAssist.command): a commanded lock
// wins over the automatic triggers. Further commands queue up: when the target dies or is lost the pet
// goes after the next one. The lock ends with the queue, or when the pet is told to follow, stay or
// wander, or a whistle calls it back (global.runtime.petAssist.whistle).
// The pet is locked on that target: every tick the lock puts the target back if anything cleared it
// (vanilla target goals drop it beyond the follow range or out of sight).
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
  const BEE = Java.loadClass("net.minecraft.world.entity.animal.Bee");
  const ABSTRACT_HORSE = Java.loadClass("net.minecraft.world.entity.animal.horse.AbstractHorse");
  const ARMOR_STAND = Java.loadClass("net.minecraft.world.entity.decoration.ArmorStand");
  const COMPONENT = Java.loadClass("net.minecraft.network.chat.Component");
  const UUID_CLASS = Java.loadClass("java.util.UUID");
  const FOX = Java.loadClass("net.minecraft.world.entity.animal.Fox");
  const PET_FOLLOW = Java.loadClass("com.pipinha.deerfix.PetFollow");
  const PET_STRIKE = Java.loadClass("com.pipinha.deerfix.PetStrike");
  const PET_MARK_CHANNEL = "society.pet_mark";
  // Livestock: only fights when ordered from the wheel. A new farm animal of the pack goes here.
  const RANCH_ANIMALS = [
    "minecraft:cow", "minecraft:mooshroom", "minecraft:pig", "minecraft:sheep", "minecraft:chicken",
    "minecraft:goat", "minecraft:rabbit", "buzzier_bees:moobloom", "snowpig:snow_pig",
    "meadow:water_buffalo", "meadow:wooly_cow", "meadow:wooly_sheep", "meadow:umbra_cow", "meadow:warped_cow",
    "etcetera:chapple", "wildernature:minisheep", "untitledduckmod:duck", "untitledduckmod:goose",
    "autumnity:turkey", "snuffles:snuffle",
  ];
  // Pets that follow the owner stay well inside this box; vanilla OwnerHurtTargetGoal has no range.
  const SCAN_RADIUS = 24;
  // A target this far from its pet is lost (it fled or was carried away): the lock ends.
  const LOST_DISTANCE = 64;
  // Ticks between two looks for mobs coming after a player.
  const CHASE_SCAN_TICKS = 10;
  // Command range from the wheel (15 blocks); the center distance allows for the target's size and one tick of movement.
  const COMMAND_RANGE = 15;
  const COMMAND_CENTER_RANGE = 16.5;
  // Ticks after a whistle in which the pet ignores the automatic triggers.
  const WHISTLE_GRACE_TICKS = 200;
  // Pet UUID string -> { pet, victim, owner (UUID string), retargets, commanded, strike (PetStrike attack),
  // queue (next commanded victims, in order) }.
  const locks = {};
  // Pet UUID string -> { pet, until } while a whistle grace runs.
  const graces = {};
  let tickNow = 0;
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

  // A pet with a bite of its own: the vanilla "owner hurt target" goal (wolf, mod dogs) or a melee attack
  // goal (fox, lion, Wilder Nature dog, Redomesticate fighters). Quark's shiba, cats and ducks have neither.
  // Bees have the goal but only sting when angry, and die from it: they bump with PetStrike instead.
  const isFighter = (pet) =>
    !(pet instanceof BEE) &&
    (hasGoal(pet["redomesticate$getTargetSelector"](), OWNER_HURT_TARGET) ||
      hasGoal(pet["redomesticate$getGoalSelector"](), MELEE_ATTACK));

  // Pets without an attack of their own, and the babies (their attack waits for the adult), borrow the
  // PetStrike goal.
  const needsStrike = (pet) => !isFighter(pet) || pet.isBaby();

  const isFarFrom = (pet, owner) =>
    String(pet.level.dimension) !== String(owner.level.dimension) ||
    pet["distanceTo(net.minecraft.world.entity.Entity)"](owner) > SCAN_RADIUS;

  // Pets that fight without an order: all but the ranch animals. PetStrike moves the pet before any other
  // goal, so it never starts by itself on one that carries someone or is carried.
  const joinsAlone = (pet, owner) => {
    if (pet instanceof ABSTRACT_HORSE || RANCH_ANIMALS.indexOf(String(pet.type)) !== -1) return false;
    if (!needsStrike(pet)) return true;
    return TAMEABLE_UTILS.isTamed(pet) && !pet.isVehicle() && !pet.isPassenger() && !isFarFrom(pet, owner);
  };

  // Sitting (vanilla order) or staying (Redomesticate command 1): these pets never fight.
  const isStaying = (pet) => {
    if (pet instanceof TAMABLE_ANIMAL && pet.isOrderedToSit()) return true;
    if (pet instanceof FOX && pet.isSitting()) return true;
    return !!pet["redomesticate$isStayingStill"]();
  };

  const isValidTarget = (target) =>
    target instanceof LIVING && target.isAlive() && !(target instanceof PLAYER) &&
    !(target instanceof CREEPER) && !(target instanceof GHAST) && !(target instanceof ARMOR_STAND);

  // The wheel may send any living mob, creepers and ghasts included (explicit order), but never
  // tamed mobs, players, armor stands or NPCs.
  const isCommandable = (target) =>
    target instanceof LIVING && target.isAlive() && !(target instanceof PLAYER) &&
    !(target instanceof ARMOR_STAND) && !TAMEABLE_UTILS.isTamed(target) &&
    String(target.type).split(":")[0] !== "easy_npc";

  const playerOf = (uuidString, level) => {
    try {
      return level.getServer().getPlayerList().getPlayer(UUID_CLASS.fromString(uuidString));
    } catch (err) {
      return null;
    }
  };

  // Tells the owner's client to show or hide the mark icon above the victim; no-op while the owner is offline.
  const sendMark = (ownerUuid, victim, on) => {
    let owner = playerOf(ownerUuid, victim.level);
    if (!owner) return;
    owner.sendData(PET_MARK_CHANNEL, { id: Number(victim.id), on: on });
  };

  // The current victim of a lock and the ones waiting in its queue.
  const victimsOf = (lock) => [lock.victim].concat(lock.queue);

  // Hides the mark of the victim, unless a commanded lock of the same owner still has it, queued or not.
  const endMark = (ownerUuid, victim) => {
    let stillHeld = Object.keys(locks).some((key) => {
      let other = locks[key];
      return other.commanded && other.owner === ownerUuid && victimsOf(other).some((held) => held === victim);
    });
    if (!stillHeld) sendMark(ownerUuid, victim, false);
  };

  // Ends a lock, its queue and their marks. reason is only written to the log.
  const endLock = (key, reason) => {
    let lock = locks[key];
    if (!lock) return;
    delete locks[key];
    if (lock.strike) PET_STRIKE.stop(lock.pet);
    if (lock.commanded) victimsOf(lock).forEach((victim) => endMark(lock.owner, victim));
    debug(`release ${reason}: pet=${lock.pet.type} target=${lock.victim.type} retargets=${lock.retargets}`);
  };

  // Sends the pet after a target. Returns true when it goes with PetStrike.
  const sendAfter = (pet, target) => {
    let strike = needsStrike(pet);
    if (strike) PET_STRIKE.start(pet, target);
    else pet.setTarget(target);
    return strike;
  };

  // Sends every pet of the owner that joins fights alone, near the owner, after the target and locks it there.
  // idleOnly: pets already locked on a target keep it.
  const sendPets = (owner, target, why, idleOnly) => {
    let sent = 0;
    let skipped = [];
    owner.level.getEntitiesWithin(owner.boundingBox.inflate(SCAN_RADIUS)).forEach((pet) => {
      let key = null;
      if (!(pet instanceof MOB) || pet === target || !pet.isAlive() || !TAMEABLE_UTILS.isPetOf(owner, pet)) return;
      key = String(pet.uuid);
      if (idleOnly && locks[key]) return;
      if (locks[key] && locks[key].commanded) return;
      if (graces[key]) return;
      if (isStaying(pet)) return skipped.push(`${pet.type}:sitting`);
      if (!joinsAlone(pet, owner)) return;
      if (locks[key] && locks[key].strike) PET_STRIKE.stop(pet);
      locks[key] = { pet: pet, victim: target, owner: String(owner.uuid), retargets: 0, commanded: false, strike: sendAfter(pet, target), queue: [] };
      sent++;
      debug(`lock ${why}: pet=${pet.type} target=${target.type} owner=${owner.username}`);
    });
    if (sent === 0 && !idleOnly) debug(`no pet sent (${why}): target=${target.type} skipped=[${skipped.join(",")}]`);
  };

  EntityEvents.afterHurt((e) => {
    const victim = e.getEntity();
    let source = null;
    let attacker = null;
    try {
      // Environmental damage (walls, stalagmites) has no source entity, and the call must not throw.
      source = e.getSource();
      // KubeJS renames DamageSource.getEntity to getActual: getEntity does not exist in scripts.
      attacker = source ? source.getActual() : null;
      if (!attacker || !victim || attacker === victim) return;
      if (attacker instanceof PLAYER) {
        if (!attacker.isSpectator() && isValidTarget(victim)) sendPets(attacker, victim, "owner_hit", false);
      } else if (victim instanceof PLAYER && victim.isAlive() && isValidTarget(attacker)) {
        // Never against the owner's own pet (a stray bite or a pet hit by a sweep).
        if (!TAMEABLE_UTILS.isPetOf(victim, attacker)) sendPets(victim, attacker, "owner_hurt", false);
      }
    } catch (err) {
      logError("afterHurt", err);
    }
  });

  // Why a lock ends now, or null while the pet must keep fighting.
  const releaseReason = (lock) => {
    let pet = lock.pet;
    let victim = lock.victim;
    let owner = null;
    if (!pet.isAlive()) return "pet_gone";
    if (!victim.isAlive()) return "target_dead";
    if (isStaying(pet)) return "sit";
    if (String(TAMEABLE_UTILS.getOwnerUUIDOf(pet)) !== lock.owner) return "owner_changed";
    if (String(pet.level.dimension) !== String(victim.level.dimension)) return "other_dimension";
    if (pet["distanceTo(net.minecraft.world.entity.Entity)"](victim) > LOST_DISTANCE) return "lost";
    // PetStrike holds the follow goals back: without an order, the pet gives up when its owner walks away.
    if (lock.strike && !lock.commanded) {
      owner = playerOf(lock.owner, pet.level);
      if (!owner || isFarFrom(pet, owner)) return "owner_far";
    }
    return null;
  };

  // Moves a lock whose target is over to the next one in its queue that can still be reached.
  // Returns false when there is none: the lock keeps its last victim and must end.
  const nextTarget = (lock, reason) => {
    let done = lock.victim;
    let next = null;
    if (reason !== "target_dead" && reason !== "lost" && reason !== "other_dimension") return false;
    while (lock.queue.length > 0) {
      next = lock.queue.shift();
      lock.victim = next;
      endMark(lock.owner, done);
      if (releaseReason(lock) === null) {
        if (lock.strike) PET_STRIKE.stop(lock.pet);
        lock.strike = sendAfter(lock.pet, next);
        lock.retargets = 0;
        debug(`next in queue (${reason}): pet=${lock.pet.type} target=${next.type} left=${lock.queue.length}`);
        return true;
      }
      done = next;
    }
    return false;
  };

  // Mobs that have the player as target, before they land a hit.
  const defendFromChasers = (player) => {
    if (player.isSpectator() || !player.isAlive()) return;
    player.level.getEntitiesWithin(player.boundingBox.inflate(SCAN_RADIUS)).forEach((mob) => {
      if (!(mob instanceof MOB) || mob.getTarget() !== player || !isValidTarget(mob)) return;
      if (!TAMEABLE_UTILS.isPetOf(player, mob)) sendPets(player, mob, "owner_chased", true);
    });
  };

  // Lets the pet go: ends its lock (if any) and always drops the target and stops its walk,
  // so a pet told to wander stops fighting even when it had no lock.
  const release = (pet, reason) => {
    let key = String(pet.uuid);
    if (locks[key]) endLock(key, reason);
    pet.setTarget(null);
    pet.getNavigation().stop();
  };

  // Attack order from the wheel: the pet goes after the target, or queues it when it is already on an
  // order of this owner. The owner sees the mark on every target, queued ones included.
  // Returns true when the order was accepted (petBond.js rewards it).
  const command = (player, pet, targetId) => {
    let key = String(pet.uuid);
    let previous = null;
    let target = null;
    let targetName = null;
    let staying = false;
    let distance = 0;
    target = pet.level.getEntity(Number(targetId));
    if (!target) {
      player.displayClientMessage(COMPONENT.translatable("society.pet_wheel.invalid_target"), true);
      debug(`refused (no target): pet=${pet.type} id=${targetId}`);
      return;
    }
    // Checked before isCommandable, which refuses tamed mobs too.
    if (TAMEABLE_UTILS.isTamed(target)) {
      player.displayClientMessage(COMPONENT.translatable("society.pet_wheel.tamed"), true);
      debug(`refused (tamed): pet=${pet.type} target=${target.type}`);
      return;
    }
    if (!isCommandable(target)) {
      player.displayClientMessage(COMPONENT.translatable("society.pet_wheel.invalid_target"), true);
      debug(`refused (invalid target): pet=${pet.type} target=${target.type}`);
      return;
    }
    if (String(target.level.dimension) !== String(player.level.dimension)) {
      player.displayClientMessage(COMPONENT.translatable("society.pet_wheel.invalid_target"), true);
      return;
    }
    distance = target["distanceTo(net.minecraft.world.entity.Entity)"](player);
    if (distance > COMMAND_CENTER_RANGE) {
      // String, not number: a JS number would print as "15.0".
      player.displayClientMessage(COMPONENT.translatable("society.pet_wheel.too_far", String(COMMAND_RANGE)), true);
      debug(`refused (too far ${distance.toFixed(1)}): pet=${pet.type} target=${target.type}`);
      return;
    }
    previous = locks[key];
    staying = isStaying(pet);
    targetName = String(target.getName().getString());
    if (previous && previous.commanded && !staying && previous.owner === String(player.uuid)) {
      if (victimsOf(previous).some((held) => held === target)) {
        player.displayClientMessage(COMPONENT.translatable("society.pet_wheel.already_queued", targetName), true);
        return;
      }
      previous.queue.push(target);
      sendMark(previous.owner, target, true);
      player.displayClientMessage(COMPONENT.translatable("society.pet_wheel.queued", targetName), true);
      debug(`queued #${previous.queue.length}: pet=${pet.type} target=${target.type} owner=${player.username}`);
      return true;
    }
    if (previous) endLock(key, "new_order");
    // A pet that is staying is first put in follow mode, so it can go.
    if (staying) global.runtime.petApplyMode(pet, 2);
    delete graces[key];
    locks[key] = { pet: pet, victim: target, owner: String(player.uuid), retargets: 0, commanded: true, strike: sendAfter(pet, target), queue: [] };
    sendMark(String(player.uuid), target, true);
    player.displayClientMessage(COMPONENT.translatable("society.pet_wheel.attacking", targetName), true);
    debug(`command: pet=${pet.type} target=${target.type} owner=${player.username}`);
    return true;
  };

  // Calls the pet back: ends its lock, drops the target and the last attacker, walks it to the owner.
  const whistle = (player, pet) => {
    let key = String(pet.uuid);
    if (locks[key]) endLock(key, "whistle");
    pet.setTarget(null);
    pet.setLastHurtByMob(null);
    pet.getNavigation().stop();
    global.runtime.petApplyMode(pet, 2);
    graces[key] = { pet: pet, until: tickNow + WHISTLE_GRACE_TICKS };
    PET_FOLLOW.call(pet, player);
    player.displayClientMessage(COMPONENT.translatable("society.pet_wheel.coming_back"), true);
    debug(`whistle: pet=${pet.type} owner=${player.username}`);
  };

  // A commanded lock is alive on the owner's side: resend its marks when the owner logs in.
  PlayerEvents.loggedIn((e) => {
    try {
      Object.keys(locks).forEach((key) => {
        let lock = locks[key];
        if (!lock.commanded || lock.owner !== String(e.player.uuid)) return;
        victimsOf(lock).forEach((victim) => {
          if (victim.isAlive()) e.player.sendData(PET_MARK_CHANNEL, { id: Number(victim.id), on: true });
        });
      });
    } catch (err) {
      logError("login mark", err);
    }
  });

  // Server scripts may not write to global itself: the script would stop here.
  global.runtime.petAssist = {
    command: command,
    whistle: whistle,
    release: release,
  };

  ServerEvents.tick(global.timed("petAssist", (e) => {
    try {
      if (e.server.tickCount % CHASE_SCAN_TICKS === 0) e.server.players.forEach((player) => defendFromChasers(player));
    } catch (err) {
      logError("chase scan", err);
    }
  }));

  ServerEvents.tick(global.timed("petAssist", () => {
    let key = null;
    let lock = null;
    let reason = null;
    let current = null;
    tickNow++;
    try {
      for (key in graces) {
        if (tickNow > graces[key].until || !graces[key].pet.isAlive()) {
          delete graces[key];
          continue;
        }
        if (graces[key].pet.getTarget()) graces[key].pet.setTarget(null);
      }
      for (key in locks) {
        lock = locks[key];
        reason = releaseReason(lock);
        if (reason) {
          if (nextTarget(lock, reason)) continue;
          // Told to sit mid-fight: drop the target like vanilla Wolf.mobInteract does.
          if (reason === "sit" && lock.pet.getTarget() === lock.victim) lock.pet.setTarget(null);
          endLock(key, reason);
          continue;
        }
        if (lock.strike) continue;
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
  }));
})();
