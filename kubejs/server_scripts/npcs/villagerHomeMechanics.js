console.info("[SOCIETY] villagerMechanics.js loaded");

const npcMap = new Map([
  ["carpenter", "humanoid/carpenter"],
  ["market", "humanoid/market"],
  ["blacksmith", "humanoid/blacksmith"],
  ["shepherd", "humanoid_slim/shepherd"],
  ["fisher", "humanoid_slim/fisher"],
  ["banker", "humanoid_slim/banker"],
  ["librarian", "humanoid_slim/librarian"],
  ["witch", "humanoid_slim/witch"],
  ["trader", "humanoid/trader"]
]);
const isHomeNpc = (entity) => entity.type === "easy_npc:humanoid" || entity.type === "easy_npc:humanoid_slim";
const getBoundNpc = (level, block, boundNpc) => {
  let nearbyNPCs = level.getLevel()
    .getServer()
    .getEntities()
    .filter((entityType) => entityType.type === "easy_npc:humanoid" || entityType.type === "easy_npc:humanoid_slim");
  let foundNpc = -1;
  nearbyNPCs.forEach((e) => {
    if (e.getUuid().toString() === boundNpc) {
      foundNpc = e;
    }
  });
  return foundNpc;
};

// A home placed on a Sable contraption lives in the contraption's plot, about 20 million blocks
// away from where it is seen. The NPC must spawn and be searched at the visible (world) position.
const homeWorldPos = (level, block) => {
  let pos = { x: block.x, y: block.y, z: block.z, ship: false };
  let sable;
  let world;
  try {
    sable = Java.loadClass("dev.ryanhcode.sable.Sable").HELPER;
    if (sable["getContaining(net.minecraft.world.level.Level,net.minecraft.core.Vec3i)"](level, block.pos)) {
      world = sable["projectOutOfSubLevel(net.minecraft.world.level.Level,net.minecraft.core.Position)"](
        level,
        Java.loadClass("net.minecraft.world.phys.Vec3").atBottomCenterOf(block.pos)
      );
      pos = { x: world.x(), y: world.y(), z: world.z(), ship: true };
    }
  } catch (err) {
    console.warn(`[villagerHome] world position failed: ${err}`);
  }
  return pos;
};

// Where each home is, for the villager that falls into the void (playerEvents/voidFall.js). It is a
// Sable tracking point, as in homeCommand.js: Sable keeps it on the contraption, reads it from disk
// when the contraption is unloaded, and moves it on assembly and disassembly.
// Saved in server.persistentData, by NPC UUID, as "dimension|point uuid". Log tag: [villagerHome].
const HOME_POINTS_KEY = "pipinhaNpcHomePoints";
// Heights above the bottom of the home block. The point stays inside the block: assembly only
// takes the points inside the bounds of its blocks.
const HOME_POINT_LIFT = 0.1;
const HOME_ARRIVE_LIFT = 0.15;
const HOME_SHIP_LIFT_EXTRA = 0.2;
const homeTrackingPoints = (level) =>
  Java.loadClass("dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData").getOrLoad(level);

const saveHomePoint = (level, block, uuid) => {
  let Vector3d = Java.loadClass("org.joml.Vector3d");
  let TrackingPoint = Java.loadClass("dev.ryanhcode.sable.sublevel.tracking_points.TrackingPoint");
  let sable = Java.loadClass("dev.ryanhcode.sable.Sable").HELPER;
  let ship = sable["getContaining(net.minecraft.world.level.Level,net.minecraft.core.Vec3i)"](level, block.pos);
  let at = new Vector3d(block.x + 0.5, block.y + HOME_POINT_LIFT, block.z + 0.5);
  let id = Java.loadClass("java.util.UUID").randomUUID();
  let data = level.server.persistentData;
  let saved = data.getCompound(HOME_POINTS_KEY);
  let world = null;
  if (ship) {
    // The last value tells where the point is if the contraption was never saved to disk.
    world = homeWorldPos(level, block);
    homeTrackingPoints(level).setTrackingPoint(id, new TrackingPoint(
      true, ship.getUniqueId(), ship.getLastSerializationPointer(), at, new Vector3d(world.x, world.y, world.z)
    ));
  } else {
    homeTrackingPoints(level).setTrackingPoint(id, new TrackingPoint(false, null, null, at, null));
  }
  // On a Create contraption the point is kept in place by the pipinha_skybound mod.
  Java.loadClass("com.pipinha.skybound.hull.CreateAnchors").follow(level, id, null);
  saved.putString(uuid, `${String(level.dimension)}|${String(id)}`);
  data.put(HOME_POINTS_KEY, saved);
  return String(id);
};

