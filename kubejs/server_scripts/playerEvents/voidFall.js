console.info("[SOCIETY] voidFall.js loaded");

// Falling into the void never hurts a player (2026-12-19, owner request; same behaviour as
// the FTB Skies 2 Aero pack): below the world the player goes back to the top of the same
// column and falls again, without damage on landing.
// This file moves the player. The damage side (void damage and the fall after the teleport)
// is in startup_scripts/forgeEvents/voidFallGuard.js, which reads VOID_FALL_TAG.
//
// - The vanilla void hurts below min_y - 64. The teleport comes VOID_FALL_DEPTH blocks under
//   min_y, before that: y -120 in the overworld, y -56 in the End and in the Lost City.
// - Standing or sitting on a contraption (Sable or Create) that is not sinking: the player stays there,
//   whatever the height (the End holds ships around y -41). The guard blocks the damage.
// - On a contraption that keeps sinking for VOID_FALL_SINK_TICKS: the player is taken out.
//   The contraption itself (and its seats) is never moved.
// - Riding a mount (horse, boat, minecart, mod mounts, see voidFallIsMount): the mount goes up
//   with everyone on it, still mounted, and neither it nor they are hurt on landing.
// - A mount left in the middle of the fall is watched until it stops, and comes back too.
// - A tamed animal that falls alone is reported by the guard on its first void damage (no
//   search per tick) and goes to the nearest ground, or to its owner.
// - A villager (Easy NPC humanoid) is reported the same way and goes back to its villager home
//   (global.runtime.villagerHomeSpot, villagerHomeMechanics.js), or to the nearest ground if the
//   home cannot be found.
// - Wild mobs and empty vehicles nobody was riding keep falling.
// - Items rise back to the height of the player: VoidItems.java, in the pipinha_skybound mod.
// - Flying players (creative, spectator) are left alone.
// - Dimensions with a roof (Nether, Skull Cavern): the highest safe floor under the roof.
//
// It runs in the server tick, not in the player tick: after the player tick the connection
// puts the player back at the position of the start of the tick, undoing the teleport.
// The fall after a rescue counts no distance: no parkour XP and no ParCool roll on that landing.
// Log tag: [voidfall].
const VOID_FALL_TAG = "pipinhaVoidFall";
const VOID_FALL_DEPTH = 56;
// Blocks per second, downwards, from which a contraption counts as sinking.
const VOID_FALL_SINK_SPEED = 2;
const VOID_FALL_SINK_TICKS = 40;
// A jump on the deck leaves the ground for about 12 ticks.
const VOID_FALL_ABOARD_TICKS = 20;
// Landing and damage happen together; the protection ends some ticks later.
const VOID_FALL_LANDED_TICKS = 5;
// A mount that hovers never lands. Long, because a steered mount also stands still at the top
// until the packet reaches a client with a slow connection.
const VOID_FALL_STILL_TICKS = 100;
const VOID_FALL_SLOW_TICKS = 60;
const VOID_FALL_ROOFED = ["society:skull_cavern"];
const VOID_FALL_SEARCH_RADIUS = 32;
// Mounts that are neither living entities nor boats/minecarts. Anything else that carries a
// player (chairs, Create seats and contraptions) is not a mount and stays where it is.
const VOID_FALL_VEHICLES = [
  "automobility:automobile", "snowyspirit:sled",
  "farm_and_charm:cart", "farm_and_charm:plow", "farm_and_charm:seeder",
];
// Boats have no terminal speed and are deleted at min_y - 64: a mount also goes up when its
// next tick would pass this depth.
const VOID_FALL_MOUNT_DEPTH = 60;
const VOID_FALL_MOUNT_MAX_SPEED = 16;
// Boats break and animals are hurt by fallDistance; far below zero, no landing counts.
const VOID_FALL_NO_FALL = -10000;
const VOID_FALL_LIVING = Java.loadClass("net.minecraft.world.entity.LivingEntity");
const VOID_FALL_NPCS = ["easy_npc:humanoid", "easy_npc:humanoid_slim"];
const VOID_FALL_VEHICLE = Java.loadClass("net.minecraft.world.entity.vehicle.VehicleEntity");
const VOID_FALL_HORSE = Java.loadClass("net.minecraft.world.entity.animal.horse.AbstractHorse");
const VOID_FALL_TAMEABLE = Java.loadClass("com.evandev.redomesticate.util.TameableUtils");

