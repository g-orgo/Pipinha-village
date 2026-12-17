"""Desloca em altura os chunks mantidos de um save 1.21.1 (overworld), para casar o terreno
guardado por um regen com o terreno novo ao redor. Mexe direto no NBT, sem rodar o Minecraft.

S e o conjunto de chunks a deslocar: os clusters de claims do FTB Chunks (4-conectados) e os
chunks avulsos de --chunks. Em S, blocos, biomas, heightmaps e luz sao reescritos. Entidades,
POI, block entities, ticks e dados do ftbchunks/playerdata sao deslocados pelo shift_positions.py.
Os chunks em anel (8 vizinhos de S que nao estao em S) so perdem a luz, para o jogo recalcular.

Phase 1 valida e monta tudo em memoria; phase 2 grava. Se uma checagem falha, nada e gravado.
Com --dry nada e gravado. Um log TSV em <save>/shift_kept_chunks.log impede aplicar o mesmo
chunk duas vezes (a menos que --force).

Uso:
  python3 shift_kept_chunks.py "saves/Mundo" measure --cluster X,Z [--cluster X,Z ...] [--chunks "x,z;x,z"]
  python3 shift_kept_chunks.py "saves/Mundo" apply --dy N (--cluster X,Z ... | --chunks "x,z;x,z") [--split-y -50] [--dry] [--force]
"""
import argparse, collections, datetime, math, os, statistics, struct, subprocess, sys, zlib

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from nbtmini import NBTReader
from regen_chunks import rewrite, _enc_str, _enc_payload, claimed
from height_576_to_384 import unpack, pack

NSEC = 24                 # sections Y -4..19
GRID = NSEC * 4096        # blocks per chunk (y -64..319, 256 columns)
TOP = 384                 # grid height in layers (y + 64)
BASE = 64                 # y offset of the grid
AIR_NAMES = ('minecraft:air', 'minecraft:cave_air', 'minecraft:void_air')
AIR_KEY = ('minecraft:air', None)
DEEP_KEY = ('minecraft:deepslate', (('axis', 'y'),))
GROUND_SKIP = ('leaves', '_log', '_wood', 'stem', 'hyphae', 'flower', 'sapling', 'tulip',
               'vine', 'carpet', 'torch', 'lantern', 'short_grass', 'tall_grass', 'fern',
               'dead_bush', 'water', 'lava')
LOG_NAME = 'shift_kept_chunks.log'
SIDES = {'N': (0, -1), 'S': (0, 1), 'E': (1, 0), 'W': (-1, 0)}
# (kept column, neighbor column) index pairs in the 16x16 column index z*16+x
PAIRS = {
    'N': [(x, 240 + x) for x in range(16)],
    'S': [(240 + x, x) for x in range(16)],
    'E': [(z * 16 + 15, z * 16) for z in range(16)],
    'W': [(z * 16, z * 16 + 15) for z in range(16)],
}
VALUE_OPTS = ('--cluster', '--chunks', '--dy', '--split-y')


class Abort(Exception):
    pass


# ---------- chunk I/O ----------

def region_path(save, cx, cz):
    return os.path.join(save, 'region', 'r.%d.%d.mca' % (cx >> 5, cz >> 5))


def load_chunk(raw, cx, cz):
    """(name, tid, root) of the chunk in the .mca bytes, or None when not present."""
    idx = (cx & 31) + (cz & 31) * 32
    (loc,) = struct.unpack('>I', raw[4 * idx:4 * idx + 4])
    if loc == 0:
        return None
    off = (loc >> 8) * 4096
    (ln,) = struct.unpack('>I', raw[off:off + 4])
    if raw[off + 4] != 2:
        raise Abort('chunk (%d,%d): compression type %d not supported' % (cx, cz, raw[off + 4]))
    return NBTReader(zlib.decompress(raw[off + 5:off + 4 + ln])).read_tag()


def encode_chunk(name, tid, root):
    comp = zlib.compress(bytes([tid]) + _enc_str(name or '') + _enc_payload(tid, root))
    return struct.pack('>I', len(comp) + 1) + bytes([2]) + comp


def sec_map(root):
    return {s['Y'][1]: s for s in root.get('sections', (9, (10, [])))[1][1]}


