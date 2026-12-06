"""Scan and fix the waystone_rua planter (moss ring + chiseled 2x2 center) left one block above the lawn.

A planter is "raised" when its moss ring and chiseled center sit at y=72 (street at y=71, not lowered), and
"lowered" when they sit at y=71 (the park column was moved down by sunlitTownsLife.js). Only reads region files.

Usage:
  python3 -I scan_park_raised.py "<save>"                  # scan: prints raised and lowered counts + coordinates
  python3 -I scan_park_raised.py "<save>" --limit 50       # cap the coordinate list
  python3 -I scan_park_raised.py "<save>" fix --dry        # plan the fix: per raised planter, the moves it would make
  python3 -I scan_park_raised.py "<save>" fix --dry --chunk -639 521   # plan only the planter of one chunk
  python3 -I scan_park_raised.py "<save>" fix                          # APPLY: lowers every raised planter

fix (without --dry) writes region/*.mca in place: close the game and back up the save first.
Scan and --dry never write. Block coordinates are the chiseled center (x, y, z).
"""
import os
import sys
import glob
import subprocess

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from retrofit_hedges import read_region, write_region, decode, encode

MOSS = 'minecraft:moss_block'
CHISEL = 'minecraft:chiseled_stone_bricks'
STREET_Y = 71
RAISED_Y = 72
TOP_Y = 92  # column scan limit for the fix plan (street y71 + 20 blocks, same as TOWN_PARK_H in the KubeJS script)


def level_sets(root):
    """{y: {name: set of (x, z) local}} for the sections of one chunk, only the y values we need"""
    out = {}
    for s in (root['sections'][1][1] if root else []):
        if 'block_states' not in s:
            continue
        base = s['Y'][1] * 16
        pal, idx = decode(s['block_states'][1])
        names = []
        for p in pal:
            d = p[1] if isinstance(p, tuple) else p
            names.append(d['Name'][1])
        for i in range(4096):
            y = base + i // 256
            if y not in (STREET_Y, RAISED_Y):
                continue
            n = names[idx[i]]
            if n not in (MOSS, CHISEL):
                continue
            z = (i % 256) // 16
            x = i % 16
            out.setdefault(y, {}).setdefault(n, set()).add((x, z))
    return out


def column_names(root, x0, z0):
    """{(x, y, z): block name} for the 4x4 box at local (x0, z0), y from STREET_Y to TOP_Y"""
    out = {}
    for s in (root['sections'][1][1] if root else []):
        if 'block_states' not in s:
            continue
        base = s['Y'][1] * 16
        if base + 15 < STREET_Y or base > TOP_Y:
            continue
        pal, idx = decode(s['block_states'][1])
        names = []
        for p in pal:
            d = p[1] if isinstance(p, tuple) else p
            names.append(d['Name'][1])
        for i in range(4096):
            y = base + i // 256
            if y < STREET_Y or y > TOP_Y:
                continue
            x = i % 16
            z = (i % 256) // 16
            if x0 <= x < x0 + 4 and z0 <= z < z0 + 4:
                out[(x, y, z)] = names[idx[i]]
    return out


def block_entities_in(root, x0, z0):
    """block entities of the 4x4 box between STREET_Y and TOP_Y (they move with their blocks)"""
    tag = (root or {}).get('block_entities')
    if not tag:
        return 0
    n = 0
    for e in tag[1][1]:
        x, y, z = e['x'][1] & 15, e['y'][1], e['z'][1] & 15
        if x0 <= x < x0 + 4 and z0 <= z < z0 + 4 and STREET_Y <= y <= TOP_Y:
            n += 1
    return n


def planter_at(sets, y):
    """centers (x, z) of a 2x2 chiseled block with a full moss 4x4 ring around it at height y"""
    chis = sets.get(y, {}).get(CHISEL, set())
    moss = sets.get(y, {}).get(MOSS, set())
    found = []
    for (x, z) in chis:
        if (x + 1, z) in chis and (x, z + 1) in chis and (x + 1, z + 1) in chis:
            ring = [(a, b) for a in range(x - 1, x + 3) for b in range(z - 1, z + 3)
                    if not (x <= a <= x + 1 and z <= b <= z + 1)]
            if all(p in moss for p in ring):
                found.append((x, z))
    return found