// Player UUID -> { lastAboard, sinking, landed, failed, mount: { entity, y } or null, logged }
const voidFallStates = {};
// Mount or pet UUID -> { entity, y, landed, still }: falling after a rescue, no landing damage.
const voidFallHeld = {};
// Pet or villager UUID -> entity, reported by the guard and handled in the next server tick.
let voidFallPets = {};
let voidFallPetFailed = false;

const voidFallState = (player) => {
  let id = String(player.uuid);
  if (!voidFallStates[id]) {
    voidFallStates[id] = { lastAboard: -1000, sinking: 0, onCreate: false, landed: 0, failed: false, mount: null, logged: -1000 };
  }
  return voidFallStates[id];
};

const voidFallSable = () => Java.loadClass("dev.ryanhcode.sable.Sable").HELPER;

const voidFallSubLevel = (entity) => voidFallSable().getTrackingOrVehicleSubLevel(entity);

// The Create contraption (train, elevator, piston...) the entity is on, or null.
const VOID_FALL_DECKS = Java.loadClass("com.pipinha.skybound.hull.CreateDecks");
const VOID_FALL_CONTRAPTION = Java.loadClass("com.simibubi.create.content.contraptions.AbstractContraptionEntity");
const voidFallCreateDeck = (entity) => VOID_FALL_DECKS.aboard(entity);

const voidFallOnDeck = (entity) => !!voidFallSubLevel(entity) || !!voidFallCreateDeck(entity);

// Blocks per second. Create keeps no speed, only how far the contraption went in the last tick.
const voidFallDeckSpeed = (ship, deck, entity) => ship ? Number(ship.latestLinearVelocity.y())
  : Number(VOID_FALL_DECKS.verticalSpeed(deck, entity));

// An entity that may be moved: not a player, not a seat, not part of a contraption.
const voidFallIsMount = (entity) => {
  if (entity.isPlayer()) return false;
  if (!(entity instanceof VOID_FALL_LIVING) && !(entity instanceof VOID_FALL_VEHICLE)
    && VOID_FALL_VEHICLES.indexOf(String(entity.type)) < 0) return false;
  // A minecart that carries a Create contraption is part of it.
  if (voidFallStack(entity).some((other) => other instanceof VOID_FALL_CONTRAPTION)) return false;
  return !voidFallSable()["getContaining(net.minecraft.world.entity.Entity)"](entity);
};

const voidFallMountOf = (player) => {
  let root = null;
  if (!player.isPassenger()) return null;
  root = player.getRootVehicle();
  return voidFallIsMount(root) ? root : null;
};

// The entity and everything riding it, at any depth.
const voidFallStack = (entity) => {
  let list = [entity];
  entity.getPassengers().forEach((rider) => {
    voidFallStack(rider).forEach((other) => list.push(other));
  });
  return list;
};

const voidFallHasPlayer = (entity) => voidFallStack(entity).some((other) => other.isPlayer());

const voidFallOwner = (entity) => {
  let owner = VOID_FALL_TAMEABLE.getOwnerUUIDOf(entity);
  return owner ? String(owner) : "";
};

const voidFallIsTamed = (entity) => entity instanceof VOID_FALL_LIVING && !entity.isPlayer()
  && (!!VOID_FALL_TAMEABLE.isTamed(entity) || voidFallOwner(entity) !== ""
    || (entity instanceof VOID_FALL_HORSE && entity.isTamed()));

// "no" (falling), "held" (contraption that holds its height) or "sinking".
// A rider is aboard while the mount stands on the deck; on a seat, always.
const voidFallAboard = (player, mount, state, now) => {
  let body = mount || player;
  let ship = voidFallSubLevel(body);
  let deck = ship ? null : voidFallCreateDeck(body);
  let standing = mount ? mount.onGround() : player.onGround() || player.isPassenger() || player.onClimbable();
  if (!ship && !deck) {
    state.sinking = 0;
    // Create forgets who jumps, so its last contraption counts for as long as a jump takes.
    return state.onCreate && now - state.lastAboard <= VOID_FALL_ABOARD_TICKS ? "held" : "no";
  }
  state.onCreate = !!deck;
  if (standing) state.lastAboard = now;
  if (now - state.lastAboard > VOID_FALL_ABOARD_TICKS) {
    state.sinking = 0;
    return "no";
  }
  state.sinking = voidFallDeckSpeed(ship, deck, body) < -VOID_FALL_SINK_SPEED ? state.sinking + 1 : 0;
  return state.sinking >= VOID_FALL_SINK_TICKS ? "sinking" : "held";
};

