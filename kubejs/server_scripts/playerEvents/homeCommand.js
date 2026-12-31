console.info("[SOCIETY] homeCommand.js loaded");

// /sethome and /home (2026-12-19, owner request): one home per player, on the ground or on a
// structure of Sable (boat, airship) or Create (train, elevator), which may move, unload or be taken apart in the meantime.
// The place is a Sable tracking point (the system Sable uses for beds and logins). Sable keeps it
// on the structure, reads it from disk when the structure is unloaded, and moves it from the
// world to the structure and back on assembly and disassembly. So a home set on a boat that is
// still parked also follows the boat after the first takeoff.
// The point is kept HOME_SINK below the feet, inside the block the player stands on: assembly
// only takes the points inside the bounds of its blocks.
// Sable knows nothing of the Create contraptions: CreateAnchors, in the pipinha_skybound mod, keeps the
// points of the homes on them in place, and holds who arrives until the contraption is loaded.
// Saved in server.persistentData as "dimension|point uuid|yaw|pitch". Log tag: [home].
const HOME_KEY = "pipinhaHome_";
const HOME_SINK = 0.1;
// Extra height on a structure, as in Sable's own login, so the deck never catches the feet.
const HOME_SHIP_LIFT = 0.2;

const homePoints = (level) =>
  Java.loadClass("dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData").getOrLoad(level);

const homeAnchors = () => Java.loadClass("com.pipinha.skybound.hull.CreateAnchors");

const homeLevel = (server, dimension) => {
  let found = null;
  server.getAllLevels().forEach((level) => {
    if (String(level.dimension) === dimension) found = level;
  });
  return found;
};

const homeRead = (player) => {
  let data = player.server.persistentData;
  let key = HOME_KEY + String(player.uuid);
  let parts = null;
  if (!data.contains(key)) return null;
  parts = String(data.getString(key)).split("|");
  return { dimension: parts[0], point: parts[1], yaw: Number(parts[2]), pitch: Number(parts[3]) };
};

const homeTell = (player, key, color) => {
  player.tell(Text.translatable(`pipinha.home.${key}`)[color]());
};

const homeCanSet = (player) => player.onGround() || player.isPassenger() || player.isInWater() || player.onClimbable();

const homeSet = (player) => {
  let UUID = Java.loadClass("java.util.UUID");
  let Vector3d = Java.loadClass("org.joml.Vector3d");
  let TrackingPoint = Java.loadClass("dev.ryanhcode.sable.sublevel.tracking_points.TrackingPoint");
  let ship = null;
  let aboard = false;
  let old = homeRead(player);
  let oldLevel = null;
  let points = homePoints(player.level);
  let at = new Vector3d(player.x, player.y - HOME_SINK, player.z);
  let id = UUID.randomUUID();
  if (!homeCanSet(player)) {
    homeTell(player, "not_standing", "red");
    return 0;
  }
  ship = Java.loadClass("dev.ryanhcode.sable.Sable").HELPER.getTrackingOrVehicleSubLevel(player);
  if (ship) {
    // The third value tells where the point is if the structure was never saved to disk.
    points.setTrackingPoint(id, new TrackingPoint(
      true, ship.getUniqueId(), ship.getLastSerializationPointer(),
      ship.logicalPose()["transformPositionInverse(org.joml.Vector3d)"](new Vector3d(at.x(), at.y(), at.z())), at
    ));
  } else {
    points.setTrackingPoint(id, new TrackingPoint(false, null, null, at, null));
  }
  aboard = homeAnchors().follow(player.level, id, ship ? null : player);
  if (old) {
    oldLevel = homeLevel(player.server, old.dimension);
    if (oldLevel) {
      homePoints(oldLevel).removeTrackingPoint(UUID.fromString(old.point));
      homeAnchors().forget(oldLevel, UUID.fromString(old.point));
    }
  }
  player.server.persistentData.putString(
    HOME_KEY + String(player.uuid),
    [String(player.level.dimension), String(id), player.getYRot(), player.getXRot()].join("|")
  );
  homeTell(player, ship || aboard ? "set_ship" : "set", "green");
  console.info(`[home] ${player.username} set ${String(player.level.dimension)} ${Math.round(player.x)} ${Math.round(player.y)} ${Math.round(player.z)}, structure ${ship ? String(ship.getUniqueId()) : aboard ? "Create" : "none"}`);
  return 1;
};