def plan_fix(root, x, z):
    """moves for one raised planter: every non-air block of its 4x4 box from RAISED_Y up goes down one,
    the block at STREET_Y is replaced by the part's slice 0 (same as townMoveColumn in sunlitTownsLife.js)"""
    x0, z0 = x - 1, z - 1
    cols = column_names(root, x0, z0)
    moved = 0
    replaced = {}
    for cx_ in range(x0, x0 + 4):
        for cz_ in range(z0, z0 + 4):
            for y in range(RAISED_Y, TOP_Y + 1):
                if cols.get((cx_, y, cz_), 'minecraft:air') != 'minecraft:air':
                    moved += 1
            below = cols.get((cx_, STREET_Y, cz_), 'minecraft:air')
            replaced[below] = replaced.get(below, 0) + 1
    return {'columns': 16, 'blocks': moved, 'replaced': replaced,
            'block_entities': block_entities_in(root, x0, z0)}


MOVE_N = 20  # cells moved per column, same as TOWN_PARK_H in sunlitTownsLife.js (y72..y91 move to y71..y90)
AIR_NAME = 'minecraft:air'
AIR = {'Name': (8, AIR_NAME)}


def name(entry):
    d = entry[1] if isinstance(entry, tuple) else entry
    return d['Name'][1]


class Save:
    """chunk and section cache over one save's region files; only chunks that changed are written back"""

    def __init__(self, save):
        self.save, self.regions, self.secs, self.dirty = save, {}, {}, set()

    def chunk(self, cx, cz):
        path = os.path.join(self.save, 'region', 'r.%d.%d.mca' % (cx >> 5, cz >> 5))
        if path not in self.regions:
            self.regions[path] = read_region(path)
        slot = (cx & 31) + (cz & 31) * 32
        return path, slot, self.regions[path][1].get(slot)

    def sec(self, x, y, z):
        key = (x >> 4, y >> 4, z >> 4)
        if key not in self.secs:
            hit = None
            for s in self.chunk(x >> 4, z >> 4)[2]['sections'][1][1]:
                if s['Y'][1] == y >> 4 and 'block_states' in s:
                    pal, idx = decode(s['block_states'][1])
                    hit = [s, list(pal), list(idx)]
            self.secs[key] = hit
        return self.secs[key]

    def get(self, x, y, z):
        s = self.sec(x, y, z)
        return s[1][s[2][((y & 15) * 16 + (z & 15)) * 16 + (x & 15)]] if s else AIR

    def set(self, x, y, z, entry):
        s = self.sec(x, y, z)
        if s is None:
            raise RuntimeError('no block_states section at %d %d %d' % (x, y, z))
        if entry not in s[1]:
            s[1].append(entry)
        s[2][((y & 15) * 16 + (z & 15)) * 16 + (x & 15)] = s[1].index(entry)
        self.dirty.add((x >> 4, z >> 4))

    def flush(self):
        for (cx, _, cz), s in self.secs.items():
            if s and (cx, cz) in self.dirty:
                used = sorted(set(s[2]))
                remap = {o: k for k, o in enumerate(used)}
                s[0]['block_states'] = (10, encode([s[1][o] for o in used], [remap[v] for v in s[2]]))
        by_file = {}
        for cx, cz in self.dirty:
            path, slot, root = self.chunk(cx, cz)
            root.pop('Heightmaps', None)  # client/server rebuild them; relight marks the chunk for the engine
            root['isLightOn'] = (1, 0)
            by_file.setdefault(path, {})[slot] = root
        for path, changed in by_file.items():
            write_region(path, self.regions[path][0], changed)
        return len(self.dirty)


def move_block_entities(w, x0, z0):
    """block entities of the 4x4 box from STREET_Y to STREET_Y+MOVE_N: y-1 with their block, the street one is dropped"""
    n = 0
    for cx, cz in {(a >> 4, b >> 4) for a in range(x0, x0 + 4) for b in range(z0, z0 + 4)}:
        root = w.chunk(cx, cz)[2]
        tag = root.get('block_entities')
        if not tag or not tag[1][1]:
            continue
        keep = []
        for e in tag[1][1]:
            bx, by, bz = e['x'][1], e['y'][1], e['z'][1]
            if x0 <= bx < x0 + 4 and z0 <= bz < z0 + 4 and STREET_Y <= by <= STREET_Y + MOVE_N:
                n += 1
                if by == STREET_Y:
                    continue  # replaced by the street block, like townMoveColumn clears it
                e['y'] = (3, by - 1)
            keep.append(e)
        root['block_entities'] = (9, (10, keep) if keep else (0, []))
        w.dirty.add((cx, cz))
    return n