const voidFallBlockPos = (x, y, z) => {
  let BlockPos = Java.loadClass("net.minecraft.core.BlockPos");
  return new BlockPos(x, y, z);
};

const voidFallIsFloor = (level, pos, block) => {
  let Direction = Java.loadClass("net.minecraft.core.Direction");
  let Blocks = Java.loadClass("net.minecraft.world.level.block.Blocks");
  return block.getFluidState().isEmpty() && block.isFaceSturdy(level, pos, Direction.UP)
    && !block["is(net.minecraft.world.level.block.Block)"](Blocks.MAGMA_BLOCK);
};

// True when a mount does not end inside a wall there.
const voidFallFits = (level, entity, x, y, z) =>
  level["noCollision(net.minecraft.world.entity.Entity,net.minecraft.world.phys.AABB)"](
    entity, entity.getBoundingBox().move(x - entity.x, y - entity.y + 0.01, z - entity.z)
  );

// Height of the highest safe floor under the roof of this column with `space` air blocks, or null.
const voidFallFloor = (level, x, z, space) => {
  let y = level.getMinBuildHeight() + level.dimensionType().logicalHeight() - 1;
  let underRoof = false;
  let air = 0;
  let pos = null;
  let block = null;
  for (; y >= level.getMinBuildHeight(); y--) {
    pos = voidFallBlockPos(x, y, z);
    block = level.getBlockState(pos);
    if (block.isAir()) {
      if (underRoof) air++;
      continue;
    }
    if (air >= space && voidFallIsFloor(level, pos, block)) return y + 1;
    underRoof = true;
    air = 0;
  }
  return null;
};

// Calls test(x, z) over the columns around, nearest ring first, until it gives a place.
const voidFallSearch = (x, z, step, test) => {
  let ring = 0;
  let i = 0;
  let j = 0;
  let found = null;
  for (ring = 0; ring <= VOID_FALL_SEARCH_RADIUS; ring += step) {
    for (i = -ring; i <= ring; i += step) {
      for (j = -ring; j <= ring; j += step) {
        if (Math.max(Math.abs(i), Math.abs(j)) !== ring) continue;
        found = test(x + i, z + j);
        if (found) return found;
      }
    }
  }
  return null;
};

const voidFallIsRoofed = (level) =>
  level.dimensionType().hasCeiling() || VOID_FALL_ROOFED.indexOf(String(level.dimension)) >= 0;

// Where a player, or a mount with its riders, comes back.
const voidFallTarget = (entity, level) => {
  let mount = !entity.isPlayer();
  let space = mount ? Math.max(2, Math.ceil(entity.getBbHeight() + (entity.isVehicle() ? 1.5 : 0))) : 2;
  let found = null;
  if (voidFallIsRoofed(level)) {
    found = voidFallSearch(Math.floor(entity.x), Math.floor(entity.z), 4, (x, z) => {
      let floor = voidFallFloor(level, x, z, space);
      if (floor === null || (mount && !voidFallFits(level, entity, x + 0.5, floor, z + 0.5))) return null;
      return [x + 0.5, floor, z + 0.5];
    });
  }
  return found || [entity.x, level.getMaxBuildHeight(), entity.z];
};

// Where an animal or vehicle with no player on it comes back. It cannot steer to an island, so
// it goes to the nearest ground in the loaded chunks, then to its owner (or last rider).
const voidFallLooseTarget = (entity, level, owner) => {
  let surface = null;
  let found = null;
  if (voidFallIsRoofed(level)) return voidFallTarget(entity, level);
  surface = Java.loadClass("net.minecraft.world.level.levelgen.Heightmap$Types").MOTION_BLOCKING_NO_LEAVES;
  found = voidFallSearch(Math.floor(entity.x), Math.floor(entity.z), 2, (x, z) => {
    let y = level.getHeight(surface, x, z);
    let pos = null;
    if (y <= level.getMinBuildHeight()) return null;
    pos = voidFallBlockPos(x, y - 1, z);
    if (!voidFallIsFloor(level, pos, level.getBlockState(pos))) return null;
    return voidFallFits(level, entity, x + 0.5, y, z + 0.5) ? [x + 0.5, y, z + 0.5] : null;
  });
  if (found) return found;
  if (owner && owner.isAlive() && owner.onGround() && owner.y > level.getMinBuildHeight()
    && String(owner.level.dimension) === String(level.dimension)) return [owner.x, owner.y, owner.z];
  return voidFallTarget(entity, level);
};