const forgetHomePoint = (level, uuid) => {
  let data = level.server.persistentData;
  let saved = data.getCompound(HOME_POINTS_KEY);
  let parts = null;
  if (!saved.contains(uuid)) return;
  parts = String(saved.getString(uuid)).split("|");
  saved.remove(uuid);
  data.put(HOME_POINTS_KEY, saved);
  if (parts[0] === String(level.dimension)) {
    homeTrackingPoints(level).removeTrackingPoint(Java.loadClass("java.util.UUID").fromString(parts[1]));
    Java.loadClass("com.pipinha.skybound.hull.CreateAnchors").forget(level, Java.loadClass("java.util.UUID").fromString(parts[1]));
  }
};

const boundHomeAt = (level, pos, uuid) => {
  let block = level.getBlock(pos.getX(), pos.getY(), pos.getZ());
  let nbt = null;
  if (String(block.id) !== "society:villager_home") return null;
  nbt = block.getEntityData();
  return nbt && nbt.data && global.nbtStr(nbt.data.boundNpc) === uuid ? block : null;
};

// Positions of the block entities in the loaded part of every contraption of the level.
const shipBlockEntityPositions = (level) => {
  let Container = Java.loadClass("dev.ryanhcode.sable.api.sublevel.SubLevelContainer");
  let list = [];
  Container["getContainer(net.minecraft.server.level.ServerLevel)"](level).getAllSubLevels().forEach((ship) => {
    ship.getPlot().getLoadedChunks().forEach((holder) => {
      holder.getChunk().getBlockEntities().keySet().forEach((pos) => list.push(pos));
    });
  });
  return list;
};

// Homes placed before the points existed: the home position of the NPC, then the loaded contraptions.
const findBoundHome = (level, npc, uuid) => {
  let found = npc.hasHomePosition() ? boundHomeAt(level, npc.getHomePosition(), uuid) : null;
  if (found) return found;
  shipBlockEntityPositions(level).forEach((pos) => {
    if (!found) found = boundHomeAt(level, pos, uuid);
  });
  return found;
};

// World position [x, y, z] over the home of the NPC, in the dimension it is in, or null.
global.runtime.villagerHomeSpot = (npc) => {
  let level = npc.level;
  let uuid = npc.getUuid().toString();
  let UUID = Java.loadClass("java.util.UUID");
  let saved = level.server.persistentData.getCompound(HOME_POINTS_KEY);
  let parts = saved.contains(uuid) ? String(saved.getString(uuid)).split("|") : null;
  let place = null;
  let block = null;
  let at = null;
  if (parts && parts[0] === String(level.dimension)) {
    place = homeTrackingPoints(level).take(UUID.fromString(parts[1]), false);
  }
  if (!place) {
    block = findBoundHome(level, npc, uuid);
    if (!block) return null;
    place = homeTrackingPoints(level).take(UUID.fromString(saveHomePoint(level, block, uuid)), false);
    if (!place) return null;
  }
  at = place.position();
  // Loads the chunk, so the villager is saved there even with no player around.
  level["getChunk(int,int)"](Math.floor(at.x() / 16), Math.floor(at.z() / 16));
  return [at.x(), at.y() + HOME_ARRIVE_LIFT + (place.subLevelId() ? HOME_SHIP_LIFT_EXTRA : 0), at.z()];
};