def strip_light(root):
    for sec in root.get('sections', (9, (10, [])))[1][1]:
        sec.pop('BlockLight', None)
        sec.pop('SkyLight', None)
    root['isLightOn'] = (1, 0)


# ---------- blocks ----------

def bkey(entry):
    """Hashable identity of a block state compound {Name, Properties?}."""
    props = tuple(sorted((k, v[1]) for k, v in entry['Properties'][1].items())) if 'Properties' in entry else ()
    return (entry['Name'][1], props or None)


def base_entries():
    """bkey -> compound (tid,val form) used to re-encode palettes."""
    return {
        AIR_KEY: {'Name': (8, 'minecraft:air')},
        DEEP_KEY: {'Name': (8, 'minecraft:deepslate'), 'Properties': (10, {'axis': (8, 'y')})},
    }


def decode_blocks(sec, entries):
    bs = sec['block_states'][1]
    pal = bs['palette'][1][1]
    keys = []
    for e in pal:
        k = bkey(e)
        entries.setdefault(k, e)
        keys.append(k)
    if len(pal) == 1 or 'data' not in bs:
        return [keys[0]] * 4096
    bits = max(4, (len(pal) - 1).bit_length())
    return [keys[i] for i in unpack(bs['data'][1], bits, 4096)]


def chunk_grid(root, entries):
    secs = sec_map(root)
    grid = []
    for si in range(NSEC):
        sec = secs.get(si - 4)
        if sec is None or 'block_states' not in sec:
            grid.extend([AIR_KEY] * 4096)
        else:
            grid.extend(decode_blocks(sec, entries))
    return grid


def encode_blocks(keys, entries):
    pal, pos, vals = [], {}, []
    for k in keys:
        if k not in pos:
            pos[k] = len(pal)
            pal.append(k)
        vals.append(pos[k])
    bs = {'palette': (9, (10, [entries[k] for k in pal]))}
    if len(pal) > 1:
        bs['data'] = (12, pack(vals, max(4, (len(pal) - 1).bit_length())))
    return (10, bs)


def transform_blocks(old, Ys, N, stats, c):
    ys = Ys + BASE
    new = list(old)
    if N > 0:
        if any(k[0] not in AIR_NAMES for k in old[(TOP - N) * 256:]):
            raise Abort('%s: non-air block at y >= %d, would be lost' % (c, 320 - N))
        new[ys * 256:(ys + N) * 256] = [DEEP_KEY] * (N * 256)
        new[(ys + N) * 256:] = old[ys * 256:(TOP - N) * 256]
        stats['blocks:deepslate_fill'] += N * 256
    else:
        M = -N
        dropped = old[ys * 256:(ys + M) * 256]
        stats['blocks:dropped_nonair'] += sum(1 for k in dropped if k[0] not in AIR_NAMES)
        new[ys * 256:(TOP - M) * 256] = old[(ys + M) * 256:]
        new[(TOP - M) * 256:] = [AIR_KEY] * (M * 256)
        stats['blocks:air_top'] += M * 256
    return new


# ---------- biomes (4x4 cells per section, quart height) ----------

def decode_biomes(secs):
    cols = {(qx, qz): [None] * 96 for qx in range(4) for qz in range(4)}
    for si in range(NSEC):
        bio = secs[si - 4]['biomes'][1]
        pal = bio['palette'][1][1]
        if len(pal) == 1 or 'data' not in bio:
            vals = [0] * 64
        else:
            vals = unpack(bio['data'][1], (len(pal) - 1).bit_length(), 64)
        for qy in range(4):
            for qz in range(4):
                for qx in range(4):
                    cols[(qx, qz)][si * 4 + qy] = pal[vals[qy * 16 + qz * 4 + qx]]
    return cols


def transform_biomes(cols, Ys, N):
    nq = N // 4
    qs = (Ys + BASE) // 4
    out = {}
    for key, col in cols.items():
        new = list(col)
        if nq > 0:
            new[qs:qs + nq] = [col[qs]] * nq
            new[qs + nq:] = col[qs:96 - nq]
        elif nq < 0:
            k = -nq
            new[qs:96 - k] = col[qs + k:]
            new[96 - k:] = [col[95]] * k
        out[key] = new
    return out


