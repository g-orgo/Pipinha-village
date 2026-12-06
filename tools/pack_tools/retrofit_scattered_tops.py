"""Adds the missing roofs of the scattered Lost Cities houses to generated houses already in a save.

Why: before towns/scattered_floors.py, the top part of a scattered house was never generated, so
houses generated before that fix are missing the floors from the first missing one up to the roof.

Usage (from the instance root):
  python3 -I tools/pack_tools/retrofit_scattered_tops.py "saves/<save>" [--dry]

Method: for every chunk, each scattered house variant (buildings/<house>_scat/<n>.json, the copies made
by scattered_floors.py) is matched against the chunk at its ground floor (floor f base is y + 6 * (f - 1)).
The floor 1 cells are the parts' structural blocks (decor and plants are ignored, see IGNORED), with
part2_floor1 applied. Four rotations are tried. A candidate is accepted when at least 80% of the
structural cells are present in the chunk with the same block name. The roof is the parts from the first floor
the chunk lacks up to the top, with part2_top applied, each floor at its own base. The roof is placed only when the chunk does not already
hold at least half of the roof's structural cells, only into cells that are air now, and only for
blocks without tag, loot or mob data (those are skipped). When two candidates with different roofs
match a chunk, the best one wins only if it scores at least SURE and beats the next by MARGIN (near
symmetric houses also pass THRESHOLD when rotated 180 degrees); otherwise the chunk is skipped.
Only region/ is written, with heightmaps dropped and isLightOn cleared so the game relights the chunk.
Refuses to write while java runs, unless the save is outside the instance saves/ folder (copies).
"""
import argparse
import collections
import copy
import glob
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from retrofit_hedges import read_region, write_region, decode, encode  # noqa: E402
from retrofit_posts import ROTATIONS, IGNORED, AIR, split_block, name_of, ignored, find_or_add, game_running  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
LOST = 'moonlight-global-datapacks/sunlit_towns/data/sunlit/lostcities/'
HOUSES = ('cabin1', 'cabin2', 'cabin3', 'campsite1', 'farmhouse1')
FLOOR_H = 6
THRESHOLD = 0.8
ROOF_PRESENT = 0.5
SURE = 0.95
MARGIN = 0.04
MIN_KEYS = 40
BASE_Y = range(40, 161)
STEPS = {'r0': 0, 'r90': 1, 'r180': 2, 'r270': 3}
FACING = ['north', 'east', 'south', 'west']
TAG_KEYS = ('tag', 'loot', 'mob')


def load_json(rel):
    p = os.path.join(ROOT, LOST, rel)
    with open(p, encoding='utf-8') as f:
        return json.load(f)


def rotate_block(block, steps):
    """Rotates facing (clockwise per 90 degrees) and axis (x<->z on odd steps) of a block string."""
    name, props = split_block(block)
    if not props:
        return block
    out = []
    for k, v in props.items():
        if k == 'facing' and v in FACING:
            v = FACING[(FACING.index(v) + steps) % 4]
        elif k == 'axis' and v in ('x', 'z') and steps % 2:
            v = 'z' if v == 'x' else 'x'
        out.append(f'{k}={v}')
    return f'{name}[{",".join(out)}]' if out else name


def resolve(part_name, overlay=None):
    """Cells (x, y, z, block, placeable) of a part, with the overlay part applied when given."""
    part = load_json('parts/' + part_name.split(':', 1)[1] + '.json')
    pal_rel = 'palettes/' + part['refpalette'].split(':', 1)[1] + '.json'
    pal_doc = load_json(pal_rel)
    pal = pal_doc.get('palette', pal_doc) if isinstance(pal_doc, dict) else pal_doc
    lookup = {}
    for e in pal:
        if 'char' in e:
            lookup[e['char']] = (e.get('block'), not any(k in e for k in TAG_KEYS))
    grid = {}
    for y, sl in enumerate(part['slices']):
        for z, row in enumerate(sl):
            for x, ch in enumerate(row):
                blk, ok = lookup.get(ch, (None, True))
                grid[(x, y, z)] = [blk, ok]
    if overlay:
        ov = load_json('parts/' + overlay.split(':', 1)[1] + '.json')
        opal_doc = load_json('palettes/' + ov['refpalette'].split(':', 1)[1] + '.json')
        opal = opal_doc.get('palette', opal_doc) if isinstance(opal_doc, dict) else opal_doc
        olookup = {e['char']: e.get('block') for e in opal if 'char' in e}
        for y, sl in enumerate(ov['slices']):
            for z, row in enumerate(sl):
                for x, ch in enumerate(row):
                    blk = olookup.get(ch)
                    if blk and blk not in AIR:
                        grid[(x, y, z)] = [blk, not any(k in e for e in opal if e.get('char') == ch for k in TAG_KEYS)]
    return [(x, y, z, blk, ok) for (x, y, z), (blk, ok) in grid.items() if blk and blk not in AIR]