def lower_planter(w, x, z):
    """lowers one raised planter: each column of its 4x4 box moves down one block (townMoveColumn semantics)"""
    x0, z0 = x - 1, z - 1
    moved, replaced = 0, {}
    for cx_ in range(x0, x0 + 4):
        for cz_ in range(z0, z0 + 4):
            col = [w.get(cx_, y, cz_) for y in range(STREET_Y, STREET_Y + MOVE_N + 1)]  # y71..y91
            moved += sum(1 for e in col[1:] if name(e) != AIR_NAME)
            street = name(col[0])
            replaced[street] = replaced.get(street, 0) + 1
            for j in range(MOVE_N):
                w.set(cx_, STREET_Y + j, cz_, col[j + 1])
            w.set(cx_, STREET_Y + MOVE_N, cz_, AIR)
    be = move_block_entities(w, x0, z0)
    return {'columns': 16, 'blocks': moved, 'replaced': replaced, 'block_entities': be}


def apply_fix(save, targets):
    """writes the lowering for every target planter; one Save per region file, flushed before the next region"""
    groups = {}
    for (x, z) in targets:
        groups.setdefault((x >> 9, z >> 9), []).append((x, z))
    tot_blocks = tot_be = 0
    for key in sorted(groups):
        w = Save(save)
        for (x, z) in groups[key]:
            p = lower_planter(w, x, z)
            tot_blocks += p['blocks']
            tot_be += p['block_entities']
            print(f'  chunk {x >> 4},{z >> 4} planter ({x},{RAISED_Y},{z}): columns={p["columns"]} '
                  f'blocks_down={p["blocks"]} block_entities={p["block_entities"]} street_replaced={p["replaced"]}')
        w.flush()
    print(f'fixed planters={len(targets)} blocks_down={tot_blocks} block_entities={tot_be} '
          f'(region/*.mca written in place)')
    return 0


def main():
    args = sys.argv[1:]
    if not args:
        print(__doc__)
        return 2
    save = args[0]
    fix = 'fix' in args
    dry = '--dry' in args
    # writing a save while the game runs corrupts it: same guard as fix_floating_structures.py
    if fix and not dry and subprocess.run(['pgrep', '-x', 'java'], capture_output=True).returncode == 0:
        sys.exit('game is running: close it first')
    only = None
    if '--chunk' in args:
        i = args.index('--chunk')
        only = (int(args[i + 1]), int(args[i + 2]))
    limit = int(args[args.index('--limit') + 1]) if '--limit' in args else 50
    raised, lowered, plans, targets = [], [], [], []
    for path in sorted(glob.glob(os.path.join(save, 'region', '*.mca'))):
        rx, rz = [int(v) for v in os.path.basename(path).split('.')[1:3]]
        _, roots = read_region(path)
        for slot, root in roots.items():
            cx, cz = rx * 32 + (slot & 31), rz * 32 + (slot >> 5)
            if only and (cx, cz) != only:
                continue
            sets = level_sets(root)
            for (x, z) in planter_at(sets, RAISED_Y):
                if not planter_at(sets, STREET_Y) or (x, z) not in planter_at(sets, STREET_Y):
                    raised.append((cx * 16 + x, RAISED_Y, cz * 16 + z))
                    if fix and dry:
                        plans.append(((cx, cz), (cx * 16 + x, RAISED_Y, cz * 16 + z), plan_fix(root, x, z)))
                    elif fix:
                        targets.append((cx * 16 + x, cz * 16 + z))
            for (x, z) in planter_at(sets, STREET_Y):
                lowered.append((cx * 16 + x, STREET_Y, cz * 16 + z))
    if fix and not dry:
        print(f'raised planters to lower: {len(targets)}')
        return apply_fix(save, targets)
    if fix:
        print(f'raised planters: {len(raised)}')
        tot_blocks = tot_be = 0
        for (ch, pos, p) in plans[:limit]:
            print(f'  chunk {ch[0]},{ch[1]} planter {pos}: columns={p["columns"]} blocks_down={p["blocks"]} '
                  f'block_entities={p["block_entities"]} street_replaced={p["replaced"]}')
        for (_, _, p) in plans:
            tot_blocks += p['blocks']
            tot_be += p['block_entities']
        print(f'dry run totals: planters={len(plans)} blocks_down={tot_blocks} block_entities={tot_be} (nothing written)')
        return 0
    print(f'raised (planter at y72): {len(raised)}')
    for p in raised[:limit]:
        print('  ', p)
    print(f'lowered (planter at y71): {len(lowered)}')
    return 0


if __name__ == '__main__':
    sys.exit(main())