// NPCs whose home was taken down while they were in an unloaded chunk (left behind by a moving
// contraption, for example). They are removed as soon as they load again, so the home can always
// be picked up without duplicating the villager.
const EVICTED_KEY = "pipinhaEvictedHomeNpcs";
const evictHomeNpc = (server, uuid) => {
  let evicted = server.persistentData.getCompound(EVICTED_KEY);
  evicted.putBoolean(uuid, true);
  server.persistentData.put(EVICTED_KEY, evicted);
};
["easy_npc:humanoid", "easy_npc:humanoid_slim"].forEach((npcType) => {
  EntityEvents.spawned(npcType, (e) => {
    const entity = e.entity;
    const server = e.level.server;
    let evicted = server.persistentData.getCompound(EVICTED_KEY);
    let uuid = entity.getUuid().toString();
    if (!evicted.contains(uuid)) return;
    evicted.remove(uuid);
    server.persistentData.put(EVICTED_KEY, evicted);
    console.info(`[villagerHome] removed evicted npc ${uuid}`);
    server.scheduleInTicks(1, () => entity.discard());
  });
});

// A home whose villager died or was left behind by a moving contraption calls it back: with a player
// near the home and the bound NPC not loaded for HOME_MISSING_CHECKS checks in a row, a new one
// comes from the preset and is bound to the home. The old one, if it still exists in an unloaded
// chunk, is evicted. Friendship lives in the player, so nothing is lost.
const HOME_CHECK_TICKS = 100;
const HOME_MISSING_CHECKS = 3;
const HOME_CHECK_CHUNKS = 3;
const HOME_CHECK_DISTANCE = 48;
// NPC UUID -> checks in a row without finding it.
let homeMissing = {};
let homeCheckFailed = false;

// Homes with a villager near the player, on the ground and on contraptions.
const homesNear = (player) => {
  let level = player.level;
  let source = level.getChunkSource();
  let cx = Math.floor(player.x / 16);
  let cz = Math.floor(player.z / 16);
  let positions = shipBlockEntityPositions(level);
  let homes = [];
  let chunk = null;
  let i = 0;
  let j = 0;
  for (i = -HOME_CHECK_CHUNKS; i <= HOME_CHECK_CHUNKS; i++) {
    for (j = -HOME_CHECK_CHUNKS; j <= HOME_CHECK_CHUNKS; j++) {
      chunk = source.getChunkNow(cx + i, cz + j);
      if (chunk) chunk.getBlockEntities().keySet().forEach((pos) => positions.push(pos));
    }
  }
  positions.forEach((pos) => {
    let block = level.getBlock(pos.getX(), pos.getY(), pos.getZ());
    let nbt = null;
    let uuid = "";
    let type = "";
    let at = null;
    if (String(block.id) !== "society:villager_home") return;
    nbt = block.getEntityData();
    if (!nbt || !nbt.data) return;
    uuid = String(global.nbtStr(nbt.data.boundNpc) || "");
    type = String(global.nbtStr(nbt.data.type) || "");
    if (uuid.length !== 36 || !npcMap.has(type)) return;
    at = homeWorldPos(level, block);
    if (Math.abs(at.x - player.x) > HOME_CHECK_DISTANCE || Math.abs(at.y - player.y) > HOME_CHECK_DISTANCE
      || Math.abs(at.z - player.z) > HOME_CHECK_DISTANCE) return;
    homes.push({ level: level, block: block, uuid: uuid, type: type, at: at });
  });
  return homes;
};

const callVillagerBack = (server, home) => {
  let level = home.level;
  let at = home.at;
  let homeBox = AABB.of(at.x - 2, at.y - 2, at.z - 2, at.x + 2, at.y + 2, at.z + 2);
  let before = [];
  let arrived = [];
  let uuid = "";
  let nbt = null;
  level.getEntitiesWithin(homeBox).forEach((entity) => {
    if (isHomeNpc(entity)) before.push(entity.getUuid().toString());
  });
  server.runCommandSilent(
    `execute in ${level.dimension} run easy_npc preset import_new custom easy_npc:preset/${npcMap.get(home.type)}.npc.nbt ${at.x} ${at.y + 0.25} ${at.z}`
  );
  level.getEntitiesWithin(homeBox).forEach((entity) => {
    if (isHomeNpc(entity) && before.indexOf(entity.getUuid().toString()) < 0) arrived.push(entity);
  });
  if (arrived.length === 0) {
    console.warn(`[villagerHome] ${home.type} ${home.uuid} is missing and could not come back`);
    return;
  }
  uuid = arrived[0].getUuid().toString();
  server.runCommandSilent(`easy_npc navigation set home ${uuid} ${at.x} ${at.y + 0.25} ${at.z}`);
  nbt = home.block.getEntityData();
  nbt.merge({ data: { boundNpc: uuid } });
  global.setBlockEntityData(home.block, nbt);
  evictHomeNpc(server, home.uuid);
  forgetHomePoint(level, home.uuid);
  saveHomePoint(level, home.block, uuid);
  console.info(`[villagerHome] ${home.type} ${home.uuid} was missing, back home as ${uuid}`);
};