// Same steps as Sable's respawn on a structure: the player waits, held to the structure, until
// it is loaded on both sides.
const homeHold = (player, ship, anchor) => {
  let Freeze = Java.loadClass("dev.ryanhcode.sable.network.packets.tcp.ClientboundFreezePlayerPacket");
  let Payload = Java.loadClass("net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket");
  player["sable$freezeTo"](ship, anchor);
  player.connection["send(net.minecraft.network.protocol.Packet)"](new Payload(new Freeze(ship, anchor)));
};

// Logs where the player is against the home once the hold is over (it ends in 160 ticks at most).
const homeReport = (player, level, point) => {
  player.server.scheduleInTicks(200, () => {
    let place = homePoints(level).take(Java.loadClass("java.util.UUID").fromString(point), false);
    let ship = Java.loadClass("dev.ryanhcode.sable.Sable").HELPER.getTrackingOrVehicleSubLevel(player);
    let at = place ? place.position() : null;
    let off = at ? [player.x - at.x(), player.y - at.y(), player.z - at.z()].map((n) => n.toFixed(1)).join(" ") : "no place";
    console.info(`[home] ${player.username} 10 s later: offset ${off}, aboard ${ship ? String(ship.getUniqueId()) : "none"}`);
  });
};

const homeGo = (player) => {
  let Vector3d = Java.loadClass("org.joml.Vector3d");
  let home = homeRead(player);
  let level = null;
  let place = null;
  let at = null;
  let local = null;
  let point = null;
  let lift = HOME_SINK;
  if (!home) {
    homeTell(player, "none", "red");
    return 0;
  }
  level = homeLevel(player.server, home.dimension);
  point = Java.loadClass("java.util.UUID").fromString(home.point);
  if (level) place = homePoints(level).take(point, false);
  if (!place) {
    homeTell(player, "lost", "red");
    console.warn(`[home] ${player.username}: no place for ${home.dimension} ${home.point}`);
    return 0;
  }
  at = place.position();
  local = place.localAnchor();
  if (place.subLevelId()) lift += HOME_SHIP_LIFT;
  player["teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)"](
    level, at.x(), at.y() + lift, at.z(), home.yaw, home.pitch
  );
  // KubeJS renames setDeltaMovement(x, y, z) to setMotion: the old name fails here, before the hold.
  player.setMotion(0, 0, 0);
  player.resetFallDistance();
  if (place.subLevelId()) {
    homeHold(player, place.subLevelId(), new Vector3d(local.x(), local.y() + lift, local.z()));
    homeReport(player, level, home.point);
  } else {
    // The homes from before this existed start being followed here.
    homeAnchors().follow(level, point, null);
    homeAnchors().hold(player, point, HOME_SINK + HOME_SHIP_LIFT);
  }
  homeTell(player, "welcome", "green");
  console.info(`[home] ${player.username} -> ${home.dimension} ${Math.round(at.x())} ${Math.round(at.y())} ${Math.round(at.z())}, structure ${place.subLevelId() ? String(place.subLevelId()) : "none"}`);
  return 1;
};

ServerEvents.commandRegistry((event) => {
  const { commands: Commands } = event;
  let run = (name, action) => {
    event.register(Commands.literal(name).executes((ctx) => {
      let player = ctx.source.player;
      if (!player) return 0;
      try {
        return action(player);
      } catch (err) {
        console.error(`[home] /${name} failed for ${player.username}: ${err}`);
        homeTell(player, "error", "red");
        return 0;
      }
    }));
  };
  run("sethome", homeSet);
  run("home", homeGo);
});