def encode_biomes(cols, si):
    cells = [None] * 64
    for qy in range(4):
        for qz in range(4):
            for qx in range(4):
                cells[qy * 16 + qz * 4 + qx] = cols[(qx, qz)][si * 4 + qy]
    pal, pos, idx = [], {}, []
    for b in cells:
        if b not in pos:
            pos[b] = len(pal)
            pal.append(b)
        idx.append(pos[b])
    bio = {'palette': (9, (8, pal))}
    if len(pal) > 1:
        bio['data'] = (12, pack(idx, (len(pal) - 1).bit_length()))
    return (10, bio)


# ---------- heightmaps ----------

def transform_heightmaps(hm, Ys, N, stats):
    out = {}
    for name, (t, vals) in hm.items():
        new = []
        for v in unpack(vals, 9, 256):
            if v > Ys + BASE:
                v += N
                stats['heightmap:values_moved'] += 1
            new.append(min(TOP, max(0, v)))
        out[name] = (t, pack(new, 9))
    return out


# ---------- chunk transforms ----------

def transform_S(c, name, tid, root, S, Ys, N, stats):
    pp = root.get('PostProcessing')
    if pp and any(inner[1] for inner in pp[1][1]):
        raise Abort('%s: PostProcessing not empty' % (c,))
    secs = sec_map(root)
    if sorted(secs) != list(range(-4, 20)) or any('block_states' not in s or 'biomes' not in s for s in secs.values()):
        raise Abort('%s: expected 24 sections with block_states and biomes' % (c,))
    if N < 0:
        for be in root.get('block_entities', (9, (10, [])))[1][1]:
            y = be['y'][1]
            if Ys <= y < Ys - N:
                raise Abort('%s: block entity at y=%d inside split band' % (c, y))
    entries = base_entries()
    new = transform_blocks(chunk_grid(root, entries), Ys, N, stats, c)
    stats['checks:top_air_ok'] += 1
    for si in range(NSEC):
        secs[si - 4]['block_states'] = encode_blocks(new[si * 4096:(si + 1) * 4096], entries)
    cols = transform_biomes(decode_biomes(secs), Ys, N)
    for si in range(NSEC):
        secs[si - 4]['biomes'] = encode_biomes(cols, si)
    strip_light(root)
    stats['light:S_chunks'] += 1
    if 'Heightmaps' in root:
        root['Heightmaps'] = (10, transform_heightmaps(root['Heightmaps'][1], Ys, N, stats))
    root = SP.shift_tree(10, root, S, Ys, N, stats, 'chunk:', skip_keys=('sections', 'Heightmaps'))
    return encode_chunk(name, tid, root)


def ring_of(S):
    out = set()
    for cx, cz in S:
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if (cx + dx, cz + dz) not in S:
                    out.add((cx + dx, cz + dz))
    return out


# ---------- measure ----------

def is_ground(name):
    if name in AIR_NAMES or name == 'minecraft:snow':
        return False
    return not any(s in name for s in GROUND_SKIP)


def ground_heights(grid):
    out = []
    for c in range(256):
        h = None
        for yi in range(TOP - 1, -1, -1):
            if is_ground(grid[yi * 256 + c][0]):
                h = yi - BASE
                break
        out.append(h)
    return out


def mode_of(values):
    vals = [v for v in values if v is not None]
    return Counter_most(vals)


def Counter_most(vals):
    return collections.Counter(vals).most_common(1)[0][0] if vals else None