def originals():
    """(house label, original json path) for every scattered copy: *_scat folders and *_scat.json siblings."""
    base = os.path.join(ROOT, LOST, 'buildings')
    out = []
    for d in sorted(glob.glob(os.path.join(base, '*_scat'))):
        if os.path.isdir(d):
            house = os.path.basename(d)[:-len('_scat')]
            for p in sorted(glob.glob(os.path.join(base, house, '*.json'))):
                out.append((house + '/' + os.path.basename(p)[:-5], p))
    for p in sorted(glob.glob(os.path.join(base, '**', '*_scat.json'), recursive=True)):
        orig = p[:-len('_scat.json')] + '.json'
        if os.path.exists(orig):
            out.append((os.path.relpath(orig, base)[:-5].replace(os.sep, '/'), orig))
    return out


def covers(p, k, t):
    """True when a non-top part applies to floor k of a building with minfloors t (scattered_floors.py rule)."""
    if p.get('cellar'):
        return False
    if 'range' in p:
        lo, hi = (int(x) for x in p['range'].split(','))
        return lo <= k <= hi
    if 'floor' in p:
        return p['floor'] == k
    if p.get('ground'):
        return k == 0
    return 1 <= k <= t - 1


def has_palette(p):
    """True when the part file has a refpalette the tool can read (inline-slice parts such as lote/ar are skipped)."""
    return 'refpalette' in load_json('parts/' + p['part'].split(':', 1)[1] + '.json')


def variants():
    """(house, file name, floor 1 cells, [(floor, cells)] from floor 2 to the top) per original variant."""
    out = []
    for house, path in originals():
        b = json.load(open(path, encoding='utf-8'))
        t = b['minfloors']
        parts = b['parts']
        f1 = [p for p in parts if not p.get('top') and covers(p, 1, t) and has_palette(p)]
        tp = [p for p in parts if p.get('top')]
        if not f1 or not tp:
            continue
        ov = {o['inpart']: o['part'] for o in b.get('parts2', [])}
        f1_cells = resolve(f1[0]['part'], ov.get(f1[0]['part']))
        top_floor = tp[0].get('floor', t)
        floors = []
        for f in range(2, top_floor + 1):
            if f == top_floor:
                part = tp[0]
            else:
                cand = [p for p in parts if not p.get('top') and covers(p, f, t) and has_palette(p)]
                if not cand:
                    continue
                part = cand[0]
            # a part without refpalette is an all-air slice (lote/ar): an empty floor, nothing to place
            cells = resolve(part['part'], ov.get(part['part'])) if has_palette(part) else []
            floors.append((f, cells))
        struct = [(x, y, z, split_block(blk)[0]) for x, y, z, blk, _ in f1_cells
                  if split_block(blk)[0] not in AIR and not ignored(split_block(blk)[0])]
        if len(struct) >= MIN_KEYS and floors:
            out.append((house, os.path.basename(path)[:-5], struct, floors))
    return out


def has_names(root, wanted):
    """Cheap pre-check: True when a section palette of the chunk holds one of the wanted block names."""
    for s in root.get('sections', (9, (10, [])))[1][1]:
        if 'block_states' not in s:
            continue
        if any(name_of(p) in wanted for p in s['block_states'][1].get('palette', (9, (10, [])))[1][1]):
            return True
    return False


def chunk_blocks(root):
    """(set of (x, y, z, name) non-air, index (x, z, name) -> [y]) for the whole chunk, local x and z."""
    keys = set()
    for s in root.get('sections', (9, (10, [])))[1][1]:
        if 'block_states' not in s:
            continue
        sy = s['Y'][1] * 16
        pal, idx = decode(s['block_states'][1])
        names = [name_of(p) for p in pal]
        for p, v in enumerate(idx):
            if names[v] not in AIR:
                keys.add((p & 15, sy + (p >> 8), (p >> 4) & 15, names[v]))
    index = collections.defaultdict(list)
    for x, y, z, n in keys:
        index[(x, z, n)].append(y)
    return keys, index


def match(vs, W, index):
    """Best candidates for a chunk: list of (score, variant, steps, base y)."""
    scored = []
    for v in vs:
        house, name, struct, roof = v
        for rot, tf in ROTATIONS.items():
            cells = [(*tf(x, z), y, n) for x, y, z, n in struct]
            bases = set()
            for X, Z, y, n in cells[:3]:
                for Y in index.get((X, Z, n), []):
                    bases.add(Y - y)
            for B in bases:
                if B not in BASE_Y:
                    continue
                hits = sum((X, B + y, Z, n) in W for X, Z, y, n in cells)
                score = hits / len(cells)
                if score >= THRESHOLD:
                    scored.append((score, v, rot, B))
    scored.sort(key=lambda s: -s[0])
    return scored


