#!/usr/bin/env node
// Evaluates kubejs/startup_scripts outside the game with catch-all stubs and records what the
// block and item registries ask for (model generator, parent model, textures, item builder).
// Output: JSON on stdout { blocks: [...], items: [...], failed: [...] }.
// Usage: node dump_builders.js <startup_scripts dir>
"use strict";
const fs = require("fs");
const path = require("path");

const ROOT = process.argv[2];
if (!ROOT) { console.error("usage: dump_builders.js <startup_scripts dir>"); process.exit(2); }

// Callable proxy that absorbs any access, call or construction.
function any() {
  const fn = function () {};
  return new Proxy(fn, {
    get: (t, k) => (k === Symbol.toPrimitive ? () => "" : k === "toString" ? () => "" : any()),
    apply: () => any(),
    construct: () => any(),
    set: () => true,
    has: () => true,
  });
}
const str = (v) => (typeof v === "string" ? v : null);

// Rhino exposes Java String methods and KubeJS wraps ids; scripts rely on these.
Object.defineProperty(String.prototype, "equals", { value: function (o) { return String(this) === String(o); } });
Object.defineProperty(String.prototype, "path", { get() { const s = String(this); return s.slice(s.indexOf(":") + 1); } });
Object.defineProperty(String.prototype, "namespace", { get() { const s = String(this); return s.includes(":") ? s.split(":")[0] : "minecraft"; } });

function modelRecorder() {
  const rec = { parent: null, textures: {}, custom: false };
  const m = new Proxy({}, {
    get: (t, k) => {
      if (k === "parent") return (p) => { rec.parent = str(String(p)); return m; };
      if (k === "texture") return (a, b) => {
        if (b === undefined) rec.textures.layer0 = str(String(a));
        else [].concat(a).forEach((key) => { rec.textures[String(key)] = str(String(b)); });
        return m;
      };
      if (k === "textures") return (o) => { Object.assign(rec.textures, o || {}); return m; };
      return () => { rec.custom = true; return m; };
    },
  });
  return { rec, m };
}

// Records one builder (block or item). Unknown methods chain and are ignored.
function builder(id, kind, out) {
  const rec = { id, kind, gen: null, parentModel: null, textures: {}, baseTexture: null, item: null, noItem: false };
  out.push(rec);
  const self = new Proxy({}, {
    get: (t, k) => {
      if (k === "modelGenerator") return (cb) => {
        const { rec: g, m } = modelRecorder();
        try { cb(m); } catch (err) { g.custom = true; g.error = String(err); }
        rec.gen = g; return self;
      };
      if (k === "parentModel") return (p) => { rec.parentModel = str(String(p)); return self; };
      if (k === "texture") return (a, b) => {
        if (b === undefined) rec.baseTexture = str(String(a));
        else [].concat(a).forEach((key) => { rec.textures[String(key)] = str(String(b)); });
        return self;
      };
      if (k === "textures") return (o) => { Object.assign(rec.textures, o || {}); return self; };
      if (k === "noItem") return () => { rec.noItem = true; return self; };
      if (k === "item") return (cb) => {
        const items = [];
        const ib = builder(id, "block_item", items);
        if (typeof cb === "function") { try { cb(ib); } catch (err) { /* recorded below */ } }
        rec.item = items[0]; return self;
      };
      if (k === "get" || k === "id") return () => any();
      return () => self;
    },
  });
  return self;
}

const result = { blocks: [], items: [], failed: [] };
const store = Object.create(null);
const G = {};
store.global = new Proxy(G, {
  get: (t, k) => (k in t ? t[k] : any()),
  set: (t, k, v) => { t[k] = v; return true; },
  has: () => true,
});
store.console = { log() {}, info() {}, warn() {}, error() {} };
store.StartupEvents = new Proxy({}, {
  get: (t, k) => {
    if (k !== "registry") return () => any();
    return (type, cb) => {
      const target = type === "block" ? result.blocks : type === "item" ? result.items : null;
      const e = new Proxy({}, {
        get: (tt, kk) => (kk === "create" ? (id, kind) => (target ? builder(String(id), kind ? String(kind) : null, target) : any()) : any()),
      });
      if (typeof cb === "function") cb(e);
    };
  },
});
const sandbox = new Proxy(store, {
  has: (t, k) => !(k in globalThis) || k in t,
  get: (t, k) => (k === Symbol.unscopables ? undefined : k in t ? t[k] : any()),
  set: (t, k, v) => { t[k] = v; return true; },
});

function listJs(dir) {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((d) => {
    const p = path.join(dir, d.name);
    return d.isDirectory() ? listJs(p) : d.name.endsWith(".js") ? [p] : [];
  });
}
const files = listJs(ROOT).map((p) => {
  const src = fs.readFileSync(p, "utf8");
  const pr = /^\s*\/\/\s*priority\s*:\s*(-?\d+)/m.exec(src.slice(0, 400));
  return { p, src, pri: pr ? Number(pr[1]) : 0 };
}).sort((a, b) => b.pri - a.pri || (a.p < b.p ? -1 : 1));

for (const f of files) {
  try {
    // eslint-disable-next-line no-new-func
    new Function("__sb", `with (__sb) {\n${f.src}\n}`)(sandbox);
  } catch (err) {
    result.failed.push({ file: path.relative(ROOT, f.p), error: String(err).slice(0, 200) });
  }
}
// Cardinal blocks get their block model rewritten from this map (client_scripts/cardinalModels.js).
result.cardinalParents = G.cardinalParents && typeof G.cardinalParents === "object" ? G.cardinalParents : {};
process.stdout.write(JSON.stringify(result));