const voidFallAt = (entity) => [entity.x, entity.y, entity.z].map((v) => Math.round(v)).join(" ");

const voidFallSoften = (entity) => {
  entity.resetFallDistance();
  entity.potionEffects.add("minecraft:slow_falling", VOID_FALL_SLOW_TICKS, 3, false, false);
};

const voidFallProtectPlayer = (player) => {
  let state = voidFallState(player);
  player.persistentData.putBoolean(VOID_FALL_TAG, true);
  player.setOnGround(false);
  voidFallSoften(player);
  player.fallDistance = VOID_FALL_NO_FALL;
  state.lastAboard = -1000;
  state.onCreate = false;
  state.sinking = 0;
  state.landed = 0;
};

// Moves a mount and everyone on it inside the same dimension. teleportTo(x, y, z) keeps the same
// entities and the riders seated (no copy, no dismount). A horse or boat steered by a player is
// moved by that player's client, which ignores the teleport: it needs the vehicle packet, or its
// next packet brings the mount back down. One late packet may do that once; the next tick redoes it.
const voidFallMove = (entity, target) => {
  let MoveVehicle = Java.loadClass("net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket");
  let id = String(entity.uuid);
  let stack = voidFallStack(entity);
  entity["teleportTo(double,double,double)"](target[0], target[1], target[2]);
  // KubeJS renames setDeltaMovement(x, y, z) to setMotion.
  entity.setMotion(0, 0, 0);
  // Sends the zero speed to the clients, so a boat does not get faster on each fall.
  entity.hurtMarked = true;
  entity.setOnGround(false);
  if (entity instanceof VOID_FALL_LIVING) voidFallSoften(entity);
  entity.fallDistance = VOID_FALL_NO_FALL;
  voidFallHeld[id] = { entity: entity, y: target[1], landed: 0, still: 0 };
  stack.forEach((rider) => {
    if (!rider.isPlayer()) return;
    voidFallProtectPlayer(rider);
    rider.connection["send(net.minecraft.network.protocol.Packet)"](new MoveVehicle(entity));
  });
};

// Farm & Charm carts are pulled by an animal or a player that does not ride them: both go together.
const voidFallHitched = (mount, near) => {
  let id = String(mount.uuid);
  let other = null;
  if (typeof mount.getPulling === "function") {
    other = mount.getPulling();
    return other && !other.isPassenger() && voidFallIsMount(other) && !voidFallHasPlayer(other) ? [other] : [];
  }
  return near.filter((entity) => {
    if (typeof entity.getPulling !== "function" || entity.isPassenger() || voidFallHasPlayer(entity)) return false;
    other = entity.getPulling();
    return !!other && String(other.uuid) === id;
  });
};

// Moves the hitched ones to the same place, keeping their distance to the main one.
const voidFallMoveHitched = (hitched, start, target) => {
  hitched.forEach((other) => {
    voidFallMove(other, [target[0] + other.x - start[0], target[1] + other.y - start[1], target[2] + other.z - start[2]]);
  });
};

// Entities around, only read when someone is taken out of the void.
const voidFallNear = (entity) => {
  let list = [];
  entity.level.getEntitiesWithin(entity.getBoundingBox().inflate(VOID_FALL_SEARCH_RADIUS)).forEach((other) => {
    list.push(other);
  });
  return list;
};

const voidFallSendLoose = (entity, owner, why) => {
  let from = voidFallAt(entity);
  let target = voidFallLooseTarget(entity, entity.level, owner);
  voidFallMove(entity, target);
  console.info(`[voidfall] ${String(entity.type)} ${String(entity.level.dimension)} ${from} -> `
    + `${target.map((v) => Math.round(v)).join(" ")} (${why})`);
};

// Tamed animals falling next to the player go now: dogFollowTick would take the followers to the
// top after the player, without protection for the landing.
const voidFallSendNearPets = (near, player) => {
  let bottom = player.level.getMinBuildHeight();
  near.forEach((entity) => {
    if (entity.y >= bottom || entity.isPassenger() || entity.isRemoved() || !voidFallIsTamed(entity)) return;
    if (!voidFallIsMount(entity) || voidFallHasPlayer(entity) || (entity.onGround() && voidFallOnDeck(entity))) return;
    voidFallSendLoose(entity, player, "tamed, with the player");
  });
};

