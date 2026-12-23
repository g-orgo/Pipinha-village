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
  block.popItem(Item.of(`${block.id}[minecraft:custom_data={type:"${type}"}]`));
  if (player.persistentData.npcData && player.persistentData.npcData[type]) {
    player.persistentData.npcData[type].dayLastPlaced = -10;
  }
});