def cmd_measure(save, S):
    raws = {}

    def chunk(cx, cz):
        path = region_path(save, cx, cz)
        if not os.path.isfile(path):
            return None
        if path not in raws:
            with open(path, 'rb') as f:
                raws[path] = f.read()
        return load_chunk(raws[path], cx, cz)

    def heights(cx, cz, need_full):
        t = chunk(cx, cz)
        if t is None:
            return None
        if need_full and t[2].get('Status', (8, ''))[1] != 'minecraft:full':
            return None
        return ground_heights(chunk_grid(t[2], base_entries()))

    side_meds = []
    for cx, cz in sorted(S):
        hk = heights(cx, cz, False)
        if hk is None:
            print('%d,%d: kept chunk missing' % (cx, cz))
            continue
        for side, (dx, dz) in SIDES.items():
            nb = (cx + dx, cz + dz)
            if nb in S:
                continue
            hn = heights(nb[0], nb[1], True)
            if hn is None:
                print('%d,%d %s: not generated' % (cx, cz, side))
                continue
            pairs = [(hk[k], hn[n]) for k, n in PAIRS[side] if hk[k] is not None and hn[n] is not None]
            if not pairs:
                print('%d,%d %s: no ground' % (cx, cz, side))
                continue
            med = statistics.median([b - a for a, b in pairs])
            side_meds.append(math.floor(med + 0.5))
            km = mode_of([hk[k] for k, _ in PAIRS[side]])
            nm = mode_of([hn[n] for _, n in PAIRS[side]])
            print('%d,%d %s: kept_mode=%s nb_mode=%s median=%g' % (cx, cz, side, km, nm, med))
    print('histogram of side medians:')
    hist = collections.Counter(side_meds)
    for v in sorted(hist):
        print('  %4d: %d' % (v, hist[v]))
    if side_meds:
        print('suggested dy = %d' % hist.most_common(1)[0][0])
    else:
        print('suggested dy = none (no comparable side)')


# ---------- apply ----------

def check_java(save):
    inst = os.path.dirname(os.path.dirname(os.path.abspath(save)))
    out = subprocess.run(['pgrep', '-af', 'java'], capture_output=True, text=True).stdout
    for line in out.splitlines():
        if inst in line:
            raise Abort('java running from the instance (%s): %s' % (inst, line[:120]))


def read_log(save):
    done = set()
    path = os.path.join(save, LOG_NAME)
    if os.path.isfile(path):
        with open(path, encoding='utf-8') as f:
            for line in f:
                p = line.rstrip('\n').split('\t')
                if len(p) >= 3:
                    try:
                        done.add((int(p[1]), int(p[2])))
                    except ValueError:
                        pass
    return done


def write_regions(save, blobs):
    groups = collections.defaultdict(dict)
    for (cx, cz), blob in blobs.items():
        groups[region_path(save, cx, cz)][(cx & 31) + (cz & 31) * 32] = blob
    for path, repl in sorted(groups.items()):
        with open(path, 'rb') as f:
            raw = f.read()
        rewrite(path, raw, set(), repl)
    return len(groups)


def _count(x):
    return len(x) if hasattr(x, '__len__') else int(x)