ServerEvents.tick((e) => {
  const server = e.server;
  let loaded = {};
  let missing = {};
  let seen = {};
  if (server.tickCount % HOME_CHECK_TICKS !== 0) return;
  try {
    server.getEntities().forEach((entity) => {
      if (isHomeNpc(entity)) loaded[entity.getUuid().toString()] = true;
    });
    server.players.forEach((player) => {
      homesNear(player).forEach((home) => {
        if (loaded[home.uuid] || seen[home.uuid]) return;
        seen[home.uuid] = true;
        missing[home.uuid] = (homeMissing[home.uuid] || 0) + 1;
        if (missing[home.uuid] < HOME_MISSING_CHECKS) return;
        delete missing[home.uuid];
        callVillagerBack(server, home);
      });
    });
    homeMissing = missing;
  } catch (err) {
    if (!homeCheckFailed) console.error(`[villagerHome] missing villager check failed (logged once): ${err}`);
    homeCheckFailed = true;
  }
});

BlockEvents.placed("society:villager_home", (e) => {
  const { player, block, level, server } = e;
  if (player.isFake()) e.cancel();
  // 1.21.1: the home type lives in the minecraft:custom_data component, not item NBT.
  const homeCustom = player.getHeldItem("main_hand").get(Java.loadClass("net.minecraft.core.component.DataComponents").CUSTOM_DATA);
  const homeNbt = homeCustom ? homeCustom.copyTag() : null;
  let nbt = block.getEntityData();
  const { x, y, z } = homeWorldPos(level, block);
  let homeBox;
  let neighbourUuids = [];
  let nearbyNPCs = [];
  if (homeNbt) {
    let villagerType = String(homeNbt.getString("type"));
    let day = global.getDay(level);
    if (!player.persistentData.npcData) player.persistentData.npcData = {}
    let npcData = player.persistentData.npcData[villagerType];
    if (!npcData) {
      player.persistentData.npcData[villagerType] = {
        friendship: -1,
        dayLastChatted: -1,
        dayLastGifted: -4,
        dayLastPlaced: -10,
        maxGifted: false,
      }
      npcData = player.persistentData.npcData[villagerType];
    }
    if (!npcData.dayLastPlaced) npcData.dayLastPlaced = -10
    if (day > global.nbtNum(npcData.dayLastPlaced) + 10 || global.nbtNum(npcData.dayLastPlaced) - day > 1) {
      // No minimum distance between villagers: several homes may share the same roof. The new
      // NPC is told apart from the neighbours by the UUIDs that were already there before the spawn.
      homeBox = AABB.of(x - 2, y - 2, z - 2, x + 2, y + 2, z + 2);
      level.getEntitiesWithin(homeBox).forEach((entity) => {
        if (isHomeNpc(entity)) neighbourUuids.push(entity.getUuid().toString());
      });

      if (player) {
        server.runCommandSilent(
          `execute in ${level.dimension} run easy_npc preset import_new custom easy_npc:preset/${npcMap.get(
            String(villagerType)
          )}.npc.nbt ${x} ${y + 0.25} ${z}`
        );
        nearbyNPCs = level
          .getEntitiesWithin(homeBox)
          .filter((entity) => isHomeNpc(entity) && neighbourUuids.indexOf(entity.getUuid().toString()) < 0);
        console.info(`[villagerHome] ${player.username} placed ${villagerType} home, ${neighbourUuids.length} villager(s) already nearby, ${nearbyNPCs.length} new`);
        if (nearbyNPCs.length == 0) {
          player.tell(Text.translatable("society.villager_home.error").red());
          player.inventoryMenu.broadcastFullState();
          e.cancel();
          return;
        }

        level.spawnParticles(
          "ribbits:spell",
          true,
          nearbyNPCs[0].x,
          nearbyNPCs[0].y + 1.5,
          nearbyNPCs[0].z,
          0.2 * rnd(1, 2),
          0.2 * rnd(1, 2),
          0.2 * rnd(1, 2),
          20,
          0.05
        );
        server.runCommandSilent(
          `playsound botania:starcaller block @a ${player.x} ${player.y} ${player.z}`
        );
        server.runCommandSilent(`easy_npc navigation set home ${nearbyNPCs[0].getUuid()} ${x} ${y + 0.25} ${z}`)
        nbt.merge({
          data: {
            type: villagerType,
            boundNpc: nearbyNPCs[0].getUuid().toString(),
            placer: player.getUuid().toString(),
          },
        });
        global.setBlockEntityData(block, nbt)
        try {
          saveHomePoint(level, block, nearbyNPCs[0].getUuid().toString());
        } catch (err) {
          console.error(`[villagerHome] home point failed: ${err}`);
        }
        player.tell(
          Text.translatable(
            "society.villager_home.moved_in",
            Text.translatable(`dialog.npc.${villagerType}.name`).gold()
          )
        );
        npcData.dayLastPlaced = day
      } else {
        player.tell(Text.translatable("society.villager_home.error").red());
        player.inventoryMenu.broadcastFullState();
        e.cancel();
      }
    } else {
      player.tell(Text.translatable("society.villager_home.recently_moved_in").red());
      player.inventoryMenu.broadcastFullState();
      e.cancel();
    }
  } else {
    player.tell(Text.translatable("society.villager_home.error").red());
    player.inventoryMenu.broadcastFullState();
    e.cancel();
  }
});
BlockEvents.broken("society:villager_home", (e) => {
  const { block, player, level, server } = e;
  let nbt = block.getEntityData();
  // 1.21.1: block entity fields arrive as StringTag (quoted when stringified); normalize them.
  let type = global.nbtStr(nbt.data.type);
  let placer = global.nbtStr(nbt.data.placer);
  let boundNpc = global.nbtStr(nbt.data.boundNpc);
  if (player.getUuid().toString() !== placer && placer != -1 && !player.isCreative()) {
    player.tell(
      Text.translatable(
        "society.villager_home.not_invited_by_you",
        Text.translatable(`dialog.npc.${type}.name`).gold()
      ).red()
    );
    e.cancel();
    return;
  }

  // Unbound home (never received a villager): breaks normally, nothing to move out.
  if (type === "" || placer === "" || boundNpc === "") return;

  try {
    forgetHomePoint(level, boundNpc);
  } catch (err) {
    console.error(`[villagerHome] home point removal failed: ${err}`);
  }

  let foundNpc = getBoundNpc(level, block, boundNpc);
  if (foundNpc != -1) {
    foundNpc.setRemoved("unloaded_to_chunk");
    level.spawnParticles(
      "windswept:feather_cloak",
      true,
      foundNpc.x,
      foundNpc.y + 1.5,
      foundNpc.z,
      0.2 * rnd(1, 2),
      0.2 * rnd(1, 2),
      0.2 * rnd(1, 2),
      20,
      0.05
    );
  } else {
    // The villager is not loaded (left behind by a moving contraption, or far away): it is
    // removed when its chunk loads again, instead of locking the home in place.
    evictHomeNpc(server, boundNpc);
    console.info(`[villagerHome] ${player.username} took down ${type} home, npc ${boundNpc} not loaded, evicted`);
  }
  server.runCommandSilent(
    `playsound windswept:block.pinecone.note block @a ${player.x} ${player.y} ${player.z}`
  );
  player.tell(
    Text.translatable(
      "society.villager_home.moved_out",
      Text.translatable(`dialog.npc.${type}.name`).gold()
    )
  );
  // Straight to the player: on a contraption the drop could slip through the deck, or into the void.
  player.give(Item.of(`${block.id}[minecraft:custom_data={type:"${type}"}]`));
  if (player.persistentData.npcData && player.persistentData.npcData[type]) {
    player.persistentData.npcData[type].dayLastPlaced = -10;
  }
});
