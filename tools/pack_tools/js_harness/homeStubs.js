// Stubs for homeCommand.js, treeLeftovers.js and ultimineNoPlants.js (see HomeHarness.java).
var OUT = [];
var RESULT = 0;
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
var console = {
  info: function (m) { OUT.push('     log: ' + m); },
  warn: function (m) { OUT.push('     warn: ' + m); },
  error: function (m) { RESULT++; OUT.push('FAIL err: ' + m); },
};
var COMMANDS = {};
var TAGS = null;
var NATIVE = {};
var LITERAL = { literal: function (n) { return { executes: function (f) { return { name: n, run: f }; } }; } };
var ServerEvents = {
  commandRegistry: function (fn) { fn({ commands: LITERAL, register: function (c) { COMMANDS[c.name] = c.run; } }); },
  tags: function (type, fn) { TAGS = fn; },
};
var NativeEvents = { onEvent: function (prio, cls, fn) { NATIVE[cls] = fn; } };
var Text = { translatable: function (k) { return { red: function () { return k; }, green: function () { return k; } }; } };
var SHIPS = {};
// Same decisions as SubLevelTrackingPointSavedData.take for loaded, unloaded and removed structures.
function makePoints() {
  var map = {};
  return {
    map: map,
    setTrackingPoint: function (id, p) { map[String(id)] = p; },
    removeTrackingPoint: function (id) { delete map[String(id)]; },
    take: function (id, remove) {
      var p = map[String(id)];
      var Vec = REAL.load('org.joml.Vector3d');
      var ship = null;
      if (!p) return null;
      if (!p.inSubLevel()) return taken(p.point(), null, null);
      ship = SHIPS[String(p.subLevelID())];
      if (!ship) return p.globalPlaceholderPosition() ? taken(p.globalPlaceholderPosition(), null, null) : null;
      return taken(ship.pose['transformPosition(org.joml.Vector3d)'](new Vec(p.point().x(), p.point().y(), p.point().z())), ship.id, p.point());
    },
  };
}
function taken(position, id, anchor) {
  return { position: function () { return position; }, subLevelId: function () { return id; }, localAnchor: function () { return anchor; } };
}
function makeShip(x, y, z) {
  var Pose = REAL.load('dev.ryanhcode.sable.companion.math.Pose3d');
  var ship = { id: REAL.load('java.util.UUID').randomUUID(), pose: new Pose() };
  ship.pose.position().set(x, y, z);
  ship.getUniqueId = function () { return ship.id; };
  ship.getLastSerializationPointer = function () { return null; };
  ship.logicalPose = function () { return ship.pose; };
  SHIPS[String(ship.id)] = ship;
  return ship;
}
// CreateAnchors: who is aboard a Create contraption (p.deck), and what the script asked for.
var ANCHORS = { followed: {}, forgotten: 0, held: [] };
var CLASSES = {
  'com.pipinha.skybound.hull.CreateAnchors': {
    follow: function (l, id, who) { var on = !!(who && who.deck); ANCHORS.followed[String(id)] = on || !!ANCHORS.followed[String(id)]; return on; },
    forget: function (l, id) { ANCHORS.forgotten++; delete ANCHORS.followed[String(id)]; },
    hold: function (p, id, lift) { ANCHORS.held.push(String(id)); },
  },
  'dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData': { getOrLoad: function (l) { return l.points; } },
  'dev.ryanhcode.sable.Sable': { HELPER: { getTrackingOrVehicleSubLevel: function (p) { return p.ship; } } },
  'ht.treechop.api.ChopEvent$BeforeFellEvent': 'fell',
  'net.neoforged.bus.api.EventPriority': { HIGHEST: 'HIGHEST' },
};
var Java = { loadClass: function (n) { return CLASSES[n] || REAL.load(n); } };
function makeLevel(id) { return { dimension: id, points: makePoints() }; }
function makeServer(levels) {
  var data = {};
  return {
    levels: levels, data: data, queue: [],
    getAllLevels: function () { return levels; },
    scheduleInTicks: function (t, f) { f(); },
    persistentData: {
      contains: function (k) { return data[k] !== undefined; }, getString: function (k) { return data[k]; },
      putString: function (k, v) { data[k] = String(v); },
    },
  };
}
function makePlayer(server, level, x, y, z) {
  var p = {
    uuid: 'u1', username: 'tester', server: server, level: level, x: x, y: y, z: z, ship: null, ground: true, told: '',
    frozen: null, sent: 0, resets: 0,
    onGround: function () { return p.ground; }, isPassenger: function () { return false; },
    isInWater: function () { return false; }, onClimbable: function () { return false; },
    getYRot: function () { return 90.5; }, getXRot: function () { return -10; },
    tell: function (m) { p.told = String(m); }, resetFallDistance: function () { p.resets++; },
  };
  p['teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'] = function (l, a, b, c, yaw) {
    p.level = l; p.x = a; p.y = b; p.z = c; p.yaw = yaw;
  };
  // KubeJS name of setDeltaMovement(x, y, z); the Java name does not exist for scripts.
  p.setMotion = function () { p.stopped = true; };
  p['sable$freezeTo'] = function (id, anchor) { p.frozen = { id: String(id), y: anchor.y() }; };
  p.connection = {};
  p.connection['send(net.minecraft.network.protocol.Packet)'] = function (packet) { p.sent++; p.packet = String(packet); };
  return p;
}
function run(name, player) { return COMMANDS[name]({ source: { player: player } }); }
function near(a, b) { return Math.abs(a - b) < 0.35; }
