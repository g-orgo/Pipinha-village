"""Keeps buildings whole during a partial regen.

A Lost Cities multibuilding (or any build) can span several chunks. If regen_chunks.py keeps one
of its chunks and deletes the neighbour, the neighbour is regenerated with the current layout and
the old building is left cut in half. This module grows the kept set: whenever built blocks of a
kept chunk touch built blocks of a neighbour across their shared border, on several heights (a
wall, not a flat road), the neighbour is kept too, transitively.

In the floating islands world it also keeps every island whole and the place of every Sable
contraption (island_guard).
"""
import glob, gzip, math, os, re, struct, zlib
from nbtmini import NBTReader

BUILT = ('planks', '_stairs', '_slab', 'brick', 'glass', '_pane', 'door', 'terracotta', 'concrete',
         'wool', 'stripped_', 'shingle', 'tile', 'cobblestone', 'polished_', 'smooth_', 'chiseled_',
         'cut_', 'carpet', 'bookshelf', 'beam', 'roof', 'siding', 'timber', 'thatch', 'window',
         'shutter', 'column', 'pillar', 'quartz_block', 'mossy_stone_brick')
NOT_BUILT = ('leaves', 'fence', 'path', '_ore', 'sapling', 'infested')
MIN_PAIRS, MIN_LEVELS = 6, 3
ISLANDS = 'pipinha:ilhas_flutuantes'  # noise settings of the islands world (gen_ilhas_flutuantes.py)
SHIP_MARGIN = 2  # chunks kept around the area of a contraption
PLOT_MIN = 10000 << 7  # first plot chunk on both axes (Sable SubLevelContainer.DEFAULT_ORIGIN, 128 chunk plots)


def is_built(name):
    n = name.split(':', 1)[-1]
    if any(k in n for k in NOT_BUILT):
        return False
    if n.endswith('_log') or n.endswith('_wood'):
        return n.startswith('stripped_')
    return any(k in n for k in BUILT)