def cmd_apply(save, S, N, Ys, dry, force):
    global SP
    if N == 0:
        raise Abort('--dy 0 does nothing')
    if not 0 <= Ys + BASE <= TOP:
        raise Abort('--split-y out of range')
    check_java(save)
    try:
        import shift_positions as SP
    except ImportError as e:
        raise Abort('shift_positions.py not importable: %s' % e)
    done = read_log(save)
    dup = sorted(S & done)
    if dup and not force:
        raise Abort('%d chunk(s) already in %s (e.g. %s); use --force' % (len(dup), LOG_NAME, dup[0]))

    stats = collections.Counter()
    blobs = {}
    raws = {}

    def raw_of(cx, cz):
        path = region_path(save, cx, cz)
        if path not in raws:
            with open(path, 'rb') as f:
                raws[path] = f.read()
        return raws[path]

    for c in sorted(S):
        if not os.path.isfile(region_path(save, *c)):
            raise Abort('chunk %s: region file missing' % (c,))
        t = load_chunk(raw_of(*c), *c)
        if t is None:
            raise Abort('chunk %s: not present in the save' % (c,))
        name, tid, root = t
        blobs[c] = transform_S(c, name, tid, root, S, Ys, N, stats)

    ring = ring_of(S)
    relit = 0
    for c in sorted(ring):
        if not os.path.isfile(region_path(save, *c)):
            continue
        t = load_chunk(raw_of(*c), *c)
        if t is None:
            continue
        name, tid, root = t
        strip_light(root)
        blobs[c] = encode_chunk(name, tid, root)
        relit += 1
    stats['light:ring_relit'] += relit

    # phase 2: writes (dry mode only counts)
    written = []
    if not dry:
        written += ['region: %d file(s)' % write_regions(save, {c: b for c, b in blobs.items() if c in S or c in ring})]
    written.append('entities: %d' % _count(SP.shift_region_dir(save, 'entities', S, Ys, N, stats, dry)))
    written.append('poi: %d' % _count(SP.shift_region_dir(save, 'poi', S, Ys, N, stats, dry, only_S=True, poi=True)))
    written.append('data: %d' % _count(SP.shift_data_files(save, S, Ys, N, stats, dry)))

    print('S (%d): %s' % (len(S), ' '.join('(%d,%d)' % c for c in sorted(S))))
    print('dy=%d split_y=%d ring_relit=%d mode=%s' % (N, Ys, relit, 'DRY' if dry else 'REAL'))
    print('checks passed: top_air=%d PostProcessing empty on all S' % stats['checks:top_air_ok'])
    groups = collections.defaultdict(list)
    for k in sorted(stats):
        cat, _, sub = k.partition(':')
        groups[cat].append('%s=%d' % (sub, stats[k]))
    for cat in sorted(groups):
        print('  %s: %s' % (cat, ', '.join(groups[cat])))
    print('files written: %s' % ('; '.join(written)))

    if not dry:
        now = datetime.datetime.now().isoformat(timespec='seconds')
        with open(os.path.join(save, LOG_NAME), 'a', encoding='utf-8') as f:
            for cx, cz in sorted(S):
                f.write('%s\t%d\t%d\t%d\t%d\n' % (now, cx, cz, N, Ys))
        print('logged %d chunk(s) in %s' % (len(S), LOG_NAME))


# ---------- CLI ----------

def _join_neg(argv):
    """argparse rejects '--cluster -640,521'; join option and value with '='."""
    out, i = [], 0
    while i < len(argv):
        if argv[i] in VALUE_OPTS and i + 1 < len(argv) and argv[i + 1].startswith('-'):
            out.append(argv[i] + '=' + argv[i + 1])
            i += 2
        else:
            out.append(argv[i])
            i += 1
    return out


def _pairs(values):
    out = []
    for v in values:
        out.append(tuple(int(x) for x in v.split(',')))
    return out


def _chunk_list(values):
    out = []
    for v in values:
        for part in v.split(';'):
            part = part.strip()
            if part:
                out.append(tuple(int(x) for x in part.split(',')))
    return out


def build_S(save, clusters, chunks):
    claims = claimed(save)[0]
    S = set()
    for X, Z in clusters:
        if (X, Z) not in claims:
            raise Abort('cluster (%d,%d) is not an FTB claim' % (X, Z))
        comp, stack = {(X, Z)}, [(X, Z)]
        while stack:
            x, z = stack.pop()
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                n = (x + dx, z + dz)
                if n in claims and n not in comp:
                    comp.add(n)
                    stack.append(n)
        S |= comp
    S |= set(chunks)
    if not S:
        raise Abort('empty S: give --cluster or --chunks')
    return S


def main():
    ap = argparse.ArgumentParser(description='Shift the kept chunks S of a 1.21.1 save by dy blocks.')
    ap.add_argument('save')
    sub = ap.add_subparsers(dest='cmd', required=True)
    m = sub.add_parser('measure')
    a = sub.add_parser('apply')
    for p in (m, a):
        p.add_argument('--cluster', action='append', default=[])
        p.add_argument('--chunks', action='append', default=[])
    a.add_argument('--dy', type=int, required=True)
    a.add_argument('--split-y', type=int, default=-50)
    a.add_argument('--dry', action='store_true')
    a.add_argument('--force', action='store_true')
    args = ap.parse_args(_join_neg(sys.argv[1:]))
    try:
        S = build_S(args.save, _pairs(args.cluster), _chunk_list(args.chunks))
        print('S size: %d' % len(S))
        if args.cmd == 'measure':
            cmd_measure(args.save, S)
        else:
            cmd_apply(args.save, S, args.dy, args.split_y, args.dry, args.force)
    except Abort as e:
        print('ABORT (nothing written): %s' % e)
        sys.exit(1)


if __name__ == '__main__':
    main()