const voidFallSendUp = (player, near, why) => {
  let level = player.level;
  let target = voidFallTarget(player, level);
  let from = voidFallAt(player);
  let start = [player.x, player.y, player.z];
  let hitched = voidFallHitched(player, near);
  player["teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)"](
    level, target[0], target[1], target[2], player.getYRot(), player.getXRot()
  );
  voidFallProtectPlayer(player);
  voidFallMoveHitched(hitched, start, target);
  console.info(`[voidfall] ${player.username} ${String(level.dimension)} ${from} -> y ${Math.round(target[1])} (${why})`);
};

const voidFallSendMountUp = (player, mount, near, state, now, why) => {
  let from = voidFallAt(mount);
  let target = voidFallTarget(mount, mount.level);
  let start = [mount.x, mount.y, mount.z];
  let hitched = voidFallHitched(mount, near);
  voidFallMove(mount, target);
  voidFallMoveHitched(hitched, start, target);
  // A late client packet can repeat the rescue for some ticks: one line is enough.
  if (now - state.logged > 20) {
    console.info(`[voidfall] ${player.username} on ${String(mount.type)} ${String(mount.level.dimension)} ${from} -> `
      + `y ${Math.round(target[1])}, ${voidFallStack(mount).length - 1} riders, ${hitched.length} hitched (${why})`);
  }
  state.logged = now;
};

// Keeps the landing of rescued mounts and pets harmless until they stop falling.
const voidFallHold = () => {
  Object.keys(voidFallHeld).forEach((id) => {
    let held = voidFallHeld[id];
    let entity = held.entity;
    let landed = false;
    if (entity.isRemoved()) {
      delete voidFallHeld[id];
      return;
    }
    landed = entity.onGround() || entity.isInWater() || entity.isInLava() || entity.isPassenger();
    held.landed = landed ? held.landed + 1 : 0;
    held.still = Math.abs(entity.y - held.y) < 0.01 ? held.still + 1 : 0;
    held.y = entity.y;
    if (held.landed < VOID_FALL_LANDED_TICKS && held.still < VOID_FALL_STILL_TICKS) {
      entity.fallDistance = VOID_FALL_NO_FALL;
      return;
    }
    entity.resetFallDistance();
    delete voidFallHeld[id];
  });
};

// True when a mount is at the trigger height, or its next tick goes too close to the void.
const voidFallMountBelow = (mount, lastY) => {
  let bottom = mount.level.getMinBuildHeight();
  let speed = Math.max(-VOID_FALL_MOUNT_MAX_SPEED, Math.min(0, mount.y - lastY));
  if (mount.y >= bottom) return false;
  return mount.y < bottom - VOID_FALL_DEPTH || mount.y + speed < bottom - VOID_FALL_MOUNT_DEPTH;
};

// Remembers the mount the player rides and follows it after a dismount in the air, until it
// lands. Gives true when the player is riding it and it is low enough to go up.
const voidFallWatchMount = (player, mount, state) => {
  let watched = state.mount;
  let below = false;
  if (mount) {
    below = voidFallMountBelow(mount, watched && String(watched.entity.uuid) === String(mount.uuid) ? watched.y : mount.y);
    state.mount = { entity: mount, y: mount.y };
    return below;
  }
  if (!watched) return false;
  if (watched.entity.isRemoved() || watched.entity.onGround() || watched.entity.isInWater()
    || watched.entity.isPassenger() || voidFallHasPlayer(watched.entity)) {
    state.mount = null;
    return false;
  }
  below = voidFallMountBelow(watched.entity, watched.y);
  if (below) voidFallSendLoose(watched.entity, player, "left in the air");
  watched.y = watched.entity.y;
  return false;
};

const voidFallSendHome = (npc) => {
  let from = voidFallAt(npc);
  let spot = null;
  try {
    spot = global.runtime.villagerHomeSpot ? global.runtime.villagerHomeSpot(npc) : null;
  } catch (err) {
    console.error(`[voidfall] home of ${npc.uuid} failed: ${err}`);
  }
  // Out of an empty boat or cart, which keeps falling.
  if (npc.isPassenger()) npc.stopRiding();
  if (!spot) {
    voidFallSendLoose(npc, null, "villager, home not found");
    return;
  }
  // The path it was walking before the fall would lead it away from the home.
  npc.getNavigation().stop();
  voidFallMove(npc, spot);
  console.info(`[voidfall] ${String(npc.type)} ${npc.uuid} ${String(npc.level.dimension)} ${from} -> `
    + `${spot.map((v) => Math.round(v)).join(" ")} (villager home)`);
};