class Chunks:
    """Lazy reader of region chunks (pre-deletion data) with border-column extraction."""

    def __init__(self, save):
        self.dir = os.path.join(save, 'region')
        self.raw, self.cache = {}, {}

    def _nbt(self, cx, cz):
        name = 'r.%d.%d.mca' % (cx >> 5, cz >> 5)
        if name not in self.raw:
            p = os.path.join(self.dir, name)
            self.raw[name] = open(p, 'rb').read() if os.path.exists(p) and os.path.getsize(p) >= 8192 else b''
        raw = self.raw[name]
        if not raw:
            return None
        i = (cz & 31) * 32 + (cx & 31)
        loc = struct.unpack('>I', raw[4 * i:4 * i + 4])[0]
        if not loc:
            return None
        off = (loc >> 8) * 4096
        ln = struct.unpack('>I', raw[off:off + 4])[0]
        if raw[off + 4] != 2:
            return None
        return NBTReader(zlib.decompress(raw[off + 5:off + 4 + ln])).read_tag()[2]

    def borders(self, cx, cz):
        """{side: set((y, t))} of built blocks on each edge column; side in W(x=0) E(x=15) N(z=0) S(z=15),
        t = the coordinate along the edge."""
        key = (cx, cz)
        if key in self.cache:
            return self.cache[key]
        out = {'W': set(), 'E': set(), 'N': set(), 'S': set()}
        d = self._nbt(cx, cz)
        for sec in (d.get('sections', (9, (10, [])))[1][1] if d else []):
            bs = sec.get('block_states', (10, {}))[1]
            pal = bs.get('palette')
            if not pal:
                continue
            pal = [is_built(e['Name'][1]) for e in pal[1][1]]
            if not any(pal):
                continue
            sy = sec['Y'][1] * 16
            if len(pal) == 1:
                for y in range(16):
                    for t in range(16):
                        for s in out:
                            out[s].add((sy + y, t))
                continue
            data = bs['data'][1]
            bits = max(4, (len(pal) - 1).bit_length())
            per = 64 // bits
            mask = (1 << bits) - 1

            def at(x, y, z):
                idx = (y * 16 + z) * 16 + x
                v = data[idx // per] & 0xFFFFFFFFFFFFFFFF
                return pal[(v >> ((idx % per) * bits)) & mask]

            for y in range(16):
                for t in range(16):
                    if at(0, y, t):
                        out['W'].add((sy + y, t))
                    if at(15, y, t):
                        out['E'].add((sy + y, t))
                    if at(t, y, 0):
                        out['N'].add((sy + y, t))
                    if at(t, y, 15):
                        out['S'].add((sy + y, t))
        self.cache[key] = out
        return out

    def joined(self, a, b):
        """True when a building crosses the border between adjacent chunks a and b."""
        dx, dz = b[0] - a[0], b[1] - a[1]
        sa, sb = {(1, 0): ('E', 'W'), (-1, 0): ('W', 'E'), (0, 1): ('S', 'N'), (0, -1): ('N', 'S')}[(dx, dz)]
        pairs = self.borders(*a)[sa] & self.borders(*b)[sb]
        return len(pairs) >= MIN_PAIRS and len({y for y, _ in pairs}) >= MIN_LEVELS


def grow(save, keep, exists):
    """Adds to keep (in place) every chunk joined to a kept one by a building, transitively.
    exists(c) tells whether chunk c is present in the region files. Returns {added chunk: source}."""
    ch, added = Chunks(save), {}
    todo = [c for c in keep if exists(c)]
    while todo:
        a = todo.pop()
        for d in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            b = (a[0] + d[0], a[1] + d[1])
            if b in keep or not exists(b):
                continue
            if ch.joined(a, b):
                keep.add(b)
                added[b] = a
                todo.append(b)
    return added


def is_plot(c):
    """True for the far away chunks where Sable stores the contraptions; they are never terrain."""
    return c[0] >= PLOT_MIN and c[1] >= PLOT_MIN


def is_islands_world(save):
    root = NBTReader(gzip.open(os.path.join(save, 'level.dat')).read()).read_tag()[2]
    dims = root['Data'][1]['WorldGenSettings'][1]['dimensions'][1]
    return dims['minecraft:overworld'][1]['generator'][1].get('settings') == (8, ISLANDS)


def contraptions(save):
    """[(uuid, (x0, y0, z0, x1, y1, z1))] of the overworld Sable contraptions, from sublevels/r.X.Z.N.slvls.
    File: 1024 spans (first sector << 8 | sectors, 4096 bytes each), then length + flags + gzip NBT; flag 16
    puts the NBT in <file without .slvls>.s/<index>.slvl. Any unreadable entry raises: never regen blind."""
    out = []
    for path in sorted(glob.glob(os.path.join(save, 'sublevels', 'r.*.slvls'))):
        raw = open(path, 'rb').read()
        for i in range(min(1024, len(raw) // 4)):
            span = struct.unpack('>I', raw[4 * i:4 * i + 4])[0]
            if not span:
                continue
            off = (span >> 8) * 4096
            ln, flags = struct.unpack('>IB', raw[off:off + 5])
            data = raw[off + 5:off + 4 + ln]
            if flags & 16:
                data = open(os.path.join(path[:-6] + '.s', '%d.slvl' % i), 'rb').read()
            d = NBTReader(gzip.decompress(data) if data[:2] == b'\x1f\x8b' else data).read_tag()[2]
            b = {k: v[1] for k, v in d['world_bounds'][1].items()}
            box = tuple(b[k] for k in ('minX', 'minY', 'minZ', 'maxX', 'maxY', 'maxZ'))
            if not all(map(math.isfinite, box)) or box[0] >= box[3] or box[2] >= box[5]:
                raise ValueError('contraption sem limites validos: %s indice %d %s' % (path, i, box))
            out.append((''.join('%08x' % (x & 0xffffffff) for x in d['uuid'][1]), box))
    return out


def island_guard(save, claims, exists):
    """Chunks to keep in the floating islands world: {chunk: reason}, empty in any other world.
    - every whole island (chunks with any block, joined by side or corner) holding a claimed chunk;
    - the area of every contraption plus SHIP_MARGIN chunks: void stays void, and an island under or beside
      it is kept whole. The new layout is only known in game, so keeping the place is what guarantees that no
      terrain is born inside the contraption and that its ground does not vanish.
    Raises SystemExit when a contraption is over chunks that are not fully generated: they would be
    generated with the new layout. Nothing was changed in the save at that point."""
    if not is_islands_world(save):
        return {}
    ch, land, full = Chunks(save), {}, {}

    def has_land(c):
        if c not in land:
            d = ch._nbt(*c) if exists(c) else None
            full[c] = d is not None and d['Status'][1] == 'minecraft:full'
            # A chunk that exists but cannot be read counts as land, so it is never deleted by mistake
            land[c] = exists(c) and (d is None or any(
                not re.fullmatch(r'minecraft:(cave_|void_)?air', e['Name'][1])
                for sec in d.get('sections', (9, (10, [])))[1][1]
                for e in sec.get('block_states', (10, {}))[1].get('palette', (9, (10, [])))[1][1]))
        return land[c]

    keep, seeds = {}, {}
    for c in claims:
        if not is_plot(c) and has_land(c):
            seeds[c] = 'ilha_claim:%d,%d' % c
    for uid, (x0, y0, z0, x1, y1, z1) in contraptions(save):
        # One extra block on each side, like Sable when it checks the chunks a contraption needs
        cx0, cz0, cx1, cz1 = (math.floor(v) >> 4 for v in (x0 - 1, z0 - 1, x1 + 1, z1 + 1))
        ground = 0
        for cx in range(cx0 - SHIP_MARGIN, cx1 + SHIP_MARGIN + 1):
            for cz in range(cz0 - SHIP_MARGIN, cz1 + SHIP_MARGIN + 1):
                c = (cx, cz)
                on_land = has_land(c)
                if cx0 <= cx <= cx1 and cz0 <= cz <= cz1 and not full[c]:
                    raise SystemExit('ABORTADO, nada foi alterado: a contraption %s (%d,%d,%d) esta sobre o chunk '
                                     '(%d,%d), que nao foi gerado por completo. Entre no mundo, chegue perto dela, '
                                     'saia e rode de novo.' % (uid, x0, y0, z0, cx, cz))
                if exists(c):
                    keep[c] = 'contraption:' + uid
                if on_land:
                    ground += 1
                    seeds.setdefault(c, 'ilha_contraption:' + uid)
        print('contraption %s @%d,%d,%d: %s, lugar mantido' % (
            uid, (x0 + x1) // 2, (y0 + y1) // 2, (z0 + z1) // 2, 'ilha segura' if ground else 'vacuo'))
    islands, done = [], set()
    for seed, why in seeds.items():
        if seed in done:
            continue
        done.add(seed)
        todo, size, edge = [seed], 0, set()
        while todo:
            a = todo.pop()
            keep.setdefault(a, why)
            size += 1
            for b in ((a[0] + i, a[1] + j) for i in (-1, 0, 1) for j in (-1, 0, 1)):
                if has_land(b):
                    if b not in done:
                        done.add(b)
                        todo.append(b)
                if not full[b]:
                    edge.add(b)
        islands.append(size)
        print('%s: %d chunks%s' % (why, size, ', AVISO: %d chunks na borda dela nunca foram gerados por completo e '
                                   'vao nascer com o terreno novo (ilha cortada ali)' % len(edge) if edge else ''))
    print('ilhas_mantidas=%d chunks=%d' % (len(islands), sum(islands)))
    return keep