def floor_cells(v, rot, B):
    """{floor index: world cells} for floors 2..top of one variant placed at base B (floor 1)."""
    tf = ROTATIONS[rot]
    steps = STEPS[rot]
    out = {}
    for f, cells in v[3]:
        out[f] = [(tf(x, z)[0], B + FLOOR_H * (f - 1) + y, tf(x, z)[1], rotate_block(blk, steps), ok)
                  for x, y, z, blk, ok in cells]
    return out


def roof_world(v, rot, B, first=None):
    """World cells of the floors from `first` up (all floors when first is None)."""
    cells = floor_cells(v, rot, B)
    return [c for f in sorted(cells) if first is None or f >= first for c in cells[f]]


def first_missing_floor(cells, W):
    """First floor whose structural cells are mostly absent from the chunk, else None."""
    for f in sorted(cells):
        st = [(x, y, z, split_block(b)[0]) for x, y, z, b, _ in cells[f]
              if split_block(b)[0] not in AIR and not ignored(split_block(b)[0])]
        have = sum((x, y, z, n) in W for x, y, z, n in st)
        if st and have < ROOF_PRESENT * len(st):
            return f
    return None


def place(root, cells, W):
    """Writes the roof cells that are air now. Returns (placed, skipped)."""
    secs = {s['Y'][1]: s for s in root['sections'][1][1] if 'block_states' in s}
    placed = skipped = 0
    by_sec = collections.defaultdict(list)
    for x, y, z, blk, ok in cells:
        if (x, y, z) in W:
            continue
        if not ok:
            skipped += 1
            continue
        if y >> 4 in secs:
            by_sec[y >> 4].append((x, y, z, blk))
        else:
            skipped += 1
    for sy, items in by_sec.items():
        s = secs[sy]
        pal, idx = decode(s['block_states'][1])
        pal, changed = list(pal), False
        for x, y, z, blk in items:
            p = ((y & 15) * 16 + z) * 16 + x
            if name_of(pal[idx[p]]) not in AIR:
                skipped += 1
                continue
            name, props = split_block(blk)
            idx[p] = find_or_add(pal, name, props)
            placed += 1
            changed = True
        if changed:
            s['block_states'] = (10, encode(pal, idx))
    return placed, skipped


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('save')
    ap.add_argument('--dry', action='store_true')
    args = ap.parse_args()
    save = os.path.abspath(args.save)
    saves = os.path.join(ROOT, 'saves') + os.sep
    if not args.dry and game_running() and save.startswith(saves):
        sys.exit('refused: java is running and the save is inside saves/ (close the game or use a copy)')

    vs = variants()
    wanted = {n for v in vs for _, _, _, n in v[2]}
    print(f'scattered house variants: {len(vs)}', flush=True)
    regions = {}
    roofs = []
    ambiguous = 0
    for path in sorted(glob.glob(os.path.join(save, 'region', 'r.*.*.mca'))):
        rx, rz = (int(v) for v in os.path.basename(path).split('.')[1:3])
        raw, out = read_region(path)
        print(f'region {os.path.basename(path)}: {len(out)} chunks', flush=True)
        regions[path] = (raw, out)
        for i, root in out.items():
            cx, cz = rx * 32 + (i & 31), rz * 32 + (i >> 5)
            if not has_names(root, wanted):
                continue
            W, index = chunk_blocks(root)
            if len(W) < MIN_KEYS:
                continue
            scored = match(vs, W, index)
            if not scored:
                continue
            best = scored[0]
            score, v, rot, B = best
            others = [s for s in scored[1:] if roof_world(s[1], s[2], s[3]) != roof_world(v, rot, B)]
            if others and (score < SURE or score - others[0][0] < MARGIN):
                ambiguous += 1
                print(f'ambiguous chunk {cx},{cz}: skipped')
                continue
            first = first_missing_floor(floor_cells(v, rot, B), W)
            if first is None:
                continue
            roof = roof_world(v, rot, B, first)
            p, s = place(copy.deepcopy(root) if args.dry else root, roof, W)
            if p:
                roofs.append((path, i, cx, cz))
                if not args.dry:
                    root.pop('Heightmaps', None)
                    root['isLightOn'] = (1, 0)
            print(f'{v[0]} {v[1]} {rot} chunk {cx},{cz} base {B} match {score:.2f}: roof cells placed {p}, skipped {s}')
    print(f'ambiguous: {ambiguous}, roofs placed: {len(roofs)}')

    if args.dry:
        print('dry run: nothing written')
        return
    touched = collections.defaultdict(dict)
    for path, i, cx, cz in roofs:
        touched[path][i] = regions[path][1][i]
    for path, changed in touched.items():
        write_region(path, regions[path][0], changed)
    print(f'written regions: {len(touched)}')


if __name__ == '__main__':
    main()