const voidFallRescuePet = (entity, server) => {
  let root = entity.getRootVehicle();
  let id = voidFallOwner(entity);
  let owner = null;
  // With a player aboard, the player's own tick decides. On a deck or a seat, it stays there.
  if (entity.isRemoved() || !entity.isAlive() || voidFallHasPlayer(root) || !voidFallIsMount(root)) return;
  if (root.onGround() && voidFallOnDeck(root)) return;
  if (root.y >= root.level.getMinBuildHeight()) return;
  if (VOID_FALL_NPCS.indexOf(String(entity.type)) >= 0) {
    voidFallSendHome(entity);
    return;
  }
  server.players.forEach((player) => {
    if (String(player.uuid) === id) owner = player;
  });
  voidFallSendLoose(root, owner, "tamed");
};

// Called by voidFallGuard.js inside the entity tick, where a teleport would be undone or half done.
global.runtime.voidFallOnPet = (entity) => {
  voidFallPets[String(entity.uuid)] = entity;
};

const voidFallPetsTick = (server) => {
  let pets = voidFallPets;
  let ids = Object.keys(pets);
  if (ids.length === 0) return;
  voidFallPets = {};
  ids.forEach((id) => voidFallRescuePet(pets[id], server));
};

// The protection of the fall ends when the player lands or flies by their own means.
const voidFallCheckLanding = (player, state) => {
  let riding = player.isPassenger();
  let landed = player.onGround() || player.isInWater() || player.isInLava()
    || (riding && !voidFallHeld[String(player.getRootVehicle().uuid)])
    || player.onClimbable() || player.getAbilities().flying;
  state.landed = landed ? state.landed + 1 : 0;
  if (state.landed < VOID_FALL_LANDED_TICKS) {
    // No distance is counted, so the landing gives no parkour XP (stat fall_one_cm, see
    // puffish_skills/categories/parkour/experience.json). Slow falling zeroes it, hence each tick.
    player.fallDistance = VOID_FALL_NO_FALL;
    return;
  }
  state.landed = 0;
  player.resetFallDistance();
  player.persistentData.remove(VOID_FALL_TAG);
};

const voidFallTick = (player, state, now) => {
  let aboard = "no";
  let mount = voidFallMountOf(player);
  let below = voidFallWatchMount(player, mount, state);
  let near = null;
  let why = "";
  if (!player.isAlive()) return;
  if (player.persistentData.getBoolean(VOID_FALL_TAG)) voidFallCheckLanding(player, state);
  if (!mount) below = player.y < player.level.getMinBuildHeight() - VOID_FALL_DEPTH;
  if (!below) {
    state.sinking = 0;
    return;
  }
  if (player.isSpectator() || (!mount && player.getAbilities().flying)) return;
  aboard = voidFallAboard(player, mount, state, now);
  if (aboard === "held") return;
  why = aboard === "sinking" ? "sinking contraption" : "fell";
  if (state.failed) {
    // An earlier rescue broke (a mount of some mod, for example): take at least the player out.
    voidFallSendUp(player, [], why);
    return;
  }
  near = voidFallNear(player);
  if (mount) voidFallSendMountUp(player, mount, near, state, now, why);
  else voidFallSendUp(player, near, why);
  voidFallSendNearPets(near, player);
};

ServerEvents.tick((e) => {
  const { server } = e;
  let now = server.getTickCount();
  server.players.forEach((player) => {
    let state = voidFallState(player);
    try {
      voidFallTick(player, state, now);
    } catch (err) {
      if (!state.failed) console.error(`[voidfall] tick failed (logged once per player): ${err}`);
      state.failed = true;
    }
  });
  try {
    voidFallPetsTick(server);
    voidFallHold();
  } catch (err) {
    if (!voidFallPetFailed) console.error(`[voidfall] mounts and pets failed (logged once): ${err}`);
    voidFallPetFailed = true;
  }
});

PlayerEvents.loggedOut((e) => {
  delete voidFallStates[String(e.player.uuid)];
});
